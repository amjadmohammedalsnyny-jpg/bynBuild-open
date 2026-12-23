package com.agon.app.data

import kotlinx.serialization.Serializable

@Serializable
enum class ArtStyle(
    val id: String,
    val labelAr: String,
    val promptSuffix: String,
    val categoryAr: String,
) {
    NATURAL(
        id = "natural",
        labelAr = "حر وطبيعي",
        promptSuffix = "",
        categoryAr = "الكل",
    ),
    PHOTOREALISTIC(
        id = "photorealistic",
        labelAr = "تصوير واقعي",
        promptSuffix = "ultra-realistic editorial photography, natural lighting, crisp textures, shallow depth of field, 85mm lens",
        categoryAr = "تصوير",
    ),
    OIL_PAINTING(
        id = "oil_painting",
        labelAr = "رسم زيتي",
        promptSuffix = "expressive oil painting on canvas, visible palette knife brushstrokes, rich atmospheric colors, museum gallery quality",
        categoryAr = "فني",
    ),
    THREE_D(
        id = "3d_render",
        labelAr = "ثلاثي الأبعاد",
        promptSuffix = "tactile 3D studio render, soft global illumination, matte clay and glass materials, crisp playful composition",
        categoryAr = "ثلاثي الأبعاد",
    ),
    DIGITAL_ART(
        id = "digital_art",
        labelAr = "فن رقمي",
        promptSuffix = "cinematic digital concept art, atmospheric mist, volumetric light rays, dramatic storytelling composition",
        categoryAr = "خيالي",
    ),
    ARCHITECTURE(
        id = "architecture",
        labelAr = "معماري",
        promptSuffix = "architectural digest photography, golden hour sunlight, sculptural geometry, serene minimalist composition",
        categoryAr = "معماري",
    ),
    ANIME(
        id = "anime",
        labelAr = "أنمي",
        promptSuffix = "high-craft hand-painted anime illustration, luminous sky, delicate cel shading, expressive mood",
        categoryAr = "فني",
    ),
    WATERCOLOR(
        id = "watercolor",
        labelAr = "ألوان مائية",
        promptSuffix = "delicate watercolor illustration on cold-pressed cotton paper, soft pigment blooms, luminous negative space",
        categoryAr = "فني",
    ),
    ARABIC_HERITAGE(
        id = "arabic_heritage",
        labelAr = "طراز عربي",
        promptSuffix = "refined contemporary Arabian aesthetic, intricate geometric zellige patterns, warm sandstone and brass accents, golden light",
        categoryAr = "معماري",
    ),
}

@Serializable
enum class ImageSize(
    val apiValue: String,
    val labelAr: String,
    val ratioLabel: String,
    val aspectRatio: Float,
) {
    SQUARE(
        apiValue = "1024x1024",
        labelAr = "مربع",
        ratioLabel = "1:1",
        aspectRatio = 1f,
    ),
    PORTRAIT(
        apiValue = "1024x1536",
        labelAr = "عمودي",
        ratioLabel = "2:3",
        aspectRatio = 2f / 3f,
    ),
    LANDSCAPE(
        apiValue = "1536x1024",
        labelAr = "أفقي",
        ratioLabel = "3:2",
        aspectRatio = 3f / 2f,
    ),
}

@Serializable
enum class ImageQuality(
    val apiValue: String,
    val labelAr: String,
    val descriptionAr: String,
) {
    AUTO("auto", "تلقائي", "الأفضل للوصف"),
    LOW("low", "سريعة", "أقل تكلفة"),
    MEDIUM("medium", "متوسطة", "توازن مثالي"),
    HIGH("high", "عالية", "تفاصيل غنية"),
    XHIGH("xhigh", "فائقة", "أعلى وضوح"),
}

@Serializable
enum class ImageBackground(
    val apiValue: String,
    val labelAr: String,
) {
    AUTO("auto", "تلقائي"),
    OPAQUE("opaque", "معتمة"),
    TRANSPARENT("transparent", "شفافة"),
}

@Serializable
enum class OutputFormat(
    val apiValue: String,
    val label: String,
    val mimeType: String,
    val extension: String,
) {
    PNG("png", "PNG", "image/png", "png"),
    JPEG("jpeg", "JPEG", "image/jpeg", "jpg"),
    WEBP("webp", "WEBP", "image/webp", "webp"),
}

@Serializable
enum class ThemeMode(
    val id: String,
    val labelAr: String,
) {
    SYSTEM("system", "حسب النظام"),
    LIGHT("light", "فاتح"),
    DARK("dark", "داكن"),
}

data class OpenAiModelOption(
    val id: String,
    val titleAr: String,
    val subtitleAr: String,
    val badgeAr: String,
)

@Serializable
data class GeneratedImage(
    val id: String,
    val prompt: String,
    val revisedPrompt: String? = null,
    val styleId: String,
    val model: String,
    val sizeApiValue: String,
    val qualityApiValue: String,
    val backgroundApiValue: String,
    val formatApiValue: String = "png",
    val localFilePath: String? = null,
    val drawableKey: String? = null,
    val createdAtMillis: Long,
    val isFavorite: Boolean = false,
    val isDemo: Boolean = false,
) {
    val style: ArtStyle
        get() = ArtStyle.entries.firstOrNull { it.id == styleId } ?: ArtStyle.NATURAL

    val size: ImageSize
        get() = ImageSize.entries.firstOrNull { it.apiValue == sizeApiValue } ?: ImageSize.SQUARE

    val quality: ImageQuality
        get() = ImageQuality.entries.firstOrNull { it.apiValue == qualityApiValue } ?: ImageQuality.AUTO

    val background: ImageBackground
        get() = ImageBackground.entries.firstOrNull { it.apiValue == backgroundApiValue } ?: ImageBackground.AUTO
}

data class InspirationItem(
    val id: String,
    val titleAr: String,
    val promptAr: String,
    val categoryAr: String,
    val style: ArtStyle,
    val size: ImageSize,
    val drawableKey: String,
    val recommendedModel: String,
)

data class AppSettings(
    val apiKey: String = "",
    val endpointUrl: String = DEFAULT_IMAGES_ENDPOINT,
    val defaultModel: String = DEFAULT_MODEL_ID,
    val customModelId: String = "",
    val outputFormat: OutputFormat = OutputFormat.PNG,
    val defaultSize: ImageSize = ImageSize.SQUARE,
    val defaultQuality: ImageQuality = ImageQuality.MEDIUM,
    val defaultBackground: ImageBackground = ImageBackground.AUTO,
    val imageCount: Int = 1,
    val autoAppendStyle: Boolean = true,
    val demoFallbackEnabled: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
) {
    val activeModelId: String
        get() = customModelId.trim().ifEmpty { defaultModel }

    val hasApiKey: Boolean
        get() = apiKey.trim().isNotEmpty()
}

sealed interface GenerationState {
    data object Idle : GenerationState
    data class Generating(
        val elapsedSeconds: Int,
        val statusMessageAr: String,
        val isDemoMode: Boolean,
    ) : GenerationState
    data class Success(
        val images: List<GeneratedImage>,
        val isDemoMode: Boolean,
    ) : GenerationState
    data class Error(
        val titleAr: String,
        val messageAr: String,
        val canOpenSettings: Boolean = false,
        val canTryDemo: Boolean = false,
    ) : GenerationState
}

sealed interface ConnectionTestState {
    data object Idle : ConnectionTestState
    data object Testing : ConnectionTestState
    data class Success(val messageAr: String) : ConnectionTestState
    data class Failed(val messageAr: String) : ConnectionTestState
}

const val DEFAULT_IMAGES_ENDPOINT = "https://api.openai.com/v1/images/generations"
const val DEFAULT_MODEL_ID = "gpt-image-2.5-sunburst"
