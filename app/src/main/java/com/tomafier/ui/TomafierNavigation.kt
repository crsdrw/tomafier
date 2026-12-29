package com.tomafier.ui

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.tomafier.AppContainer
import com.tomafier.R
import com.tomafier.ui.home.HomeScreen
import com.tomafier.ui.results.ResultsScreen
import com.tomafier.ui.settings.CacheControls
import com.tomafier.ui.settings.SettingsScreen
import com.tomafier.ui.settings.SettingsViewModel
import com.tomafier.ui.webview.ArticleWebScreen
import kotlinx.coroutines.flow.Flow

private const val HOME = "home"
private const val RESULTS = "results"
private const val WEB = "web"
private const val SETTINGS = "settings"

@Composable
internal fun TomafierNavigation(
    container: AppContainer,
    incoming: Flow<String>,
    modifier: Modifier = Modifier,
) {
    val nav = rememberNavController()
    val current by nav.currentBackStackEntryAsState()
    Scaffold(modifier = modifier, topBar = { NavigationBar(current?.destination?.route, nav) }) {
        padding ->
        Destinations(
            nav,
            incoming,
            container,
            Modifier.padding(padding).consumeWindowInsets(padding),
        )
    }
}

@Composable
private fun Destinations(
    nav: NavHostController,
    incoming: Flow<String>,
    container: AppContainer,
    modifier: Modifier = Modifier,
    workspace: WorkspaceViewModel = viewModel { WorkspaceViewModel(container.repository) },
) {
    val state by workspace.results.collectAsStateWithLifecycle()
    LaunchedEffect(incoming, nav, workspace) {
        incoming.collect { text ->
            workspace.importText(text)
            nav.popBackStack(HOME, inclusive = false)
        }
    }
    NavHost(nav, startDestination = HOME, modifier = modifier) {
        composable(HOME) {
            LaunchedEffect(Unit) { workspace.enterHome() }
            val draft by workspace.home.collectAsStateWithLifecycle()
            HomeScreen(
                draft,
                workspace::edit,
                onAnalyze = {
                    workspace.analyze()
                    nav.open(RESULTS)
                },
                onArticle = {
                    workspace.openCached(it)
                    nav.open(RESULTS)
                },
            )
        }
        composable(RESULTS) {
            ResultsScreen(
                state,
                container.repository,
                onUnblock = { nav.open(WEB) },
                onSettings = { nav.open(SETTINGS) },
                onRetry = workspace::retryPage,
                onSnapshot = workspace::pageCaptured,
                onEditResult = workspace::editResult,
            )
        }
        composable(WEB) {
            val page = state.page
            // Keep the original request until this destination is popped or replaced by a share.
            if (page == null) Text(stringResource(R.string.article_unavailable))
            else
                ArticleWebScreen(
                    page,
                    visible = true,
                    onSnapshot = {
                        if (nav.currentDestination?.route == WEB && nav.popBackStack()) {
                            workspace.pageCaptured(page, it)
                        }
                    },
                )
        }
        composable(SETTINGS) {
            SettingsRoute(
                container,
                onClearRatingsComplete = { state.result?.article?.id?.let(workspace::openCached) },
            )
        }
    }
}

@Composable
private fun SettingsRoute(
    container: AppContainer,
    onClearRatingsComplete: () -> Unit,
    model: SettingsViewModel = viewModel { SettingsViewModel(container.settingsStore) },
) {
    val settings by model.state.collectAsStateWithLifecycle()
    SettingsScreen(settings, model::edit, model::save, model::load) {
        CacheControls(container.repository, onClearRatingsComplete)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NavigationBar(route: String?, nav: NavHostController, modifier: Modifier = Modifier) {
    val title =
        when (route) {
            RESULTS -> R.string.results
            WEB -> R.string.view_page
            SETTINGS -> R.string.settings
            else -> R.string.app_name
        }
    TopAppBar(
        title = { Text(stringResource(title)) },
        modifier = modifier,
        navigationIcon = {
            if (route != null && route != HOME) {
                TextButton(onClick = { nav.popBackStack() }) { Text(stringResource(R.string.back)) }
            }
        },
        actions = {
            if (route == HOME)
                TextButton(onClick = { nav.open(SETTINGS) }) {
                    Text(stringResource(R.string.settings))
                }
        },
    )
}

private fun NavHostController.open(route: String) = navigate(route) { launchSingleTop = true }
