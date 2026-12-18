package com.bootcreator.studio.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.bootcreator.studio.BuildConfig
import com.bootcreator.studio.R
import com.bootcreator.studio.ui.navigation.BasDestination
import com.bootcreator.studio.ui.theme.BasColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BasShellScreen() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: BasDestination.STUDIO.route

    Scaffold(
        containerColor = BasColors.Bg,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = BasColors.Bg,
                    titleContentColor = BasColors.Text,
                ),
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = BasColors.Surface,
                contentColor = BasColors.Text,
            ) {
                BasDestination.entries.forEach { dest ->
                    NavigationBarItem(
                        selected = currentRoute == dest.route,
                        onClick = {
                            navController.navigate(dest.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = dest.icon,
                                contentDescription = stringResource(dest.labelRes),
                            )
                        },
                        label = { Text(stringResource(dest.labelRes)) },
                    )
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = BasDestination.STUDIO.route,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            composable(BasDestination.STUDIO.route) {
                PlaceholderTab(
                    title = stringResource(R.string.studio_title),
                    subtitle = stringResource(R.string.studio_subtitle),
                    cardTitle = stringResource(R.string.studio_card_title),
                    cardBody = stringResource(R.string.studio_card_desc),
                )
            }
            composable(BasDestination.DEVICE.route) {
                PlaceholderTab(
                    title = stringResource(R.string.device_title),
                    subtitle = stringResource(R.string.device_subtitle),
                    cardTitle = stringResource(
                        R.string.device_module_bundled,
                        BuildConfig.BUNDLED_MODULE_VERSION,
                        BuildConfig.BUNDLED_MODULE_VERSION_CODE,
                    ),
                    cardBody = "RootBridge + flash automático do módulo + Device Test Lab serão conectados na Fase 1/2.",
                )
            }
            composable(BasDestination.LIBRARY.route) {
                PlaceholderTab(
                    title = stringResource(R.string.library_title),
                    subtitle = stringResource(R.string.library_subtitle),
                    cardTitle = stringResource(R.string.library_title),
                    cardBody = stringResource(R.string.library_subtitle),
                )
            }
            composable(BasDestination.SETTINGS.route) {
                PlaceholderTab(
                    title = stringResource(R.string.settings_title),
                    subtitle = stringResource(R.string.settings_subtitle),
                    cardTitle = "v${BuildConfig.VERSION_NAME}",
                    cardBody = stringResource(R.string.settings_offline_note),
                )
            }
        }
    }
}

@Composable
private fun PlaceholderTab(
    title: String,
    subtitle: String,
    cardTitle: String,
    cardBody: String,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = BasColors.Text,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = BasColors.Muted,
            )
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = BasColors.SurfaceRaised),
            border = BorderStroke(1.dp, BasColors.Line),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = cardTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = BasColors.Accent,
                )
                Text(
                    text = cardBody,
                    style = MaterialTheme.typography.bodyMedium,
                    color = BasColors.TextSoft,
                )
            }
        }
    }
}
