package com.agon.app.data

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class ApiImagePayload(
    val bytes: ByteArray,
    val revisedPrompt: String?,
)

class OpenAiApiException(
    val titleAr: String,
    val userMessageAr: String,
    val statusCode: Int? = null,
    val isAuthError: Boolean = false,
) : Exception(userMessageAr)

class OpenAiImageClient {

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun generateImages(
        settings: AppSettings,
        finalPrompt: String,
        size: ImageSize,
        quality: ImageQuality,
        background: ImageBackground,
        count: Int,
    ): List<ApiImagePayload> = withContext(Dispatchers.IO) {
        val apiKey = settings.apiKey.trim()
        if (apiKey.isEmpty()) {
            throw OpenAiApiException(
                titleAr = "مفتاح API مطلوب",
                userMessageAr = "يرجى إدخال مفتاح OpenAI API في الإعدادات لتوليد صور حقيقية عبر ChatGPT.",
                isAuthError = true,
            )
        }

        val endpoint = settings.endpointUrl.trim().ifEmpty { DEFAULT_IMAGES_ENDPOINT }
        val modelId = settings.activeModelId
        val effectiveFormat = if (background == ImageBackground.TRANSPARENT && settings.outputFormat == OutputFormat.JPEG) {
            OutputFormat.PNG
        } else {
            settings.outputFormat
        }

        val payload = buildJsonObject {
            put("model", modelId)
            put("prompt", finalPrompt)
            put("size", size.apiValue)
            put("n", count.coerceIn(1, 2))
            if (quality != ImageQuality.AUTO) {
                put("quality", quality.apiValue)
            }
            if (background != ImageBackground.AUTO) {
                put("background", background.apiValue)
            }
            // GPT Image models return base64 directly and support output_format
            put("output_format", effectiveFormat.apiValue)
        }.toString()

        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 25_000
            readTimeout = 120_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Authorization", "Bearer $apiKey")
            setRequestProperty("Accept", "application/json")
        }

        try {
            OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload)
                writer.flush()
            }

            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.let {
                BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { reader -> reader.readText() }
            }.orEmpty()

            if (code !in 200..299) {
                throw mapHttpError(code, body)
            }

            val root = json.parseToJsonElement(body).jsonObject
            val dataArray = root["data"]?.jsonArray
                ?: throw OpenAiApiException(
                    titleAr = "استجابة غير متوقعة",
                    userMessageAr = "لم يرجع الخادم بيانات صور صالحة. تحقق من رابط الخادم والنموذج المختار.",
                )

            val results = mutableListOf<ApiImagePayload>()
            for (element in dataArray) {
                val obj = element.jsonObject
                val revised = obj["revised_prompt"]?.jsonPrimitive?.content
                val b64 = obj["b64_json"]?.jsonPrimitive?.content
                val remoteUrl = obj["url"]?.jsonPrimitive?.content

                val bytes = when {
                    !b64.isNullOrEmpty() -> Base64.decode(b64, Base64.DEFAULT)
                    !remoteUrl.isNullOrEmpty() -> downloadUrlBytes(remoteUrl)
                    else -> null
                }

                if (bytes != null && bytes.isNotEmpty()) {
                    results.add(ApiImagePayload(bytes = bytes, revisedPrompt = revised))
                }
            }

            if (results.isEmpty()) {
                throw OpenAiApiException(
                    titleAr = "لم يتم استلام الصورة",
                    userMessageAr = "عاد الطلب بنجاح دون محتوى صورة. حاول تغيير الصيغة أو النموذج.",
                )
            }

            results
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: OpenAiApiException) {
            throw e
        } catch (e: Exception) {
            throw OpenAiApiException(
                titleAr = "تعذر الاتصال بالخادم",
                userMessageAr = e.localizedMessage?.let { "تأكد من اتصالك بالإنترنت وحاول مجدداً.\n($it)" }
                    ?: "تأكد من اتصالك بالإنترنت وحاول مجدداً.",
            )
        } finally {
            connection.disconnect()
        }
    }

    suspend fun testConnection(settings: AppSettings): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val apiKey = settings.apiKey.trim()
            if (apiKey.isEmpty()) {
                throw IllegalArgumentException("أدخل مفتاح API أولاً")
            }

            val modelsUrl = deriveModelsUrl(settings.endpointUrl)
            val connection = (URL(modelsUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 20_000
                setRequestProperty("Authorization", "Bearer $apiKey")
                setRequestProperty("Accept", "application/json")
            }

            try {
                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val body = stream?.let {
                    BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { reader -> reader.readText() }
                }.orEmpty()

                if (code !in 200..299) {
                    throw mapHttpError(code, body)
                }
                "الاتصال ناجح ومفتاح API جاهز للتوليد"
            } finally {
                connection.disconnect()
            }
        }
    }

    suspend fun enhancePrompt(
        settings: AppSettings,
        rawPrompt: String,
        style: ArtStyle,
    ): String = withContext(Dispatchers.IO) {
        val trimmed = rawPrompt.trim()
        if (trimmed.isEmpty()) return@withContext ""

        val apiKey = settings.apiKey.trim()
        if (apiKey.isEmpty()) {
            // Smart local artistic enrichment when no API key is configured
            val styleHint = when (style) {
                ArtStyle.PHOTOREALISTIC -> "بإضاءة طبيعية ناعمة، عمق ميدان احترافي وتفاصيل ملموسة عالية الواقعية"
                ArtStyle.OIL_PAINTING -> "بضربات فرشاة زيتية غنية، ألوان دافئة متدرجة وملمس لوحة فنية أصيلة"
                ArtStyle.THREE_D -> "بتصميم ثلاثي الأبعاد متقن، خامات ناعمة وإضاءة استوديو متوازنة"
                ArtStyle.DIGITAL_ART -> "بأسلوب فن رقمي سينمائي، أشعة ضوء حجمية وأجواء غنية بالعمق"
                ArtStyle.ARCHITECTURE -> "بتصوير معماري احترافي وقت الساعة الذهبية وتكوين هندسي متناسق"
                ArtStyle.ANIME -> "بأسلوب رسم أنمي متقن، سماء مضيئة وتفاصيل لونية ساحرة"
                ArtStyle.WATERCOLOR -> "بألوان مائية شفافة ومتداخلة برقة على ورق قطني فاخر"
                ArtStyle.ARABIC_HERITAGE -> "بطابع عربي معاصر فاخر يجمع بين الزخارف الهندسية والرخام الدافئ والنحاس المضيء"
                ArtStyle.NATURAL -> "بإضاءة متناغمة، تكوين بصري متوازن وتفاصيل واضحة غنية بالحياة"
            }
            return@withContext "$trimmed، $styleHint، بدقة بصرية عالية."
        }

        val chatUrl = deriveChatCompletionsUrl(settings.endpointUrl)
        val requestBody = buildJsonObject {
            put("model", "gpt-4.1-mini")
            put("temperature", 0.7)
            put("max_tokens", 180)
            put(
                "messages",
                buildJsonArray {
                    add(
                        buildJsonObject {
                            put("role", "system")
                            put(
                                "content",
                                "You are an expert visual prompt writer for OpenAI GPT Image models. Rewrite the user's idea into one rich, vivid Arabic image generation prompt (under 50 words). Add lighting, composition, textures, and mood. Output ONLY the improved Arabic prompt with no quotes or explanation.",
                            )
                        },
                    )
                    add(
                        buildJsonObject {
                            put("role", "user")
                            put(
                                "content",
                                "الفكرة: $trimmed\nالأسلوب المفضل: ${style.labelAr}",
                            )
                        },
                    )
                },
            )
        }.toString()

        val connection = (URL(chatUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 25_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Authorization", "Bearer $apiKey")
        }

        try {
            OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(requestBody)
                writer.flush()
            }
            if (connection.responseCode !in 200..299) {
                return@withContext trimmed
            }
            val body = BufferedReader(InputStreamReader(connection.inputStream, Charsets.UTF_8)).use {
                it.readText()
            }
            val root = json.parseToJsonElement(body).jsonObject
            val content = root["choices"]?.jsonArray
                ?.firstOrNull()?.jsonObject
                ?.get("message")?.jsonObject
                ?.get("content")?.jsonPrimitive?.content
                ?.trim()
            if (content.isNullOrEmpty()) trimmed else content
        } catch (_: Exception) {
            trimmed
        } finally {
            connection.disconnect()
        }
    }

    private fun downloadUrlBytes(urlString: String): ByteArray {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000
            readTimeout = 45_000
        }
        return try {
            conn.inputStream.use { it.readBytes() }
        } finally {
            conn.disconnect()
        }
    }

    private fun deriveModelsUrl(imagesEndpoint: String): String {
        val clean = imagesEndpoint.trim().removeSuffix("/")
        val idx = clean.indexOf("/v1/")
        return if (idx != -1) {
            "${clean.substring(0, idx)}/v1/models"
        } else {
            "https://api.openai.com/v1/models"
        }
    }

    private fun deriveChatCompletionsUrl(imagesEndpoint: String): String {
        val clean = imagesEndpoint.trim().removeSuffix("/")
        val idx = clean.indexOf("/v1/")
        return if (idx != -1) {
            "${clean.substring(0, idx)}/v1/chat/completions"
        } else {
            "https://api.openai.com/v1/chat/completions"
        }
    }

    private fun mapHttpError(code: Int, rawBody: String): OpenAiApiException {
        val apiMessage = runCatching {
            val root = json.parseToJsonElement(rawBody).jsonObject
            root["error"]?.jsonObject?.get("message")?.jsonPrimitive?.content
        }.getOrNull()

        return when (code) {
            401 -> OpenAiApiException(
                titleAr = "مفتاح API غير صالح",
                userMessageAr = "تم رفض المفتاح من خادم OpenAI. تأكد من نسخه بشكل كامل وصحيح.",
                statusCode = code,
                isAuthError = true,
            )
            403 -> OpenAiApiException(
                titleAr = "صلاحيات غير كافية",
                userMessageAr = apiMessage ?: "هذا الحساب لا يملك صلاحية استخدام هذا النموذج حالياً.",
                statusCode = code,
                isAuthError = true,
            )
            404 -> OpenAiApiException(
                titleAr = "النموذج أو الرابط غير موجود",
                userMessageAr = apiMessage ?: "تحقق من اسم النموذج ورابط الخادم في الإعدادات.",
                statusCode = code,
            )
            429 -> OpenAiApiException(
                titleAr = "تم تجاوز الحد أو الرصيد",
                userMessageAr = "تحقق من رصيد حساب OpenAI أو حاول مجدداً بعد قليل.",
                statusCode = code,
            )
            400 -> OpenAiApiException(
                titleAr = "طلب غير مقبول",
                userMessageAr = apiMessage ?: "قد يحتوي الوصف على محتوى مرفوض أو معامل غير مدعوم من النموذج.",
                statusCode = code,
            )
            else -> OpenAiApiException(
                titleAr = "خطأ من الخادم ($code)",
                userMessageAr = apiMessage ?: "حدث خطأ أثناء معالجة طلب التوليد. حاول مرة أخرى.",
                statusCode = code,
            )
        }
    }
}
