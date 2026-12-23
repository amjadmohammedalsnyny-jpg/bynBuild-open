package com.agon.app.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream

class GalleryRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = false
    }

    private val manifestFile: File
        get() = File(context.filesDir, "gallery_history.json")

    private val imagesDir: File
        get() = File(context.filesDir, "generated_images").apply {
            if (!exists()) mkdirs()
        }

    private val sharedCacheDir: File
        get() = File(context.cacheDir, "shared_images").apply {
            if (!exists()) mkdirs()
        }

    suspend fun loadGallery(): List<GeneratedImage> = withContext(Dispatchers.IO) {
        if (!manifestFile.exists()) {
            val initial = SampleData.initialGallerySamples
            saveGallery(initial)
            return@withContext initial
        }
        runCatching {
            val raw = manifestFile.readText(Charsets.UTF_8)
            val parsed = json.decodeFromString(ListSerializer(GeneratedImage.serializer()), raw)
            parsed.filter { item ->
                item.drawableKey != null || (item.localFilePath != null && File(item.localFilePath).exists())
            }.sortedByDescending { it.createdAtMillis }
        }.getOrElse {
            SampleData.initialGallerySamples
        }
    }

    suspend fun saveGallery(items: List<GeneratedImage>) = withContext(Dispatchers.IO) {
        runCatching {
            val serialized = json.encodeToString(ListSerializer(GeneratedImage.serializer()), items)
            manifestFile.writeText(serialized, Charsets.UTF_8)
        }
    }

    suspend fun saveImageBytes(
        bytes: ByteArray,
        extension: String,
    ): File = withContext(Dispatchers.IO) {
        val fileName = "khayal_${System.currentTimeMillis()}_${(100..999).random()}.$extension"
        val outFile = File(imagesDir, fileName)
        FileOutputStream(outFile).use { it.write(bytes) }
        outFile
    }

    suspend fun deleteLocalFileIfPresent(image: GeneratedImage) = withContext(Dispatchers.IO) {
        image.localFilePath?.let { path ->
            runCatching {
                val file = File(path)
                if (file.exists()) file.delete()
            }
        }
    }

    suspend fun clearGeneratedImages(allItems: List<GeneratedImage>): List<GeneratedImage> =
        withContext(Dispatchers.IO) {
            allItems.forEach { deleteLocalFileIfPresent(it) }
            val kept = emptyList<GeneratedImage>()
            saveGallery(kept)
            kept
        }

    suspend fun calculateStorageBytes(): Long = withContext(Dispatchers.IO) {
        imagesDir.listFiles()?.sumOf { it.length() } ?: 0L
    }

    suspend fun saveToDeviceGallery(image: GeneratedImage): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = readImageBytes(image)
                ?: throw IllegalStateException("تعذر قراءة ملف الصورة")

            val format = OutputFormat.entries.firstOrNull { it.apiValue == image.formatApiValue }
                ?: OutputFormat.PNG
            val ext = if (image.drawableKey != null) "jpg" else format.extension
            val mime = if (image.drawableKey != null) "image/jpeg" else format.mimeType
            val displayName = "KhayalAI_${System.currentTimeMillis()}.$ext"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                    put(MediaStore.Images.Media.MIME_TYPE, mime)
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/KhayalAI")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("تعذر إنشاء سجل الصورة في المعرض")
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(bytes)
                } ?: throw IllegalStateException("تعذر الكتابة إلى معرض الصور")
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
                "تم حفظ الصورة في ألبوم KhayalAI"
            } else {
                val pictures = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
                val folder = File(pictures, "KhayalAI").apply { if (!exists()) mkdirs() }
                val dest = File(folder, displayName)
                FileOutputStream(dest).use { it.write(bytes) }
                "تم حفظ الصورة في ${folder.name}"
            }
        }
    }

    suspend fun createShareIntent(image: GeneratedImage): Result<Intent> = withContext(Dispatchers.IO) {
        runCatching {
            val fileToShare: File = if (image.localFilePath != null && File(image.localFilePath).exists()) {
                File(image.localFilePath)
            } else {
                val resId = SampleData.resolveDrawableRes(image.drawableKey)
                    ?: throw IllegalStateException("لا يوجد ملف صورة للمشاركة")
                val bitmap = BitmapFactory.decodeResource(context.resources, resId)
                val temp = File(sharedCacheDir, "share_${image.id}.jpg")
                FileOutputStream(temp).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
                }
                temp
            }

            val authority = "${context.packageName}.fileprovider"
            val uri = FileProvider.getUriForFile(context, authority, fileToShare)
            val mimeType = when (fileToShare.extension.lowercase()) {
                "png" -> "image/png"
                "webp" -> "image/webp"
                else -> "image/jpeg"
            }

            Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, "تم إنشاء هذه الصورة بتطبيق خيال AI\n\nالوصف: ${image.prompt}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
    }

    private fun readImageBytes(image: GeneratedImage): ByteArray? {
        image.localFilePath?.let { path ->
            val file = File(path)
            if (file.exists()) return file.readBytes()
        }
        val resId = SampleData.resolveDrawableRes(image.drawableKey) ?: return null
        val bitmap = BitmapFactory.decodeResource(context.resources, resId) ?: return null
        return java.io.ByteArrayOutputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
            out.toByteArray()
        }
    }
}
