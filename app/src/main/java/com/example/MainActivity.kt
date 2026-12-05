package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.util.UnstableApi
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.ui.StudioViewModel
import com.example.ui.navigation.EditorRoute
import com.example.ui.navigation.HomeRoute
import com.example.ui.navigation.ProjectGalleryRoute
import com.example.ui.navigation.SettingsRoute
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProjectGalleryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MotazEditingTheme

@UnstableApi
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            val studioViewModel: StudioViewModel = viewModel()
            val studioSettings by studioViewModel.studioSettings.collectAsStateWithLifecycle()
            val projects by studioViewModel.projects.collectAsStateWithLifecycle()
            val isImporting by studioViewModel.isImporting.collectAsStateWithLifecycle()
            val statusMessage by studioViewModel.statusMessage.collectAsStateWithLifecycle()

            MotazEditingTheme(settings = studioSettings) {
                val navController = rememberNavController()

                NavHost(
                    navController = navController,
                    startDestination = HomeRoute
                ) {
                    composable<HomeRoute> {
                        HomeScreen(
                            projects = projects,
                            isImporting = isImporting,
                            statusMessage = statusMessage,
                            onDismissStatus = studioViewModel::clearStatusMessage,
                            onImportVideo = { uri ->
                                studioViewModel.importVideo(uri) { projectId ->
                                    navController.navigate(EditorRoute(projectId))
                                }
                            },
                            onOpenProject = { projectId ->
                                navController.navigate(EditorRoute(projectId))
                            },
                            onDeleteProject = studioViewModel::deleteProject,
                            onOpenGallery = {
                                navController.navigate(ProjectGalleryRoute)
                            },
                            onOpenSettings = {
                                navController.navigate(SettingsRoute)
                            }
                        )
                    }

                    composable<ProjectGalleryRoute> {
                        ProjectGalleryScreen(
                            projects = projects,
                            isImporting = isImporting,
                            statusMessage = statusMessage,
                            onDismissStatus = studioViewModel::clearStatusMessage,
                            onNavigateBack = { navController.popBackStack() },
                            onImportVideo = { uri ->
                                studioViewModel.importVideo(uri) { projectId ->
                                    navController.navigate(EditorRoute(projectId))
                                }
                            },
                            onOpenProject = { projectId ->
                                navController.navigate(EditorRoute(projectId))
                            },
                            onRenameProject = studioViewModel::renameProject,
                            onDuplicateProject = studioViewModel::duplicateProject,
                            onDeleteProject = studioViewModel::deleteProject
                        )
                    }

                    composable<EditorRoute> { backStackEntry ->
                        val route = backStackEntry.toRoute<EditorRoute>()
                        EditorScreen(
                            projectId = route.projectId,
                            viewModel = studioViewModel,
                            onNavigateBack = { navController.popBackStack() },
                            onOpenSettings = {
                                navController.navigate(SettingsRoute)
                            }
                        )
                    }

                    composable<SettingsRoute> {
                        SettingsScreen(
                            settings = studioSettings,
                            statusMessage = statusMessage,
                            onDismissStatus = studioViewModel::clearStatusMessage,
                            onNavigateBack = { navController.popBackStack() },
                            onSelectLanguage = studioViewModel::setAppLanguage,
                            onSelectArabicFont = studioViewModel::setAppArabicFont,
                            onSelectEnglishFont = studioViewModel::setAppEnglishFont,
                            onImportCustomFont = { uri, script ->
                                studioViewModel.importCustomFont(uri, script, applyToActiveProject = true)
                            },
                            onDeleteCustomFont = studioViewModel::deleteCustomFont
                        )
                    }
                }
            }
        }
    }
}
