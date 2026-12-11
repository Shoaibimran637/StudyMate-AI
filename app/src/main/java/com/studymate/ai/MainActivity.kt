package com.studymate.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.studymate.ai.ui.navigation.StudyMateAppRoot
import com.studymate.ai.ui.theme.StudyMateTheme

/**
 * The only Activity in the app. All screens are Compose destinations hosted by
 * the NavHost inside [StudyMateAppRoot].
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            StudyMateTheme {
                StudyMateAppRoot()
            }
        }
    }
}
