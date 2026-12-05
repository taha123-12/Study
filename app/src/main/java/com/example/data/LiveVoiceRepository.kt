package com.example.data

import android.Manifest
import android.util.Log
import androidx.annotation.RequiresPermission
import com.example.domain.CurriculumStage
import com.example.domain.CurriculumSubject
import com.example.domain.StudyLanguage
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.LiveSession
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.liveGenerationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val TAG = "LiveVoiceRepo"
private const val LIVE_MODEL_NAME = "gemini-4-live"

@OptIn(PublicPreviewAPI::class)
class LiveVoiceRepository {
    private var activeSession: LiveSession? = null

    @RequiresPermission(Manifest.permission.RECORD_AUDIO)
    suspend fun startSession(
        subject: CurriculumSubject,
        stage: CurriculumStage,
        grade: Int,
        language: StudyLanguage
    ) {
        withContext(Dispatchers.IO) {
            stopSession()
            val langInstruction = if (language == StudyLanguage.AR) {
                "Speak naturally in warm, clear Egyptian-friendly Arabic, explaining formulas and concepts step by step."
            } else {
                "Speak naturally in clear, friendly English, including Arabic curriculum terms when helpful."
            }
            val systemInstruction = content {
                text(
                    """
                    You are a live voice tutor in "Explain's AI for Idiots" helping an Egyptian student in ${stage.titleEn} Grade $grade studying ${subject.nameEn} (${subject.nameAr}) for the 2026 curriculum.
                    $langInstruction
                    Keep spoken turns concise, interactive, and encouraging — check the student's understanding and invite questions.
                    """.trimIndent()
                )
            }

            val liveModel = Firebase.ai(backend = GenerativeBackend.googleAI()).liveModel(
                modelName = LIVE_MODEL_NAME,
                generationConfig = liveGenerationConfig {
                    responseModality = ResponseModality.AUDIO
                    speechConfig = SpeechConfig(voice = Voice("Kore"))
                },
                systemInstruction = systemInstruction
            )

            try {
                val session = liveModel.connect()
                activeSession = session
                session.startAudioConversation()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start Live API voice session with $LIVE_MODEL_NAME", e)
                throw e
            }
        }
    }

    suspend fun sendTextPromptToLiveSession(text: String) {
        withContext(Dispatchers.IO) {
            val session = activeSession ?: return@withContext
            try {
                session.send(content("user") { text(text) })
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to send prompt to live session", e)
                throw e
            }
        }
    }

    suspend fun stopSession() {
        withContext(Dispatchers.IO) {
            val session = activeSession
            activeSession = null
            if (session != null) {
                try {
                    session.stopAudioConversation()
                } catch (e: Exception) {
                    Log.w(TAG, "Error stopping audio conversation", e)
                }
                try {
                    session.close()
                } catch (e: Exception) {
                    Log.w(TAG, "Error closing live session", e)
                }
            }
        }
    }
}
