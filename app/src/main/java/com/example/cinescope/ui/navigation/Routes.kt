package com.example.cinescope.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.ui.graphics.vector.ImageVector

object Routes {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val HOME = "home"
    const val WATCHLIST = "watchlist"
    const val PROFILE = "profile"
    const val EXPORTED_FILES = "exported_files"

    // Menu Admin (hanya dapat dibuka oleh Admin)
    const val ADMIN_MOVIES = "admin/movies"
    const val ADMIN_TMDB = "admin/movies/tmdb"
    const val ADMIN_GENRES = "admin/genres"
    const val ADMIN_USERS = "admin/users"

    const val DETAIL = "detail/{movieId}"
    fun detail(movieId: Int) = "detail/$movieId"
}

data class BottomTab(val route: String, val label: String, val icon: ImageVector)

/** Bottom navigation: Beranda, Watchlist, Profil. */
val bottomTabs = listOf(
    BottomTab(Routes.HOME, "Beranda", Icons.Filled.Home),
    BottomTab(Routes.WATCHLIST, "Watchlist", Icons.AutoMirrored.Filled.List),
    BottomTab(Routes.PROFILE, "Profil", Icons.Filled.Person)
)
