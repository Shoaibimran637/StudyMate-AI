package com.studymate.ai.ui.screens.quiz

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.studymate.ai.R
import com.studymate.ai.model.Flashcard
import com.studymate.ai.model.QuizQuestion
import com.studymate.ai.ui.components.AiFailureDialog
import com.studymate.ai.ui.components.ApiKeyNotice
import com.studymate.ai.ui.components.StudyMateTopBar
import com.studymate.ai.ui.theme.Amber500
import com.studymate.ai.ui.theme.Indigo500
import com.studymate.ai.ui.theme.Teal500
import com.studymate.ai.viewmodel.AppViewModelProvider
import com.studymate.ai.viewmodel.QuizUiState
import com.studymate.ai.viewmodel.QuizViewModel
import com.studymate.ai.viewmodel.StudyMode
import kotlin.math.roundToInt

/**
 * One screen drives both study modes: a multiple-choice quiz with instant
 * feedback, and flip-through flashcards. AI generation happens in the ViewModel.
 */
@Composable
fun QuizScreen(
    viewModel: QuizViewModel = viewModel(factory = AppViewModelProvider.factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            StudyMateTopBar(
                title = stringResource(R.string.quiz_title),
                subtitle = stringResource(R.string.quiz_subtitle),
                actions = {
                    if (state.hasQuiz || state.hasFlashcards) {
                        TextButton(onClick = viewModel::newStudySet) {
                            Text(stringResource(R.string.quiz_new_set))
                        }
                    }
                },
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            when {
                state.isGenerating -> LoadingState(
                    generatedCount = state.generatedCount,
                    targetCount = state.count,
                )
                state.hasQuiz -> QuizContent(
                    state = state,
                    onSelectAnswer = viewModel::selectAnswer,
                    onNextQuestion = viewModel::nextQuestion,
                    onRetryQuiz = viewModel::retryQuiz,
                    onNewSet = viewModel::newStudySet,
                )

                state.hasFlashcards -> FlashcardContent(
                    state = state,
                    onNext = viewModel::nextFlashcard,
                    onPrevious = viewModel::previousFlashcard,
                    onNewSet = viewModel::newStudySet,
                )

                else -> QuizSetup(
                    state = state,
                    onModeChange = viewModel::onModeChange,
                    onTopicChange = viewModel::onTopicChange,
                    onNotesChange = viewModel::onNotesChange,
                    onCountChange = viewModel::onCountChange,
                    onGenerate = viewModel::generate,
                )
            }
        }
    }

    AiFailureDialog(
        failure = state.failure,
        onDismiss = viewModel::dismissFailure,
        onRetry = viewModel::generate,
    )
}

/** Form for picking quiz/flashcards and entering study material. */
@Composable
private fun QuizSetup(
    state: QuizUiState,
    onModeChange: (StudyMode) -> Unit,
    onTopicChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onCountChange: (Int) -> Unit,
    onGenerate: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        if (!state.isConfigured) {
            ApiKeyNotice()
            Spacer(Modifier.height(16.dp))
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = state.mode == StudyMode.QUIZ,
                onClick = { onModeChange(StudyMode.QUIZ) },
                label = { Text(stringResource(R.string.quiz_tab_quiz)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Quiz,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                },
            )
            FilterChip(
                selected = state.mode == StudyMode.FLASHCARDS,
                onClick = { onModeChange(StudyMode.FLASHCARDS) },
                label = { Text(stringResource(R.string.quiz_tab_flashcards)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Style,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                },
            )
        }

        Spacer(Modifier.height(18.dp))

        OutlinedTextField(
            value = state.topic,
            onValueChange = onTopicChange,
            label = { Text(stringResource(R.string.quiz_topic_label)) },
            placeholder = { Text(stringResource(R.string.quiz_topic_hint)) },
            singleLine = true,
            isError = state.emptyInputError,
            supportingText = {
                if (state.emptyInputError) {
                    Text(stringResource(R.string.quiz_empty_error))
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = state.notes,
            onValueChange = onNotesChange,
            label = { Text(stringResource(R.string.quiz_notes_label)) },
            placeholder = { Text(stringResource(R.string.quiz_notes_hint)) },
            minLines = 3,
            maxLines = 6,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.quiz_count_label),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = "${state.count} items",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        Spacer(Modifier.height(8.dp))

        // Preset chips for quick custom counts
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf(5, 10, 20, 30, 50, 100).forEach { preset ->
                FilterChip(
                    selected = state.count == preset,
                    onClick = { onCountChange(preset) },
                    label = { Text("$preset") },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Slider(
            value = state.count.toFloat(),
            onValueChange = { onCountChange(it.roundToInt()) },
            valueRange = 1f..100f,
            steps = 98,
        )

        Spacer(Modifier.height(10.dp))

        Button(
            onClick = onGenerate,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(
                    if (state.mode == StudyMode.QUIZ) {
                        R.string.quiz_generate_quiz
                    } else {
                        R.string.quiz_generate_flashcards
                    }
                )
            )
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun LoadingState(
    generatedCount: Int = 0,
    targetCount: Int = 0,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CircularProgressIndicator()
        Spacer(Modifier.height(16.dp))
        Text(
            text = if (targetCount > 10 && generatedCount > 0) {
                "Generating items... ($generatedCount of $targetCount)"
            } else {
                stringResource(R.string.quiz_loading)
            },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Multiple-choice quiz with immediate answer feedback and a final score. */
@Composable
private fun QuizContent(
    state: QuizUiState,
    onSelectAnswer: (Int) -> Unit,
    onNextQuestion: () -> Unit,
    onRetryQuiz: () -> Unit,
    onNewSet: () -> Unit,
) {
    if (state.isFinished) {
        QuizResults(
            score = state.score,
            total = state.questions.size,
            onRetryQuiz = onRetryQuiz,
            onNewSet = onNewSet,
        )
        return
    }

    val question = state.currentQuestion ?: return
    val selectedAnswer = state.currentAnswer

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(
                    R.string.quiz_question_counter,
                    state.currentIndex + 1,
                    state.questions.size,
                ),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Text(
                    text = stringResource(
                        R.string.quiz_score,
                        state.score,
                        state.questions.size,
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        LinearProgressIndicator(
            progress = { (state.currentIndex + 1f) / state.questions.size },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape),
        )

        Spacer(Modifier.height(20.dp))

        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface,
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        ) {
            Text(
                text = question.question,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(18.dp),
            )
        }

        Spacer(Modifier.height(14.dp))

        question.options.forEachIndexed { index, option ->
            AnswerOption(
                index = index,
                text = option,
                isSelected = selectedAnswer == index,
                isCorrect = question.correctIndex == index,
                revealAnswer = selectedAnswer != null,
                onClick = { onSelectAnswer(index) },
            )
            Spacer(Modifier.height(8.dp))
        }

        if (selectedAnswer != null) {
            Spacer(Modifier.height(8.dp))
            val answeredCorrectly = selectedAnswer == question.correctIndex
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = if (answeredCorrectly) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.errorContainer
                },
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = if (answeredCorrectly) {
                            Icons.Rounded.CheckCircle
                        } else {
                            Icons.Rounded.Lightbulb
                        },
                        contentDescription = null,
                        tint = if (answeredCorrectly) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onErrorContainer
                        },
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = stringResource(
                                if (answeredCorrectly) R.string.quiz_correct
                                else R.string.quiz_wrong
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            color = if (answeredCorrectly) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onErrorContainer
                            },
                        )
                        if (question.explanation.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = question.explanation,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (answeredCorrectly) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onErrorContainer
                                },
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        Button(
            onClick = onNextQuestion,
            enabled = selectedAnswer != null,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
        ) {
            Text(
                if (state.currentIndex == state.questions.lastIndex) {
                    stringResource(R.string.quiz_see_results)
                } else {
                    stringResource(R.string.quiz_next)
                }
            )
            Spacer(Modifier.width(6.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
        }

        Spacer(Modifier.height(10.dp))
        TextButton(
            onClick = onNewSet,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.quiz_new_set))
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun AnswerOption(
    index: Int,
    text: String,
    isSelected: Boolean,
    isCorrect: Boolean,
    revealAnswer: Boolean,
    onClick: () -> Unit,
) {
    val showCorrect = revealAnswer && isCorrect
    val showWrong = revealAnswer && isSelected && !isCorrect

    val containerColor = when {
        showCorrect -> MaterialTheme.colorScheme.secondaryContainer
        showWrong -> MaterialTheme.colorScheme.errorContainer
        else -> MaterialTheme.colorScheme.surface
    }
    val borderColor = when {
        showCorrect -> Teal500
        showWrong -> MaterialTheme.colorScheme.error
        isSelected -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    val contentColor = when {
        showCorrect -> MaterialTheme.colorScheme.onSecondaryContainer
        showWrong -> MaterialTheme.colorScheme.onErrorContainer
        else -> MaterialTheme.colorScheme.onSurface
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !revealAnswer, onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.5.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(borderColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = ('A' + index).toString(),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = borderColor,
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                color = contentColor,
                modifier = Modifier.weight(1f),
            )
            if (showCorrect) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = Teal500,
                    modifier = Modifier.size(20.dp),
                )
            } else if (showWrong) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun QuizResults(
    score: Int,
    total: Int,
    onRetryQuiz: () -> Unit,
    onNewSet: () -> Unit,
) {
    val fraction = if (total == 0) 0f else score.toFloat() / total
    val message = when {
        fraction >= 0.99f -> stringResource(R.string.quiz_results_perfect)
        fraction >= 0.6f -> stringResource(R.string.quiz_results_good)
        else -> stringResource(R.string.quiz_results_keep_going)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(Amber500.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.EmojiEvents,
                contentDescription = null,
                tint = Amber500,
                modifier = Modifier.size(46.dp),
            )
        }
        Spacer(Modifier.height(20.dp))
        Text(
            text = stringResource(R.string.quiz_results_title),
            style = MaterialTheme.typography.headlineSmall,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "${(fraction * 100).roundToInt()}%",
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = stringResource(R.string.quiz_results_score, score, total),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onRetryQuiz,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
        ) {
            Text(stringResource(R.string.quiz_retry))
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = onNewSet,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
        ) {
            Text(stringResource(R.string.quiz_new_set))
        }
    }
}

/** Flashcards with a 3D flip animation and previous/next navigation. */
@Composable
private fun FlashcardContent(
    state: QuizUiState,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onNewSet: () -> Unit,
) {
    var flipped by remember(state.currentIndex) { mutableStateOf(false) }
    val rotation by animateFloatAsState(
        targetValue = if (flipped) 180f else 0f,
        animationSpec = tween(durationMillis = 420),
        label = "flashcardFlip",
    )
    val card = state.currentFlashcard
    if (card == null) {
        EmptyFlashcards(onNewSet)
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(
                    R.string.quiz_flashcard_counter,
                    state.currentIndex + 1,
                    state.flashcards.size,
                ),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = onNewSet) {
                Text(stringResource(R.string.quiz_new_set))
            }
        }

        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { (state.currentIndex + 1f) / state.flashcards.size },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape),
        )

        Spacer(Modifier.height(20.dp))

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .graphicsLayer {
                    rotationY = rotation
                    cameraDistance = 12f * density
                }
                .clickable { flipped = !flipped },
            shape = MaterialTheme.shapes.large,
            color = if (flipped) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surface
            },
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 2.dp,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier
                        .graphicsLayer { rotationY = if (flipped) 180f else 0f }
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = stringResource(
                            if (flipped) R.string.quiz_answer_label
                            else R.string.quiz_flashcard_tap
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = if (flipped) card.back else card.front,
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedButton(
                onClick = onPrevious,
                enabled = state.currentIndex > 0,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.quiz_flashcard_previous))
            }
            Button(
                onClick = onNext,
                enabled = state.currentIndex < state.flashcards.lastIndex,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp),
            ) {
                Text(stringResource(R.string.quiz_flashcard_next))
                Spacer(Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun EmptyFlashcards(onNewSet: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(stringResource(R.string.quiz_generation_failed))
        Spacer(Modifier.height(12.dp))
        Button(onClick = onNewSet) { Text(stringResource(R.string.quiz_new_set)) }
    }
}
