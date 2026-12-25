package com.example

import com.example.data.ai.LessonJsonParser
import com.example.data.model.DrawElementType
import com.example.data.model.ExamQuestionType
import com.example.data.model.ExampleDifficulty
import com.example.data.model.GradeLevel
import com.example.data.model.Subject
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SaboortyRobolectricTest {

    @Test
    fun parseLesson_andRoundTripSerialize_preservesDrawingsAndExamples() {
        val sampleJson = """
            {
              "imageQueries": ["Pythagorean theorem", "right triangle geometry"],
              "steps": [
                {
                  "stepNumber": 1,
                  "title": "فكرة النظرية",
                  "boardText": "مربع الوتر يساوي مجموع مربعي الضلعين الآخرين.",
                  "formula": "c^2 = a^2 + b^2",
                  "narration": "بص يا بطل، في أي مثلث قائم الزاوية بنلاقي إن مربع الوتر قد مجموع مربعي الضلعين التانيين.",
                  "drawings": [
                    { "type": "TRIANGLE", "x1": 200, "y1": 200, "x2": 750, "y2": 750, "text": "مثلث قائم", "colorKey": "teal" },
                    { "type": "ARROW", "x1": 100, "y1": 500, "x2": 260, "y2": 500, "text": "الضلع أ", "colorKey": "amber" }
                  ]
                }
              ],
              "examples": [
                {
                  "difficulty": "HARD",
                  "problem": "أوجد طول الوتر إذا كان الضلعان 6 و 8",
                  "solutionSteps": ["نحسب 36 + 64 = 100", "نأخذ الجذر التربيعي"],
                  "finalAnswer": "10"
                },
                {
                  "difficulty": "EASY",
                  "problem": "مثلث أضلاعه 3 و 4، كم الوتر؟",
                  "solutionSteps": ["9 + 16 = 25", "الجذر = 5"],
                  "finalAnswer": "5"
                }
              ],
              "summary": {
                "headline": "ملخص نظرية فيثاغورس",
                "keyPoints": ["تُطبق على المثلث القائم فقط"],
                "keyTerms": ["الوتر", "الزاوية القائمة"],
                "quickTip": "تذكر ثلاثية 3-4-5 دائماً!"
              }
            }
        """.trimIndent()

        val lesson = LessonJsonParser.parseLesson(sampleJson, "نظرية فيثاغورس", GradeLevel.PREPARATORY, Subject.MATH)
        assertEquals(1, lesson.steps.size)
        assertEquals(DrawElementType.TRIANGLE, lesson.steps[0].drawings[0].type)
        assertEquals(DrawElementType.ARROW, lesson.steps[0].drawings[1].type)
        assertEquals(ExampleDifficulty.EASY, lesson.examples[0].difficulty)
        assertEquals(ExampleDifficulty.HARD, lesson.examples[1].difficulty)

        val serialized = LessonJsonParser.serializeLesson(lesson)
        val restored = LessonJsonParser.parseLesson(serialized, lesson.topic, lesson.gradeLevel, lesson.subject)
        assertEquals(lesson.steps[0].formula, restored.steps[0].formula)
        assertEquals(lesson.summary.headline, restored.summary.headline)
    }

    @Test
    fun parseExam_handlesMcqTrueFalseAndEssay() {
        val raw = """
            {
              "questions": [
                {"id": 1, "type": "MCQ", "question": "كم مجموع زوايا المثلث؟", "options": ["90", "180", "270", "360"], "correctAnswer": "180", "explanation": "مجموعها ثابت.", "points": 2},
                {"id": 2, "type": "TRUE_FALSE", "question": "الوتر أطول ضلع في المثلث القائم.", "options": [], "correctAnswer": "صح", "explanation": "لأنه يقابل الزاوية القائمة.", "points": 1},
                {"id": 3, "type": "ESSAY", "question": "اذكر تطبيقاً عملياً للنظرية.", "correctAnswer": "قياس قطر الشاشة.", "explanation": "مثال واقعي ممتاز.", "points": 4}
              ]
            }
        """.trimIndent()
        val exam = LessonJsonParser.parseExam(raw, "المثلث", "إعدادي")
        assertEquals(3, exam.questions.size)
        assertEquals(ExamQuestionType.TRUE_FALSE, exam.questions[1].type)
        assertEquals(listOf("صح", "غلط"), exam.questions[1].options)
        assertEquals(7, exam.questions.sumOf { it.points })
    }

    @Test
    fun parseQuiz_sortsByLevelAndClampsIndexes() {
        val raw = """
            {
              "questions": [
                {"level": 3, "question": "سؤال صعب", "options": ["أ", "ب", "ج", "د"], "correctIndex": 9, "explanation": "شرح", "timeLimitSeconds": 100},
                {"level": 1, "question": "سؤال سهل", "options": ["1", "2", "3", "4"], "correctIndex": 2, "explanation": "شرح", "timeLimitSeconds": 3}
              ]
            }
        """.trimIndent()
        val list = LessonJsonParser.parseQuiz(raw)
        assertEquals(2, list.size)
        assertEquals(1, list[0].level)
        assertEquals(8, list[0].timeLimitSeconds)
        assertEquals(3, list[1].level)
        assertEquals(3, list[1].correctIndex)
        assertEquals(45, list[1].timeLimitSeconds)
    }
}
