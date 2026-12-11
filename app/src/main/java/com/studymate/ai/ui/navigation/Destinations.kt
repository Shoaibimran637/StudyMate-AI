package com.studymate.ai.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.ui.graphics.vector.ImageVector
import com.studymate.ai.R

/** Every navigation route in one place. */
object Routes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val DASHBOARD = "dashboard"
    const val CHAT = "chat"
    const val QUIZ = "quiz"
    const val PLANNER = "planner"
    const val NOTES = "notes"
    const val PROFILE = "profile"
    const val SETTINGS = "settings"

    /** Placeholder in the route pattern, replaced by [noteEditor]. */
    const val NOTE_EDITOR_PATTERN = "note_editor/{noteId}"

    fun noteEditor(noteId: Long): String = "note_editor/$noteId"
}

/** Bottom navigation destinations. Ordered left-to-right. */
data class BottomDestination(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
)

val bottomDestinations = listOf(
    BottomDestination(Routes.DASHBOARD, R.string.nav_home, Icons.Rounded.Home),
    BottomDestination(Routes.CHAT, R.string.nav_chat, Icons.Rounded.ChatBubble),
    BottomDestination(Routes.QUIZ, R.string.nav_quiz, Icons.Rounded.Quiz),
    BottomDestination(Routes.PLANNER, R.string.nav_planner, Icons.Rounded.CalendarMonth),
    BottomDestination(Routes.NOTES, R.string.nav_notes, Icons.Rounded.Description),
)
