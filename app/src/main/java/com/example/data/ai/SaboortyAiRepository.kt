package com.example.data.ai

import android.util.Log
import com.example.data.model.DrawElement
import com.example.data.model.DrawElementType
import com.example.data.model.ExamBundle
import com.example.data.model.ExamQuestion
import com.example.data.model.ExamQuestionFeedback
import com.example.data.model.ExamQuestionType
import com.example.data.model.ExampleDifficulty
import com.example.data.model.GradeLevel
import com.example.data.model.LessonSummary
import com.example.data.model.QuizQuestion
import com.example.data.model.SaboortyLesson
import com.example.data.model.Subject
import com.example.data.model.VoiceMessage
import com.example.data.model.WhiteboardStep
import com.example.data.model.WorkedExample
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "SaboortyAiRepo"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded",
)

/**
 * Firebase AI Logic repository for Saboorty.
 * Zero API keys live in client code or on GitHub; App Check attests every call.
 */
class SaboortyAiRepository {

    private val lessonSchema = Schema.obj(
        properties = mapOf(
            "imageQueries" to Schema.array(
                items = Schema.string(),
                description = "2 to 3 concise English search terms for Wikimedia Commons educational photos"
            ),
            "steps" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "stepNumber" to Schema.integer(),
                        "title" to Schema.string(),
                        "boardText" to Schema.string(description = "Short crisp Arabic text written on the whiteboard"),
                        "formula" to Schema.string(description = "Optional formula or short keyword highlight"),
                        "narration" to Schema.string(description = "Warm spoken explanation for TTS"),
                        "drawings" to Schema.array(
                            items = Schema.obj(
                                properties = mapOf(
                                    "type" to Schema.enumeration(
                                        values = listOf("LINE", "ARROW", "CIRCLE", "RECT", "TRIANGLE", "LABEL", "HIGHLIGHT", "AXIS")
                                    ),
                                    "x1" to Schema.double(description = "0 to 1000"),
                                    "y1" to Schema.double(description = "0 to 1000"),
                                    "x2" to Schema.double(description = "0 to 1000"),
                                    "y2" to Schema.double(description = "0 to 1000"),
                                    "text" to Schema.string(),
                                    "colorKey" to Schema.enumeration(values = listOf("teal", "amber", "coral", "ink", "green")),
                                ),
                                optionalProperties = listOf("x2", "y2", "text", "colorKey")
                            )
                        ),
                    ),
                    optionalProperties = listOf("formula", "drawings")
                )
            ),
            "examples" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "difficulty" to Schema.enumeration(values = listOf("EASY", "MEDIUM", "HARD")),
                        "problem" to Schema.string(),
                        "solutionSteps" to Schema.array(items = Schema.string()),
                        "finalAnswer" to Schema.string(),
                    )
                )
            ),
            "summary" to Schema.obj(
                properties = mapOf(
                    "headline" to Schema.string(),
                    "keyPoints" to Schema.array(items = Schema.string()),
                    "keyTerms" to Schema.array(items = Schema.string()),
                    "quickTip" to Schema.string(),
                )
            ),
        )
    )

    private val summarySchema = Schema.obj(
        properties = mapOf(
            "headline" to Schema.string(),
            "keyPoints" to Schema.array(items = Schema.string()),
            "keyTerms" to Schema.array(items = Schema.string()),
            "quickTip" to Schema.string(),
        )
    )

    private val examSchema = Schema.obj(
        properties = mapOf(
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "id" to Schema.integer(),
                        "type" to Schema.enumeration(values = listOf("MCQ", "TRUE_FALSE", "ESSAY")),
                        "question" to Schema.string(),
                        "options" to Schema.array(items = Schema.string()),
                        "correctAnswer" to Schema.string(),
                        "explanation" to Schema.string(),
                        "points" to Schema.integer(),
                    ),
                    optionalProperties = listOf("options")
                )
            )
        )
    )

    private val essayGradeSchema = Schema.obj(
        properties = mapOf(
            "results" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "questionId" to Schema.integer(),
                        "isCorrect" to Schema.boolean(),
                        "earnedPoints" to Schema.integer(),
                        "feedback" to Schema.string(),
                    )
                )
            )
        )
    )

    private val quizSchema = Schema.obj(
        properties = mapOf(
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "level" to Schema.integer(description = "1=easy, 2=medium, 3=hard"),
                        "question" to Schema.string(),
                        "options" to Schema.array(items = Schema.string(), description = "Exactly 4 Arabic options"),
                        "correctIndex" to Schema.integer(description = "0 to 3"),
                        "explanation" to Schema.string(),
                        "timeLimitSeconds" to Schema.integer(),
                    )
                )
            )
        )
    )

    private fun jsonModel(modelName: String, level: ThinkingLevel, schema: Schema, maxTokens: Int): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = maxTokens
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val primaryLessonModel by lazy { jsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, lessonSchema, 8192) }
    private val fallbackLessonModel by lazy { jsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, lessonSchema, 8192) }

    private val primarySummaryModel by lazy { jsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, summarySchema, 4096) }
    private val fallbackSummaryModel by lazy { jsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, summarySchema, 4096) }

    private val primaryExamModel by lazy { jsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, examSchema, 6144) }
    private val fallbackExamModel by lazy { jsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, examSchema, 6144) }

    private val primaryGradeModel by lazy { jsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, essayGradeSchema, 4096) }
    private val fallbackGradeModel by lazy { jsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, essayGradeSchema, 4096) }

    private val primaryQuizModel by lazy { jsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, quizSchema, 6144) }
    private val fallbackQuizModel by lazy { jsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, quizSchema, 6144) }

    private fun chatModel(modelName: String, level: ThinkingLevel, egyptian: Boolean): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content {
                text(
                    if (egyptian) {
                        "أنت \"سبورتي\" مدرس ذكاء اصطناعي مصري ودود وذكي لكل المواد والمراحل الدراسية. " +
                            "اشرح بالعربية باللهجة المصرية البسيطة الواضحة، شجع الطالب، وخلي إجابتك مختصرة ومناسبة للقراءة بالصوت (2 إلى 4 جمل مركزة إلا لو طلب تفاصيل)."
                    } else {
                        "أنت \"سبورتي\" معلم ذكاء اصطناعي ودود لجميع المواد والمراحل الدراسية. " +
                            "أجب بالعربية الفصحى السهلة الواضحة بإيجاز مناسب للقراءة الصوتية."
                    }
                )
            },
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val primaryVoiceEgy by lazy { chatModel(PRIMARY_MODEL, ThinkingLevel.LOW, true) }
    private val fallbackVoiceEgy by lazy { chatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, true) }
    private val primaryVoiceMsa by lazy { chatModel(PRIMARY_MODEL, ThinkingLevel.LOW, false) }
    private val fallbackVoiceMsa by lazy { chatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, false) }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary timed out; switching to fallback", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary transient failure; switching to fallback", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private suspend fun streamJson(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        prompt: String,
    ): String = runWithFallback(primary, fallback) { model ->
        val buffer = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            buffer.append(chunk.text.orEmpty())
        }
        buffer.toString()
    }

    suspend fun generateLesson(
        topic: String,
        grade: GradeLevel,
        subject: Subject,
        egyptianDialect: Boolean,
        extraText: String = "",
    ): SaboortyLesson {
        val styleRule = if (egyptianDialect) {
            "اكتب حقل narration باللهجة المصرية التعليمية المحببة والواضحة، واكتب boardText وعناوين الخطوات بعربية مبسطة واضحة."
        } else {
            "اكتب الشرح كله باللغة العربية الفصحى السهلة الواضحة."
        }
        val sourceBlock = if (extraText.isNotBlank()) "\nاعتمد أيضاً على هذا النص من الطالب:\n${extraText.take(2500)}" else ""
        val prompt = """
            أنت المعلم الذكي "سبورتي". اصنع درساً كاملاً ومنظماً عن: "$topic"
            المادة: ${subject.labelAr}
            المرحلة: ${grade.labelAr}
            $styleRule
            المطلوب بدقة:
            - imageQueries: من 2 إلى 3 عبارات بحث إنجليزية دقيقة لصور علمية/تعليمية على ويكيميديا كومنز.
            - steps: 5 خطوات متدرجة على السبورة البيضاء. لكل خطوة أضف drawings مناسبة على إحداثيات 0..1000 (ارسم أشكالاً حقيقية: مثلث، دائرة، أسهم، محاور، مربعات توضيحية، ونصوص قصيرة) بحيث تكون واضحة ومتباعدة ولا تتداخل.
            - examples: 3 أمثلة محلولة متدرجة بالترتيب: EASY ثم MEDIUM ثم HARD مع خطوات الحل والإجابة النهائية.
            - summary: ملخص قصير مركز (عنوان، 4 إلى 5 نقاط، 3 إلى 5 مصطلحات مهمة، نصيحة ذهبية للمذاكرة).$sourceBlock
        """.trimIndent()

        val raw = streamJson(primaryLessonModel, fallbackLessonModel, prompt)
        return LessonJsonParser.parseLesson(raw, topic, grade, subject)
    }

    suspend fun summarizeText(
        text: String,
        grade: GradeLevel,
        egyptianDialect: Boolean,
    ): LessonSummary {
        val dialect = if (egyptianDialect) "بأسلوب مصري بسيط في النصيحة الذهبية وعربية واضحة في النقاط" else "بالعربية الفصحى السهلة"
        val prompt = """
            لخص النص التالي لطالب في المرحلة (${grade.labelAr}) $dialect:
            "${text.take(4000)}"
            أخرج: headline، keyPoints (4-6 نقاط قصيرة)، keyTerms (3-5 مصطلحات)، quickTip.
        """.trimIndent()
        val raw = streamJson(primarySummaryModel, fallbackSummaryModel, prompt)
        return LessonJsonParser.parseSummary(raw)
    }

    suspend fun generateExam(
        topic: String,
        grade: GradeLevel,
        subject: Subject,
        lessonContext: String,
    ): ExamBundle {
        val prompt = """
            اصنع امتحاناً متكاملاً عن "$topic" لمادة ${subject.labelAr} للمرحلة ${grade.labelAr}.
            سياق الدرس: ${lessonContext.take(1500)}
            المطلوب 6 أسئلة مرتبة ومتنوعة:
            - 3 أسئلة MCQ (لكل سؤال 4 اختيارات، وcorrectAnswer يطابق أحد الاختيارات حرفياً، points=2).
            - 2 أسئلة TRUE_FALSE (options = ["صح", "غلط"]، وcorrectAnswer = "صح" أو "غلط"، points=1).
            - 1 سؤال ESSAY قصير واضح (options=[]، points=4).
            أضف لكل سؤال شرحاً واضحاً للإجابة الصحيحة في حقل explanation.
        """.trimIndent()
        val raw = streamJson(primaryExamModel, fallbackExamModel, prompt)
        return LessonJsonParser.parseExam(raw, topic, grade.labelAr)
    }

    suspend fun gradeEssayAnswers(
        questions: List<ExamQuestion>,
        answersById: Map<Int, String>,
        egyptianDialect: Boolean,
    ): Map<Int, ExamQuestionFeedback> {
        val essays = questions.filter { it.type == ExamQuestionType.ESSAY }
        if (essays.isEmpty()) return emptyMap()

        val payload = buildString {
            essays.forEach { q ->
                appendLine("سؤال رقم ${q.id} (الدرجة القصوى ${q.points}): ${q.question}")
                appendLine("الإجابة النموذجية: ${q.correctAnswer}")
                appendLine("إجابة الطالب: ${answersById[q.id].orEmpty().ifBlank { "لم يجب الطالب" }}")
                appendLine("---")
            }
        }
        val style = if (egyptianDialect) "بأسلوب مصري مشجع وواضح" else "بالعربية الفصحى المشجعة"
        val prompt = "صحح إجابات الطالب المقالية بدقة وإنصاف وأعطِ ملاحظات $style:\n$payload"
        val raw = streamJson(primaryGradeModel, fallbackGradeModel, prompt)
        return LessonJsonParser.parseEssayGrades(raw, essays)
    }

    suspend fun generateQuizGame(
        topic: String,
        grade: GradeLevel,
        subject: Subject,
        lessonContext: String,
    ): List<QuizQuestion> {
        val prompt = """
            اصنع 9 أسئلة للعبة مسابقات تعليمية ممتعة عن درس "$topic" (${subject.labelAr} - ${grade.labelAr}).
            سياق الدرس: ${lessonContext.take(1500)}
            التوزيع:
            - 3 أسئلة level=1 (سهلة، timeLimitSeconds=20)
            - 3 أسئلة level=2 (متوسطة، timeLimitSeconds=18)
            - 3 أسئلة level=3 (تحدي صعبة، timeLimitSeconds=15)
            لكل سؤال 4 اختيارات عربية واضحة، وcorrectIndex من 0 إلى 3، وexplanation قصير ممتع.
        """.trimIndent()
        val raw = streamJson(primaryQuizModel, fallbackQuizModel, prompt)
        return LessonJsonParser.parseQuiz(raw)
    }

    suspend fun askVoiceTutorStream(
        question: String,
        lessonContext: String,
        history: List<VoiceMessage>,
        egyptianDialect: Boolean,
        onChunk: (String) -> Unit,
    ): String {
        val primary = if (egyptianDialect) primaryVoiceEgy else primaryVoiceMsa
        val fallback = if (egyptianDialect) fallbackVoiceEgy else fallbackVoiceMsa

        val chatHistory = history.takeLast(8).map { msg ->
            content(if (msg.isUser) "user" else "model") { text(msg.text) }
        }
        val contextualPrompt = if (lessonContext.isNotBlank()) {
            "سياق الدرس الحالي: ${lessonContext.take(1000)}\nسؤال الطالب: $question"
        } else {
            question
        }

        return runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = chatHistory)
            val sb = StringBuilder()
            chat.sendMessageStream(contextualPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    sb.append(delta)
                    onChunk(sb.toString())
                }
            }
            sb.toString()
        }
    }
}

/**
 * Pure JSON parser/serializer separated cleanly for unit testing without Firebase runtime.
 */
object LessonJsonParser {

    fun parseLesson(rawJson: String, topic: String, grade: GradeLevel, subject: Subject): SaboortyLesson {
        val obj = JSONObject(rawJson)
        val queriesArr = obj.optJSONArray("imageQueries") ?: JSONArray()
        val queries = (0 until queriesArr.length()).mapNotNull { queriesArr.optString(it).takeIf(String::isNotBlank) }

        val stepsArr = obj.optJSONArray("steps") ?: JSONArray()
        val steps = (0 until stepsArr.length()).map { idx ->
            val s = stepsArr.getJSONObject(idx)
            val drawingsArr = s.optJSONArray("drawings") ?: JSONArray()
            val drawings = (0 until drawingsArr.length()).mapNotNull { dIdx ->
                val d = drawingsArr.optJSONObject(dIdx) ?: return@mapNotNull null
                val x1 = d.optDouble("x1", 100.0).toFloat().coerceIn(0f, 1000f)
                val y1 = d.optDouble("y1", 100.0).toFloat().coerceIn(0f, 1000f)
                DrawElement(
                    type = DrawElementType.fromRaw(d.optString("type", "LABEL")),
                    x1 = x1,
                    y1 = y1,
                    x2 = d.optDouble("x2", x1.toDouble()).toFloat().coerceIn(0f, 1000f),
                    y2 = d.optDouble("y2", y1.toDouble()).toFloat().coerceIn(0f, 1000f),
                    text = d.optString("text", ""),
                    colorKey = d.optString("colorKey", "teal"),
                )
            }
            WhiteboardStep(
                stepNumber = s.optInt("stepNumber", idx + 1),
                title = s.optString("title", "خطوة ${idx + 1}"),
                boardText = s.optString("boardText", ""),
                formula = s.optString("formula", ""),
                narration = s.optString("narration", s.optString("boardText", "")),
                drawings = drawings,
            )
        }

        val examplesArr = obj.optJSONArray("examples") ?: JSONArray()
        val examples = (0 until examplesArr.length()).map { idx ->
            val e = examplesArr.getJSONObject(idx)
            val solArr = e.optJSONArray("solutionSteps") ?: JSONArray()
            WorkedExample(
                difficulty = ExampleDifficulty.fromRaw(e.optString("difficulty", "EASY")),
                problem = e.optString("problem", ""),
                solutionSteps = (0 until solArr.length()).map { solArr.optString(it) },
                finalAnswer = e.optString("finalAnswer", ""),
            )
        }.sortedBy { it.difficulty.rank }

        val sumObj = obj.optJSONObject("summary") ?: JSONObject()
        val summary = parseSummaryObject(sumObj)

        return SaboortyLesson(
            topic = topic,
            gradeLevel = grade,
            subject = subject,
            imageSearchQueries = queries.ifEmpty { listOf(topic) },
            steps = steps,
            examples = examples,
            summary = summary,
        )
    }

    fun parseSummary(rawJson: String): LessonSummary = parseSummaryObject(JSONObject(rawJson))

    private fun parseSummaryObject(sumObj: JSONObject): LessonSummary {
        val kp = sumObj.optJSONArray("keyPoints") ?: JSONArray()
        val kt = sumObj.optJSONArray("keyTerms") ?: JSONArray()
        return LessonSummary(
            headline = sumObj.optString("headline", "ملخص الدرس"),
            keyPoints = (0 until kp.length()).map { kp.optString(it) },
            keyTerms = (0 until kt.length()).map { kt.optString(it) },
            quickTip = sumObj.optString("quickTip", ""),
        )
    }

    fun parseExam(rawJson: String, topic: String, gradeLabel: String): ExamBundle {
        val obj = JSONObject(rawJson)
        val arr = obj.optJSONArray("questions") ?: JSONArray()
        val questions = (0 until arr.length()).map { idx ->
            val q = arr.getJSONObject(idx)
            val optArr = q.optJSONArray("options") ?: JSONArray()
            val type = ExamQuestionType.fromRaw(q.optString("type", "MCQ"))
            val parsedOpts = (0 until optArr.length()).map { optArr.optString(it) }
            val finalOpts = if (type == ExamQuestionType.TRUE_FALSE && parsedOpts.isEmpty()) {
                listOf("صح", "غلط")
            } else {
                parsedOpts
            }
            ExamQuestion(
                id = q.optInt("id", idx + 1),
                type = type,
                question = q.optString("question", ""),
                options = finalOpts,
                correctAnswer = q.optString("correctAnswer", ""),
                explanation = q.optString("explanation", ""),
                points = q.optInt("points", if (type == ExamQuestionType.ESSAY) 4 else 2).coerceAtLeast(1),
            )
        }
        return ExamBundle(topic = topic, gradeLabel = gradeLabel, questions = questions)
    }

    fun parseEssayGrades(rawJson: String, essays: List<ExamQuestion>): Map<Int, ExamQuestionFeedback> {
        val arr = JSONObject(rawJson).optJSONArray("results") ?: JSONArray()
        val maxById = essays.associate { it.id to it.points }
        val map = mutableMapOf<Int, ExamQuestionFeedback>()
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val qId = item.optInt("questionId", -1)
            val maxPts = maxById[qId] ?: continue
            map[qId] = ExamQuestionFeedback(
                questionId = qId,
                isCorrect = item.optBoolean("isCorrect", false),
                earnedPoints = item.optInt("earnedPoints", 0).coerceIn(0, maxPts),
                maxPoints = maxPts,
                feedback = item.optString("feedback", ""),
            )
        }
        return map
    }

    fun parseQuiz(rawJson: String): List<QuizQuestion> {
        val arr = JSONObject(rawJson).optJSONArray("questions") ?: JSONArray()
        return (0 until arr.length()).mapNotNull { idx ->
            val q = arr.optJSONObject(idx) ?: return@mapNotNull null
            val optsArr = q.optJSONArray("options") ?: return@mapNotNull null
            val opts = (0 until optsArr.length()).map { optsArr.optString(it) }
            if (opts.size < 2) return@mapNotNull null
            QuizQuestion(
                level = q.optInt("level", 1).coerceIn(1, 3),
                question = q.optString("question", ""),
                options = opts,
                correctIndex = q.optInt("correctIndex", 0).coerceIn(0, opts.lastIndex),
                explanation = q.optString("explanation", ""),
                timeLimitSeconds = q.optInt("timeLimitSeconds", 20).coerceIn(8, 45),
            )
        }.sortedBy { it.level }
    }

    fun serializeLesson(lesson: SaboortyLesson): String {
        val root = JSONObject()
        root.put("imageQueries", JSONArray(lesson.imageSearchQueries))
        root.put("steps", JSONArray().apply {
            lesson.steps.forEach { s ->
                put(JSONObject().apply {
                    put("stepNumber", s.stepNumber)
                    put("title", s.title)
                    put("boardText", s.boardText)
                    put("formula", s.formula)
                    put("narration", s.narration)
                    put("drawings", JSONArray().apply {
                        s.drawings.forEach { d ->
                            put(JSONObject().apply {
                                put("type", d.type.name)
                                put("x1", d.x1.toDouble())
                                put("y1", d.y1.toDouble())
                                put("x2", d.x2.toDouble())
                                put("y2", d.y2.toDouble())
                                put("text", d.text)
                                put("colorKey", d.colorKey)
                            })
                        }
                    })
                })
            }
        })
        root.put("examples", JSONArray().apply {
            lesson.examples.forEach { e ->
                put(JSONObject().apply {
                    put("difficulty", e.difficulty.name)
                    put("problem", e.problem)
                    put("solutionSteps", JSONArray(e.solutionSteps))
                    put("finalAnswer", e.finalAnswer)
                })
            }
        })
        root.put("summary", JSONObject().apply {
            put("headline", lesson.summary.headline)
            put("keyPoints", JSONArray(lesson.summary.keyPoints))
            put("keyTerms", JSONArray(lesson.summary.keyTerms))
            put("quickTip", lesson.summary.quickTip)
        })
        return root.toString()
    }
}
