package com.agon.app.viewmodel

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.agon.app.data.AppSettings
import com.agon.app.data.ArtStyle
import com.agon.app.data.ConnectionTestState
import com.agon.app.data.DEFAULT_IMAGES_ENDPOINT
import com.agon.app.data.GalleryRepository
import com.agon.app.data.GeneratedImage
import com.agon.app.data.GenerationState
import com.agon.app.data.ImageBackground
import com.agon.app.data.ImageQuality
import com.agon.app.data.ImageSize
import com.agon.app.data.InspirationItem
import com.agon.app.data.OpenAiApiException
import com.agon.app.data.OpenAiImageClient
import com.agon.app.data.OutputFormat
import com.agon.app.data.SampleData
import com.agon.app.data.SettingsRepository
import com.agon.app.data.ThemeMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepo = SettingsRepository(application)
    private val galleryRepo = GalleryRepository(application)
    private val apiClient = OpenAiImageClient()

    val settings: StateFlow<AppSettings> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    private val _prompt = MutableStateFlow("")
    val prompt: StateFlow<String> = _prompt.asStateFlow()

    private val _selectedStyle = MutableStateFlow(ArtStyle.NATURAL)
    val selectedStyle: StateFlow<ArtStyle> = _selectedStyle.asStateFlow()

    private val _selectedSize = MutableStateFlow(ImageSize.SQUARE)
    val selectedSize: StateFlow<ImageSize> = _selectedSize.asStateFlow()

    private val _selectedQuality = MutableStateFlow(ImageQuality.MEDIUM)
    val selectedQuality: StateFlow<ImageQuality> = _selectedQuality.asStateFlow()

    private val _selectedBackground = MutableStateFlow(ImageBackground.AUTO)
    val selectedBackground: StateFlow<ImageBackground> = _selectedBackground.asStateFlow()

    private val _imageCount = MutableStateFlow(1)
    val imageCount: StateFlow<Int> = _imageCount.asStateFlow()

    private val _isEnhancingPrompt = MutableStateFlow(false)
    val isEnhancingPrompt: StateFlow<Boolean> = _isEnhancingPrompt.asStateFlow()

    private val _generationState = MutableStateFlow<GenerationState>(GenerationState.Idle)
    val generationState: StateFlow<GenerationState> = _generationState.asStateFlow()

    private val _gallery = MutableStateFlow<List<GeneratedImage>>(emptyList())
    val gallery: StateFlow<List<GeneratedImage>> = _gallery.asStateFlow()

    private val _isLoadingGallery = MutableStateFlow(true)
    val isLoadingGallery: StateFlow<Boolean> = _isLoadingGallery.asStateFlow()

    private val _storageBytes = MutableStateFlow(0L)
    val storageBytes: StateFlow<Long> = _storageBytes.asStateFlow()

    private val _connectionTestState = MutableStateFlow<ConnectionTestState>(ConnectionTestState.Idle)
    val connectionTestState: StateFlow<ConnectionTestState> = _connectionTestState.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents = _snackbarEvents.asSharedFlow()

    private val _shareIntentEvents = MutableSharedFlow<Intent>(extraBufferCapacity = 2)
    val shareIntentEvents = _shareIntentEvents.asSharedFlow()

    private var generationJob: Job? = null
    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            val saved = settingsRepo.settingsFlow.first()
            _selectedSize.value = saved.defaultSize
            _selectedQuality.value = saved.defaultQuality
            _selectedBackground.value = saved.defaultBackground
            _imageCount.value = saved.imageCount
        }
        viewModelScope.launch {
            _isLoadingGallery.value = true
            _gallery.value = galleryRepo.loadGallery()
            _storageBytes.value = galleryRepo.calculateStorageBytes()
            _isLoadingGallery.value = false
        }
    }

    fun updatePrompt(value: String) {
        _prompt.value = value
    }

    fun selectStyle(style: ArtStyle) {
        _selectedStyle.value = style
    }

    fun selectSize(size: ImageSize) {
        _selectedSize.value = size
        viewModelScope.launch { settingsRepo.saveDefaultSize(size) }
    }

    fun selectQuality(quality: ImageQuality) {
        _selectedQuality.value = quality
        viewModelScope.launch { settingsRepo.saveDefaultQuality(quality) }
    }

    fun selectBackground(background: ImageBackground) {
        _selectedBackground.value = background
        viewModelScope.launch { settingsRepo.saveDefaultBackground(background) }
    }

    fun updateImageCount(count: Int) {
        val clamped = count.coerceIn(1, 2)
        _imageCount.value = clamped
        viewModelScope.launch { settingsRepo.saveImageCount(clamped) }
    }

    fun applyRandomPrompt() {
        val current = _prompt.value.trim()
        val candidates = SampleData.randomCreativePrompts.filter { it.first != current }
        val (newPrompt, style) = candidates.random()
        _prompt.value = newPrompt
        _selectedStyle.value = style
    }

    fun loadInspiration(item: InspirationItem) {
        _prompt.value = item.promptAr
        _selectedStyle.value = item.style
        _selectedSize.value = item.size
        viewModelScope.launch { settingsRepo.saveDefaultSize(item.size) }
        _snackbarEvents.tryEmit("تم تحميل الوصف في الاستوديو")
    }

    fun remixImage(image: GeneratedImage) {
        _prompt.value = image.prompt
        _selectedStyle.value = image.style
        _selectedSize.value = image.size
        _selectedQuality.value = image.quality
        _selectedBackground.value = image.background
        _snackbarEvents.tryEmit("جاهز للتعديل وإعادة التوليد")
    }

    fun enhanceCurrentPrompt() {
        val currentPrompt = _prompt.value.trim()
        if (currentPrompt.isEmpty()) {
            _snackbarEvents.tryEmit("اكتب فكرة أولاً ثم اضغط تحسين الوصف")
            return
        }
        if (_isEnhancingPrompt.value) return

        viewModelScope.launch {
            _isEnhancingPrompt.value = true
            val currentSettings = settingsRepo.settingsFlow.first()
            val enhanced = apiClient.enhancePrompt(currentSettings, currentPrompt, _selectedStyle.value)
            _prompt.value = enhanced
            _isEnhancingPrompt.value = false
            val msg = if (currentSettings.hasApiKey) {
                "تم تحسين الوصف عبر ChatGPT"
            } else {
                "تم تحسين الوصف محلياً"
            }
            _snackbarEvents.tryEmit(msg)
        }
    }

    fun generate(forceDemo: Boolean = false) {
        val trimmedPrompt = _prompt.value.trim()
        if (trimmedPrompt.isEmpty()) {
            _snackbarEvents.tryEmit("يرجى كتابة وصف الصورة أولاً")
            return
        }

        generationJob?.cancel()
        timerJob?.cancel()

        generationJob = viewModelScope.launch {
            val currentSettings = settingsRepo.settingsFlow.first()
            val useDemo = forceDemo || (!currentSettings.hasApiKey && currentSettings.demoFallbackEnabled)

            if (!currentSettings.hasApiKey && !useDemo) {
                _generationState.value = GenerationState.Error(
                    titleAr = "مفتاح OpenAI API غير مضاف",
                    messageAr = "أضف مفتاحك الخاص في الإعدادات لتوليد صور حقيقية عبر واجهة ChatGPT API، أو جرّب وضع المعاينة التجريبي.",
                    canOpenSettings = true,
                    canTryDemo = true,
                )
                return@launch
            }

            startProgressTimer(isDemoMode = useDemo)

            if (useDemo) {
                delay(2400L)
                val matchingKeys = pickDemoDrawables(_selectedStyle.value)
                val demoImages = matchingKeys.take(_imageCount.value).mapIndexed { index, drawableKey ->
                    GeneratedImage(
                        id = UUID.randomUUID().toString(),
                        prompt = trimmedPrompt,
                        revisedPrompt = if (currentSettings.autoAppendStyle && _selectedStyle.value != ArtStyle.NATURAL) {
                            "$trimmedPrompt (${_selectedStyle.value.labelAr})"
                        } else {
                            null
                        },
                        styleId = _selectedStyle.value.id,
                        model = currentSettings.activeModelId,
                        sizeApiValue = _selectedSize.value.apiValue,
                        qualityApiValue = _selectedQuality.value.apiValue,
                        backgroundApiValue = _selectedBackground.value.apiValue,
                        formatApiValue = currentSettings.outputFormat.apiValue,
                        drawableKey = drawableKey,
                        createdAtMillis = System.currentTimeMillis() + index,
                        isDemo = true,
                    )
                }
                timerJob?.cancel()
                prependToGallery(demoImages)
                _generationState.value = GenerationState.Success(images = demoImages, isDemoMode = true)
                _snackbarEvents.tryEmit("تم التوليد في وضع المعاينة — أضف مفتاح API للتوليد الحقيقي")
                return@launch
            }

            try {
                val finalPrompt = buildFinalPrompt(
                    rawPrompt = trimmedPrompt,
                    style = _selectedStyle.value,
                    appendStyle = currentSettings.autoAppendStyle,
                )

                val payloads = apiClient.generateImages(
                    settings = currentSettings,
                    finalPrompt = finalPrompt,
                    size = _selectedSize.value,
                    quality = _selectedQuality.value,
                    background = _selectedBackground.value,
                    count = _imageCount.value,
                )

                val effectiveFormat = if (_selectedBackground.value == ImageBackground.TRANSPARENT && currentSettings.outputFormat == OutputFormat.JPEG) {
                    OutputFormat.PNG
                } else {
                    currentSettings.outputFormat
                }

                val savedImages = payloads.mapIndexed { idx, payload ->
                    val file = galleryRepo.saveImageBytes(
                        bytes = payload.bytes,
                        extension = effectiveFormat.extension,
                    )
                    GeneratedImage(
                        id = UUID.randomUUID().toString(),
                        prompt = trimmedPrompt,
                        revisedPrompt = payload.revisedPrompt,
                        styleId = _selectedStyle.value.id,
                        model = currentSettings.activeModelId,
                        sizeApiValue = _selectedSize.value.apiValue,
                        qualityApiValue = _selectedQuality.value.apiValue,
                        backgroundApiValue = _selectedBackground.value.apiValue,
                        formatApiValue = effectiveFormat.apiValue,
                        localFilePath = file.absolutePath,
                        createdAtMillis = System.currentTimeMillis() + idx,
                        isDemo = false,
                    )
                }

                timerJob?.cancel()
                prependToGallery(savedImages)
                _storageBytes.value = galleryRepo.calculateStorageBytes()
                _generationState.value = GenerationState.Success(images = savedImages, isDemoMode = false)
                _snackbarEvents.tryEmit("تم توليد وحفظ ${if (savedImages.size > 1) "الصور" else "الصورة"} بنجاح")
            } catch (e: kotlinx.coroutines.CancellationException) {
                timerJob?.cancel()
                throw e
            } catch (e: OpenAiApiException) {
                timerJob?.cancel()
                _generationState.value = GenerationState.Error(
                    titleAr = e.titleAr,
                    messageAr = e.userMessageAr,
                    canOpenSettings = e.isAuthError || e.statusCode == 404,
                    canTryDemo = true,
                )
            } catch (e: Exception) {
                timerJob?.cancel()
                _generationState.value = GenerationState.Error(
                    titleAr = "حدث خطأ غير متوقع",
                    messageAr = e.localizedMessage ?: "يرجى المحاولة مرة أخرى.",
                    canTryDemo = true,
                )
            }
        }
    }

    fun cancelGeneration() {
        generationJob?.cancel()
        timerJob?.cancel()
        _generationState.value = GenerationState.Idle
        _snackbarEvents.tryEmit("تم إلغاء التوليد")
    }

    fun clearGenerationResult() {
        _generationState.value = GenerationState.Idle
    }

    fun toggleFavorite(imageId: String) {
        viewModelScope.launch {
            val updated = _gallery.value.map {
                if (it.id == imageId) it.copy(isFavorite = !it.isFavorite) else it
            }
            _gallery.value = updated
            galleryRepo.saveGallery(updated)
            val current = _generationState.value
            if (current is GenerationState.Success) {
                _generationState.value = current.copy(
                    images = current.images.map { img ->
                        if (img.id == imageId) img.copy(isFavorite = !img.isFavorite) else img
                    },
                )
            }
        }
    }

    fun deleteImage(image: GeneratedImage) {
        viewModelScope.launch {
            galleryRepo.deleteLocalFileIfPresent(image)
            val updated = _gallery.value.filterNot { it.id == image.id }
            _gallery.value = updated
            galleryRepo.saveGallery(updated)
            _storageBytes.value = galleryRepo.calculateStorageBytes()
            val current = _generationState.value
            if (current is GenerationState.Success) {
                val remaining = current.images.filterNot { it.id == image.id }
                _generationState.value = if (remaining.isEmpty()) GenerationState.Idle else current.copy(images = remaining)
            }
            _snackbarEvents.tryEmit("تم حذف الصورة")
        }
    }

    fun clearAllGallery() {
        viewModelScope.launch {
            _gallery.value = galleryRepo.clearGeneratedImages(_gallery.value)
            _storageBytes.value = galleryRepo.calculateStorageBytes()
            _snackbarEvents.tryEmit("تم مسح جميع الصور المحفوظة")
        }
    }

    fun restoreSampleGallery() {
        viewModelScope.launch {
            val merged = (SampleData.initialGallerySamples + _gallery.value).distinctBy { it.id }
                .sortedByDescending { it.createdAtMillis }
            _gallery.value = merged
            galleryRepo.saveGallery(merged)
            _snackbarEvents.tryEmit("تمت استعادة النماذج الاستعراضية")
        }
    }

    fun saveImageToPhone(image: GeneratedImage) {
        viewModelScope.launch {
            val result = galleryRepo.saveToDeviceGallery(image)
            result.onSuccess { msg -> _snackbarEvents.tryEmit(msg) }
                .onFailure { err -> _snackbarEvents.tryEmit(err.localizedMessage ?: "تعذر حفظ الصورة") }
        }
    }

    fun shareImage(image: GeneratedImage) {
        viewModelScope.launch {
            val result = galleryRepo.createShareIntent(image)
            result.onSuccess { intent -> _shareIntentEvents.tryEmit(intent) }
                .onFailure { err -> _snackbarEvents.tryEmit(err.localizedMessage ?: "تعذر مشاركة الصورة") }
        }
    }

    fun notifyMessage(message: String) {
        _snackbarEvents.tryEmit(message)
    }

    // Settings mutations
    fun saveApiKey(apiKey: String) {
        viewModelScope.launch {
            settingsRepo.saveApiKey(apiKey)
            _connectionTestState.value = ConnectionTestState.Idle
            _snackbarEvents.tryEmit(
                if (apiKey.trim().isEmpty()) "تم مسح مفتاح API" else "تم حفظ مفتاح API على جهازك",
            )
        }
    }

    fun saveEndpointUrl(url: String) {
        viewModelScope.launch {
            settingsRepo.saveEndpointUrl(url)
            _connectionTestState.value = ConnectionTestState.Idle
            _snackbarEvents.tryEmit("تم تحديث رابط الخادم")
        }
    }

    fun resetEndpointUrl() {
        viewModelScope.launch {
            settingsRepo.saveEndpointUrl(DEFAULT_IMAGES_ENDPOINT)
            _connectionTestState.value = ConnectionTestState.Idle
            _snackbarEvents.tryEmit("تمت استعادة رابط OpenAI الافتراضي")
        }
    }

    fun saveDefaultModel(modelId: String) {
        viewModelScope.launch {
            settingsRepo.saveDefaultModel(modelId)
            settingsRepo.saveCustomModel("")
        }
    }

    fun saveCustomModel(customModel: String) {
        viewModelScope.launch {
            settingsRepo.saveCustomModel(customModel)
        }
    }

    fun saveOutputFormat(format: OutputFormat) {
        viewModelScope.launch { settingsRepo.saveOutputFormat(format) }
    }

    fun saveAutoAppendStyle(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.saveAutoAppendStyle(enabled) }
    }

    fun saveDemoFallback(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.saveDemoFallback(enabled) }
    }

    fun saveThemeMode(themeMode: ThemeMode) {
        viewModelScope.launch { settingsRepo.saveThemeMode(themeMode) }
    }

    fun testApiConnection(overrideApiKey: String? = null, overrideEndpoint: String? = null) {
        viewModelScope.launch {
            _connectionTestState.value = ConnectionTestState.Testing
            val base = settingsRepo.settingsFlow.first()
            val toTest = base.copy(
                apiKey = overrideApiKey ?: base.apiKey,
                endpointUrl = (overrideEndpoint ?: base.endpointUrl).trim().ifEmpty { DEFAULT_IMAGES_ENDPOINT },
            )
            val result = apiClient.testConnection(toTest)
            _connectionTestState.value = result.fold(
                onSuccess = { ConnectionTestState.Success(it) },
                onFailure = {
                    ConnectionTestState.Failed(
                        it.localizedMessage ?: "تعذر الاتصال بخادم OpenAI",
                    )
                },
            )
        }
    }

    private suspend fun prependToGallery(newItems: List<GeneratedImage>) {
        val updated = (newItems + _gallery.value).sortedByDescending { it.createdAtMillis }
        _gallery.value = updated
        galleryRepo.saveGallery(updated)
    }

    private fun startProgressTimer(isDemoMode: Boolean) {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            var seconds = 0
            while (isActive) {
                val msgIndex = (seconds / 2) % SampleData.generatingMessagesAr.size
                _generationState.value = GenerationState.Generating(
                    elapsedSeconds = seconds,
                    statusMessageAr = if (isDemoMode) {
                        "وضع المعاينة التجريبي • ${SampleData.generatingMessagesAr[msgIndex]}"
                    } else {
                        SampleData.generatingMessagesAr[msgIndex]
                    },
                    isDemoMode = isDemoMode,
                )
                delay(1000L)
                seconds++
            }
        }
    }

    private fun buildFinalPrompt(rawPrompt: String, style: ArtStyle, appendStyle: Boolean): String {
        if (!appendStyle || style.promptSuffix.isEmpty()) return rawPrompt
        return "$rawPrompt. Style direction: ${style.promptSuffix}."
    }

    private fun pickDemoDrawables(style: ArtStyle): List<String> {
        val all = listOf(
            "sample_future_city",
            "sample_desert_aurora",
            "sample_studio",
            "sample_astro_cat",
            "sample_harbor_oil",
            "sample_courtyard",
        )
        val primary = when (style) {
            ArtStyle.ARCHITECTURE -> "sample_future_city"
            ArtStyle.ARABIC_HERITAGE -> "sample_courtyard"
            ArtStyle.DIGITAL_ART, ArtStyle.ANIME -> "sample_desert_aurora"
            ArtStyle.THREE_D -> "sample_astro_cat"
            ArtStyle.OIL_PAINTING, ArtStyle.WATERCOLOR -> "sample_harbor_oil"
            ArtStyle.PHOTOREALISTIC, ArtStyle.NATURAL -> "sample_studio"
        }
        return listOf(primary) + all.filterNot { it == primary }.shuffled()
    }
}
