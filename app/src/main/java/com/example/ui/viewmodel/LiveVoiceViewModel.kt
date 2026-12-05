package com.example.ui.viewmodel

import android.Manifest
import android.annotation.SuppressLint
import android.util.Log
import androidx.annotation.RequiresPermission
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.LiveVoiceRepository
import com.example.domain.CurriculumStage
import com.example.domain.CurriculumSubject
import com.example.domain.StudyLanguage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val TAG = "LiveVoiceVM"

sealed interface LiveVoiceUiState {
    data object Idle : LiveVoiceUiState
    data object Connecting : LiveVoiceUiState
    data class Active(val elapsedSeconds: Int, val lastNudge: String?) : LiveVoiceUiState
    data class Error(val message: String) : LiveVoiceUiState
}

class LiveVoiceViewModel(
    private val liveRepo: LiveVoiceRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<LiveVoiceUiState>(LiveVoiceUiState.Idle)
    val uiState: StateFlow<LiveVoiceUiState> = _uiState.asStateFlow()

    private var sessionJob: Job? = null
    private var timerJob: Job? = null
    private var lastNudge: String? = null

    @SuppressLint("MissingPermission")
    @RequiresPermission(Manifest.permission.RECORD_AUDIO)
    fun startVoiceConversation(
        subject: CurriculumSubject,
        stage: CurriculumStage,
        grade: Int,
        language: StudyLanguage
    ) {
        if (_uiState.value is LiveVoiceUiState.Connecting || _uiState.value is LiveVoiceUiState.Active) {
            return
        }
        sessionJob?.cancel()
        timerJob?.cancel()
        lastNudge = null

        sessionJob = viewModelScope.launch {
            _uiState.value = LiveVoiceUiState.Connecting
            try {
                liveRepo.startSession(subject, stage, grade, language)
                _uiState.value = LiveVoiceUiState.Active(elapsedSeconds = 0, lastNudge = null)
                timerJob = launch {
                    var secs = 0
                    while (true) {
                        delay(1000L)
                        secs += 1
                        if (_uiState.value is LiveVoiceUiState.Active) {
                            _uiState.value = LiveVoiceUiState.Active(secs, lastNudge)
                        } else {
                            break
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Live voice connection failed", e)
                _uiState.value = LiveVoiceUiState.Error(
                    e.localizedMessage ?: "Failed to start Live API voice conversation."
                )
            }
        }
    }

    fun sendQuickTopicNudge(prompt: String) {
        val current = _uiState.value as? LiveVoiceUiState.Active ?: return
        lastNudge = prompt
        _uiState.value = current.copy(lastNudge = prompt)
        viewModelScope.launch {
            try {
                liveRepo.sendTextPromptToLiveSession(prompt)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to send nudge to live voice session", e)
                _uiState.value = LiveVoiceUiState.Error(
                    e.localizedMessage ?: "Could not send topic to active voice session."
                )
            }
        }
    }

    fun stopVoiceConversation() {
        sessionJob?.cancel()
        timerJob?.cancel()
        viewModelScope.launch {
            liveRepo.stopSession()
            _uiState.value = LiveVoiceUiState.Idle
        }
    }

    override fun onCleared() {
        super.onCleared()
        sessionJob?.cancel()
        timerJob?.cancel()
    }
}
