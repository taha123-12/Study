package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.CurriculumBranch
import com.example.domain.CurriculumStage
import com.example.domain.CurriculumSubject
import com.example.domain.QuizAttempt
import com.example.domain.SavedStudyNote
import com.example.domain.StudyLanguage
import com.example.domain.UserStudyProfile
import com.example.ui.viewmodel.CloudListState
import com.example.ui.viewmodel.TrackSelection

@Composable
fun CurriculumHubScreen(
    track: TrackSelection,
    subjects: List<CurriculumSubject>,
    profileState: CloudListState<UserStudyProfile?>,
    notesState: CloudListState<List<SavedStudyNote>>,
    attemptsState: CloudListState<List<QuizAttempt>>,
    isDarkTheme: Boolean,
    onSelectStage: (CurriculumStage) -> Unit,
    onSelectGrade: (Int) -> Unit,
    onSelectBranch: (CurriculumBranch) -> Unit,
    onToggleLanguage: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onExplainSubject: (CurriculumSubject) -> Unit,
    onVoiceSubject: (CurriculumSubject) -> Unit,
    onQuizSubject: (CurriculumSubject) -> Unit,
    modifier: Modifier = Modifier
) {
    val profile = (profileState as? CloudListState.Success)?.data
    val savedCount = (notesState as? CloudListState.Success)?.data?.size ?: 0
    val quizCount = (attemptsState as? CloudListState.Success)?.data?.size ?: 0
    val xp = profile?.totalXp ?: 0

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Header + Controls
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (track.language == StudyLanguage.AR) "أهلاً بك يا بطل" else "Ready to Master 2026",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (track.language == StudyLanguage.AR) {
                            "منهج مصر ٢٠٢٦ • شرح بصري + صوتي مباشر"
                        } else {
                            "Egypt 2026 Curriculum • Visual & Live Voice"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    AssistChip(
                        onClick = onToggleLanguage,
                        label = {
                            Text(
                                text = if (track.language == StudyLanguage.AR) "AR / عربي" else "EN",
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Translate,
                                contentDescription = "Toggle explanation language",
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.testTag("language_toggle_chip")
                    )
                    IconButton(
                        onClick = onToggleDarkMode,
                        modifier = Modifier.testTag("dark_mode_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = "Toggle dark mode"
                        )
                    }
                }
            }
        }

        // Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_study_1796492107193),
                    contentDescription = "Study notebook and math curves banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.72f),
                                    Color.Black.copy(alpha = 0.25f)
                                )
                            )
                        )
                        .padding(16.dp)
                ) {
                    Column(
                        modifier = Modifier.align(Alignment.BottomStart)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.92f)
                        ) {
                            Text(
                                text = if (track.stage == CurriculumStage.THANAWIYA_2026) {
                                    "الثانوية العامة ٢٠٢٦ • النظام الجديد"
                                } else {
                                    "المرحلة الإعدادية • المنهج الكامل"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (track.language == StudyLanguage.AR) {
                                "ارسم المسائل، افهم خطوة بخطوة، واسأل صوتياً"
                            } else {
                                "Draw Math Montages, Snap Textbooks & Talk Live"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                    }
                }
            }
        }

        // Stats Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatMiniCard(
                    icon = Icons.Default.Bolt,
                    value = "$xp XP",
                    label = if (track.language == StudyLanguage.AR) "نقاط المذاكرة" else "Study XP",
                    modifier = Modifier.weight(1f)
                )
                StatMiniCard(
                    icon = Icons.Default.BookmarkAdded,
                    value = "$savedCount",
                    label = if (track.language == StudyLanguage.AR) "ملخصات محفوظة" else "Saved Notes",
                    modifier = Modifier.weight(1f)
                )
                StatMiniCard(
                    icon = Icons.Default.Quiz,
                    value = "$quizCount",
                    label = if (track.language == StudyLanguage.AR) "اختبارات مكتملة" else "Quizzes Done",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Separate Preparatory & Thanawiya Track Selectors
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = if (track.language == StudyLanguage.AR) "اختر المرحلة الدراسية" else "Select Educational Stage",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("stage_segmented_selector")
                    ) {
                        val stages = CurriculumStage.entries
                        stages.forEachIndexed { index, stage ->
                            SegmentedButton(
                                shape = SegmentedButtonDefaults.itemShape(index = index, count = stages.size),
                                selected = track.stage == stage,
                                onClick = { onSelectStage(stage) },
                                modifier = Modifier.testTag("stage_option_${stage.name.lowercase()}")
                            ) {
                                Text(
                                    text = if (track.language == StudyLanguage.AR) stage.titleAr else stage.titleEn,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Grade Selector (1, 2, 3)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf(1, 2, 3)) { gradeNum ->
                            val label = when (track.stage) {
                                CurriculumStage.PREPARATORY ->
                                    if (track.language == StudyLanguage.AR) "${gradeAr(gradeNum)} إعدادي" else "Prep $gradeNum"
                                CurriculumStage.THANAWIYA_2026 ->
                                    if (track.language == StudyLanguage.AR) "${gradeAr(gradeNum)} ثانوي" else "Sec $gradeNum"
                            }
                            FilterChip(
                                selected = track.grade == gradeNum,
                                onClick = { onSelectGrade(gradeNum) },
                                label = { Text(label) },
                                modifier = Modifier.testTag("grade_chip_$gradeNum")
                            )
                        }
                    }

                    // Thanawiya Branch Selector (Grades 2 & 3)
                    AnimatedVisibility(
                        visible = track.stage == CurriculumStage.THANAWIYA_2026 && track.grade >= 2
                    ) {
                        Column {
                            Spacer(modifier = Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                val branches = listOf(
                                    CurriculumBranch.SCIENTIFIC_SCIENCE,
                                    CurriculumBranch.SCIENTIFIC_MATH,
                                    CurriculumBranch.LITERARY
                                )
                                items(branches) { branch ->
                                    FilterChip(
                                        selected = track.branch == branch,
                                        onClick = { onSelectBranch(branch) },
                                        label = {
                                            Text(
                                                if (track.language == StudyLanguage.AR) branch.titleAr else branch.titleEn
                                            )
                                        },
                                        modifier = Modifier.testTag("branch_chip_${branch.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Subjects Header
        item {
            Text(
                text = if (track.language == StudyLanguage.AR) {
                    "المواد الدراسية (${subjects.size})"
                } else {
                    "Curriculum Subjects (${subjects.size})"
                },
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        items(subjects, key = { it.id }) { subject ->
            SubjectCard(
                subject = subject,
                language = track.language,
                onExplain = { onExplainSubject(subject) },
                onVoice = { onVoiceSubject(subject) },
                onQuiz = { onQuizSubject(subject) }
            )
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun StatMiniCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SubjectCard(
    subject: CurriculumSubject,
    language: StudyLanguage,
    onExplain: () -> Unit,
    onVoice: () -> Unit,
    onQuiz: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onExplain)
            .testTag("subject_card_${subject.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(subject.accentColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = subject.accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = subject.displayName(language),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (language == StudyLanguage.AR) subject.nameEn else subject.nameAr,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = subject.accentColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = subject.categoryTag,
                        style = MaterialTheme.typography.labelSmall,
                        color = subject.accentColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val previewTopic = subject.keyTopics(language).firstOrNull().orEmpty()
            if (previewTopic.isNotBlank()) {
                Text(
                    text = previewTopic,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(10.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssistChip(
                    onClick = onExplain,
                    label = {
                        Text(if (language == StudyLanguage.AR) "اشرح وارسم" else "Explain")
                    },
                    leadingIcon = {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    modifier = Modifier.testTag("explain_chip_${subject.id}")
                )
                AssistChip(
                    onClick = onVoice,
                    label = {
                        Text(if (language == StudyLanguage.AR) "صوت مباشر" else "Voice")
                    },
                    leadingIcon = {
                        Icon(Icons.Default.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    modifier = Modifier.testTag("voice_chip_${subject.id}")
                )
                AssistChip(
                    onClick = onQuiz,
                    label = {
                        Text(if (language == StudyLanguage.AR) "اختبار" else "Quiz")
                    },
                    leadingIcon = {
                        Icon(Icons.Default.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    modifier = Modifier.testTag("quiz_chip_${subject.id}")
                )
            }
        }
    }
}

private fun gradeAr(grade: Int): String = when (grade) {
    1 -> "أولى"
    2 -> "تانية"
    else -> "تالتة"
}
