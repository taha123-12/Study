package com.example.ui.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiTutorRepository
import com.example.data.StudyProgressRepository
import com.example.domain.CurriculumStage
import com.example.domain.CurriculumSubject
import com.example.domain.SavedStudyNote
import com.example.domain.StudyLanguage
import com.example.domain.VisualSceneParser
import com.example.domain.VisualSceneSpec
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val TAG = "TutorStudioVM"

sealed interface TutorUiState {
    data object Idle : TutorUiState
    data object Loading : TutorUiState
    data class Streaming(val text: String) : TutorUiState
    data class Success(val text: String) : TutorUiState
    data class Error(val message: String) : TutorUiState
}

sealed interface VisualRenderState {
    data object None : VisualRenderState
    data object Generating : VisualRenderState
    data class Ready(val scene: VisualSceneSpec) : VisualRenderState
    data class Error(val message: String) : VisualRenderState
}

class TutorStudioViewModel(
    private val aiRepo: AiTutorRepository,
    private val progressRepo: StudyProgressRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _tutorState = MutableStateFlow<TutorUiState>(TutorUiState.Idle)
    val tutorState: StateFlow<TutorUiState> = _tutorState.asStateFlow()

    private val _visualState = MutableStateFlow<VisualRenderState>(VisualRenderState.None)
    val visualState: StateFlow<VisualRenderState> = _visualState.asStateFlow()

    private val _promptText = MutableStateFlow("")
    val promptText: StateFlow<String> = _promptText.asStateFlow()

    private val _attachedBitmap = MutableStateFlow<Bitmap?>(null)
    val attachedBitmap: StateFlow<Bitmap?> = _attachedBitmap.asStateFlow()

    private val _activeTopicTitle = MutableStateFlow("")
    val activeTopicTitle: StateFlow<String> = _activeTopicTitle.asStateFlow()

    private val _saveFeedback = MutableStateFlow<String?>(null)
    val saveFeedback: StateFlow<String?> = _saveFeedback.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private var activeJob: Job? = null

    fun setPrompt(text: String) {
        _promptText.value = text
    }

    fun attachBitmap(bitmap: Bitmap?) {
        _attachedBitmap.value = bitmap
    }

    fun clearSaveFeedback() {
        _saveFeedback.value = null
    }

    fun explainLesson(
        subject: CurriculumSubject,
        stage: CurriculumStage,
        grade: Int,
        language: StudyLanguage,
        promptOverride: String? = null,
        generateVisualMontage: Boolean = subject.supportsVisualCanvas
    ) {
        val finalPrompt = (promptOverride ?: _promptText.value).trim()
        val image = _attachedBitmap.value
        if (finalPrompt.isBlank() && image == null) {
            _tutorState.value = TutorUiState.Error("Please type a lesson question, tap a topic, or attach a textbook photo.")
            return
        }
        val topicLabel = finalPrompt.ifBlank { "Textbook Photo Solution" }.take(120)
        _activeTopicTitle.value = topicLabel
        if (promptOverride != null) {
            _promptText.value = promptOverride
        }

        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _tutorState.value = TutorUiState.Loading
            if (generateVisualMontage) {
                _visualState.value = VisualRenderState.Generating
            } else {
                _visualState.value = VisualRenderState.None
            }

            // Launch visual scene generation concurrently so Canvas montage renders smoothly alongside text
            val visualJob = if (generateVisualMontage) {
                launch {
                    try {
                        val scene = aiRepo.generateVisualScene(
                            subject = subject,
                            stage = stage,
                            grade = grade,
                            language = language,
                            topicOrProblem = topicLabel,
                            attachedImage = image
                        )
                        _visualState.value = if (scene != null) {
                            VisualRenderState.Ready(scene)
                        } else {
                            VisualRenderState.Error("No visual geometry or graph needed for this prompt.")
                        }
                    } catch (e: TimeoutCancellationException) {
                        Log.w(TAG, "Visual scene timed out", e)
                        _visualState.value = VisualRenderState.Error("Visual rendering timed out. Tap Draw Diagram to retry.")
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.e(TAG, "Visual scene failed", e)
                        _visualState.value = VisualRenderState.Error(e.localizedMessage ?: "Visual rendering failed.")
                    }
                }
            } else null

            try {
                var latestText = ""
                aiRepo.explainLessonStream(
                    subject = subject,
                    stage = stage,
                    grade = grade,
                    language = language,
                    userPrompt = finalPrompt,
                    attachedImage = image
                ).collect { accumulated ->
                    latestText = accumulated
                    _tutorState.value = TutorUiState.Streaming(accumulated)
                }
                if (latestText.isNotBlank()) {
                    _tutorState.value = TutorUiState.Success(latestText)
                } else {
                    _tutorState.value = TutorUiState.Error("Tutor returned an empty explanation.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Lesson explanation timed out after fallback", e)
                _tutorState.value = TutorUiState.Error("Explanation timed out. Please check your connection and try again.")
            } catch (e: CancellationException) {
                visualJob?.cancel()
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Lesson explanation failed", e)
                _tutorState.value = TutorUiState.Error(e.localizedMessage ?: "Failed to generate explanation.")
            }
        }
    }

    fun generateDiagramOnly(
        subject: CurriculumSubject,
        stage: CurriculumStage,
        grade: Int,
        language: StudyLanguage
    ) {
        val topicLabel = _activeTopicTitle.value.ifBlank { _promptText.value }.trim()
        if (topicLabel.isBlank() && _attachedBitmap.value == null) return
        viewModelScope.launch {
            _visualState.value = VisualRenderState.Generating
            try {
                val scene = aiRepo.generateVisualScene(
                    subject = subject,
                    stage = stage,
                    grade = grade,
                    language = language,
                    topicOrProblem = topicLabel.ifBlank { subject.displayName(language) },
                    attachedImage = _attachedBitmap.value
                )
                _visualState.value = if (scene != null) {
                    VisualRenderState.Ready(scene)
                } else {
                    VisualRenderState.Error("Could not build a visual diagram for this topic.")
                }
            } catch (e: TimeoutCancellationException) {
                _visualState.value = VisualRenderState.Error("Visual diagram timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Diagram generation failed", e)
                _visualState.value = VisualRenderState.Error(e.localizedMessage ?: "Failed to draw diagram.")
            }
        }
    }

    fun saveCurrentLessonToVault(
        subject: CurriculumSubject,
        stage: CurriculumStage,
        grade: Int,
        language: StudyLanguage
    ) {
        val explanationText = when (val state = _tutorState.value) {
            is TutorUiState.Success -> state.text
            is TutorUiState.Streaming -> state.text
            else -> ""
        }
        if (explanationText.isBlank()) {
            _saveFeedback.value = "Generate an explanation before saving."
            return
        }
        val sceneJson = (_visualState.value as? VisualRenderState.Ready)?.scene?.rawJson
        val topic = _activeTopicTitle.value.ifBlank { subject.displayName(language) }

        viewModelScope.launch {
            _isSaving.value = true
            progressRepo.saveNote(
                userId = currentUserId,
                subjectId = subject.id,
                subjectName = subject.displayName(language),
                stage = stage,
                grade = grade,
                topicTitle = topic,
                explanationMarkdown = explanationText,
                visualSceneJson = sceneJson
            ).onSuccess {
                _saveFeedback.value = "Saved to Cloud Vault (+20 XP)"
            }.onFailure { err ->
                _saveFeedback.value = err.localizedMessage ?: "Failed to save study note."
            }
            _isSaving.value = false
        }
    }

    fun loadSavedNote(note: SavedStudyNote) {
        activeJob?.cancel()
        _activeTopicTitle.value = note.topicTitle
        _promptText.value = note.topicTitle
        _attachedBitmap.value = null
        _tutorState.value = TutorUiState.Success(note.explanationMarkdown)
        val parsed = note.visualSceneJson?.let { VisualSceneParser.parse(it) }
        _visualState.value = if (parsed != null) {
            VisualRenderState.Ready(parsed)
        } else {
            VisualRenderState.None
        }
    }

    override fun onCleared() {
        super.onCleared()
        activeJob?.cancel()
    }
}
