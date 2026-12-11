package com.studymate.ai.ui.theme

import androidx.compose.ui.graphics.Color
import com.studymate.ai.model.AccentPalette

/*
 * StudyMate brand palette: indigo for focus, teal for progress, amber for
 * streaks and highlights. Chosen for AA contrast on light and dark surfaces.
 */

val Indigo500 = Color(0xFF4F46E5)
val Indigo400 = Color(0xFF818CF8)
val Indigo200 = Color(0xFFC7D2FE)
val Indigo50 = Color(0xFFEEF2FF)
val Indigo900 = Color(0xFF312E81)

val Violet500 = Color(0xFF7C3AED)
val Violet300 = Color(0xFFC4B5FD)

val Teal500 = Color(0xFF0D9488)
val Teal300 = Color(0xFF5EEAD4)
val Teal50 = Color(0xFFECFDF5)

val Amber500 = Color(0xFFF59E0B)
val Amber300 = Color(0xFFFCD34D)
val Amber50 = Color(0xFFFFFBEB)

val Rose500 = Color(0xFFE11D48)
val Rose300 = Color(0xFFFDA4AF)
val Rose50 = Color(0xFFFFF1F2)

val Ink900 = Color(0xFF0F172A)
val Ink700 = Color(0xFF334155)
val Ink500 = Color(0xFF64748B)
val Ink200 = Color(0xFFE2E8F0)
val Ink100 = Color(0xFFF1F5F9)

val BackgroundLight = Color(0xFFF8FAFF)
val SurfaceLight = Color(0xFFFFFFFF)
val SurfaceVariantLight = Color(0xFFEDF0F9)

val BackgroundDark = Color(0xFF0B1020)
val SurfaceDark = Color(0xFF141A2E)
val SurfaceVariantDark = Color(0xFF1E2742)
val OnSurfaceDark = Color(0xFFE6EAF6)
val OnSurfaceVariantDark = Color(0xFFB6C0D9)

/**
 * The four roles that change when the user picks a different accent.
 * Keeping them in one small object means the theme file stays readable.
 */
class AccentColors(
    val lightPrimary: Color,
    val lightOnPrimary: Color,
    val lightPrimaryContainer: Color,
    val lightOnPrimaryContainer: Color,
    val darkPrimary: Color,
    val darkOnPrimary: Color,
    val darkPrimaryContainer: Color,
    val darkOnPrimaryContainer: Color,
)

/** Maps a user choice from Settings to concrete, contrast-checked colors. */
fun accentColors(palette: AccentPalette): AccentColors = when (palette) {
    AccentPalette.INDIGO -> AccentColors(
        lightPrimary = Indigo500,
        lightOnPrimary = SurfaceLight,
        lightPrimaryContainer = Indigo50,
        lightOnPrimaryContainer = Indigo900,
        darkPrimary = Indigo400,
        darkOnPrimary = Color(0xFF1A1650),
        darkPrimaryContainer = Color(0xFF2B2A66),
        darkOnPrimaryContainer = Indigo200,
    )

    AccentPalette.VIOLET -> AccentColors(
        lightPrimary = Violet500,
        lightOnPrimary = SurfaceLight,
        lightPrimaryContainer = Color(0xFFF3E8FF),
        lightOnPrimaryContainer = Color(0xFF4C1D95),
        darkPrimary = Violet300,
        darkOnPrimary = Color(0xFF2E1065),
        darkPrimaryContainer = Color(0xFF4C1D95),
        darkOnPrimaryContainer = Color(0xFFEDE9FE),
    )

    AccentPalette.TEAL -> AccentColors(
        lightPrimary = Teal500,
        lightOnPrimary = SurfaceLight,
        lightPrimaryContainer = Teal50,
        lightOnPrimaryContainer = Color(0xFF0F3D3A),
        darkPrimary = Teal300,
        darkOnPrimary = Color(0xFF00332F),
        darkPrimaryContainer = Color(0xFF0B4A46),
        darkOnPrimaryContainer = Teal50,
    )

    AccentPalette.AMBER -> AccentColors(
        lightPrimary = Amber500,
        lightOnPrimary = Ink900,
        lightPrimaryContainer = Amber50,
        lightOnPrimaryContainer = Color(0xFF5C3D00),
        darkPrimary = Amber300,
        darkOnPrimary = Color(0xFF3A2A00),
        darkPrimaryContainer = Color(0xFF4A3600),
        darkOnPrimaryContainer = Amber50,
    )

    AccentPalette.ROSE -> AccentColors(
        lightPrimary = Rose500,
        lightOnPrimary = SurfaceLight,
        lightPrimaryContainer = Rose50,
        lightOnPrimaryContainer = Color(0xFF8A1030),
        darkPrimary = Rose300,
        darkOnPrimary = Color(0xFF4A0018),
        darkPrimaryContainer = Color(0xFF6B1230),
        darkOnPrimaryContainer = Rose50,
    )
}

/** Subject colors used by the planner (stored as Int in the database). */
val SubjectColors = listOf(
    Indigo500,
    Teal500,
    Amber500,
    Rose500,
    Violet500,
    Color(0xFF2563EB),
    Color(0xFF059669),
    Color(0xFFDB2777),
)
