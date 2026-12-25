package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.QuizScoreEntity
import com.example.data.model.AsyncUiState
import com.example.data.model.QuizQuestion
import com.example.ui.components.EmptyBoardPlaceholder
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateCard
import com.example.ui.theme.ChalkAmber
import com.example.ui.theme.DeepTeal
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SuccessGreen
import kotlinx.coroutines.delay

@Composable
fun QuizGameScreen(
    activeLessonTopic: String?,
    quizState: AsyncUiState<List<QuizQuestion>>,
    topScores: List<QuizScoreEntity>,
    onGenerateQuiz: (String?) -> Unit,
    onSaveScore: (topic: String, score: Int, levelReached: Int) -> Unit,
    onSpeakText: (String) -> Unit,
) {
    var topicInput by remember(activeLessonTopic) { mutableStateOf(activeLessonTopic.orEmpty()) }

    // Active game runtime state
    var gameKey by remember { mutableIntStateOf(0) }
    var currentIndex by remember(quizState, gameKey) { mutableIntStateOf(0) }
    var lives by remember(quizState, gameKey) { mutableIntStateOf(3) }
    var score by remember(quizState, gameKey) { mutableIntStateOf(0) }
    var streak by remember(quizState, gameKey) { mutableIntStateOf(0) }
    var selectedOption by remember(quizState, gameKey, currentIndex) { mutableStateOf<Int?>(null) }
    var isFinished by remember(quizState, gameKey) { mutableStateOf(false) }

    val questions = (quizState as? AsyncUiState.Success)?.data.orEmpty()
    val currentQ = questions.getOrNull(currentIndex)
    var remainingSecs by remember(currentQ, gameKey) { mutableIntStateOf(currentQ?.timeLimitSeconds ?: 20) }

    // Per-question countdown timer
    LaunchedEffect(currentQ, selectedOption, isFinished, gameKey) {
        if (currentQ == null || selectedOption != null || isFinished) return@LaunchedEffect
        remainingSecs = currentQ.timeLimitSeconds
        while (remainingSecs > 0) {
            delay(1000L)
            remainingSecs--
        }
        // Time ran out -> mark wrong (-1) and lose 1 life
        selectedOption = -1
        streak = 0
        lives = (lives - 1).coerceAtLeast(0)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Launcher card when idle or user wants a new topic
        if (quizState !is AsyncUiState.Success || isFinished) {
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("لعبة التحدي السريع", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "نقاط، مستويات، 3 محاولات، ووقت محدد لكل سؤال من نفس درسك!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedTextField(
                            value = topicInput,
                            onValueChange = { topicInput = it },
                            placeholder = { Text("اكتب اسم الدرس للعبة...") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quiz_topic_input"),
                        )
                        Button(
                            onClick = {
                                gameKey++
                                onGenerateQuiz(topicInput)
                            },
                            enabled = topicInput.isNotBlank() && quizState !is AsyncUiState.Loading,
                            colors = ButtonDefaults.buttonColors(containerColor = ChalkAmber),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("start_quiz_game_button"),
                        ) {
                            Icon(Icons.Filled.SportsEsports, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("ابدأ التحدي")
                        }
                    }
                }
            }
        }

        when (quizState) {
            is AsyncUiState.Idle -> item {
                EmptyBoardPlaceholder(
                    title = "هل أنت مستعد للعب؟",
                    subtitle = "تحدى نفسك في 3 مستويات متدرجة واجمع أكبر عدد من النقاط قبل ما تخلص المحاولات!",
                )
            }
            is AsyncUiState.Loading -> item {
                LoadingStateCard("جاري تحضير أسئلة اللعبة والمستويات...")
            }
            is AsyncUiState.Error -> item {
                ErrorStateCard(quizState.message) { onGenerateQuiz(topicInput) }
            }
            is AsyncUiState.Success -> {
                if (isFinished) {
                    item {
                        val maxLevel = questions.getOrNull(currentIndex)?.level ?: 1
                        Surface(
                            color = DeepTeal.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.EmojiEvents,
                                    contentDescription = null,
                                    tint = ChalkAmber,
                                    modifier = Modifier.size(56.dp),
                                )
                                Text(
                                    text = if (lives > 0) "بطل! أنهيت التحدي!" else "انتهت المحاولات!",
                                    style = MaterialTheme.typography.headlineMedium,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = "$score نقطة",
                                    style = MaterialTheme.typography.displayLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = DeepTeal,
                                )
                                Text("وصلت للمستوى $maxLevel", style = MaterialTheme.typography.titleMedium)
                                Button(
                                    onClick = { gameKey++ },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Icon(Icons.Filled.Replay, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("العب نفس الأسئلة تاني")
                                }
                            }
                        }
                    }
                } else if (currentQ != null) {
                    // HUD: Lives, Level, Points, Streak, Timer Ring
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    repeat(3) { i ->
                                        Icon(
                                            imageVector = if (i < lives) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                            contentDescription = "محاولة",
                                            tint = if (i < lives) ErrorCoral else MaterialTheme.colorScheme.outline,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    Text(
                                        text = "مستوى ${currentQ.level}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = DeepTeal,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (streak >= 2) {
                                        Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = ChalkAmber, modifier = Modifier.size(18.dp))
                                    }
                                    Text(
                                        text = "$score ن",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = JetBrainsMonoFontFamily,
                                        ),
                                        color = DeepTeal,
                                    )
                                }
                                Box(contentAlignment = Alignment.Center) {
                                    val progress = (remainingSecs.toFloat() / currentQ.timeLimitSeconds.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    CircularProgressIndicator(
                                        progress = { progress },
                                        color = if (remainingSecs <= 5) ErrorCoral else ChalkAmber,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.size(40.dp),
                                        strokeWidth = 4.dp,
                                    )
                                    Text(
                                        text = "$remainingSecs",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                    )
                                }
                            }
                        }
                    }

                    // Active question card
                    item {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "سؤال ${currentIndex + 1} من ${questions.size}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    IconButton(onClick = { onSpeakText(currentQ.question) }) {
                                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "اقرأ السؤال", tint = DeepTeal)
                                    }
                                }
                                Text(
                                    text = currentQ.question,
                                    style = MaterialTheme.typography.titleLarge,
                                )

                                currentQ.options.forEachIndexed { idx, opt ->
                                    val answered = selectedOption != null
                                    val isCorrect = idx == currentQ.correctIndex
                                    val isPicked = idx == selectedOption
                                    val bgColor = when {
                                        !answered -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                        isCorrect -> SuccessGreen.copy(alpha = 0.18f)
                                        isPicked -> ErrorCoral.copy(alpha = 0.18f)
                                        else -> Color.Transparent
                                    }
                                    val borderColor = when {
                                        !answered -> MaterialTheme.colorScheme.outline
                                        isCorrect -> SuccessGreen
                                        isPicked -> ErrorCoral
                                        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                    }

                                    Surface(
                                        onClick = {
                                            if (selectedOption == null) {
                                                selectedOption = idx
                                                if (idx == currentQ.correctIndex) {
                                                    streak++
                                                    score += QuizScorer.pointsForAnswer(
                                                        level = currentQ.level,
                                                        remainingSeconds = remainingSecs,
                                                        streak = streak,
                                                    )
                                                } else {
                                                    streak = 0
                                                    lives = (lives - 1).coerceAtLeast(0)
                                                }
                                            }
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        color = bgColor,
                                        border = BorderStroke(1.5.dp, borderColor),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("quiz_option_$idx"),
                                    ) {
                                        Text(
                                            text = opt,
                                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                        )
                                    }
                                }

                                AnimatedVisibility(visible = selectedOption != null) {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        val wasRight = selectedOption == currentQ.correctIndex
                                        Surface(
                                            color = (if (wasRight) SuccessGreen else ErrorCoral).copy(alpha = 0.12f),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Text(
                                                text = if (selectedOption == -1) "خلص الوقت! ${currentQ.explanation}"
                                                else if (wasRight) "برافو! ${currentQ.explanation}"
                                                else "مش دي — ${currentQ.explanation}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                modifier = Modifier.padding(12.dp),
                                            )
                                        }
                                        Button(
                                            onClick = {
                                                if (lives <= 0 || currentIndex >= questions.lastIndex) {
                                                    isFinished = true
                                                    onSaveScore(topicInput.ifBlank { "لعبة سبورتي" }, score, currentQ.level)
                                                } else {
                                                    currentIndex++
                                                }
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("quiz_next_button"),
                                        ) {
                                            Text(
                                                if (lives <= 0 || currentIndex >= questions.lastIndex) "عرض النتيجة" else "السؤال التالي"
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // High Scores
        if (topScores.isNotEmpty()) {
            item {
                Spacer(Modifier.height(6.dp))
                Text("أعلى النقاط", style = MaterialTheme.typography.titleMedium)
            }
            items(topScores.take(5)) { entry ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(entry.topic, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Text(
                            text = "${entry.score} نقطة • م${entry.levelReached}",
                            style = MaterialTheme.typography.labelLarge,
                            color = ChalkAmber,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Pure game scoring calculator extracted cleanly for unit testing.
 */
object QuizScorer {
    fun pointsForAnswer(level: Int, remainingSeconds: Int, streak: Int): Int {
        val base = level.coerceIn(1, 3) * 10
        val speedBonus = remainingSeconds.coerceIn(0, 30) / 2
        val streakBonus = ((streak - 1).coerceAtLeast(0) * 5).coerceAtMost(20)
        return base + speedBonus + streakBonus
    }
}
