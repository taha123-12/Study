package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.StudyProgressRepository
import com.example.domain.CurriculumBranch
import com.example.domain.CurriculumCatalog
import com.example.domain.CurriculumStage
import com.example.domain.CurriculumSubject
import com.example.domain.QuizAttempt
import com.example.domain.SavedStudyNote
import com.example.domain.StudyLanguage
import com.example.domain.UserStudyProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "StudyHubVM"
private const val STOP_TIMEOUT_MS = 5000L

sealed interface CloudListState<out T> {
    data object Loading : CloudListState<Nothing>
    data class Success<T>(val data: T) : CloudListState<T>
    data class Error(val message: String) : CloudListState<Nothing>
}

data class TrackSelection(
    val stage: CurriculumStage = CurriculumStage.THANAWIYA_2026,
    val grade: Int = 3,
    val branch: CurriculumBranch = CurriculumBranch.SCIENTIFIC_MATH,
    val language: StudyLanguage = StudyLanguage.AR
)

class StudyHubViewModel(
    private val progressRepo: StudyProgressRepository,
    private val currentUserId: String,
    private val initialDisplayName: String
) : ViewModel() {

    private val _track = MutableStateFlow(TrackSelection())
    val track: StateFlow<TrackSelection> = _track.asStateFlow()

    private val _selectedSubjectId = MutableStateFlow("th3_math")
    val selectedSubjectId: StateFlow<String> = _selectedSubjectId.asStateFlow()

    private val _darkThemeOverride = MutableStateFlow<Boolean?>(null)
    val darkThemeOverride: StateFlow<Boolean?> = _darkThemeOverride.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    val profileState: StateFlow<CloudListState<UserStudyProfile?>> =
        progressRepo.observeProfile(currentUserId)
            .map<UserStudyProfile?, CloudListState<UserStudyProfile?>> { profile ->
                if (profile != null) {
                    _track.value = TrackSelection(
                        stage = profile.stageEnum(),
                        grade = profile.grade.coerceIn(1, 3),
                        branch = profile.branchEnum(),
                        language = profile.languageEnum()
                    )
                }
                CloudListState.Success(profile)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing user profile", rootError)
                emit(CloudListState.Error(rootError.localizedMessage ?: "Failed to load profile"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), CloudListState.Loading)

    val notesState: StateFlow<CloudListState<List<SavedStudyNote>>> =
        progressRepo.observeNotes(currentUserId)
            .map<List<SavedStudyNote>, CloudListState<List<SavedStudyNote>>> { CloudListState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing saved notes", rootError)
                emit(CloudListState.Error(rootError.localizedMessage ?: "Failed to load saved notes"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), CloudListState.Loading)

    val quizAttemptsState: StateFlow<CloudListState<List<QuizAttempt>>> =
        progressRepo.observeQuizAttempts(currentUserId)
            .map<List<QuizAttempt>, CloudListState<List<QuizAttempt>>> { CloudListState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing quiz attempts", rootError)
                emit(CloudListState.Error(rootError.localizedMessage ?: "Failed to load quiz history"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), CloudListState.Loading)

    val visibleSubjects: StateFlow<List<CurriculumSubject>> =
        _track.map { sel ->
            CurriculumCatalog.subjectsFor(sel.stage, sel.grade, sel.branch)
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            CurriculumCatalog.subjectsFor(
                CurriculumStage.THANAWIYA_2026,
                3,
                CurriculumBranch.SCIENTIFIC_MATH
            )
        )

    val activeSubject: StateFlow<CurriculumSubject> =
        combine(visibleSubjects, _selectedSubjectId) { subjects, id ->
            subjects.firstOrNull { it.id == id } ?: subjects.firstOrNull()
                ?: CurriculumCatalog.allSubjects.first()
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            CurriculumCatalog.allSubjects.first()
        )

    init {
        viewModelScope.launch {
            progressRepo.ensureProfileInitialized(currentUserId, initialDisplayName)
                .onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "Could not initialize cloud profile."
                }
        }
    }

    fun selectStage(stage: CurriculumStage) {
        val current = _track.value
        val nextBranch = when {
            stage == CurriculumStage.PREPARATORY -> CurriculumBranch.GENERAL
            current.branch == CurriculumBranch.GENERAL -> CurriculumBranch.SCIENTIFIC_MATH
            else -> current.branch
        }
        val next = current.copy(stage = stage, branch = nextBranch)
        updateTrack(next)
    }

    fun selectGrade(grade: Int) {
        val current = _track.value
        val nextBranch = if (current.stage == CurriculumStage.THANAWIYA_2026 && grade == 1) {
            CurriculumBranch.GENERAL
        } else if (current.stage == CurriculumStage.THANAWIYA_2026 && current.branch == CurriculumBranch.GENERAL) {
            CurriculumBranch.SCIENTIFIC_MATH
        } else {
            current.branch
        }
        updateTrack(current.copy(grade = grade.coerceIn(1, 3), branch = nextBranch))
    }

    fun selectBranch(branch: CurriculumBranch) {
        updateTrack(_track.value.copy(branch = branch))
    }

    fun toggleLanguage() {
        val nextLang = if (_track.value.language == StudyLanguage.AR) StudyLanguage.EN else StudyLanguage.AR
        updateTrack(_track.value.copy(language = nextLang))
    }

    fun selectSubject(subjectId: String) {
        _selectedSubjectId.value = subjectId
    }

    fun toggleDarkMode(currentlyDark: Boolean) {
        _darkThemeOverride.value = !currentlyDark
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch {
            progressRepo.deleteNote(currentUserId, noteId)
                .onSuccess { _statusMessage.value = "Note deleted." }
                .onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "Failed to delete note."
                }
        }
    }

    private fun updateTrack(next: TrackSelection) {
        _track.value = next
        val firstMatch = CurriculumCatalog.subjectsFor(next.stage, next.grade, next.branch).firstOrNull()
        if (firstMatch != null &&
            CurriculumCatalog.subjectsFor(next.stage, next.grade, next.branch)
                .none { it.id == _selectedSubjectId.value }
        ) {
            _selectedSubjectId.value = firstMatch.id
        }
        viewModelScope.launch {
            progressRepo.updateTrackPreference(
                userId = currentUserId,
                stage = next.stage,
                grade = next.grade,
                branch = next.branch,
                language = next.language
            ).onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Failed to sync track preference."
            }
        }
    }
}
