package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.ui.components.ShinAppShell
import com.example.ui.navigation.*
import com.example.ui.screens.*
import com.example.ui.theme.ShinTubeTheme
import com.example.ui.viewmodel.AppViewModel

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as ShinTubeApp

        setContent {
            ShinTubeTheme {
                val windowSizeClass = calculateWindowSizeClass(this)
                val navController = rememberNavController()
                val vm: AppViewModel = viewModel(factory = AppViewModel.Factory(app.repository))
                val currentUser by vm.currentUser.collectAsStateWithLifecycle()
                val notifications by vm.notifications.collectAsStateWithLifecycle()
                val snackbarHostState = remember { SnackbarHostState() }

                LaunchedEffect(Unit) {
                    vm.toastMessage.collect { msg ->
                        snackbarHostState.showSnackbar(msg)
                    }
                }

                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val routeName = navBackStackEntry?.destination?.route
                    ?.substringAfterLast('.')
                    ?.substringBefore('/')
                    ?: "HomeRoute"

                fun navigateTo(route: Any) {
                    navController.navigate(route) {
                        launchSingleTop = true
                    }
                }

                ShinAppShell(
                    widthSizeClass = windowSizeClass.widthSizeClass,
                    currentRouteName = routeName,
                    currentUser = currentUser,
                    notifications = notifications,
                    snackbarHostState = snackbarHostState,
                    onNavigate = ::navigateTo,
                    onSearchSubmit = { q -> navigateTo(SearchRoute(query = q)) },
                    onMarkNotificationsRead = { vm.markNotificationsRead() },
                    onSignOut = { vm.signOut() },
                ) { padding ->
                    NavHost(
                        navController = navController,
                        startDestination = HomeRoute,
                    ) {
                        composable<HomeRoute> {
                            HomeScreen(
                                viewModel = vm,
                                contentPadding = padding,
                                onWatchLocal = { id -> navigateTo(WatchRoute(id)) },
                                onWatchYouTube = { id -> navigateTo(YouTubeWatchRoute(id)) },
                                onOpenChannel = { uname -> navigateTo(ChannelRoute(uname)) },
                                onOpenYouTubeChannel = { cid -> navigateTo(YouTubeChannelRoute(cid)) },
                                onOpenStudio = { navigateTo(StudioRoute) },
                            )
                        }
                        composable<TrendingRoute> {
                            TrendingScreen(
                                viewModel = vm,
                                contentPadding = padding,
                                onWatchLocal = { id -> navigateTo(WatchRoute(id)) },
                                onWatchYouTube = { id -> navigateTo(YouTubeWatchRoute(id)) },
                                onOpenChannel = { uname -> navigateTo(ChannelRoute(uname)) },
                                onOpenYouTubeChannel = { cid -> navigateTo(YouTubeChannelRoute(cid)) },
                            )
                        }
                        composable<ShortsRoute> {
                            ShortsScreen(
                                viewModel = vm,
                                contentPadding = padding,
                                onWatchLocal = { id -> navigateTo(WatchRoute(id)) },
                                onWatchYouTube = { id -> navigateTo(YouTubeWatchRoute(id)) },
                            )
                        }
                        composable<SubscriptionsRoute> {
                            SubscriptionsScreen(
                                viewModel = vm,
                                contentPadding = padding,
                                onWatchLocal = { id -> navigateTo(WatchRoute(id)) },
                                onOpenChannel = { uname -> navigateTo(ChannelRoute(uname)) },
                                onRequireAuth = { navigateTo(AuthRoute) },
                            )
                        }
                        composable<LibraryRoute> {
                            LibraryScreen(
                                viewModel = vm,
                                contentPadding = padding,
                                onNavigate = ::navigateTo,
                                onWatchLocal = { id -> navigateTo(WatchRoute(id)) },
                                onOpenChannel = { uname -> navigateTo(ChannelRoute(uname)) },
                            )
                        }
                        composable<HistoryRoute> {
                            HistoryScreen(
                                viewModel = vm,
                                contentPadding = padding,
                                onWatchLocal = { id -> navigateTo(WatchRoute(id)) },
                                onOpenChannel = { uname -> navigateTo(ChannelRoute(uname)) },
                                onRequireAuth = { navigateTo(AuthRoute) },
                            )
                        }
                        composable<LikedRoute> {
                            LikedScreen(
                                viewModel = vm,
                                contentPadding = padding,
                                onWatchLocal = { id -> navigateTo(WatchRoute(id)) },
                                onOpenChannel = { uname -> navigateTo(ChannelRoute(uname)) },
                                onRequireAuth = { navigateTo(AuthRoute) },
                            )
                        }
                        composable<WatchLaterRoute> {
                            WatchLaterScreen(
                                viewModel = vm,
                                contentPadding = padding,
                                onWatchLocal = { id -> navigateTo(WatchRoute(id)) },
                                onOpenChannel = { uname -> navigateTo(ChannelRoute(uname)) },
                                onRequireAuth = { navigateTo(AuthRoute) },
                            )
                        }
                        composable<MessagesRoute> { entry ->
                            val args = entry.toRoute<MessagesRoute>()
                            MessagesScreen(
                                initialPeerId = args.peerId,
                                widthSizeClass = windowSizeClass.widthSizeClass,
                                viewModel = vm,
                                contentPadding = padding,
                                onRequireAuth = { navigateTo(AuthRoute) },
                            )
                        }
                        composable<LiveRoute> { entry ->
                            val args = entry.toRoute<LiveRoute>()
                            LiveScreen(
                                streamId = args.streamId,
                                viewModel = vm,
                                contentPadding = padding,
                                onOpenStream = { sid -> navigateTo(LiveRoute(streamId = sid)) },
                                onBackToLiveList = { navigateTo(LiveRoute()) },
                            )
                        }
                        composable<StickersRoute> {
                            StickersScreen(
                                viewModel = vm,
                                contentPadding = padding,
                                onRequireAuth = { navigateTo(AuthRoute) },
                            )
                        }
                        composable<StudioRoute> {
                            StudioScreen(
                                viewModel = vm,
                                contentPadding = padding,
                                onWatchLocal = { id -> navigateTo(WatchRoute(id)) },
                                onRequireAuth = { navigateTo(AuthRoute) },
                            )
                        }
                        composable<SearchRoute> { entry ->
                            val args = entry.toRoute<SearchRoute>()
                            SearchScreen(
                                initialQuery = args.query,
                                viewModel = vm,
                                contentPadding = padding,
                                onWatchLocal = { id -> navigateTo(WatchRoute(id)) },
                                onWatchYouTube = { id -> navigateTo(YouTubeWatchRoute(id)) },
                                onOpenChannel = { uname -> navigateTo(ChannelRoute(uname)) },
                                onOpenYouTubeChannel = { cid -> navigateTo(YouTubeChannelRoute(cid)) },
                            )
                        }
                        composable<WatchRoute> { entry ->
                            val args = entry.toRoute<WatchRoute>()
                            WatchScreen(
                                videoId = args.videoId,
                                viewModel = vm,
                                contentPadding = padding,
                                onWatchLocal = { id -> navigateTo(WatchRoute(id)) },
                                onOpenChannel = { uname -> navigateTo(ChannelRoute(uname)) },
                                onRequireAuth = { navigateTo(AuthRoute) },
                            )
                        }
                        composable<YouTubeWatchRoute> { entry ->
                            val args = entry.toRoute<YouTubeWatchRoute>()
                            YouTubeWatchScreen(
                                youtubeId = args.youtubeId,
                                viewModel = vm,
                                contentPadding = padding,
                                onWatchYouTube = { id -> navigateTo(YouTubeWatchRoute(id)) },
                                onOpenChannel = { uname -> navigateTo(ChannelRoute(uname)) },
                                onOpenYouTubeChannel = { cid -> navigateTo(YouTubeChannelRoute(cid)) },
                            )
                        }
                        composable<ChannelRoute> { entry ->
                            val args = entry.toRoute<ChannelRoute>()
                            ChannelScreen(
                                username = args.username,
                                viewModel = vm,
                                contentPadding = padding,
                                onWatchLocal = { id -> navigateTo(WatchRoute(id)) },
                                onOpenChannel = { uname -> navigateTo(ChannelRoute(uname)) },
                                onOpenMessagesWith = { peerId -> navigateTo(MessagesRoute(peerId = peerId)) },
                                onRequireAuth = { navigateTo(AuthRoute) },
                            )
                        }
                        composable<YouTubeChannelRoute> { entry ->
                            val args = entry.toRoute<YouTubeChannelRoute>()
                            YouTubeChannelScreen(
                                channelId = args.channelId,
                                viewModel = vm,
                                contentPadding = padding,
                                onWatchYouTube = { id -> navigateTo(YouTubeWatchRoute(id)) },
                                onOpenYouTubeChannel = { cid -> navigateTo(YouTubeChannelRoute(cid)) },
                            )
                        }
                        composable<SettingsRoute> {
                            SettingsScreen(
                                viewModel = vm,
                                contentPadding = padding,
                                onRequireAuth = { navigateTo(AuthRoute) },
                            )
                        }
                        composable<AuthRoute> {
                            AuthScreen(
                                viewModel = vm,
                                contentPadding = padding,
                                onAuthenticated = {
                                    navController.navigate(HomeRoute) {
                                        popUpTo(HomeRoute) { inclusive = true }
                                    }
                                },
                            )
                        }
                        composable<AdminRoute> {
                            AdminScreen(
                                viewModel = vm,
                                contentPadding = padding,
                            )
                        }
                    }
                }
            }
        }
    }
}
