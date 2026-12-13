package com.motionlab.app

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesomeMosaic
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.motionlab.app.ui.MotionLabViewModel
import com.motionlab.app.ui.screens.CatalogueScreen
import com.motionlab.app.ui.screens.SpringLabScreen
import com.motionlab.app.ui.screens.StudioEditorScreen
import com.motionlab.app.ui.screens.WorkshopScreen
import com.motionlab.app.ui.theme.MotionLabTheme

private const val ROUTE_CATALOGUE = "catalogue"
private const val ROUTE_STUDIO = "studio"
private const val ROUTE_SPRING_LAB = "spring_lab"
private const val ROUTE_WORKSHOP = "workshop/{itemId}"

private data class NavTab(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector,
    val testTag: String,
)

private val NAV_TABS = listOf(
    NavTab(ROUTE_CATALOGUE, R.string.nav_catalogue, Icons.Rounded.GridView, "nav_catalogue"),
    NavTab(ROUTE_STUDIO, R.string.nav_studio, Icons.Rounded.AutoAwesomeMosaic, "nav_studio"),
    NavTab(ROUTE_SPRING_LAB, R.string.nav_spring_lab, Icons.Rounded.Timeline, "nav_spring_lab"),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val viewModel: MotionLabViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val isDark by viewModel.isDarkTheme.collectAsStateWithLifecycle()

            LaunchedEffect(isDark) {
                val transparent = Color.Transparent.toArgb()
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(transparent)
                    } else {
                        SystemBarStyle.light(transparent, transparent)
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(transparent)
                    } else {
                        SystemBarStyle.light(transparent, transparent)
                    },
                )
            }

            MotionLabTheme(darkTheme = isDark) {
                MotionLabRoot(
                    viewModel = viewModel,
                    uiState = uiState,
                    isDark = isDark,
                )
            }
        }
    }
}

@Composable
private fun MotionLabRoot(
    viewModel: MotionLabViewModel,
    uiState: com.motionlab.app.ui.MotionLabUiState,
    isDark: Boolean,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showTopLevelNav = currentRoute in NAV_TABS.map { it.route }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 840.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (showTopLevelNav && !useNavRail) {
                    NavigationBar {
                        NAV_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(tab.route) },
                                icon = {
                                    if (tab.route == ROUTE_STUDIO && uiState.studioNodes.isNotEmpty()) {
                                        BadgedBox(badge = { Badge { Text("${uiState.studioNodes.size}") } }) {
                                            Icon(tab.icon, contentDescription = null)
                                        }
                                    } else {
                                        Icon(tab.icon, contentDescription = null)
                                    }
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (showTopLevelNav && useNavRail) {
                    NavigationRail {
                        NAV_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(tab.route) },
                                icon = {
                                    if (tab.route == ROUTE_STUDIO && uiState.studioNodes.isNotEmpty()) {
                                        BadgedBox(badge = { Badge { Text("${uiState.studioNodes.size}") } }) {
                                            Icon(tab.icon, contentDescription = null)
                                        }
                                    } else {
                                        Icon(tab.icon, contentDescription = null)
                                    }
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_CATALOGUE,
                    ) {
                        composable(ROUTE_CATALOGUE) {
                            CatalogueScreen(
                                uiState = uiState,
                                isDarkTheme = isDark,
                                onToggleTheme = viewModel::toggleTheme,
                                onSelectBrand = viewModel::selectBrand,
                                onSelectCategory = viewModel::selectCategory,
                                onToggleLiveOnly = viewModel::toggleLiveOnly,
                                onSearchChange = viewModel::updateSearch,
                                onOpenWorkshop = { item ->
                                    navController.navigate("workshop/${Uri.encode(item.id)}")
                                },
                                loadThumbnail = viewModel::loadThumbnail,
                            )
                        }

                        composable(ROUTE_STUDIO) {
                            StudioEditorScreen(
                                uiState = uiState,
                                isDarkTheme = isDark,
                                onToggleTheme = viewModel::toggleTheme,
                                onAddBlock = viewModel::addBlockToStudio,
                                onRemoveNode = viewModel::removeStudioNode,
                                onMoveNode = viewModel::moveStudioNode,
                                onUpdateWidth = viewModel::updateNodeWidth,
                                onUpdateTokens = viewModel::updateNodeTokens,
                                onUpdateSpring = viewModel::updateNodeSpring,
                                onUpdatePiece = viewModel::updateNodePiece,
                                onOpenWorkshop = { item ->
                                    navController.navigate("workshop/${Uri.encode(item.id)}")
                                },
                                buildExport = viewModel::buildExport,
                                saveZip = viewModel::saveBundleZip,
                                saveSingleHtml = viewModel::saveSingleHtml,
                                loadThumbnail = viewModel::loadThumbnail,
                            )
                        }

                        composable(ROUTE_SPRING_LAB) {
                            SpringLabScreen(
                                isDarkTheme = isDark,
                                onToggleTheme = viewModel::toggleTheme,
                            )
                        }

                        composable(
                            route = ROUTE_WORKSHOP,
                            arguments = listOf(navArgument("itemId") { type = NavType.StringType }),
                        ) { entry ->
                            val encodedId = entry.arguments?.getString("itemId").orEmpty()
                            val decodedId = Uri.decode(encodedId)
                            val item = viewModel.findItemById(decodedId)
                            if (item != null) {
                                WorkshopScreen(
                                    item = item,
                                    isDarkTheme = isDark,
                                    onToggleTheme = viewModel::toggleTheme,
                                    onBack = { navController.popBackStack() },
                                    onAddToStudio = viewModel::addBlockToStudio,
                                    loadSource = viewModel::loadSource,
                                    loadThumbnail = viewModel::loadThumbnail,
                                )
                            } else {
                                LaunchedEffect(decodedId) {
                                    navController.popBackStack()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
