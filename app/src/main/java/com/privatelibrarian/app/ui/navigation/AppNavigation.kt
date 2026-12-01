package com.privatelibrarian.app.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.privatelibrarian.app.PrivateLibrarianApp
import com.privatelibrarian.app.ui.documents.DocumentsScreen
import com.privatelibrarian.app.ui.documents.DocumentsViewModel
import com.privatelibrarian.app.ui.home.HomeScreen
import com.privatelibrarian.app.ui.home.HomeViewModel
import com.privatelibrarian.app.ui.settings.SettingsScreen
import com.privatelibrarian.app.ui.settings.SettingsViewModel

private enum class Dest(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    Home("home", "Ask", Icons.Filled.Home, Icons.Outlined.Home),
    Library("library", "Library", Icons.Filled.Folder, Icons.Outlined.Folder),
    Settings("settings", "Settings", Icons.Filled.Settings, Icons.Outlined.Settings)
}

@Composable
fun PrivateLibrarianAppRoot() {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val context = LocalContext.current
    val container = (context.applicationContext as PrivateLibrarianApp).container

    Scaffold(
        bottomBar = {
            NavigationBar {
                Dest.entries.forEach { dest ->
                    val selected = currentRoute == dest.route
                    NavigationBarItem(
                        selected = selected,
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
                                if (selected) dest.selectedIcon else dest.unselectedIcon,
                                contentDescription = dest.label
                            )
                        },
                        label = { Text(dest.label) }
                    )
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Dest.Home.route,
            modifier = Modifier.padding(padding)
        ) {
            composable(Dest.Home.route) {
                val vm: HomeViewModel = viewModel(
                    factory = HomeViewModel.factory(
                        searchRepository = container.searchRepository,
                        documentRepository = container.documentRepository,
                        appContext = context
                    )
                )
                HomeScreen(vm)
            }
            composable(Dest.Library.route) {
                val vm: DocumentsViewModel = viewModel(
                    factory = DocumentsViewModel.factory(
                        documentRepository = container.documentRepository,
                        appContext = context
                    )
                )
                DocumentsScreen(vm)
            }
            composable(Dest.Settings.route) {
                val vm: SettingsViewModel = viewModel(
                    factory = SettingsViewModel.factory(
                        preferences = container.userPreferences,
                        documentRepository = container.documentRepository,
                        embeddingService = container.embeddingService,
                        llmService = container.llmService,
                        appContext = context
                    )
                )
                SettingsScreen(vm)
            }
        }
    }
}
