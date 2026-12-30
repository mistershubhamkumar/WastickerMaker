package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FolderSpecial
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AddBox
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.components.LocalAppStrings
import com.example.ui.components.StudioBackdrop
import com.example.ui.components.stringsFor
import com.example.ui.screens.AboutAppScreen
import com.example.ui.screens.AiGeneratorScreen
import com.example.ui.screens.CreateHubScreen
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ImageToStickerPacksScreen
import com.example.ui.screens.MyStickersScreen
import com.example.ui.screens.PackDetailScreen
import com.example.ui.screens.PacksScreen
import com.example.ui.screens.PrivacyPolicyScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.StickerStudioTheme
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioViolet
import com.example.ui.viewmodel.AiGeneratorViewModel
import com.example.ui.viewmodel.BatchConverterViewModel
import com.example.ui.viewmodel.EditorViewModel
import com.example.ui.viewmodel.StudioEvent
import com.example.ui.viewmodel.StudioViewModel

object Routes {
    const val HOME = "home"
    const val CREATE = "create"
    const val AI = "ai"
    const val PACKS = "packs"
    const val SETTINGS = "settings"
    const val MY_STICKERS = "my_stickers"
    const val IMAGE_TO_PACKS = "image_to_packs"
    const val EDITOR = "editor"
    const val PACK_DETAIL = "pack_detail/{packId}"
    const val PRIVACY = "privacy"
    const val ABOUT = "about"

    fun packDetail(packId: String) = "pack_detail/$packId"
}

private data class BottomTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Enable full edge-to-edge layout
        enableEdgeToEdge()

        setContent {
            WastickMakerApp()
        }
    }
}

@Composable
fun WastickMakerApp() {
    val studioViewModel: StudioViewModel = viewModel()
    val editorViewModel: EditorViewModel = viewModel()
    val aiViewModel: AiGeneratorViewModel = viewModel()
    val batchViewModel: BatchConverterViewModel = viewModel()

    val themeMode by studioViewModel.themeMode.collectAsStateWithLifecycle()
    val language by studioViewModel.language.collectAsStateWithLifecycle()
    val defaultPublisher by studioViewModel.defaultPublisher.collectAsStateWithLifecycle()
    val strings = remember(language) { stringsFor(language) }

    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    LaunchedEffect(Unit) {
        studioViewModel.events.collect { event ->
            when (event) {
                is StudioEvent.Toast -> {
                    snackbarHostState.showSnackbar(event.message)
                }
                is StudioEvent.LaunchWhatsApp -> {
                    try {
                        context.startActivity(event.intent)
                    } catch (e: Exception) {
                        snackbarHostState.showSnackbar(
                            e.localizedMessage ?: "Could not launch WhatsApp."
                        )
                    }
                }
            }
        }
    }

    val tabs = remember(strings) {
        listOf(
            BottomTab(Routes.HOME, strings.navHome, Icons.Rounded.Home, Icons.Outlined.Home),
            BottomTab(Routes.CREATE, strings.navStickers, Icons.Rounded.AddBox, Icons.Outlined.AddBox),
            BottomTab(Routes.AI, strings.navAi, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
            BottomTab(Routes.PACKS, strings.navPacks, Icons.Rounded.FolderSpecial, Icons.Outlined.FolderSpecial),
            BottomTab(Routes.SETTINGS, strings.navSettings, Icons.Rounded.Settings, Icons.Outlined.Settings)
        )
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination
    val showBottomBar = currentDest?.route in setOf(
        Routes.HOME, Routes.CREATE, Routes.AI, Routes.PACKS, Routes.SETTINGS
    )

    StickerStudioTheme(themeMode = themeMode) {
        CompositionLocalProvider(LocalAppStrings provides strings) {
            val glass = LocalGlassTokens.current
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.padding(bottom = if (showBottomBar) 8.dp else 16.dp)
                    ) { data ->
                        Snackbar(
                            snackbarData = data,
                            shape = RoundedCornerShape(16.dp),
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                bottomBar = {
                    if (showBottomBar) {
                        NavigationBar(
                            containerColor = glass.cardFill,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            tabs.forEach { tab ->
                                val selected = currentDest?.hierarchy?.any { it.route == tab.route } == true
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = {
                                        Text(tab.label, maxLines = 1)
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = StudioCyan,
                                        selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                        indicatorColor = StudioViolet.copy(alpha = 0.28f),
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                StudioBackdrop(
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .let {
                                if (showBottomBar) it.windowInsetsPadding(WindowInsets.statusBars)
                                else it
                            }
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = Routes.HOME
                        ) {
                            composable(Routes.HOME) {
                                HomeScreen(
                                    studioViewModel = studioViewModel,
                                    onCreateSticker = {
                                        editorViewModel.clearCanvas()
                                        navController.navigate(Routes.EDITOR)
                                    },
                                    onOpenImageToPacks = {
                                        batchViewModel.reset(defaultPublisher)
                                        navController.navigate(Routes.IMAGE_TO_PACKS)
                                    },
                                    onOpenAiGenerator = {
                                        navigateToTab(Routes.AI)
                                    },
                                    onOpenMyStickers = { category ->
                                        studioViewModel.setCategoryFilter(category)
                                        navController.navigate(Routes.MY_STICKERS)
                                    },
                                    onOpenPacks = {
                                        navigateToTab(Routes.PACKS)
                                    },
                                    onOpenPackDetail = { packId ->
                                        navController.navigate(Routes.packDetail(packId))
                                    }
                                )
                            }

                            composable(Routes.CREATE) {
                                CreateHubScreen(
                                    studioViewModel = studioViewModel,
                                    onOpenEditor = {
                                        navController.navigate(Routes.EDITOR)
                                    },
                                    onOpenImageToPacks = {
                                        batchViewModel.reset(defaultPublisher)
                                        navController.navigate(Routes.IMAGE_TO_PACKS)
                                    },
                                    onOpenMyStickers = {
                                        studioViewModel.setCategoryFilter(null)
                                        navController.navigate(Routes.MY_STICKERS)
                                    }
                                )
                            }

                            composable(Routes.MY_STICKERS) {
                                MyStickersScreen(
                                    studioViewModel = studioViewModel,
                                    onCreateNewSticker = {
                                        editorViewModel.clearCanvas()
                                        navController.navigate(Routes.EDITOR)
                                    },
                                    onEditSticker = { sticker ->
                                        studioViewModel.loadStickerIntoEditor(sticker) {
                                            navController.navigate(Routes.EDITOR)
                                        }
                                    }
                                )
                            }

                            composable(Routes.IMAGE_TO_PACKS) {
                                ImageToStickerPacksScreen(
                                    batchViewModel = batchViewModel,
                                    studioViewModel = studioViewModel,
                                    onBack = { navController.popBackStack() },
                                    onOpenPackDetail = { packId ->
                                        navController.navigate(Routes.packDetail(packId)) {
                                            popUpTo(Routes.IMAGE_TO_PACKS) { inclusive = true }
                                        }
                                    }
                                )
                            }

                            composable(Routes.AI) {
                                AiGeneratorScreen(
                                    aiViewModel = aiViewModel,
                                    studioViewModel = studioViewModel,
                                    onOpenInEditor = { bitmap ->
                                        studioViewModel.setPendingEditorBitmap(bitmap)
                                        navController.navigate(Routes.EDITOR)
                                    },
                                    onOpenApiSettings = {
                                        navigateToTab(Routes.SETTINGS)
                                    }
                                )
                            }

                            composable(Routes.PACKS) {
                                PacksScreen(
                                    studioViewModel = studioViewModel,
                                    onOpenPackDetail = { packId ->
                                        navController.navigate(Routes.packDetail(packId))
                                    }
                                )
                            }

                            composable(Routes.SETTINGS) {
                                SettingsScreen(
                                    studioViewModel = studioViewModel,
                                    aiViewModel = aiViewModel,
                                    onOpenPrivacyPolicy = { navController.navigate(Routes.PRIVACY) },
                                    onOpenAbout = { navController.navigate(Routes.ABOUT) }
                                )
                            }

                            composable(Routes.EDITOR) {
                                EditorScreen(
                                    editorViewModel = editorViewModel,
                                    studioViewModel = studioViewModel,
                                    onBack = { navController.popBackStack() },
                                    onSavedSuccess = {
                                        navController.popBackStack()
                                    }
                                )
                            }

                            composable(
                                route = Routes.PACK_DETAIL,
                                arguments = listOf(navArgument("packId") { type = NavType.StringType })
                            ) { entry ->
                                val packId = entry.arguments?.getString("packId").orEmpty()
                                PackDetailScreen(
                                    packId = packId,
                                    studioViewModel = studioViewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(Routes.PRIVACY) {
                                PrivacyPolicyScreen(onBack = { navController.popBackStack() })
                            }

                            composable(Routes.ABOUT) {
                                AboutAppScreen(onBack = { navController.popBackStack() })
                            }
                        }
                    }
                }
            }
        }
    }
}
