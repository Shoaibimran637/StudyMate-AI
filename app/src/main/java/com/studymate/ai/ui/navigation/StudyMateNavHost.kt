package com.studymate.ai.ui.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.studymate.ai.ui.screens.chat.ChatScreen
import com.studymate.ai.ui.screens.dashboard.DashboardScreen
import com.studymate.ai.ui.screens.notes.NoteEditorScreen
import com.studymate.ai.ui.screens.notes.NotesScreen
import com.studymate.ai.ui.screens.onboarding.OnboardingScreen
import com.studymate.ai.ui.screens.planner.PlannerScreen
import com.studymate.ai.ui.screens.profile.ProfileScreen
import com.studymate.ai.model.ThemeMode
import com.studymate.ai.ui.screens.quiz.QuizScreen
import com.studymate.ai.ui.screens.settings.SettingsScreen
import com.studymate.ai.ui.screens.splash.SplashScreen
import com.studymate.ai.ui.theme.StudyMateTheme
import com.studymate.ai.viewmodel.AppViewModelProvider
import com.studymate.ai.viewmodel.SettingsViewModel

/**
 * Root composable: one Scaffold owns the bottom navigation bar and the system
 * bar padding for the whole app. Screens set their own contentWindowInsets to
 * zero to avoid double padding.
 */

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun StudyMateAppRoot() {
    // Settings live above the NavHost so theme, accent and text size apply to
    // every screen the moment they change.
    val settingsViewModel: SettingsViewModel = viewModel(factory = AppViewModelProvider.factory)
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    val darkTheme = when (settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    StudyMateTheme(
        darkTheme = darkTheme,
        accent = settings.accent,
        fontScale = settings.fontSize.scale,
    ) {
        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route
        val showBottomBar = bottomDestinations.any { it.route == currentRoute }

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (showBottomBar) {
                    StudyMateBottomBar(
                        navController = navController,
                        currentRoute = currentRoute,
                    )
                }
            },
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = Routes.DASHBOARD,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                enterTransition = { fadeIn() },
                exitTransition = { fadeOut() },
            ) {
                composable(Routes.SPLASH) {
                    SplashScreen(
                        onFinished = { onboarded ->
                            navController.navigate(
                                if (onboarded) Routes.DASHBOARD else Routes.ONBOARDING,
                            ) {
                                popUpTo(Routes.SPLASH) { inclusive = true }
                            }
                        },
                    )
                }

                composable(Routes.ONBOARDING) {
                    OnboardingScreen(
                        onFinished = {
                            navController.navigate(Routes.DASHBOARD) {
                                popUpTo(Routes.ONBOARDING) { inclusive = true }
                            }
                        },
                    )
                }

                composable(Routes.DASHBOARD) {
                    DashboardScreen(
                        onOpenChat = { navController.navigateToTab(Routes.CHAT) },
                        onOpenQuiz = { navController.navigateToTab(Routes.QUIZ) },
                        onOpenPlanner = { navController.navigateToTab(Routes.PLANNER) },
                        onOpenNotes = { navController.navigateToTab(Routes.NOTES) },
                        onOpenProfile = { navController.navigate(Routes.PROFILE) },
                        onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                    )
                }

                composable(Routes.CHAT) { ChatScreen() }

                composable(Routes.QUIZ) { QuizScreen() }

                composable(Routes.PLANNER) { PlannerScreen() }

                composable(Routes.NOTES) {
                    NotesScreen(
                        onOpenNote = { noteId -> navController.navigate(Routes.noteEditor(noteId)) },
                    )
                }

                composable(
                    route = Routes.NOTE_EDITOR_PATTERN,
                    arguments = listOf(navArgument("noteId") { type = NavType.LongType }),
                ) { entry ->
                    val noteId = entry.arguments?.getLong("noteId") ?: 0L
                    NoteEditorScreen(
                        noteId = noteId,
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(Routes.PROFILE) {
                    ProfileScreen(onBack = { navController.popBackStack() })
                }

                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        onBack = { navController.popBackStack() },
                        onOpenProfile = { navController.navigate(Routes.PROFILE) },
                    )
                }
            }
        }
    }
}

/** Bottom bar. Tabs keep their own state and never stack on top of each other. */
@Composable
private fun StudyMateBottomBar(
    navController: NavHostController,
    currentRoute: String?,
) {
    NavigationBar {
        bottomDestinations.forEach { destination ->
            NavigationBarItem(
                selected = currentRoute == destination.route,
                onClick = { navController.navigateToTab(destination.route) },
                icon = {
                    Icon(
                        imageVector = destination.icon,
                        contentDescription = null,
                    )
                },
                label = {
                    Text(text = stringResource(destination.labelRes))
                },
            )
        }
    }
}

/**
 * Switches bottom tabs without building a huge back stack. `popUpTo` the
 * dashboard keeps "back" predictable, and save/restoreState preserves scroll
 * positions and in-progress chat messages.
 */
private fun NavController.navigateToTab(route: String) {
    if (currentDestination?.route == route) return
    navigate(route) {
        popUpTo(Routes.DASHBOARD) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
