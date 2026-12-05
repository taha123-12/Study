package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.CurriculumSubject
import com.example.domain.QuizAttempt
import com.example.domain.SavedStudyNote
import com.example.domain.StudyLanguage
import com.example.ui.viewmodel.CloudListState
import com.example.ui.viewmodel.QuizUiState
import com.example.ui.viewmodel.TrackSelection

@Composable
fun QuizScreen(
    track: TrackSelection,
    subjects: List<CurriculumSubject>,
    activeSubject: CurriculumSubject,
    quizState: QuizUiState,
    onSelectSubject: (String) -> Unit,
    onGenerateQuiz: (String) -> Unit,
    onSelectAnswer: (Int, Int) -> Unit,
    onSubmitQuiz: () -> Unit,
    onResetQuiz: () -> Unit,
    modifier: Modifier = Modifier
) {
    var topicInput by remember(activeSubject.id) {
        mutableStateOf(activeSubject.keyTopics(track.language).firstOrNull().orEmpty())
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = if (track.language == StudyLanguage.AR) "اختبارات النظام الجديد ٢٠٢٦" else "2026 Exam Practice Quizzes",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(subjects, key = { it.id }) { subject ->
                    FilterChip(
                        selected = subject.id == activeSubject.id,
                        onClick = { onSelectSubject(subject.id) },
                        label = { Text(subject.displayName(track.language)) },
                        modifier = Modifier.testTag("quiz_subject_chip_${subject.id}")
                    )
                }
            }
        }

        when (quizState) {
            is QuizUiState.Idle, is QuizUiState.Error -> {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            OutlinedTextField(
                                value = topicInput,
                                onValueChange = { topicInput = it },
                                label = {
                                    Text(if (track.language == StudyLanguage.AR) "موضوع الاختبار" else "Quiz Topic")
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("quiz_topic_input")
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(activeSubject.keyTopics(track.language)) { t ->
                                    AssistChip(
                                        onClick = { topicInput = t },
                                        label = { Text(t) }
                                    )
                                }
                            }
                            if (quizState is QuizUiState.Error) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = quizState.message,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { onGenerateQuiz(topicInput) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("generate_quiz_button")
                            ) {
                                Icon(Icons.Default.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (track.language == StudyLanguage.AR) "ابدأ اختبار من ٥ أسئلة" else "Start 5-Question Quiz",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
            is QuizUiState.Loading -> {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = if (track.language == StudyLanguage.AR) "جاري إعداد أسئلة الاختبار…" else "Generating 2026 exam questions…"
                            )
                        }
                    }
                }
            }
            is QuizUiState.Active -> {
                if (quizState.isSubmitted) {
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quiz_result_card")
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = if (track.language == StudyLanguage.AR) {
                                        "نتيجتك: ${quizState.score} من ${quizState.quiz.questions.size}"
                                    } else {
                                        "Score: ${quizState.score} / ${quizState.quiz.questions.size}"
                                    },
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                if (quizState.syncMessage != null) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = quizState.syncMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = onResetQuiz,
                                    modifier = Modifier.testTag("new_quiz_button")
                                ) {
                                    Text(if (track.language == StudyLanguage.AR) "اختبار جديد" else "New Quiz")
                                }
                            }
                        }
                    }
                }

                items(quizState.quiz.questions.size) { qIndex ->
                    val q = quizState.quiz.questions[qIndex]
                    val chosen = quizState.selectedAnswers[qIndex]
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "${q.number}. ${q.question}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            q.options.forEachIndexed { optIdx, optText ->
                                val isSelected = chosen == optIdx
                                val isCorrectOpt = q.correctIndex == optIdx
                                val rowBg = when {
                                    !quizState.isSubmitted && isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                    quizState.isSubmitted && isCorrectOpt -> MaterialTheme.colorScheme.secondaryContainer
                                    quizState.isSubmitted && isSelected && !isCorrectOpt -> MaterialTheme.colorScheme.errorContainer
                                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = rowBg,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp)
                                        .clickable(enabled = !quizState.isSubmitted) {
                                            onSelectAnswer(qIndex, optIdx)
                                        }
                                        .testTag("quiz_q${qIndex}_opt$optIdx")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(
                                            selected = isSelected,
                                            onClick = if (quizState.isSubmitted) null else {
                                                { onSelectAnswer(qIndex, optIdx) }
                                            }
                                        )
                                        Text(
                                            text = optText,
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                            if (quizState.isSubmitted && q.explanation.isNotBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.tertiaryContainer
                                ) {
                                    Text(
                                        text = q.explanation,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (!quizState.isSubmitted) {
                    item {
                        Button(
                            onClick = onSubmitQuiz,
                            enabled = quizState.selectedAnswers.size == quizState.quiz.questions.size,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("submit_quiz_button")
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (track.language == StudyLanguage.AR) "تصحيح الاختبار فوراً" else "Grade Quiz Now",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
fun VaultScreen(
    language: StudyLanguage,
    notesState: CloudListState<List<SavedStudyNote>>,
    attemptsState: CloudListState<List<QuizAttempt>>,
    userEmail: String?,
    onOpenNote: (SavedStudyNote) -> Unit,
    onDeleteNote: (String) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (language == StudyLanguage.AR) "خزنة المذاكرة السحابية" else "Cloud Study Vault",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    if (!userEmail.isNullOrBlank()) {
                        Text(
                            text = userEmail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (language == StudyLanguage.AR) "خروج" else "Sign Out")
                }
            }
        }

        item {
            Text(
                text = if (language == StudyLanguage.AR) "الدروس والرسومات المحفوظة" else "Saved Lessons & Canvas Diagrams",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }

        when (notesState) {
            is CloudListState.Loading -> {
                item { CircularProgressIndicator() }
            }
            is CloudListState.Error -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = notesState.message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
            is CloudListState.Success -> {
                if (notesState.data.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (language == StudyLanguage.AR) {
                                    "لا توجد ملاحظات محفوظة بعد. احفظ أي شرح أو رسم بياني من الاستوديو الذكي."
                                } else {
                                    "No saved notes yet. Save any explanation or Canvas montage from the AI Studio."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(notesState.data, key = { it.id }) { note ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenNote(note) }
                                .testTag("saved_note_${note.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = note.subjectName,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                        if (!note.visualSceneJson.isNullOrBlank()) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Icon(
                                                Icons.Default.Draw,
                                                contentDescription = "Includes Canvas diagram",
                                                tint = MaterialTheme.colorScheme.tertiary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = note.topicTitle,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteNote(note.id) },
                                    modifier = Modifier.testTag("delete_note_${note.id}")
                                ) {
                                    Icon(
                                        Icons.Default.DeleteOutline,
                                        contentDescription = "Delete saved note"
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (language == StudyLanguage.AR) "سجل الاختبارات" else "Recent Quiz Scores",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }

        when (attemptsState) {
            is CloudListState.Loading -> {
                item { CircularProgressIndicator() }
            }
            is CloudListState.Error -> {
                item {
                    Text(
                        text = attemptsState.message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            is CloudListState.Success -> {
                if (attemptsState.data.isEmpty()) {
                    item {
                        Text(
                            text = if (language == StudyLanguage.AR) "لم تكمل أي اختبار بعد." else "No completed quizzes yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(attemptsState.data.take(10), key = { it.id }) { attempt ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = attempt.topicTitle,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = attempt.subjectName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = "${attempt.score}/${attempt.totalQuestions}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
