package com.bootcreator.studio.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.ui.graphics.vector.ImageVector
import com.bootcreator.studio.R

enum class BasDestination(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
) {
    STUDIO("studio", R.string.nav_studio, Icons.Rounded.MovieCreation),
    DEVICE("device", R.string.nav_device, Icons.Rounded.PhoneAndroid),
    LIBRARY("library", R.string.nav_library, Icons.Rounded.CollectionsBookmark),
    SETTINGS("settings", R.string.nav_settings, Icons.Rounded.Tune),
}
