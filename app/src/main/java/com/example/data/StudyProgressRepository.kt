package com.example.data

import com.example.domain.CurriculumBranch
import com.example.domain.CurriculumStage
import com.example.domain.QuizAttempt
import com.example.domain.SavedStudyNote
import com.example.domain.StudyLanguage
import com.example.domain.UserStudyProfile
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class StudyProgressRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeProfile(userId: String): Flow<UserStudyProfile?> = flow {
        if (userId.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserStudyProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureProfileInitialized(
        userId: String,
        displayName: String
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val docRef = db.collection("users").document(uid)
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                val initial = UserStudyProfile(
                    userId = uid,
                    displayName = displayName.ifBlank { "Student" }.take(100),
                    stage = CurriculumStage.THANAWIYA_2026.name,
                    grade = 3,
                    branch = CurriculumBranch.SCIENTIFIC_MATH.name,
                    preferredLanguage = StudyLanguage.AR.name,
                    streakDays = 1,
                    totalXp = 0
                )
                docRef.set(initial.toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateTrackPreference(
        userId: String,
        stage: CurriculumStage,
        grade: Int,
        branch: CurriculumBranch,
        language: StudyLanguage
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val clampedGrade = grade.coerceIn(1, 3)
            db.collection("users").document(uid).update(
                mapOf(
                    "stage" to stage.name,
                    "grade" to clampedGrade,
                    "branch" to branch.name,
                    "preferredLanguage" to language.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeNotes(userId: String): Flow<List<SavedStudyNote>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/notes"
        emitAll(
            db.collection("users").document(userId).collection("notes")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavedStudyNote::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveNote(
        userId: String,
        subjectId: String,
        subjectName: String,
        stage: CurriculumStage,
        grade: Int,
        topicTitle: String,
        explanationMarkdown: String,
        visualSceneJson: String?
    ): Result<Unit> {
        var docPath = "users/$userId/notes"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            require(topicTitle.isNotBlank()) { "Topic title must not be blank." }
            require(explanationMarkdown.isNotBlank()) { "Explanation must not be blank." }
            val docRef = db.collection("users").document(uid).collection("notes").document()
            docPath = docRef.path
            val note = SavedStudyNote(
                userId = uid,
                subjectId = subjectId,
                subjectName = subjectName,
                stage = stage.name,
                grade = grade,
                topicTitle = topicTitle,
                explanationMarkdown = explanationMarkdown,
                visualSceneJson = visualSceneJson
            )
            docRef.set(note.toCreateMap()).await()
            db.collection("users").document(uid).update(
                mapOf(
                    "totalXp" to FieldValue.increment(20L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteNote(userId: String, noteId: String): Result<Unit> {
        val docPath = "users/$userId/notes/$noteId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user delete." }
            require(noteId.isNotBlank()) { "Note ID must not be blank." }
            db.collection("users").document(uid)
                .collection("notes").document(noteId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeQuizAttempts(userId: String): Flow<List<QuizAttempt>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/quiz_attempts"
        emitAll(
            db.collection("users").document(userId).collection("quiz_attempts")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        QuizAttempt::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun recordQuizAttempt(
        userId: String,
        subjectId: String,
        subjectName: String,
        topicTitle: String,
        score: Int,
        totalQuestions: Int
    ): Result<Unit> {
        var docPath = "users/$userId/quiz_attempts"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val docRef = db.collection("users").document(uid).collection("quiz_attempts").document()
            docPath = docRef.path
            val attempt = QuizAttempt(
                userId = uid,
                subjectId = subjectId,
                subjectName = subjectName,
                topicTitle = topicTitle,
                score = score,
                totalQuestions = totalQuestions
            )
            docRef.set(attempt.toCreateMap()).await()
            val xpEarned = (score.coerceAtLeast(1) * 15).toLong()
            db.collection("users").document(uid).update(
                mapOf(
                    "totalXp" to FieldValue.increment(xpEarned),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }
}
