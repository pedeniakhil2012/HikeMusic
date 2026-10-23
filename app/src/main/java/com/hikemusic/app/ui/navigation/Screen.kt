package com.hikemusic.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    object Home : Screen("home", "Explore", Icons.Default.Explore)
    object Vault : Screen("vault", "Vault", Icons.Default.OfflinePin)
    object Settings : Screen("settings", "Settings", Icons.Default.Settings)
}
