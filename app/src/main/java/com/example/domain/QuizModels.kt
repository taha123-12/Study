package com.example.domain

import org.json.JSONObject

data class QuizQuestion(
    val number: Int,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class GeneratedQuiz(
    val topicTitle: String,
    val questions: List<QuizQuestion>
)

object QuizParser {
    fun parse(jsonString: String): GeneratedQuiz? {
        if (jsonString.isBlank()) return null
        return try {
            val root = JSONObject(jsonString)
            val topicTitle = root.optString("topicTitle", "Practice Quiz")
            val array = root.optJSONArray("questions") ?: return null
            val questions = mutableListOf<QuizQuestion>()
            for (i in 0 until array.length()) {
                val q = array.optJSONObject(i) ?: continue
                val optsJson = q.optJSONArray("options") ?: continue
                val options = (0 until optsJson.length()).mapNotNull { idx ->
                    optsJson.optString(idx)?.takeIf { it.isNotBlank() }
                }
                if (options.size < 2) continue
                val rawCorrect = q.optInt("correctIndex", 0)
                questions.add(
                    QuizQuestion(
                        number = i + 1,
                        question = q.optString("question", "").ifBlank { continue },
                        options = options,
                        correctIndex = rawCorrect.coerceIn(0, options.lastIndex),
                        explanation = q.optString("explanation", "")
                    )
                )
            }
            if (questions.isEmpty()) null else GeneratedQuiz(topicTitle, questions)
        } catch (_: Exception) {
            null
        }
    }
}
