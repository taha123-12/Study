package com.example.domain

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

enum class CurriculumStage(val titleEn: String, val titleAr: String) {
    PREPARATORY("Preparatory", "المرحلة الإعدادية"),
    THANAWIYA_2026("Thanawiya 2026", "الثانوية العامة ٢٠٢٦");

    companion object {
        fun fromRaw(raw: String?): CurriculumStage =
            entries.firstOrNull { it.name == raw } ?: THANAWIYA_2026
    }
}

enum class CurriculumBranch(val titleEn: String, val titleAr: String) {
    GENERAL("General", "عام"),
    SCIENTIFIC_SCIENCE("Scientific Science", "علمي علوم"),
    SCIENTIFIC_MATH("Scientific Math", "علمي رياضة"),
    LITERARY("Literary", "أدبي");

    companion object {
        fun fromRaw(raw: String?): CurriculumBranch =
            entries.firstOrNull { it.name == raw } ?: SCIENTIFIC_MATH
    }
}

enum class StudyLanguage(val label: String, val labelAr: String) {
    AR("Arabic", "عربي"),
    EN("English", "إنجليزي");

    companion object {
        fun fromRaw(raw: String?): StudyLanguage =
            entries.firstOrNull { it.name == raw } ?: AR
    }
}

@Keep
@IgnoreExtraProperties
data class UserStudyProfile(
    val userId: String = "",
    val displayName: String = "Student",
    val stage: String = CurriculumStage.THANAWIYA_2026.name,
    val grade: Int = 3,
    val branch: String = CurriculumBranch.SCIENTIFIC_MATH.name,
    val preferredLanguage: String = StudyLanguage.AR.name,
    val streakDays: Int = 1,
    val totalXp: Int = 0,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun stageEnum(): CurriculumStage = CurriculumStage.fromRaw(stage)
    fun branchEnum(): CurriculumBranch = CurriculumBranch.fromRaw(branch)
    fun languageEnum(): StudyLanguage = StudyLanguage.fromRaw(preferredLanguage)

    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "displayName" to displayName.take(100).ifBlank { "Student" },
        "stage" to stageEnum().name,
        "grade" to grade.coerceIn(1, 3),
        "branch" to branchEnum().name,
        "preferredLanguage" to languageEnum().name,
        "streakDays" to streakDays.coerceIn(0, 3650),
        "totalXp" to totalXp.coerceIn(0, 10_000_000),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class SavedStudyNote(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subjectId: String = "",
    val subjectName: String = "",
    val stage: String = CurriculumStage.THANAWIYA_2026.name,
    val grade: Int = 3,
    val topicTitle: String = "",
    val explanationMarkdown: String = "",
    val visualSceneJson: String? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "userId" to userId,
            "subjectId" to subjectId.take(64).ifBlank { "general" },
            "subjectName" to subjectName.take(100).ifBlank { "Study Note" },
            "stage" to CurriculumStage.fromRaw(stage).name,
            "grade" to grade.coerceIn(1, 3),
            "topicTitle" to topicTitle.take(200).ifBlank { "Untitled Lesson" },
            "explanationMarkdown" to explanationMarkdown.take(30000).ifBlank { "Saved note" },
            "visualSceneJson" to visualSceneJson?.take(50000)?.takeIf { it.isNotBlank() },
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}

@Keep
@IgnoreExtraProperties
data class QuizAttempt(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subjectId: String = "",
    val subjectName: String = "",
    val topicTitle: String = "",
    val score: Int = 0,
    val totalQuestions: Int = 5,
    val createdAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        val clampedTotal = totalQuestions.coerceIn(1, 100)
        val clampedScore = score.coerceIn(0, clampedTotal)
        return mapOf(
            "userId" to userId,
            "subjectId" to subjectId.take(64).ifBlank { "general" },
            "subjectName" to subjectName.take(100).ifBlank { "Quiz" },
            "topicTitle" to topicTitle.take(200).ifBlank { "Practice Quiz" },
            "score" to clampedScore,
            "totalQuestions" to clampedTotal,
            "createdAt" to FieldValue.serverTimestamp()
        )
    }
}
