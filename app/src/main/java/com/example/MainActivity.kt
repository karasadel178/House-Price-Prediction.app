package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.BubbleChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.BubbleChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.AppLoadState
import com.example.ui.HousePriceViewModel
import com.example.ui.screens.LimitationsScreen
import com.example.ui.screens.MarketSegmentsScreen
import com.example.ui.screens.ModelComparisonScreen
import com.example.ui.screens.PredictScreen
import com.example.ui.theme.HousePriceTheme
import kotlinx.serialization.Serializable

@Serializable
sealed interface AppRoute {
    @Serializable data object Predict : AppRoute
    @Serializable data object Models : AppRoute
    @Serializable data object Segments : AppRoute
    @Serializable data object Limitations : AppRoute
}

private data class NavDestinationItem(
    val route: AppRoute,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val NAV_ITEMS = listOf(
    NavDestinationItem(
        route = AppRoute.Predict,
        labelRes = R.string.nav_predict,
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_predict"
    ),
    NavDestinationItem(
        route = AppRoute.Models,
        labelRes = R.string.nav_models,
        selectedIcon = Icons.Filled.Analytics,
        unselectedIcon = Icons.Outlined.Analytics,
        testTag = "nav_models"
    ),
    NavDestinationItem(
        route = AppRoute.Segments,
        labelRes = R.string.nav_segments,
        selectedIcon = Icons.Filled.BubbleChart,
        unselectedIcon = Icons.Outlined.BubbleChart,
        testTag = "nav_segments"
    ),
    NavDestinationItem(
        route = AppRoute.Limitations,
        labelRes = R.string.nav_limitations,
        selectedIcon = Icons.Filled.Info,
        unselectedIcon = Icons.Outlined.Info,
        testTag = "nav_limitations"
    )
)

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val windowSizeClass = calculateWindowSizeClass(this)
            HousePriceTheme {
                HousePriceApp(widthSizeClass = windowSizeClass.widthSizeClass)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HousePriceApp(
    widthSizeClass: WindowWidthSizeClass,
    viewModel: HousePriceViewModel = viewModel()
) {
    val loadState by viewModel.loadState.collectAsStateWithLifecycle()
    val predictState by viewModel.predictState.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination
    val isWideScreen = widthSizeClass != WindowWidthSizeClass.Compact

    fun navigateTo(route: AppRoute) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = stringResource(R.string.app_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        bottomBar = {
            if (!isWideScreen) {
                NavigationBar(
                    windowInsets = WindowInsets.navigationBars
                ) {
                    NAV_ITEMS.forEach { item ->
                        val selected = currentDest?.hasRoute(item.route::class) == true
                        val label = stringResource(item.labelRes)
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateTo(item.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = label
                                )
                            },
                            label = { Text(label, maxLines = 1) },
                            modifier = Modifier.testTag(item.testTag)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (isWideScreen) {
                NavigationRail(
                    modifier = Modifier.fillMaxHeight()
                ) {
                    NAV_ITEMS.forEach { item ->
                        val selected = currentDest?.hasRoute(item.route::class) == true
                        val label = stringResource(item.labelRes)
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTo(item.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = label
                                )
                            },
                            label = { Text(label, maxLines = 1) },
                            modifier = Modifier.testTag(item.testTag)
                        )
                    }
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                when (val state = loadState) {
                    is AppLoadState.Loading -> {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator()
                            Text(
                                text = "Loading trained California Housing models…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    is AppLoadState.Error -> {
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(24.dp)
                        )
                    }

                    is AppLoadState.Ready -> {
                        NavHost(
                            navController = navController,
                            startDestination = AppRoute.Predict,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            composable<AppRoute.Predict> {
                                PredictScreen(
                                    state = predictState,
                                    isWideScreen = isWideScreen,
                                    onMedIncChange = viewModel::updateMedInc,
                                    onHouseAgeChange = viewModel::updateHouseAge,
                                    onAveRoomsChange = viewModel::updateAveRooms,
                                    onAveBedrmsChange = viewModel::updateAveBedrms,
                                    onPopulationChange = viewModel::updatePopulation,
                                    onAveOccupChange = viewModel::updateAveOccup,
                                    onLatitudeChange = viewModel::updateLatitude,
                                    onLongitudeChange = viewModel::updateLongitude,
                                    onPredictClick = viewModel::runPrediction
                                )
                            }
                            composable<AppRoute.Models> {
                                ModelComparisonScreen(metrics = state.metrics)
                            }
                            composable<AppRoute.Segments> {
                                MarketSegmentsScreen(
                                    metrics = state.metrics,
                                    isWideScreen = isWideScreen
                                )
                            }
                            composable<AppRoute.Limitations> {
                                LimitationsScreen()
                            }
                        }
                    }
                }
            }
        }
    }
}
