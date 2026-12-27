package com.example.cinescope.ui.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.cinescope.AppContainer
import com.example.cinescope.ui.AppViewModelProvider
import com.example.cinescope.ui.components.CenteredLoading
import com.example.cinescope.ui.screens.admin.AdminGenresScreen
import com.example.cinescope.ui.screens.admin.AdminMoviesScreen
import com.example.cinescope.ui.screens.admin.AdminOnly
import com.example.cinescope.ui.screens.admin.AdminUsersScreen
import com.example.cinescope.ui.screens.admin.TmdbImportScreen
import com.example.cinescope.ui.screens.auth.LoginScreen
import com.example.cinescope.ui.screens.auth.RegisterScreen
import com.example.cinescope.ui.screens.detail.MovieDetailScreen
import com.example.cinescope.ui.screens.home.HomeScreen
import com.example.cinescope.ui.screens.profile.ExportedFilesScreen
import com.example.cinescope.ui.screens.profile.ProfileScreen
import com.example.cinescope.ui.screens.watchlist.WatchlistScreen

/** Titik masuk UI: menunggu status sesi dibaca dari DataStore, lalu menampilkan navigasi. */
@Composable
fun CineScopeRoot(container: AppContainer) {
    val loggedIn by container.tokenStore.isLoggedIn.collectAsStateWithLifecycle(initialValue = null)

    val session = loggedIn
    if (session == null) {
        CenteredLoading()
        return
    }
    CineScopeNav(container = container, loggedIn = session)
}

@Composable
private fun CineScopeNav(container: AppContainer, loggedIn: Boolean) {
    val navController = rememberNavController()
    val factory = remember(container) { AppViewModelProvider.factory(container) }
    // Tujuan awal ditentukan sekali saat aplikasi dibuka.
    val startDestination = remember { if (loggedIn) Routes.HOME else Routes.LOGIN }

    // Pengguna yang login: dipakai untuk membatasi menu Admin di UI (server tetap memeriksa peran).
    val currentUser by container.tokenStore.user.collectAsStateWithLifecycle(initialValue = null)

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = bottomTabs.any { it.route == currentRoute }

    // Perubahan sesi (login berhasil, logout, atau refresh token ditolak) mengarahkan layar otomatis.
    LaunchedEffect(loggedIn) {
        val route = navController.currentBackStackEntry?.destination?.route
        val onAuthScreen = route == Routes.LOGIN || route == Routes.REGISTER
        if (!loggedIn && !onAuthScreen) {
            navController.navigate(Routes.LOGIN) {
                popUpTo(navController.graph.id) { inclusive = true }
                launchSingleTop = true
            }
        } else if (loggedIn && onAuthScreen) {
            navController.navigate(Routes.HOME) {
                popUpTo(navController.graph.id) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomTabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(Routes.HOME) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        ) {
            composable(Routes.LOGIN) { entry ->
                val registered by entry.savedStateHandle
                    .getStateFlow("registered", false)
                    .collectAsStateWithLifecycle()
                LoginScreen(
                    factory = factory,
                    registered = registered,
                    onRegisteredShown = { entry.savedStateHandle["registered"] = false },
                    onNavigateRegister = { navController.navigate(Routes.REGISTER) }
                )
            }
            composable(Routes.REGISTER) {
                RegisterScreen(
                    factory = factory,
                    onBackToLogin = { navController.popBackStack() },
                    onRegistered = {
                        navController.previousBackStackEntry?.savedStateHandle?.set("registered", true)
                        navController.popBackStack()
                    }
                )
            }
            composable(Routes.HOME) {
                HomeScreen(
                    factory = factory,
                    onMovieClick = { movieId -> navController.navigate(Routes.detail(movieId)) }
                )
            }
            composable(Routes.WATCHLIST) {
                WatchlistScreen(
                    factory = factory,
                    onMovieClick = { movieId -> navController.navigate(Routes.detail(movieId)) }
                )
            }
            composable(Routes.PROFILE) {
                ProfileScreen(
                    factory = factory,
                    onOpenExportedFiles = { navController.navigate(Routes.EXPORTED_FILES) },
                    onOpenAdminMovies = { navController.navigate(Routes.ADMIN_MOVIES) },
                    onOpenAdminGenres = { navController.navigate(Routes.ADMIN_GENRES) },
                    onOpenAdminUsers = { navController.navigate(Routes.ADMIN_USERS) }
                )
            }
            composable(Routes.EXPORTED_FILES) {
                ExportedFilesScreen(
                    factory = factory,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Routes.ADMIN_MOVIES) {
                AdminOnly(currentUser, onBack = { navController.popBackStack() }) {
                    AdminMoviesScreen(
                        factory = factory,
                        onBack = { navController.popBackStack() },
                        onOpenTmdbImport = { navController.navigate(Routes.ADMIN_TMDB) }
                    )
                }
            }
            composable(Routes.ADMIN_TMDB) {
                AdminOnly(currentUser, onBack = { navController.popBackStack() }) {
                    TmdbImportScreen(factory = factory, onBack = { navController.popBackStack() })
                }
            }
            composable(Routes.ADMIN_GENRES) {
                AdminOnly(currentUser, onBack = { navController.popBackStack() }) {
                    AdminGenresScreen(factory = factory, onBack = { navController.popBackStack() })
                }
            }
            composable(Routes.ADMIN_USERS) {
                AdminOnly(currentUser, onBack = { navController.popBackStack() }) {
                    AdminUsersScreen(factory = factory, onBack = { navController.popBackStack() })
                }
            }
            composable(
                route = Routes.DETAIL,
                arguments = listOf(navArgument("movieId") { type = NavType.IntType })
            ) { entry ->
                val movieId = entry.arguments?.getInt("movieId") ?: 0
                val detailFactory = remember(movieId) {
                    AppViewModelProvider.movieDetailFactory(container, movieId)
                }
                MovieDetailScreen(
                    factory = detailFactory,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}
