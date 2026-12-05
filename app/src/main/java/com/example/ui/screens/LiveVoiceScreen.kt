package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.domain.CurriculumSubject
import com.example.domain.StudyLanguage
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.viewmodel.LiveVoiceUiState
import com.example.ui.viewmodel.TrackSelection

@SuppressLint("MissingPermission")
@Composable
fun LiveVoiceScreen(
    track: TrackSelection,
    subjects: List<CurriculumSubject>,
    activeSubject: CurriculumSubject,
    voiceState: LiveVoiceUiState,
    onSelectSubject: (String) -> Unit,
    onStartVoice: () -> Unit,
    onStopVoice: () -> Unit,
    onSendNudge: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var permissionDeniedMsg by remember { mutableStateOf<String?>(null) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedMsg = null
            onStartVoice()
        } else {
            permissionDeniedMsg = context.getString(R.string.mic_permission_rationale)
        }
    }

    val isActive = voiceState is LiveVoiceUiState.Active
    val isConnecting = voiceState is LiveVoiceUiState.Connecting

    val infiniteTransition = rememberInfiniteTransition(label = "voice_pulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.78f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (track.language == StudyLanguage.AR) "المعلم الصوتي المباشر" else "Live Voice Tutor",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = if (track.language == StudyLanguage.AR) {
                        "تحدث بصوتك مع gemini-4-live واحصل على شرح فوري بالعربية أو الإنجليزية"
                    } else {
                        "Real-time voice conversation powered by gemini-4-live (Live API)"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(subjects, key = { it.id }) { subject ->
                    FilterChip(
                        selected = subject.id == activeSubject.id,
                        onClick = { onSelectSubject(subject.id) },
                        enabled = !isActive && !isConnecting,
                        label = { Text(subject.displayName(track.language)) },
                        modifier = Modifier.testTag("voice_subject_chip_${subject.id}")
                    )
                }
            }
        }

        item {
            val primaryColor = MaterialTheme.colorScheme.secondary
            val ringColor = MaterialTheme.colorScheme.primary

            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = "${activeSubject.displayName(track.language)} • ${track.stage.titleEn} G${track.grade}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Box(
                        modifier = Modifier.size(180.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val baseRadius = size.minDimension / 3.1f
                            val scale = if (isActive) pulse else 1f
                            drawCircle(
                                color = primaryColor.copy(alpha = if (isActive) 0.16f else 0.08f),
                                radius = baseRadius * scale * 1.45f
                            )
                            drawCircle(
                                color = ringColor.copy(alpha = if (isActive) 0.35f else 0.18f),
                                radius = baseRadius * scale * 1.15f,
                                style = Stroke(width = 4f)
                            )
                            drawCircle(
                                color = if (isActive) primaryColor else ringColor,
                                radius = baseRadius * 0.85f
                            )
                        }

                        if (isConnecting) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(36.dp)
                            )
                        } else {
                            Icon(
                                imageVector = if (isActive) Icons.Default.GraphicEq else Icons.Default.Mic,
                                contentDescription = "Live voice status icon",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(44.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    when (voiceState) {
                        is LiveVoiceUiState.Idle -> {
                            Text(
                                text = if (track.language == StudyLanguage.AR) {
                                    "اضغط ابدأ التحدث لفتح جلسة صوتية تفاعلية"
                                } else {
                                    "Tap Start Conversation to speak in real time"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                textAlign = TextAlign.Center
                            )
                        }
                        is LiveVoiceUiState.Connecting -> {
                            Text(
                                text = if (track.language == StudyLanguage.AR) "جاري الاتصال بالمعلم الصوتي…" else "Connecting to Live API…",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        is LiveVoiceUiState.Active -> {
                            val mins = voiceState.elapsedSeconds / 60
                            val secs = voiceState.elapsedSeconds % 60
                            Text(
                                text = String.format("%02d:%02d", mins, secs),
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (track.language == StudyLanguage.AR) {
                                    "الميكروفون مفتوح — اسأل أي سؤال أو قاطع الشرح في أي وقت"
                                } else {
                                    "Listening live — ask any question or interrupt naturally"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            if (voiceState.lastNudge != null) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.tertiaryContainer
                                ) {
                                    Text(
                                        text = "Sent: ${voiceState.lastNudge}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                        is LiveVoiceUiState.Error -> {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = voiceState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }

                    if (permissionDeniedMsg != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = permissionDeniedMsg.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = {
                            if (isActive || isConnecting) {
                                onStopVoice()
                            } else {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    permissionDeniedMsg = null
                                    onStartVoice()
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isActive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("live_voice_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (isActive) Icons.Default.CallEnd else Icons.Default.Mic,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when {
                                isActive -> if (track.language == StudyLanguage.AR) "إنهاء المكالمة" else "End Voice Session"
                                isConnecting -> if (track.language == StudyLanguage.AR) "إلغاء" else "Cancel"
                                else -> if (track.language == StudyLanguage.AR) "ابدأ المحادثة الصوتية" else "Start Live Voice Conversation"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Quick spoken nudges while live
        if (isActive) {
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (track.language == StudyLanguage.AR) "أوامر سريعة للمعلم أثناء المكالمة:" else "Quick Live Prompts:",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    val prompts = if (track.language == StudyLanguage.AR) {
                        listOf("اشرحلي الفكرة ببساطة", "اديني مثال من امتحان ٢٠٢٦", "اختبرني بسؤال شفوي")
                    } else {
                        listOf("Explain this more simply", "Give a 2026 exam example", "Quiz me verbally")
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        prompts.forEachIndexed { idx, p ->
                            AssistChip(
                                onClick = { onSendNudge(p) },
                                label = { Text(p, maxLines = 1) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("voice_nudge_$idx")
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
