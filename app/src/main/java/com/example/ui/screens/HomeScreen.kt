package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material.icons.filled.TextSnippet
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.SavedLessonEntity
import com.example.data.model.GradeLevel
import com.example.data.model.Subject
import com.example.ui.components.subjectIcon
import com.example.ui.theme.ChalkAmber
import com.example.ui.theme.DeepTeal
import com.example.ui.theme.GlacialIceDeep

@Composable
fun HomeScreen(
    selectedGrade: GradeLevel,
    selectedSubject: Subject,
    savedLessons: List<SavedLessonEntity>,
    darkThemeEnabled: Boolean,
    onToggleDarkTheme: () -> Unit,
    onSelectGrade: (GradeLevel) -> Unit,
    onSelectSubject: (Subject) -> Unit,
    onStartLesson: (topic: String, extraText: String) -> Unit,
    onQuickSummary: (text: String) -> Unit,
    onAskByVoice: () -> Unit,
    onOpenSavedLesson: (SavedLessonEntity) -> Unit,
    onDeleteLesson: (Long) -> Unit,
    onOpenTimer: () -> Unit,
) {
    var topicInput by remember { mutableStateOf("") }
    var extraTextInput by remember { mutableStateOf("") }
    var showPasteBox by remember { mutableStateOf(false) }

    val quickSuggestions = listOf(
        "نظرية فيثاغورس" to Subject.MATH,
        "البناء الضوئي" to Subject.BIOLOGY,
        "قوانين نيوتن للحركة" to Subject.SCIENCE,
        "الفاعل والمفعول به" to Subject.ARABIC,
        "حضارة مصر القديمة" to Subject.HISTORY,
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Branded top greeting bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = DeepTeal,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = "شعار سبورتي",
                                tint = ChalkAmber,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "سبورتي",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "مدرسك الذكي خطوة بخطوة",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleDarkTheme,
                        modifier = Modifier.testTag("toggle_theme_button"),
                    ) {
                        Icon(
                            imageVector = if (darkThemeEnabled) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                            contentDescription = "تبديل المظهر",
                        )
                    }
                    IconButton(
                        onClick = onAskByVoice,
                        modifier = Modifier.testTag("home_voice_icon_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Mic,
                            contentDescription = "اسأل بصوتك",
                            tint = DeepTeal,
                        )
                    }
                }
            }
        }

        // Hero visual card with negative space on the right for Arabic text
        item {
            val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_hero_saboorty) else null
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 8.5f)
                    .clip(RoundedCornerShape(24.dp)),
            ) {
                AsyncImage(
                    model = R.drawable.img_hero_saboorty,
                    contentDescription = "لوحة سبورتي التعليمية",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    DeepTeal.copy(alpha = 0.72f),
                                    DeepTeal.copy(alpha = 0.90f),
                                )
                            )
                        ),
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .fillMaxWidth(0.56f)
                        .padding(start = 18.dp, end = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "افهم أي درس\nعلى السبورة",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                    Text(
                        text = "شرح بالرسم والصوت + أمثلة + امتحان PDF + لعبة",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.92f),
                    )
                }
            }
        }

        // Main Lesson Launcher Card
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "عايز تذاكر إيه النهاردة؟",
                        style = MaterialTheme.typography.titleLarge,
                    )

                    // Grade Level selector
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(GradeLevel.entries) { grade ->
                            FilterChip(
                                selected = grade == selectedGrade,
                                onClick = { onSelectGrade(grade) },
                                label = { Text(grade.labelAr) },
                                modifier = Modifier.testTag("grade_${grade.name.lowercase()}"),
                            )
                        }
                    }

                    // Subject selector
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(Subject.entries) { subject ->
                            FilterChip(
                                selected = subject == selectedSubject,
                                onClick = { onSelectSubject(subject) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = subjectIcon(subject),
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                label = { Text(subject.labelAr) },
                                modifier = Modifier.testTag("subject_${subject.name.lowercase()}"),
                            )
                        }
                    }

                    OutlinedTextField(
                        value = topicInput,
                        onValueChange = { topicInput = it },
                        placeholder = { Text("مثال: المعادلات التربيعية، الجهاز الدوري...") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("topic_input"),
                    )

                    TextButton(
                        onClick = { showPasteBox = !showPasteBox },
                        modifier = Modifier.align(Alignment.Start),
                    ) {
                        Icon(Icons.Filled.TextSnippet, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (showPasteBox) "إخفاء نص الدرس الملصوق" else "الصق نص الدرس لتلخيصه أو شرحه")
                    }

                    AnimatedVisibility(visible = showPasteBox) {
                        OutlinedTextField(
                            value = extraTextInput,
                            onValueChange = { extraTextInput = it },
                            placeholder = { Text("الصق هنا فقرة من الكتاب أو المذكرة...") },
                            minLines = 3,
                            maxLines = 6,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("paste_text_input"),
                        )
                    }

                    Button(
                        onClick = {
                            val effectiveTopic = topicInput.trim().ifBlank {
                                if (extraTextInput.isNotBlank()) "شرح النص المرفق" else ""
                            }
                            if (effectiveTopic.isNotBlank()) {
                                onStartLesson(effectiveTopic, extraTextInput.trim())
                            }
                        },
                        enabled = topicInput.isNotBlank() || extraTextInput.isNotBlank(),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("start_lesson_button"),
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("اشرح لي على السبورة", style = MaterialTheme.typography.labelLarge)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                val text = extraTextInput.trim().ifBlank { topicInput.trim() }
                                if (text.isNotBlank()) onQuickSummary(text)
                            },
                            enabled = topicInput.isNotBlank() || extraTextInput.isNotBlank(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("quick_summary_button"),
                        ) {
                            Icon(Icons.Filled.Summarize, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("ملخص سريع")
                        }
                        Button(
                            onClick = onAskByVoice,
                            colors = ButtonDefaults.buttonColors(containerColor = ChalkAmber),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("ask_voice_button"),
                        ) {
                            Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("اسأل بصوتك")
                        }
                    }
                }
            }
        }

        // Quick suggested lessons strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "أفكار سريعة للبدء",
                    style = MaterialTheme.typography.titleMedium,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(quickSuggestions) { (title, subject) ->
                        Surface(
                            onClick = {
                                onSelectSubject(subject)
                                topicInput = title
                                onStartLesson(title, "")
                            },
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = subjectIcon(subject),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Melting Ice Cube Timer shortcut banner
        item {
            Surface(
                onClick = onOpenTimer,
                shape = RoundedCornerShape(20.dp),
                color = GlacialIceDeep.copy(alpha = 0.14f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_timer_banner"),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(GlacialIceDeep),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.AcUnit, contentDescription = null, tint = Color.White)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "مؤقت مكعب الثلج",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )
                            Text(
                                text = "ركز في مذاكرتك وشاهد المكعب يسيح مع تنبيه للراحة",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        // Saved lessons history
        if (savedLessons.isNotEmpty()) {
            item {
                Text(
                    text = "دروسك المحفوظة",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            items(savedLessons, key = { it.id }) { entity ->
                val subj = Subject.entries.firstOrNull { it.name == entity.subjectName } ?: Subject.MATH
                val grade = GradeLevel.entries.firstOrNull { it.name == entity.gradeName } ?: GradeLevel.PREPARATORY
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenSavedLesson(entity) },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(subjectIcon(subj), contentDescription = null, tint = DeepTeal)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entity.topic,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${subj.labelAr} • ${grade.labelAr}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { onDeleteLesson(entity.id) }) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "حذف الدرس",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}
