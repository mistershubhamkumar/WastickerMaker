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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FolderSpecial
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.GridView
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
import com.example.data.ai.configureAppCheck
import com.example.ui.components.LocalAppStrings
import com.example.ui.components.StudioBackdrop
import com.example.ui.components.stringsFor
import com.example.ui.screens.AboutAppScreen
import com.example.ui.screens.AiGeneratorScreen
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MyStickersScreen
import com.example.ui.screens.PackDetailScreen
import com.example.ui.screens.PacksScreen
import com.example.ui.screens.PrivacyPolicyScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.LocalGlassTokens
import com.example.ui.theme.StickerStudioTheme
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioError
import com.example.ui.viewmodel.AiGeneratorViewModel
import com.example.ui.viewmodel.EditorViewModel
import com.example.ui.viewmodel.StudioEvent
import com.example.ui.viewmodel.StudioViewModel

object Routes {
    const val HOME = "home"
    const val STICKERS = "stickers"
    const val AI = "ai"
    const val PACKS = "packs"
    const val SETTINGS = "settings"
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

        // STEP 1: Configure Firebase App Check with launch intent before UI or ViewModels
        configureAppCheck(this, intent)

        // STEP 2: Enable full edge-to-edge layout
        enableEdgeToEdge()

        setContent {
            StickerStudioApp()
        }
    }
}

@Composable
fun StickerStudioApp() {
    val studioViewModel: StudioViewModel = viewModel()
    val editorViewModel: EditorViewModel = viewModel()
    val aiViewModel: AiGeneratorViewModel = viewModel()

    val themeMode by studioViewModel.themeMode.collectAsStateWithLifecycle()
    val language by studioViewModel.language.collectAsStateWithLifecycle()
    val strings = remember(language) { stringsFor(language) }

    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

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
            BottomTab(Routes.STICKERS, strings.navStickers, Icons.Rounded.GridView, Icons.Outlined.GridView),
            BottomTab(Routes.AI, strings.navAi, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
            BottomTab(Routes.PACKS, strings.navPacks, Icons.Rounded.FolderSpecial, Icons.Outlined.FolderSpecial),
            BottomTab(Routes.SETTINGS, strings.navSettings, Icons.Rounded.Settings, Icons.Outlined.Settings)
        )
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination
    val showBottomBar = currentDest?.route in setOf(
        Routes.HOME, Routes.STICKERS, Routes.AI, Routes.PACKS, Routes.SETTINGS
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
                                    onClick = {
                                        navController.navigate(tab.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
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
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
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
                                    onOpenAiGenerator = {
                                        navController.navigate(Routes.AI) {
                                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    onOpenMyStickers = { category ->
                                        studioViewModel.setCategoryFilter(category)
                                        navController.navigate(Routes.STICKERS) {
                                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    onOpenPacks = {
                                        navController.navigate(Routes.PACKS) {
                                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    onOpenPackDetail = { packId ->
                                        navController.navigate(Routes.packDetail(packId))
                                    }
                                )
                            }

                            composable(Routes.STICKERS) {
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

                            composable(Routes.AI) {
                                AiGeneratorScreen(
                                    aiViewModel = aiViewModel,
                                    studioViewModel = studioViewModel,
                                    onOpenInEditor = { bitmap ->
                                        studioViewModel.setPendingEditorBitmap(bitmap)
                                        navController.navigate(Routes.EDITOR)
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
