package com.hikemusic.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    object Home : Screen("home", "Home", Icons.Rounded.Home)
    object Create : Screen("create", "Create", Icons.Rounded.Add)
    object Library : Screen("library", "Playlists", Icons.Rounded.QueueMusic)
    object Vault : Screen("vault", "Playlists", Icons.Rounded.QueueMusic)
    object Settings : Screen("settings", "Settings", Icons.Rounded.Settings)
}
