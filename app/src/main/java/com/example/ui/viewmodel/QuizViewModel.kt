package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiTutorRepository
import com.example.data.StudyProgressRepository
import com.example.domain.CurriculumStage
import com.example.domain.CurriculumSubject
import com.example.domain.GeneratedQuiz
import com.example.domain.StudyLanguage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val TAG = "QuizVM"

sealed interface QuizUiState {
    data object Idle : QuizUiState
    data object Loading : QuizUiState
    data class Active(
        val quiz: GeneratedQuiz,
        val selectedAnswers: Map<Int, Int>,
        val isSubmitted: Boolean,
        val score: Int,
        val syncMessage: String?
    ) : QuizUiState
    data class Error(val message: String) : QuizUiState
}

class QuizViewModel(
    private val aiRepo: AiTutorRepository,
    private val progressRepo: StudyProgressRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _uiState = MutableStateFlow<QuizUiState>(QuizUiState.Idle)
    val uiState: StateFlow<QuizUiState> = _uiState.asStateFlow()

    fun generateQuiz(
        subject: CurriculumSubject,
        stage: CurriculumStage,
        grade: Int,
        language: StudyLanguage,
        topic: String
    ) {
        val finalTopic = topic.trim().ifBlank { subject.keyTopics(language).firstOrNull() ?: subject.displayName(language) }
        viewModelScope.launch {
            _uiState.value = QuizUiState.Loading
            try {
                val quiz = aiRepo.generateQuiz(
                    subject = subject,
                    stage = stage,
                    grade = grade,
                    language = language,
                    topic = finalTopic,
                    questionCount = 5
                )
                _uiState.value = QuizUiState.Active(
                    quiz = quiz,
                    selectedAnswers = emptyMap(),
                    isSubmitted = false,
                    score = 0,
                    syncMessage = null
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Quiz generation timed out", e)
                _uiState.value = QuizUiState.Error("Quiz generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Quiz generation failed", e)
                _uiState.value = QuizUiState.Error(e.localizedMessage ?: "Failed to generate practice quiz.")
            }
        }
    }

    fun selectAnswer(questionIndex: Int, optionIndex: Int) {
        val current = _uiState.value as? QuizUiState.Active ?: return
        if (current.isSubmitted) return
        val updated = current.selectedAnswers.toMutableMap().apply {
            put(questionIndex, optionIndex)
        }
        _uiState.value = current.copy(selectedAnswers = updated)
    }

    fun submitQuiz(subject: CurriculumSubject, language: StudyLanguage) {
        val current = _uiState.value as? QuizUiState.Active ?: return
        if (current.isSubmitted) return
        val correctCount = current.quiz.questions.indices.count { idx ->
            current.selectedAnswers[idx] == current.quiz.questions[idx].correctIndex
        }
        _uiState.value = current.copy(
            isSubmitted = true,
            score = correctCount,
            syncMessage = "Saving score…"
        )
        viewModelScope.launch {
            val result = progressRepo.recordQuizAttempt(
                userId = currentUserId,
                subjectId = subject.id,
                subjectName = subject.displayName(language),
                topicTitle = current.quiz.topicTitle,
                score = correctCount,
                totalQuestions = current.quiz.questions.size
            )
            val latest = _uiState.value as? QuizUiState.Active ?: return@launch
            _uiState.value = latest.copy(
                syncMessage = result.fold(
                    onSuccess = { "Synced to your progress (+${correctCount.coerceAtLeast(1) * 15} XP)" },
                    onFailure = { it.localizedMessage ?: "Could not sync quiz score." }
                )
            )
        }
    }

    fun resetQuiz() {
        _uiState.value = QuizUiState.Idle
    }
}
