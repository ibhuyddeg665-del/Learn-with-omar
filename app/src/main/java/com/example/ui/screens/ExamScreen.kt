package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.ArabicPdfExporter
import com.example.data.local.ExamAttemptEntity
import com.example.data.model.AsyncUiState
import com.example.data.model.ExamBundle
import com.example.data.model.ExamQuestionType
import com.example.data.model.ExamResultSummary
import com.example.ui.components.EmptyBoardPlaceholder
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateCard
import com.example.ui.theme.ChalkAmber
import com.example.ui.theme.DeepTeal
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.SuccessGreen

@Composable
fun ExamScreen(
    activeLessonTopic: String?,
    examState: AsyncUiState<ExamBundle>,
    examAnswers: Map<Int, String>,
    examResultState: AsyncUiState<ExamResultSummary>,
    recentAttempts: List<ExamAttemptEntity>,
    onGenerateExam: (String?) -> Unit,
    onUpdateAnswer: (Int, String) -> Unit,
    onGradeExam: () -> Unit,
    onSpeakText: (String) -> Unit,
) {
    val context = LocalContext.current
    var customTopic by remember(activeLessonTopic) { mutableStateOf(activeLessonTopic.orEmpty()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Generator Card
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
                        text = "امتحانات ذكية وتصدير PDF عربي",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = "أسئلة اختياري وصح وغلط ومقالي مع تصحيح فوري وشرح الأخطاء وملف PDF جاهز للطباعة.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = customTopic,
                        onValueChange = { customTopic = it },
                        placeholder = { Text("اكتب موضوع الامتحان...") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("exam_topic_input"),
                    )
                    Button(
                        onClick = { onGenerateExam(customTopic) },
                        enabled = customTopic.isNotBlank() && examState !is AsyncUiState.Loading,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("generate_exam_button"),
                    ) {
                        Icon(Icons.Filled.Quiz, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("توليد امتحان جديد")
                    }
                }
            }
        }

        when (examState) {
            is AsyncUiState.Idle -> item {
                EmptyBoardPlaceholder(
                    title = "جاهز تختبر نفسك؟",
                    subtitle = "اكتب اسم الدرس واضغط «توليد امتحان جديد» لتحصل على امتحان متنوع قابل للتصحيح والطباعة.",
                )
            }
            is AsyncUiState.Loading -> item {
                LoadingStateCard("سبورتي يكتب أسئلة الامتحان...")
            }
            is AsyncUiState.Error -> item {
                ErrorStateCard(examState.message) { onGenerateExam(customTopic) }
            }
            is AsyncUiState.Success -> {
                val exam = examState.data
                val resultSummary = (examResultState as? AsyncUiState.Success)?.data

                // Export / Print RTL PDF bar
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    val pdf = ArabicPdfExporter.generateExamPdf(context, exam, includeAnswerKey = true)
                                    ArabicPdfExporter.sharePdf(context, pdf)
                                }.onFailure {
                                    Toast.makeText(context, "تعذر تصدير ملف PDF: ${it.message}", Toast.LENGTH_SHORT).show()
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("export_pdf_button"),
                        ) {
                            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = ErrorCoral)
                            Spacer(Modifier.width(6.dp))
                            Text("تصدير PDF")
                        }
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    val pdf = ArabicPdfExporter.generateExamPdf(context, exam, includeAnswerKey = true)
                                    ArabicPdfExporter.printPdf(context, pdf, "امتحان_${exam.topic}")
                                }.onFailure {
                                    Toast.makeText(context, "تعذر فتح الطباعة: ${it.message}", Toast.LENGTH_SHORT).show()
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("print_pdf_button"),
                        ) {
                            Icon(Icons.Filled.Print, contentDescription = null, tint = DeepTeal)
                            Spacer(Modifier.width(6.dp))
                            Text("طباعة")
                        }
                    }
                }

                // Result Banner when graded
                if (resultSummary != null) {
                    item {
                        val ratio = if (resultSummary.maxScore > 0) resultSummary.totalScore.toFloat() / resultSummary.maxScore else 0f
                        val bannerColor = if (ratio >= 0.6f) SuccessGreen else ChalkAmber
                        Surface(
                            color = bannerColor.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.5.dp, bannerColor.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = bannerColor, modifier = Modifier.size(34.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text("نتيجتك: ${resultSummary.totalScore} / ${resultSummary.maxScore}", style = MaterialTheme.typography.titleLarge, color = bannerColor)
                                        Text(
                                            text = if (ratio >= 0.85f) "ممتاز يا بطل!" else if (ratio >= 0.6f) "شغل رائع، راجع الملاحظات تحت." else "بداية حلوة! راجع الشرح وجرب تاني.",
                                            style = MaterialTheme.typography.bodyMedium,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Questions list
                itemsIndexed(exam.questions, key = { _, q -> q.id }) { idx, q ->
                    val currentAns = examAnswers[q.id].orEmpty()
                    val feedback = resultSummary?.feedbackById?.get(q.id)

                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(8.dp),
                                ) {
                                    Text(
                                        text = "${q.type.labelAr} • ${q.points} د",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = DeepTeal,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                                IconButton(onClick = { onSpeakText(q.question) }) {
                                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "اقرأ السؤال", tint = DeepTeal)
                                }
                            }

                            Text(
                                text = "${idx + 1}. ${q.question}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )

                            if (q.type == ExamQuestionType.ESSAY) {
                                OutlinedTextField(
                                    value = currentAns,
                                    onValueChange = { onUpdateAnswer(q.id, it) },
                                    placeholder = { Text("اكتب إجابتك المقالية هنا...") },
                                    minLines = 3,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            } else {
                                q.options.forEach { option ->
                                    val selected = currentAns == option
                                    Surface(
                                        onClick = { onUpdateAnswer(q.id, option) },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) DeepTeal else MaterialTheme.colorScheme.outline,
                                        ),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            RadioButton(selected = selected, onClick = { onUpdateAnswer(q.id, option) })
                                            Spacer(Modifier.width(6.dp))
                                            Text(option, style = MaterialTheme.typography.bodyLarge)
                                        }
                                    }
                                }
                            }

                            if (feedback != null) {
                                val fColor = if (feedback.isCorrect) SuccessGreen else ErrorCoral
                                Surface(
                                    color = fColor.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = "${feedback.earnedPoints} / ${feedback.maxPoints} درجة",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = fColor,
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(text = feedback.feedback, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        }
                    }
                }

                // Grade / Loading grading action
                item {
                    if (examResultState is AsyncUiState.Loading) {
                        LoadingStateCard("سبورتي بيصحح الامتحان والسؤال المقالي...")
                    } else {
                        if (examResultState is AsyncUiState.Error) {
                            ErrorStateCard(examResultState.message) { onGradeExam() }
                        }
                        Button(
                            onClick = onGradeExam,
                            colors = ButtonDefaults.buttonColors(containerColor = ChalkAmber),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("grade_exam_button"),
                        ) {
                            Icon(Icons.Filled.FactCheck, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("تصحيح الامتحان وعرض الشرح")
                        }
                    }
                }
            }
        }

        // Recent Exam Attempts from Room
        if (recentAttempts.isNotEmpty()) {
            item {
                Spacer(Modifier.height(8.dp))
                Text("نتائجك السابقة", style = MaterialTheme.typography.titleMedium)
            }
            items(recentAttempts.take(5)) { attempt ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(attempt.topic, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Text(
                            text = "${attempt.score} / ${attempt.maxScore}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = DeepTeal,
                        )
                    }
                }
            }
        }
    }
}
