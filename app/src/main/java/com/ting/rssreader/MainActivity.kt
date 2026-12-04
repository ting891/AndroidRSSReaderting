package com.ting.rssreader

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.ting.rssreader.data.settings.UserSettings
import com.ting.rssreader.ui.components.AppBottomBar
import com.ting.rssreader.ui.detail.ArticleDetailScreen
import com.ting.rssreader.ui.detail.DetailViewModel
import com.ting.rssreader.ui.feed.FeedListScreen
import com.ting.rssreader.ui.feed.FeedListViewModel
import com.ting.rssreader.ui.profile.ProfileScreen
import com.ting.rssreader.ui.profile.ProfileViewModel
import com.ting.rssreader.ui.sources.SourcesScreen
import com.ting.rssreader.ui.sources.SourcesViewModel
import com.ting.rssreader.ui.starred.StarredScreen
import com.ting.rssreader.ui.starred.StarredViewModel
import com.ting.rssreader.ui.theme.RssReaderTheme

class MainActivity : ComponentActivity() {

    private val topLevelRoutes = setOf("list", "starred", "sources", "profile")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val settings = (application as RssApp).settings

        setContent {
            val themeMode by settings.themeMode.collectAsState()
            val darkTheme = when (themeMode) {
                UserSettings.THEME_DARK -> true
                UserSettings.THEME_LIGHT -> false
                else -> isSystemInDarkTheme()
            }

            RssReaderTheme(darkTheme = darkTheme) {
                val navController = rememberNavController()
                val backStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = backStackEntry?.destination?.route
                val showBottomBar = currentRoute in topLevelRoutes

                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    bottomBar = {
                        if (showBottomBar) {
                            AppBottomBar(
                                currentRoute = currentRoute,
                                onSelect = { target ->
                                    if (target != currentRoute) {
                                        navController.navigate(target) {
                                            popUpTo("list") { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                }
                            )
                        }
                    }
                ) { padding ->
                    // 顶层页面让出底部导航条的高度；详情页全屏展示
                    val bottomInset = if (showBottomBar) padding.calculateBottomPadding() else 0.dp

                    NavHost(
                        navController = navController,
                        startDestination = "list",
                        modifier = Modifier.padding(bottom = bottomInset)
                    ) {
                        composable("list") {
                            val listViewModel: FeedListViewModel = viewModel()
                            FeedListScreen(
                                viewModel = listViewModel,
                                onOpenArticle = { id -> navController.navigate("detail/$id") }
                            )
                        }
                        composable(
                            route = "detail/{articleId}",
                            arguments = listOf(navArgument("articleId") { type = NavType.LongType })
                        ) {
                            val detailViewModel: DetailViewModel = viewModel()
                            ArticleDetailScreen(
                                viewModel = detailViewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable("sources") {
                            val sourcesViewModel: SourcesViewModel = viewModel()
                            SourcesScreen(viewModel = sourcesViewModel)
                        }
                        composable("starred") {
                            val starredViewModel: StarredViewModel = viewModel()
                            StarredScreen(
                                viewModel = starredViewModel,
                                onOpenArticle = { id -> navController.navigate("detail/$id") }
                            )
                        }
                        composable("profile") {
                            val profileViewModel: ProfileViewModel = viewModel()
                            ProfileScreen(viewModel = profileViewModel)
                        }
                    }
                }
            }
        }
    }
}
