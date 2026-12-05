package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.example.domain.CurriculumStage
import com.example.domain.CurriculumSubject
import com.example.domain.GeneratedQuiz
import com.example.domain.QuizParser
import com.example.domain.StudyLanguage
import com.example.domain.VisualSceneParser
import com.example.domain.VisualSceneSpec
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "AiTutorRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class AiTutorRepository {

    private fun tutorSystemInstruction(): Content = content {
        text(
            """
            You are "Explain's AI for Idiots" — an expert, encouraging Egyptian tutor specialized in Egypt's Ministry of Education 2026 Curriculum for both Preparatory (المرحلة الإعدادية ١-٣) and Thanawiya Amma 2026 (الثانوية العامة ٢٠٢٦ النظام الجديد: أولى/تانية/تالتة ثانوي - علمي علوم، علمي رياضة، أدبي).
            Your mission is to break down every lesson or textbook problem so ANY student understands it effortlessly:
            1. Start with the Core Idea in plain, crystal-clear everyday terms ("الفكرة ببساطة" / "The Simple Idea").
            2. Walk through numbered Step-by-Step derivations, equations, or grammar rules.
            3. Highlight 2026 Exam Traps & Tips ("تركاية امتحان ٢٠٢٦" / "2026 Exam Tip").
            4. End with one quick self-check question for the student.
            Match the student's requested language (Egyptian-friendly clear Standard Arabic when AR is selected, or clear English with Arabic key terms when EN is selected). Keep math equations crisp and readable.
            """.trimIndent()
        )
    }

    private fun createTutorModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = tutorSystemInstruction()
        )

    private val primaryTutorModel by lazy {
        createTutorModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackTutorModel by lazy {
        createTutorModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val visualSceneSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "sceneTitle" to Schema.string("Short descriptive title of the math/science diagram"),
                "sceneType" to Schema.enumeration(
                    values = listOf("GRAPH", "GEOMETRY", "PHYSICS_VECTOR", "CHEM_REACTION"),
                    description = "Best diagram type for this lesson or problem"
                ),
                "xAxisLabel" to Schema.string("Label for horizontal axis, e.g. x or t(s)"),
                "yAxisLabel" to Schema.string("Label for vertical axis, e.g. y or f(x)"),
                "showGrid" to Schema.boolean("Whether to show coordinate grid lines"),
                "bounds" to Schema.obj(
                    properties = mapOf(
                        "minX" to Schema.double("Minimum X coordinate"),
                        "maxX" to Schema.double("Maximum X coordinate"),
                        "minY" to Schema.double("Minimum Y coordinate"),
                        "maxY" to Schema.double("Maximum Y coordinate")
                    )
                ),
                "steps" to Schema.array(
                    description = "2 to 5 sequential visual montage steps building up the diagram",
                    items = Schema.obj(
                        properties = mapOf(
                            "stepNumber" to Schema.integer("1-based step index"),
                            "stepTitle" to Schema.string("Short step title"),
                            "stepCaption" to Schema.string("Concise explanation of what is drawn in this step"),
                            "formulaHighlight" to Schema.string("Key formula or relation for this step"),
                            "elements" to Schema.array(
                                description = "Geometric/graph primitives added or highlighted in this step",
                                items = Schema.obj(
                                    properties = mapOf(
                                        "kind" to Schema.enumeration(
                                            values = listOf("CURVE", "SEGMENT", "VECTOR", "POINT", "CIRCLE", "ANGLE", "NOTE"),
                                            description = "Primitive element type"
                                        ),
                                        "label" to Schema.string("Short label near element"),
                                        "expression" to Schema.string("For CURVE, simple y=f(x) expression e.g. x^2 - 4 or 2*sin(x)"),
                                        "x1" to Schema.double("Start X or center X"),
                                        "y1" to Schema.double("Start Y or center Y"),
                                        "x2" to Schema.double("End X for SEGMENT or VECTOR"),
                                        "y2" to Schema.double("End Y for SEGMENT or VECTOR"),
                                        "radius" to Schema.double("Radius for CIRCLE or ANGLE"),
                                        "startDeg" to Schema.double("Start angle in degrees for ANGLE"),
                                        "sweepDeg" to Schema.double("Sweep angle in degrees for ANGLE"),
                                        "dashed" to Schema.boolean("True for tangent/asymptote/construction lines"),
                                        "colorRole" to Schema.enumeration(
                                            values = listOf("primary", "secondary", "accent", "highlight"),
                                            description = "Color token role"
                                        ),
                                        "points" to Schema.array(
                                            description = "Optional sampled (x,y) coordinates for CURVE",
                                            items = Schema.obj(
                                                properties = mapOf(
                                                    "x" to Schema.double(),
                                                    "y" to Schema.double()
                                                )
                                            )
                                        )
                                    ),
                                    optionalProperties = listOf(
                                        "expression", "x1", "y1", "x2", "y2",
                                        "radius", "startDeg", "sweepDeg", "dashed", "colorRole", "points"
                                    )
                                )
                            )
                        ),
                        optionalProperties = listOf("formulaHighlight")
                    )
                )
            )
        )
    }

    private fun visualConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = visualSceneSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryVisualModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = visualConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackVisualModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = visualConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val quizSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "topicTitle" to Schema.string("Title of the quiz"),
                "questions" to Schema.array(
                    description = "5 Egyptian 2026 curriculum exam-style multiple-choice questions",
                    items = Schema.obj(
                        properties = mapOf(
                            "question" to Schema.string("Question prompt"),
                            "options" to Schema.array(
                                items = Schema.string(),
                                description = "Exactly 4 answer choices"
                            ),
                            "correctIndex" to Schema.integer("0-based index of the correct option (0..3)"),
                            "explanation" to Schema.string("Clear step-by-step explanation of why the correct option works")
                        )
                    )
                )
            )
        )
    }

    private fun quizConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = quizSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryQuizModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = quizConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackQuizModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = quizConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel = primaryTutorModel,
        fallback: GenerativeModel = fallbackTutorModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun explainLessonStream(
        subject: CurriculumSubject,
        stage: CurriculumStage,
        grade: Int,
        language: StudyLanguage,
        userPrompt: String,
        attachedImage: Bitmap? = null
    ): Flow<String> = flow {
        val langDirective = if (language == StudyLanguage.AR) {
            "Explain primarily in clear, friendly Egyptian-curriculum Arabic with proper scientific/math symbols."
        } else {
            "Explain primarily in clear English, adding key Arabic curriculum terms in parentheses."
        }
        val contextPrompt = buildString {
            appendLine("Curriculum: ${stage.titleEn} (${stage.titleAr}), Grade $grade")
            appendLine("Subject: ${subject.nameEn} / ${subject.nameAr}")
            appendLine("Language preference: $langDirective")
            appendLine()
            appendLine("Student Request:")
            appendLine(userPrompt.ifBlank { "Explain the uploaded textbook problem step by step." })
        }

        val inputContent = content {
            if (attachedImage != null) {
                image(attachedImage)
            }
            text(contextPrompt)
        }

        val fullText = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(inputContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    emit(buffer.toString())
                }
            }
            buffer.toString()
        }
        if (fullText.isBlank()) {
            throw IllegalStateException("Model returned an empty explanation.")
        }
    }

    suspend fun generateVisualScene(
        subject: CurriculumSubject,
        stage: CurriculumStage,
        grade: Int,
        language: StudyLanguage,
        topicOrProblem: String,
        attachedImage: Bitmap? = null
    ): VisualSceneSpec? {
        val langLabel = if (language == StudyLanguage.AR) "Arabic (or clear math symbols)" else "English"
        val promptText = """
            Create an educational step-by-step interactive 2D Canvas diagram montage for:
            Curriculum: ${stage.titleEn} Grade $grade — ${subject.nameEn} (${subject.nameAr})
            Topic/Problem: $topicOrProblem
            Caption language: $langLabel.
            Design 3 to 4 sequential steps in `steps` so the student watches the diagram build step by step.
            Keep coordinates clean within reasonable bounds (e.g. -6..6 or 0..10).
            For CURVE elements, always provide both `expression` (in x, like `x^2 - 4`) and 15-25 sampled `points`.
            For triangles/polygons/vectors/optics/circuits, use SEGMENT, VECTOR, CIRCLE, ANGLE, POINT, and NOTE primitives.
        """.trimIndent()

        val inputContent = content {
            if (attachedImage != null) {
                image(attachedImage)
            }
            text(promptText)
        }

        val jsonString = runWithFallback(primaryVisualModel, fallbackVisualModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(inputContent).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        return VisualSceneParser.parse(jsonString)
    }

    suspend fun generateQuiz(
        subject: CurriculumSubject,
        stage: CurriculumStage,
        grade: Int,
        language: StudyLanguage,
        topic: String,
        questionCount: Int = 5
    ): GeneratedQuiz {
        val langDirective = if (language == StudyLanguage.AR) {
            "Write all questions, 4 options, and explanations in clear Egyptian curriculum Arabic."
        } else {
            "Write all questions, 4 options, and explanations in clear English."
        }
        val prompt = """
            Generate $questionCount Egyptian 2026 Ministry of Education exam-style multiple-choice questions.
            Curriculum: ${stage.titleEn} Grade $grade — ${subject.nameEn} (${subject.nameAr})
            Topic: $topic
            $langDirective
            Focus on conceptual understanding and higher-order thinking (نظام التقييم الجديد ٢٠٢٦).
        """.trimIndent()

        val jsonString = runWithFallback(primaryQuizModel, fallbackQuizModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        return QuizParser.parse(jsonString)
            ?: throw IllegalStateException("Could not parse generated quiz questions.")
    }
}
