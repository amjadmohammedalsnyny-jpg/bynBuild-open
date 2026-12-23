package com.agon.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.agon.app.data.GeneratedImage
import com.agon.app.data.ThemeMode
import com.agon.app.ui.components.ImageDetailBottomSheet
import com.agon.app.ui.components.QuickApiKeySheet
import com.agon.app.ui.screens.ExploreScreen
import com.agon.app.ui.screens.GalleryScreen
import com.agon.app.ui.screens.SettingsScreen
import com.agon.app.ui.screens.StudioScreen
import com.agon.app.ui.theme.AgonAppTheme
import com.agon.app.viewmodel.StudioViewModel

private data class NavDestination(
    val route: String,
    val labelAr: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val bottomDestinations = listOf(
    NavDestination("studio", "استوديو", Icons.Rounded.AutoAwesome, Icons.Rounded.AutoAwesome),
    NavDestination("gallery", "المعرض", Icons.Rounded.Collections, Icons.Outlined.Collections),
    NavDestination("explore", "إلهام", Icons.Rounded.Explore, Icons.Outlined.Explore),
    NavDestination("settings", "الإعدادات", Icons.Rounded.Settings, Icons.Outlined.Settings),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val viewModel: StudioViewModel = viewModel()
            val settings by viewModel.settings.collectAsStateWithLifecycle()

            val useDarkTheme = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                AgonAppTheme(darkTheme = useDarkTheme) {
                    KhayalApp(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
private fun KhayalApp(viewModel: StudioViewModel) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val prompt by viewModel.prompt.collectAsStateWithLifecycle()
    val selectedStyle by viewModel.selectedStyle.collectAsStateWithLifecycle()
    val selectedSize by viewModel.selectedSize.collectAsStateWithLifecycle()
    val selectedQuality by viewModel.selectedQuality.collectAsStateWithLifecycle()
    val selectedBackground by viewModel.selectedBackground.collectAsStateWithLifecycle()
    val imageCount by viewModel.imageCount.collectAsStateWithLifecycle()
    val isEnhancingPrompt by viewModel.isEnhancingPrompt.collectAsStateWithLifecycle()
    val generationState by viewModel.generationState.collectAsStateWithLifecycle()
    val gallery by viewModel.gallery.collectAsStateWithLifecycle()
    val isLoadingGallery by viewModel.isLoadingGallery.collectAsStateWithLifecycle()
    val storageBytes by viewModel.storageBytes.collectAsStateWithLifecycle()
    val connectionTestState by viewModel.connectionTestState.collectAsStateWithLifecycle()

    var activeDetailImageId by remember { mutableStateOf<String?>(null) }
    var showQuickApiSheet by remember { mutableStateOf(false) }

    val activeDetailImage: GeneratedImage? = remember(activeDetailImageId, gallery) {
        activeDetailImageId?.let { id -> gallery.firstOrNull { it.id == id } }
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.shareIntentEvents.collect { shareIntent ->
            val chooser = Intent.createChooser(shareIntent, "مشاركة الصورة")
            context.startActivity(chooser)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = { KhayalBottomBar(navController) },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "studio",
            modifier = Modifier.padding(innerPadding),
        ) {
            composable("studio") {
                StudioScreen(
                    settings = settings,
                    prompt = prompt,
                    selectedStyle = selectedStyle,
                    selectedSize = selectedSize,
                    selectedQuality = selectedQuality,
                    selectedBackground = selectedBackground,
                    imageCount = imageCount,
                    isEnhancingPrompt = isEnhancingPrompt,
                    generationState = generationState,
                    onPromptChange = viewModel::updatePrompt,
                    onStyleSelect = viewModel::selectStyle,
                    onSizeSelect = viewModel::selectSize,
                    onQualitySelect = viewModel::selectQuality,
                    onBackgroundSelect = viewModel::selectBackground,
                    onCountSelect = viewModel::updateImageCount,
                    onRandomPrompt = viewModel::applyRandomPrompt,
                    onEnhancePrompt = viewModel::enhanceCurrentPrompt,
                    onGenerate = viewModel::generate,
                    onCancelGeneration = viewModel::cancelGeneration,
                    onOpenQuickApiSheet = { showQuickApiSheet = true },
                    onOpenSettings = { navController.navigateToTab("settings") },
                    onOpenImageDetail = { img -> activeDetailImageId = img.id },
                    onSaveImage = viewModel::saveImageToPhone,
                    onShareImage = viewModel::shareImage,
                    onToggleFavorite = viewModel::toggleFavorite,
                )
            }

            composable("gallery") {
                GalleryScreen(
                    gallery = gallery,
                    isLoading = isLoadingGallery,
                    onImageClick = { img -> activeDetailImageId = img.id },
                    onToggleFavorite = viewModel::toggleFavorite,
                    onGoToStudio = { navController.navigateToTab("studio") },
                    onRestoreSamples = viewModel::restoreSampleGallery,
                )
            }

            composable("explore") {
                ExploreScreen(
                    onUsePrompt = { item ->
                        viewModel.loadInspiration(item)
                        navController.navigateToTab("studio")
                    },
                    onCopied = { viewModel.notifyMessage("تم نسخ الوصف إلى الحافظة") },
                )
            }

            composable("settings") {
                SettingsScreen(
                    settings = settings,
                    storageBytes = storageBytes,
                    galleryCount = gallery.size,
                    connectionTestState = connectionTestState,
                    onSaveApiKey = viewModel::saveApiKey,
                    onSaveEndpointUrl = viewModel::saveEndpointUrl,
                    onResetEndpointUrl = viewModel::resetEndpointUrl,
                    onSelectModel = viewModel::saveDefaultModel,
                    onSaveCustomModel = viewModel::saveCustomModel,
                    onSelectOutputFormat = viewModel::saveOutputFormat,
                    onToggleAutoAppendStyle = viewModel::saveAutoAppendStyle,
                    onToggleDemoFallback = viewModel::saveDemoFallback,
                    onSelectThemeMode = viewModel::saveThemeMode,
                    onTestConnection = viewModel::testApiConnection,
                    onClearGallery = viewModel::clearAllGallery,
                )
            }
        }
    }

    activeDetailImage?.let { image ->
        ImageDetailBottomSheet(
            image = image,
            onDismiss = { activeDetailImageId = null },
            onToggleFavorite = { viewModel.toggleFavorite(image.id) },
            onSaveToPhone = { viewModel.saveImageToPhone(image) },
            onShare = { viewModel.shareImage(image) },
            onRemix = {
                viewModel.remixImage(image)
                navController.navigateToTab("studio")
            },
            onDelete = { viewModel.deleteImage(image) },
            onCopied = { viewModel.notifyMessage("تم نسخ الوصف إلى الحافظة") },
        )
    }

    if (showQuickApiSheet) {
        QuickApiKeySheet(
            currentKey = settings.apiKey,
            onDismiss = { showQuickApiSheet = false },
            onSave = viewModel::saveApiKey,
            onOpenSettings = { navController.navigateToTab("settings") },
        )
    }
}

@Composable
private fun KhayalBottomBar(navController: NavHostController) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
    ) {
        bottomDestinations.forEach { dest ->
            val selected = currentRoute == dest.route
            NavigationBarItem(
                icon = {
                    Icon(
                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                        contentDescription = dest.labelAr,
                    )
                },
                label = {
                    Text(
                        text = dest.labelAr,
                        style = MaterialTheme.typography.labelMedium,
                    )
                },
                selected = selected,
                onClick = { navController.navigateToTab(dest.route) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
        }
    }
}

private fun NavHostController.navigateToTab(route: String) {
    navigate(route) {
        popUpTo("studio") { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
