package com.studymate.ai.ui.screens.splash

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.studymate.ai.R
import com.studymate.ai.ui.components.BrandLogo
import com.studymate.ai.ui.theme.Indigo50
import com.studymate.ai.ui.theme.Indigo500
import com.studymate.ai.ui.theme.StudyMateTheme
import com.studymate.ai.ui.theme.Violet500
import com.studymate.ai.viewmodel.AppViewModelProvider
import com.studymate.ai.viewmodel.SplashViewModel

/**
 * Launch screen. Shows the brand for a moment while the profile loads, then
 * sends the user to onboarding (first run) or the dashboard.
 */
@Composable
fun SplashScreen(
    onFinished: (onboardingComplete: Boolean) -> Unit,
    viewModel: SplashViewModel = viewModel(factory = AppViewModelProvider.factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SplashScreenContent(
        ready = state.ready,
        onboardingComplete = state.onboardingComplete,
        onFinished = onFinished,
    )
}

@Composable
fun SplashScreenContent(
    ready: Boolean,
    onboardingComplete: Boolean,
    onFinished: (onboardingComplete: Boolean) -> Unit,
) {
    var contentVisible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { contentVisible = true }
    LaunchedEffect(ready) {
        if (ready) onFinished(onboardingComplete)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.primaryContainer,
                    ),
                )
            ),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedVisibility(
            visible = contentVisible,
            enter = fadeIn(tween(600)) + scaleIn(
                animationSpec = tween(600),
                initialScale = 0.85f,
            ),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                BrandLogo(size = 112.dp)
                Spacer(Modifier.height(24.dp))
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.app_tagline),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(48.dp))
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp,
                    color = Indigo500,
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.splash_loading),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }

        // Decorative glow, purely visual.
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(200.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(Violet500.copy(alpha = 0.12f), Indigo50.copy(alpha = 0f)),
                    )
                ),
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun SplashScreenPreview() {
    StudyMateTheme {
        SplashScreenContent(
            ready = false,
            onboardingComplete = false,
            onFinished = {},
        )
    }
}
