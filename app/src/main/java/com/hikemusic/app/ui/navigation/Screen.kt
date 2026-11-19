package com.hikemusic.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    object Home : Screen("home", "Home", Icons.Rounded.Home)
    object Search : Screen("search", "Search", Icons.Rounded.Search)
    object Stats : Screen("stats", "Stats", Icons.Rounded.AutoAwesome)
    object Vault : Screen("vault", "Vault", Icons.Rounded.FavoriteBorder)
    object Settings : Screen("settings", "Settings", Icons.Rounded.Settings)

    // Backward-compatibility aliases
    object Browse : Screen("browse", "Browse", Icons.Rounded.GridView)
    object Favorites : Screen("favorites", "Favorites", Icons.Rounded.FavoriteBorder)
    object Profile : Screen("profile", "Profile", Icons.Rounded.PersonOutline)
    object Create : Screen("create", "Create", Icons.Rounded.GridView)
    object Library : Screen("library", "Playlists", Icons.Rounded.QueueMusic)
}
