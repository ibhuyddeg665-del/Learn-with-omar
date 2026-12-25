package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NavigateBefore
import androidx.compose.material.icons.filled.NavigateNext
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.AsyncUiState
import com.example.data.model.ExampleDifficulty
import com.example.data.model.LessonSummary
import com.example.data.model.LicensedImage
import com.example.data.model.SaboortyLesson
import com.example.data.model.WorkedExample
import com.example.ui.components.EmptyBoardPlaceholder
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.InteractiveWhiteboardCard
import com.example.ui.components.LoadingStateCard
import com.example.ui.theme.ChalkAmber
import com.example.ui.theme.DeepTeal
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.SuccessGreen

@Composable
fun LessonWorkspaceScreen(
    lessonState: AsyncUiState<SaboortyLesson>,
    imagesState: AsyncUiState<List<LicensedImage>>,
    customSummaryState: AsyncUiState<LessonSummary>,
    currentStepIndex: Int,
    isBoardPlaying: Boolean,
    isMuted: Boolean,
    speechRate: Float,
    dialectLabel: String,
    initialSubTab: Int = 0,
    onPlay: () -> Unit,
    onPause: () -> Unit,
    onReplay: () -> Unit,
    onGoToStep: (Int) -> Unit,
    onSpeakText: (String) -> Unit,
    onToggleMute: () -> Unit,
    onInterruptVoice: () -> Unit,
    onSummarizeText: (String) -> Unit,
    onGoHome: () -> Unit,
    onStartExamFromLesson: () -> Unit,
    onStartGameFromLesson: () -> Unit,
    onRetryLesson: () -> Unit,
) {
    var selectedTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab) }
    val tabs = listOf("السبورة", "أمثلة", "صور موثقة", "الملخص")

    Column(modifier = Modifier.fillMaxSize()) {
        SecondaryTabRow(selectedTabIndex = selectedTab) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(title, style = MaterialTheme.typography.labelLarge) },
                    modifier = Modifier.testTag("lesson_tab_$idx"),
                )
            }
        }

        // If user came straight to Summary tab with a custom summary (no full lesson required)
        if (selectedTab == 3 && lessonState is AsyncUiState.Idle) {
            SummaryTabContent(
                lessonSummary = null,
                customSummaryState = customSummaryState,
                onSpeakText = onSpeakText,
                onSummarizeText = onSummarizeText,
            )
            return@Column
        }

        when (lessonState) {
            is AsyncUiState.Idle -> {
                EmptyBoardPlaceholder(
                    title = "السبورة مستنية درسك",
                    subtitle = "اكتب اسم الدرس من الصفحة الرئيسية عشان سبورتي يبدأ يشرح بالرسم والصوت.",
                    ctaLabel = "اختر درساً الآن",
                    onCtaClick = onGoHome,
                )
            }
            is AsyncUiState.Loading -> {
                Box(modifier = Modifier.padding(16.dp)) {
                    LoadingStateCard(
                        title = "سبورتي بيجهز السبورة...",
                        subtitle = "بنرسم الخطوات ونكتب الأمثلة المتدرجة والملخص.",
                    )
                }
            }
            is AsyncUiState.Error -> {
                Box(modifier = Modifier.padding(16.dp)) {
                    ErrorStateCard(message = lessonState.message, onRetry = onRetryLesson)
                }
            }
            is AsyncUiState.Success -> {
                val lesson = lessonState.data
                when (selectedTab) {
                    0 -> WhiteboardTabContent(
                        lesson = lesson,
                        currentStepIndex = currentStepIndex,
                        isPlaying = isBoardPlaying,
                        isMuted = isMuted,
                        speechRate = speechRate,
                        dialectLabel = dialectLabel,
                        onPlay = onPlay,
                        onPause = onPause,
                        onReplay = onReplay,
                        onGoToStep = onGoToStep,
                        onToggleMute = onToggleMute,
                        onInterruptVoice = onInterruptVoice,
                        onStartExam = onStartExamFromLesson,
                        onStartGame = onStartGameFromLesson,
                    )
                    1 -> ExamplesTabContent(
                        examples = lesson.examples,
                        onSpeakText = onSpeakText,
                    )
                    2 -> LicensedImagesTabContent(imagesState = imagesState)
                    3 -> SummaryTabContent(
                        lessonSummary = lesson.summary,
                        customSummaryState = customSummaryState,
                        onSpeakText = onSpeakText,
                        onSummarizeText = onSummarizeText,
                    )
                }
            }
        }
    }
}

@Composable
private fun WhiteboardTabContent(
    lesson: SaboortyLesson,
    currentStepIndex: Int,
    isPlaying: Boolean,
    isMuted: Boolean,
    speechRate: Float,
    dialectLabel: String,
    onPlay: () -> Unit,
    onPause: () -> Unit,
    onReplay: () -> Unit,
    onGoToStep: (Int) -> Unit,
    onToggleMute: () -> Unit,
    onInterruptVoice: () -> Unit,
    onStartExam: () -> Unit,
    onStartGame: () -> Unit,
) {
    val safeIndex = currentStepIndex.coerceIn(0, (lesson.steps.size - 1).coerceAtLeast(0))
    val step = lesson.steps.getOrNull(safeIndex) ?: return

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Lesson title & voice status chips
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = lesson.topic,
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = "${lesson.subject.labelAr} • ${lesson.gradeLevel.labelAr} • $dialectLabel (${speechRate}x)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onToggleMute,
                    modifier = Modifier.testTag("board_mute_button"),
                ) {
                    Icon(
                        imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = if (isMuted) "تشغيل الصوت" else "كتم الصوت",
                        tint = if (isMuted) ErrorCoral else DeepTeal,
                    )
                }
            }
        }

        // Step selector chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(lesson.steps) { idx, s ->
                    FilterChip(
                        selected = idx == safeIndex,
                        onClick = { onGoToStep(idx) },
                        label = { Text("${idx + 1}. ${s.title.take(18)}") },
                    )
                }
            }
        }

        // Animated Whiteboard Canvas
        item {
            InteractiveWhiteboardCard(step = step, totalSteps = lesson.steps.size)
        }

        // Playback & interruption controls
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = { onGoToStep(safeIndex - 1) },
                            enabled = safeIndex > 0,
                        ) {
                            Icon(Icons.Filled.NavigateNext, contentDescription = "الخطوة السابقة")
                        }
                        Button(
                            onClick = { if (isPlaying) onPause() else onPlay() },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("board_play_pause_button"),
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = null,
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (isPlaying) "إيقاف" else "تشغيل الشرح")
                        }
                        IconButton(
                            onClick = onReplay,
                            modifier = Modifier.testTag("board_replay_button"),
                        ) {
                            Icon(Icons.Filled.Replay, contentDescription = "إعادة الشرح")
                        }
                        IconButton(
                            onClick = { onGoToStep(safeIndex + 1) },
                            enabled = safeIndex < lesson.steps.lastIndex,
                        ) {
                            Icon(Icons.Filled.NavigateBefore, contentDescription = "الخطوة التالية")
                        }
                    }

                    Button(
                        onClick = onInterruptVoice,
                        colors = ButtonDefaults.buttonColors(containerColor = ChalkAmber),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("board_interrupt_voice_button"),
                    ) {
                        Icon(Icons.Filled.Mic, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("قاطع المدرس واسأل بصوتك")
                    }
                }
            }
        }

        // Narration text card
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "كلام المدرس",
                        style = MaterialTheme.typography.labelLarge,
                        color = DeepTeal,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(text = step.narration, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        // Quick jump to Exam or Quiz Game from this exact lesson
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onStartExam,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Filled.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("امتحان الدرس")
                }
                OutlinedButton(
                    onClick = onStartGame,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Filled.SportsEsports, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("العب وتحدى")
                }
            }
        }
    }
}

@Composable
private fun ExamplesTabContent(
    examples: List<WorkedExample>,
    onSpeakText: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text(
                text = "أمثلة محلولة من السهل للصعب",
                style = MaterialTheme.typography.titleLarge,
            )
        }
        itemsIndexed(examples) { idx, ex ->
            var expanded by remember { mutableStateOf(idx == 0) }
            val badgeColor = when (ex.difficulty) {
                ExampleDifficulty.EASY -> SuccessGreen
                ExampleDifficulty.MEDIUM -> ChalkAmber
                ExampleDifficulty.HARD -> ErrorCoral
            }

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            color = badgeColor.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text(
                                text = "مثال ${ex.difficulty.labelAr}",
                                style = MaterialTheme.typography.labelLarge,
                                color = badgeColor,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            )
                        }
                        Row {
                            IconButton(
                                onClick = {
                                    onSpeakText("${ex.problem}. الحل: ${ex.solutionSteps.joinToString(". ")}. الإجابة النهائية: ${ex.finalAnswer}")
                                }
                            ) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "اقرأ المثال", tint = DeepTeal)
                            }
                            IconButton(onClick = { expanded = !expanded }) {
                                Icon(
                                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                    contentDescription = if (expanded) "إخفاء الحل" else "إظهار الحل",
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = ex.problem,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )

                    AnimatedVisibility(visible = expanded) {
                        Column(
                            modifier = Modifier.padding(top = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ex.solutionSteps.forEachIndexed { sIdx, stepText ->
                                Row(verticalAlignment = Alignment.Top) {
                                    Text(
                                        text = "${sIdx + 1})",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = DeepTeal,
                                        modifier = Modifier.padding(end = 8.dp),
                                    )
                                    Text(text = stepText, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                            Surface(
                                color = SuccessGreen.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "الإجابة النهائية: ${ex.finalAnswer}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = SuccessGreen,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LicensedImagesTabContent(imagesState: AsyncUiState<List<LicensedImage>>) {
    val context = LocalContext.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("صور توضيحية موثقة", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "جميع الصور من ويكيميديا كومنز برخص حرة (Creative Commons / Public Domain) مع ذكر المصدر والمؤلف.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        when (imagesState) {
            is AsyncUiState.Idle -> item {
                Text("ابدأ درساً لتحميل الصور التوضيحية المناسبة له.")
            }
            is AsyncUiState.Loading -> item {
                LoadingStateCard("جاري البحث عن صور تعليمية موثقة...")
            }
            is AsyncUiState.Error -> item {
                Text(imagesState.message, color = ErrorCoral)
            }
            is AsyncUiState.Success -> {
                if (imagesState.data.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "لم نجد صوراً مناسبة لهذا الموضوع حالياً على ويكيميديا كومنز — يمكنك الاعتماد على الرسوم التفاعلية على السبورة.",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    }
                } else {
                    items(imagesState.data) { img ->
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column {
                                AsyncImage(
                                    model = img.thumbnailUrl,
                                    contentDescription = img.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(16f / 10f)
                                        .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)),
                                )
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = img.title,
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    Text(
                                        text = "المصدر: ${img.sourceName} • الرخصة: ${img.license}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = DeepTeal,
                                    )
                                    Text(
                                        text = "المؤلف: ${img.author}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Row(
                                        modifier = Modifier
                                            .clickable {
                                                runCatching {
                                                    context.startActivity(
                                                        Intent(Intent.ACTION_VIEW, Uri.parse(img.sourceUrl))
                                                    )
                                                }
                                            }
                                            .padding(vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            Icons.Filled.OpenInNew,
                                            contentDescription = null,
                                            tint = ChalkAmber,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "عرض صفحة المصدر والرخصة",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = ChalkAmber,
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SummaryTabContent(
    lessonSummary: LessonSummary?,
    customSummaryState: AsyncUiState<LessonSummary>,
    onSpeakText: (String) -> Unit,
    onSummarizeText: (String) -> Unit,
) {
    var draft by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (lessonSummary != null) {
            item { SummaryCardView(summary = lessonSummary, badge = "ملخص الدرس الحالي", onSpeakText = onSpeakText) }
        }

        // Standalone summarizer for any pasted text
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
                    Text(
                        text = "لخّص أي نص أو درس خاص بك",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = { Text("الصق هنا أي نص تريد ملخصاً قصيراً وواضحاً له...") },
                        minLines = 4,
                        maxLines = 8,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("summary_custom_input"),
                    )
                    Button(
                        onClick = { onSummarizeText(draft) },
                        enabled = draft.isNotBlank() && customSummaryState !is AsyncUiState.Loading,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("summary_generate_button"),
                    ) {
                        Icon(Icons.Filled.Summarize, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("لخّص النص الآن")
                    }
                }
            }
        }

        when (customSummaryState) {
            is AsyncUiState.Idle -> Unit
            is AsyncUiState.Loading -> item { LoadingStateCard("جاري استخراج أهم النقاط...") }
            is AsyncUiState.Error -> item { ErrorStateCard(customSummaryState.message) { onSummarizeText(draft) } }
            is AsyncUiState.Success -> item {
                SummaryCardView(
                    summary = customSummaryState.data,
                    badge = "ملخص نصك",
                    onSpeakText = onSpeakText,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SummaryCardView(
    summary: LessonSummary,
    badge: String,
    onSpeakText: (String) -> Unit,
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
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
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelLarge,
                        color = DeepTeal,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                IconButton(
                    onClick = {
                        onSpeakText("${summary.headline}. ${summary.keyPoints.joinToString(". ")}. نصيحة: ${summary.quickTip}")
                    }
                ) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "اقرأ الملخص", tint = DeepTeal)
                }
            }
            Text(
                text = summary.headline,
                style = MaterialTheme.typography.titleLarge,
            )
            summary.keyPoints.forEach { point ->
                Row(verticalAlignment = Alignment.Top) {
                    Box(
                        modifier = Modifier
                            .padding(top = 8.dp, end = 8.dp)
                            .size(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(ChalkAmber),
                    )
                    Text(text = point, style = MaterialTheme.typography.bodyLarge)
                }
            }
            if (summary.keyTerms.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    summary.keyTerms.forEach { term ->
                        AssistChip(onClick = { onSpeakText(term) }, label = { Text(term) })
                    }
                }
            }
            if (summary.quickTip.isNotBlank()) {
                Surface(
                    color = ChalkAmber.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(Icons.Filled.Lightbulb, contentDescription = null, tint = ChalkAmber)
                        Spacer(Modifier.width(8.dp))
                        Text(text = summary.quickTip, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}
