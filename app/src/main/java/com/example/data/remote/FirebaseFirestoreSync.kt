package com.example.data.remote

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.local.*
import com.google.android.gms.tasks.Task
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

object FirebaseFirestoreSync {
    private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var firestoreInstance: FirebaseFirestore? = null
    private val activeListeners = mutableListOf<ListenerRegistration>()

    private val _bannerSlideSecondsFlow = MutableStateFlow<Int?>(null)
    val bannerSlideSecondsFlow: StateFlow<Int?> = _bannerSlideSecondsFlow.asStateFlow()

    fun initialize(context: Context) {
        if (firestoreInstance == null) {
            synchronized(this) {
                if (firestoreInstance == null) {
                    val databaseId = context.applicationContext.getString(R.string.firestore_database_id)
                    firestoreInstance = FirebaseFirestore.getInstance(databaseId)
                }
            }
        }
    }

    internal fun requireDb(): FirebaseFirestore {
        return firestoreInstance
            ?: throw IllegalStateException("FirebaseFirestoreSync.initialize(context) must be called before accessing Firestore.")
    }

    private fun currentUid(): String? {
        return try {
            Firebase.auth.currentUser?.uid?.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    fun hasAuthenticatedUser(): Boolean = !currentUid().isNullOrBlank()

    private val BOOTSTRAPPED_ADMIN_EMAILS = setOf(
        "shaibu5278@gmail.com",
        "shaibusulemana@gmail.com"
    )

    fun isBootstrappedAdminEmail(email: String): Boolean {
        return email.trim().lowercase() in BOOTSTRAPPED_ADMIN_EMAILS
    }

    private fun isBootstrappedAdmin(): Boolean {
        val user = try {
            Firebase.auth.currentUser
        } catch (_: Exception) {
            null
        } ?: return false
        return user.isEmailVerified && isBootstrappedAdminEmail(user.email ?: "")
    }

    private suspend fun <T> Task<T>.awaitTask(): T? = suspendCancellableCoroutine { continuation ->
        addOnCompleteListener { task ->
            if (!continuation.isActive) return@addOnCompleteListener
            if (task.isSuccessful) {
                continuation.resume(task.result)
            } else {
                continuation.resumeWithException(task.exception ?: RuntimeException("Task failed with unknown error"))
            }
        }
    }

    suspend fun fetchUserById(userId: String): UserEntity? {
        if (userId.isBlank() || currentUid() == null) return null
        val path = "users/$userId"
        return try {
            val doc = requireDb().collection("users").document(userId).get().awaitTask() ?: return null
            if (!doc.exists()) return null
            UserEntity(
                id = doc.id,
                fullName = doc.getString("fullName") ?: "",
                phoneNumber = doc.getString("phoneNumber") ?: "",
                email = doc.getString("email") ?: "",
                region = doc.getString("region") ?: "",
                constituency = doc.getString("constituency") ?: "",
                role = doc.getString("role") ?: "User",
                status = doc.getString("status") ?: "Active",
                profilePhoto = doc.getString("profilePhoto") ?: "",
                passwordHash = doc.getString("passwordHash") ?: "",
                languagePreference = doc.getString("languagePreference") ?: "English",
                createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis(),
                updatedAt = doc.getLong("updatedAt") ?: System.currentTimeMillis()
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            null
        }
    }

    suspend fun pushUser(user: UserEntity) {
        val path = "users/${user.id}"
        try {
            val userMap = mapOf(
                "id" to user.id,
                "fullName" to user.fullName,
                "phoneNumber" to user.phoneNumber,
                "email" to user.email,
                "region" to user.region,
                "constituency" to user.constituency,
                "role" to user.role,
                "status" to user.status,
                "profilePhoto" to user.profilePhoto,
                "passwordHash" to user.passwordHash,
                "languagePreference" to user.languagePreference,
                "createdAt" to user.createdAt,
                "updatedAt" to user.updatedAt
            )
            requireDb().collection("users").document(user.id).set(userMap).awaitTask()
            Log.d("FirebaseSync", "Successfully pushed user to Firestore: ${user.fullName}")
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            throw e
        }
    }

    suspend fun pushCategory(category: CategoryEntity) {
        val path = "categories/${category.id}"
        try {
            val categoryMap = mapOf(
                "id" to category.id,
                "categoryName" to category.categoryName,
                "categoryImage" to category.categoryImage,
                "description" to category.description
            )
            requireDb().collection("categories").document(category.id).set(categoryMap).awaitTask()
            Log.d("FirebaseSync", "Successfully pushed category to Firestore: ${category.categoryName}")
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            throw e
        }
    }

    suspend fun pushQuiz(quiz: QuizEntity) {
        val path = "quizzes/${quiz.id}"
        try {
            val quizMap = mapOf(
                "id" to quiz.id,
                "categoryId" to quiz.categoryId,
                "title" to quiz.title,
                "description" to quiz.description,
                "imageUrl" to quiz.imageUrl,
                "sponsorName" to quiz.sponsorName,
                "sponsorLogo" to quiz.sponsorLogo,
                "accessCode" to quiz.accessCode,
                "timeLimitMinutes" to quiz.timeLimitMinutes,
                "startDate" to quiz.startDate,
                "endDate" to quiz.endDate,
                "totalQuestions" to quiz.totalQuestions,
                "createdBy" to quiz.createdBy,
                "sponsorId" to quiz.sponsorId,
                "maxAttempts" to quiz.maxAttempts,
                "active" to quiz.active
            )
            requireDb().collection("quizzes").document(quiz.id).set(quizMap).awaitTask()
            Log.d("FirebaseSync", "Successfully pushed quiz to Firestore: ${quiz.title}")
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            throw e
        }
    }

    suspend fun pushQuestion(question: QuestionEntity) {
        val path = "questions/${question.id}"
        try {
            val questionMap = mapOf(
                "id" to question.id,
                "quizId" to question.quizId,
                "questionText" to question.questionText,
                "optionA" to question.optionA,
                "optionB" to question.optionB,
                "optionC" to question.optionC,
                "optionD" to question.optionD,
                "correctAnswer" to question.correctAnswer,
                "explanation" to question.explanation,
                "imageUrl" to question.imageUrl
            )
            requireDb().collection("questions").document(question.id).set(questionMap).awaitTask()
            Log.d("FirebaseSync", "Successfully pushed question to Firestore: ${question.id}")
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            throw e
        }
    }

    suspend fun pushQuizAttempt(attempt: QuizAttemptEntity) {
        val path = "attempts/${attempt.id}"
        try {
            val attemptMap = mapOf(
                "id" to attempt.id,
                "userId" to attempt.userId,
                "quizId" to attempt.quizId,
                "score" to attempt.score,
                "completionTimeSeconds" to attempt.completionTimeSeconds,
                "startedAt" to attempt.startedAt,
                "submittedAt" to attempt.submittedAt
            )
            requireDb().collection("attempts").document(attempt.id).set(attemptMap).awaitTask()
            Log.d("FirebaseSync", "Successfully pushed quiz attempt to Firestore: ${attempt.id}")
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            throw e
        }
    }

    suspend fun pushLeaderboardEntry(entry: LeaderboardEntity) {
        val path = "leaderboard/${entry.id}"
        try {
            val entryMap = mapOf(
                "id" to entry.id,
                "userId" to entry.userId,
                "userFullName" to entry.userFullName,
                "quizId" to entry.quizId,
                "categoryId" to entry.categoryId,
                "score" to entry.score,
                "completionTimeSeconds" to entry.completionTimeSeconds,
                "ranking" to entry.ranking,
                "timePeriod" to entry.timePeriod,
                "region" to entry.region,
                "constituency" to entry.constituency
            )
            requireDb().collection("leaderboard").document(entry.id).set(entryMap).awaitTask()
            Log.d("FirebaseSync", "Successfully pushed leaderboard entry to Firestore: ${entry.userFullName}")
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            throw e
        }
    }

    suspend fun pushSponsor(sponsor: SponsorEntity) {
        val path = "sponsors/${sponsor.id}"
        try {
            val sponsorMap = mapOf(
                "id" to sponsor.id,
                "name" to sponsor.name,
                "logoUrl" to sponsor.logoUrl,
                "description" to sponsor.description
            )
            requireDb().collection("sponsors").document(sponsor.id).set(sponsorMap).awaitTask()
            Log.d("FirebaseSync", "Successfully pushed sponsor to Firestore: ${sponsor.name}")
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            throw e
        }
    }

    suspend fun pushAnnouncement(announcement: AnnouncementEntity) {
        val path = "announcements/${announcement.id}"
        try {
            val map = mapOf(
                "id" to announcement.id,
                "title" to announcement.title,
                "content" to announcement.content,
                "imageUrl" to announcement.imageUrl,
                "linkUrl" to announcement.linkUrl,
                "linkLabel" to announcement.linkLabel,
                "active" to announcement.active
            )
            requireDb().collection("announcements").document(announcement.id).set(map).awaitTask()
            Log.d("FirebaseSync", "Successfully pushed announcement to Firestore: ${announcement.title}")
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            throw e
        }
    }

    suspend fun pushAuditLog(log: AuditLogEntity) {
        val path = "audit_logs/${log.id}"
        try {
            val logMap = mapOf(
                "id" to log.id,
                "adminId" to log.adminId,
                "adminName" to log.adminName,
                "action" to log.action,
                "target" to log.target,
                "timestamp" to log.timestamp
            )
            requireDb().collection("audit_logs").document(log.id).set(logMap).awaitTask()
            Log.d("FirebaseSync", "Successfully pushed audit log to Firestore: ${log.action}")
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            throw e
        }
    }

    suspend fun performanceCompleteSync(quizAppDao: QuizAppDao, isAdmin: Boolean = false): Result<Unit> {
        val uid = currentUid()
            ?: return Result.success(Unit)
        val effectiveAdmin = isAdmin || isBootstrappedAdmin()

        return try {
            val db = requireDb()
            Log.d("FirebaseSync", "Initializing remote sync (PULL from Firestore, admin=$effectiveAdmin)...")

            // 1. Fetch categories
            try {
                val categoriesSnap = db.collection("categories").get().awaitTask()
                if (categoriesSnap != null && !categoriesSnap.isEmpty) {
                    for (doc in categoriesSnap.documents) {
                        quizAppDao.insertCategory(
                            CategoryEntity(
                                id = doc.id,
                                categoryName = doc.getString("categoryName") ?: "",
                                categoryImage = doc.getString("categoryImage") ?: "",
                                description = doc.getString("description") ?: ""
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.LIST, "categories")
                throw e
            }

            // 2. Fetch users (admins fetch all; regular users fetch only their own doc)
            if (effectiveAdmin) {
                try {
                    val usersSnap = db.collection("users").get().awaitTask()
                    if (usersSnap != null && !usersSnap.isEmpty) {
                        for (doc in usersSnap.documents) {
                            quizAppDao.insertUser(
                                UserEntity(
                                    id = doc.id,
                                    fullName = doc.getString("fullName") ?: "",
                                    phoneNumber = doc.getString("phoneNumber") ?: "",
                                    email = doc.getString("email") ?: "",
                                    region = doc.getString("region") ?: "",
                                    constituency = doc.getString("constituency") ?: "",
                                    role = doc.getString("role") ?: "User",
                                    status = doc.getString("status") ?: "Active",
                                    profilePhoto = doc.getString("profilePhoto") ?: "",
                                    passwordHash = doc.getString("passwordHash") ?: "",
                                    languagePreference = doc.getString("languagePreference") ?: "English",
                                    createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis(),
                                    updatedAt = doc.getLong("updatedAt") ?: System.currentTimeMillis()
                                )
                            )
                        }
                    }
                } catch (e: Exception) {
                    handleFirestoreError(e, OperationType.LIST, "users")
                    throw e
                }
            } else {
                fetchUserById(uid)?.let { quizAppDao.insertUser(it) }
            }

            // 3. Fetch quizzes
            try {
                val quizzesSnap = db.collection("quizzes").get().awaitTask()
                if (quizzesSnap != null && !quizzesSnap.isEmpty) {
                    for (doc in quizzesSnap.documents) {
                        quizAppDao.insertQuiz(
                            QuizEntity(
                                id = doc.id,
                                categoryId = doc.getString("categoryId") ?: "",
                                title = doc.getString("title") ?: "",
                                description = doc.getString("description") ?: "",
                                imageUrl = doc.getString("imageUrl") ?: "",
                                sponsorName = doc.getString("sponsorName") ?: "",
                                sponsorLogo = doc.getString("sponsorLogo") ?: "",
                                accessCode = doc.getString("accessCode") ?: "",
                                timeLimitMinutes = doc.getLong("timeLimitMinutes")?.toInt() ?: 15,
                                startDate = doc.getString("startDate") ?: "",
                                endDate = doc.getString("endDate") ?: "",
                                totalQuestions = doc.getLong("totalQuestions")?.toInt() ?: 10,
                                createdBy = doc.getString("createdBy") ?: "",
                                sponsorId = doc.getString("sponsorId") ?: "",
                                maxAttempts = doc.getLong("maxAttempts")?.toInt() ?: 3,
                                active = doc.getBoolean("active") ?: true
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.LIST, "quizzes")
                throw e
            }

            // 4. Fetch questions
            try {
                val questionsSnap = db.collection("questions").get().awaitTask()
                if (questionsSnap != null && !questionsSnap.isEmpty) {
                    val qList = questionsSnap.documents.map { doc ->
                        QuestionEntity(
                            id = doc.id,
                            quizId = doc.getString("quizId") ?: "",
                            questionText = doc.getString("questionText") ?: "",
                            optionA = doc.getString("optionA") ?: "",
                            optionB = doc.getString("optionB") ?: "",
                            optionC = doc.getString("optionC") ?: "",
                            optionD = doc.getString("optionD") ?: "",
                            correctAnswer = doc.getString("correctAnswer") ?: "",
                            explanation = doc.getString("explanation") ?: "",
                            imageUrl = doc.getString("imageUrl") ?: ""
                        )
                    }
                    if (qList.isNotEmpty()) quizAppDao.insertQuestions(qList)
                }
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.LIST, "questions")
                throw e
            }

            // 5. Fetch leaderboard
            try {
                val leaderboardSnap = db.collection("leaderboard").get().awaitTask()
                if (leaderboardSnap != null && !leaderboardSnap.isEmpty) {
                    val lEntries = leaderboardSnap.documents.map { doc ->
                        LeaderboardEntity(
                            id = doc.id,
                            userId = doc.getString("userId") ?: "",
                            userFullName = doc.getString("userFullName") ?: "",
                            quizId = doc.getString("quizId"),
                            categoryId = doc.getString("categoryId"),
                            score = doc.getLong("score")?.toInt() ?: 0,
                            completionTimeSeconds = doc.getLong("completionTimeSeconds") ?: 0L,
                            ranking = doc.getLong("ranking")?.toInt() ?: 0,
                            timePeriod = doc.getString("timePeriod") ?: "Global",
                            region = doc.getString("region") ?: "",
                            constituency = doc.getString("constituency") ?: ""
                        )
                    }
                    if (lEntries.isNotEmpty()) quizAppDao.insertLeaderboardEntries(lEntries)
                }
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.LIST, "leaderboard")
                throw e
            }

            // 6. Fetch sponsors
            try {
                val sponsorsSnap = db.collection("sponsors").get().awaitTask()
                if (sponsorsSnap != null && !sponsorsSnap.isEmpty) {
                    for (doc in sponsorsSnap.documents) {
                        quizAppDao.insertSponsor(
                            SponsorEntity(
                                id = doc.id,
                                name = doc.getString("name") ?: "",
                                logoUrl = doc.getString("logoUrl") ?: "",
                                description = doc.getString("description") ?: ""
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.LIST, "sponsors")
                throw e
            }

            // 7. Fetch announcements
            try {
                val announcementsSnap = db.collection("announcements").get().awaitTask()
                if (announcementsSnap != null && !announcementsSnap.isEmpty) {
                    for (doc in announcementsSnap.documents) {
                        quizAppDao.insertAnnouncement(
                            AnnouncementEntity(
                                id = doc.id,
                                title = doc.getString("title") ?: "",
                                content = doc.getString("content") ?: "",
                                imageUrl = doc.getString("imageUrl"),
                                linkUrl = doc.getString("linkUrl"),
                                linkLabel = doc.getString("linkLabel"),
                                active = doc.getBoolean("active") ?: true
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.LIST, "announcements")
                throw e
            }

            // 8. Fetch audit logs (admins only)
            if (effectiveAdmin) {
                try {
                    val logsSnap = db.collection("audit_logs").get().awaitTask()
                    if (logsSnap != null && !logsSnap.isEmpty) {
                        for (doc in logsSnap.documents) {
                            quizAppDao.insertAuditLog(
                                AuditLogEntity(
                                    id = doc.id,
                                    adminId = doc.getString("adminId") ?: "",
                                    adminName = doc.getString("adminName") ?: "",
                                    action = doc.getString("action") ?: "",
                                    target = doc.getString("target") ?: "",
                                    timestamp = doc.getLong("timestamp") ?: System.currentTimeMillis()
                                )
                            )
                        }
                    }
                } catch (e: Exception) {
                    handleFirestoreError(e, OperationType.LIST, "audit_logs")
                    throw e
                }
            }

            // 9. Fetch quiz attempts (scoped to own UID for non-admins)
            try {
                val attemptsQuery = if (effectiveAdmin) {
                    db.collection("attempts")
                } else {
                    db.collection("attempts").whereEqualTo("userId", uid)
                }
                val attemptsSnap = attemptsQuery.get().awaitTask()
                if (attemptsSnap != null && !attemptsSnap.isEmpty) {
                    for (doc in attemptsSnap.documents) {
                        quizAppDao.insertAttempt(
                            QuizAttemptEntity(
                                id = doc.id,
                                userId = doc.getString("userId") ?: "",
                                quizId = doc.getString("quizId") ?: "",
                                score = doc.getLong("score")?.toInt() ?: 0,
                                completionTimeSeconds = doc.getLong("completionTimeSeconds") ?: 0L,
                                startedAt = doc.getLong("startedAt") ?: 0L,
                                submittedAt = doc.getLong("submittedAt") ?: 0L
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.LIST, "attempts")
                throw e
            }

            Log.d("FirebaseSync", "Remote database sync (PULL) completed successfully.")
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.e("FirebaseSync", "Error pulling during complete sync: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun runDiagnostics(): Result<String> {
        val uid = currentUid()
            ?: return Result.failure(Exception("Please sign in with Google first before running Firebase diagnostics."))
        val testDocId = "test_diag_" + System.currentTimeMillis()
        val path = "diagnostics/$testDocId"
        return try {
            val db = requireDb()
            val testMap = mapOf(
                "status" to "healthy",
                "timestamp" to System.currentTimeMillis(),
                "device" to android.os.Build.MODEL
            )

            db.collection("diagnostics").document(testDocId).set(testMap).awaitTask()
            val doc = db.collection("diagnostics").document(testDocId).get().awaitTask()
            if (doc == null || !doc.exists()) {
                throw Exception("Written test document could not be retrieved from Firestore.")
            }
            db.collection("diagnostics").document(testDocId).delete().awaitTask()

            Result.success("Success! Firebase connection is fully functional (signed in as $uid) and writing to the named Firestore database is allowed.")
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            val msg = e.message ?: "Unknown error"
            val resolution = when {
                msg.contains("PERMISSION_DENIED", ignoreCase = true) ->
                    "PERMISSION_DENIED: Diagnostics write access is restricted to Admin accounts in firestore.rules."
                msg.contains("UNAVAILABLE", ignoreCase = true) ->
                    "UNAVAILABLE: Cannot connect to Firestore.\n\nResolution: Check your internet connection and verify the Firestore database for project 'gen-lang-client-0029316816'."
                else -> "Error: $msg\n\nResolution: Verify google-services.json matches package 'com.aistudio.quizapp.abcdef' and that you are signed in with Google."
            }
            Result.failure(Exception(resolution))
        }
    }

    suspend fun forceUploadAll(quizAppDao: QuizAppDao): Result<String> {
        if (currentUid() == null) {
            return Result.failure(Exception("Please sign in with Google before uploading to Firestore."))
        }
        return try {
            val categoriesList = quizAppDao.getAllCategoriesFlow().first()
            val usersList = quizAppDao.getAllUsersFlow().first()
            val quizzesList = quizAppDao.getAllQuizzesFlow().first()
            val sponsorsList = quizAppDao.getAllSponsorsFlow().first()
            val announcementsList = quizAppDao.getAllAnnouncementsFlow().first()
            val auditLogsList = quizAppDao.getAllAuditLogsFlow().first()

            var catCount = 0
            var userCount = 0
            var quizCount = 0
            var qnCount = 0
            var spCount = 0
            var anCount = 0
            var logCount = 0

            for (cat in categoriesList) {
                pushCategory(cat); catCount++
            }
            for (user in usersList) {
                pushUser(user); userCount++
            }
            for (quiz in quizzesList) {
                pushQuiz(quiz); quizCount++
                val questions = quizAppDao.getQuestionsByQuiz(quiz.id)
                for (question in questions) {
                    pushQuestion(question); qnCount++
                }
            }
            for (sponsor in sponsorsList) {
                pushSponsor(sponsor); spCount++
            }
            for (announcement in announcementsList) {
                pushAnnouncement(announcement); anCount++
            }
            for (log in auditLogsList) {
                pushAuditLog(log); logCount++
            }

            val attemptsList = quizAppDao.getAllAttemptsFlow().first()
            val leaderboardList = quizAppDao.getGlobalLeaderboardFlow().first()
            var attemptCount = 0
            var leaderboardCount = 0
            for (attempt in attemptsList) {
                pushQuizAttempt(attempt); attemptCount++
            }
            for (entry in leaderboardList) {
                pushLeaderboardEntry(entry); leaderboardCount++
            }

            Result.success("Fully synchronized with Firestore!\n\nUploaded:\n• $catCount categories\n• $userCount users\n• $quizCount quizzes ($qnCount questions)\n• $attemptCount attempts\n• $leaderboardCount leaderboard entries\n• $spCount sponsors\n• $anCount announcements\n• $logCount audit logs.")
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "batch_upload")
            Result.failure(Exception("Sync failed: ${e.message}\n\nPlease run Firebase Diagnostics to troubleshoot connection issues."))
        }
    }

    suspend fun deleteUser(userId: String) {
        val path = "users/$userId"
        try {
            requireDb().collection("users").document(userId).delete().awaitTask()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            throw e
        }
    }

    suspend fun deleteCategory(categoryId: String) {
        val path = "categories/$categoryId"
        try {
            requireDb().collection("categories").document(categoryId).delete().awaitTask()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            throw e
        }
    }

    suspend fun deleteQuiz(quizId: String) {
        val path = "quizzes/$quizId"
        try {
            requireDb().collection("quizzes").document(quizId).delete().awaitTask()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            throw e
        }
    }

    suspend fun deleteQuestion(questionId: String) {
        val path = "questions/$questionId"
        try {
            requireDb().collection("questions").document(questionId).delete().awaitTask()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            throw e
        }
    }

    suspend fun deleteQuestionsByQuiz(quizId: String) {
        val path = "questions"
        try {
            val db = requireDb()
            val snap = db.collection("questions").whereEqualTo("quizId", quizId).get().awaitTask()
            snap?.documents?.forEach { doc ->
                db.collection("questions").document(doc.id).delete().awaitTask()
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            throw e
        }
    }

    suspend fun deleteLeaderboardEntry(entryId: String) {
        val path = "leaderboard/$entryId"
        try {
            requireDb().collection("leaderboard").document(entryId).delete().awaitTask()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            throw e
        }
    }

    suspend fun deleteLeaderboardByQuiz(quizId: String) {
        val path = "leaderboard"
        try {
            val db = requireDb()
            val snap = db.collection("leaderboard").whereEqualTo("quizId", quizId).get().awaitTask()
            snap?.documents?.forEach { doc ->
                db.collection("leaderboard").document(doc.id).delete().awaitTask()
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            throw e
        }
    }

    suspend fun deleteLeaderboardByCategory(categoryId: String) {
        val path = "leaderboard"
        try {
            val db = requireDb()
            val snap = db.collection("leaderboard").whereEqualTo("categoryId", categoryId).get().awaitTask()
            snap?.documents?.forEach { doc ->
                db.collection("leaderboard").document(doc.id).delete().awaitTask()
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            throw e
        }
    }

    suspend fun clearAllLeaderboard() {
        val path = "leaderboard"
        try {
            val db = requireDb()
            val snap = db.collection("leaderboard").get().awaitTask()
            snap?.documents?.forEach { doc ->
                db.collection("leaderboard").document(doc.id).delete().awaitTask()
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            throw e
        }
    }

    fun stopRealtimeSync() {
        synchronized(activeListeners) {
            activeListeners.forEach { it.remove() }
            activeListeners.clear()
        }
    }

    fun startRealtimeSync(quizAppDao: QuizAppDao, isAdmin: Boolean = false) {
        stopRealtimeSync()
        val uid = currentUid() ?: return
        val effectiveAdmin = isAdmin || isBootstrappedAdmin()
        val db = requireDb()

        val registrations = mutableListOf<ListenerRegistration>()

        // Users: admins observe all; regular users observe only their own document
        if (effectiveAdmin) {
            registrations += db.collection("users").addSnapshotListener { snapshot, e ->
                if (e != null) {
                    if (currentUid() == uid) handleFirestoreError(e, OperationType.LIST, "users")
                    return@addSnapshotListener
                }
                snapshot?.documentChanges?.forEach { change ->
                    when (change.type) {
                        DocumentChange.Type.ADDED, DocumentChange.Type.MODIFIED -> {
                            val doc = change.document
                            val user = UserEntity(
                                id = doc.id,
                                fullName = doc.getString("fullName") ?: "",
                                phoneNumber = doc.getString("phoneNumber") ?: "",
                                email = doc.getString("email") ?: "",
                                region = doc.getString("region") ?: "",
                                constituency = doc.getString("constituency") ?: "",
                                role = doc.getString("role") ?: "User",
                                status = doc.getString("status") ?: "Active",
                                profilePhoto = doc.getString("profilePhoto") ?: "",
                                passwordHash = doc.getString("passwordHash") ?: "",
                                languagePreference = doc.getString("languagePreference") ?: "English",
                                createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis(),
                                updatedAt = doc.getLong("updatedAt") ?: System.currentTimeMillis()
                            )
                            syncScope.launch { quizAppDao.insertUser(user) }
                        }
                        DocumentChange.Type.REMOVED -> {
                            syncScope.launch { quizAppDao.deleteUserById(change.document.id) }
                        }
                    }
                }
            }
        } else {
            registrations += db.collection("users").document(uid).addSnapshotListener { doc, e ->
                if (e != null) {
                    if (currentUid() == uid) handleFirestoreError(e, OperationType.GET, "users/$uid")
                    return@addSnapshotListener
                }
                if (doc != null && doc.exists()) {
                    val user = UserEntity(
                        id = doc.id,
                        fullName = doc.getString("fullName") ?: "",
                        phoneNumber = doc.getString("phoneNumber") ?: "",
                        email = doc.getString("email") ?: "",
                        region = doc.getString("region") ?: "",
                        constituency = doc.getString("constituency") ?: "",
                        role = doc.getString("role") ?: "User",
                        status = doc.getString("status") ?: "Active",
                        profilePhoto = doc.getString("profilePhoto") ?: "",
                        passwordHash = doc.getString("passwordHash") ?: "",
                        languagePreference = doc.getString("languagePreference") ?: "English",
                        createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis(),
                        updatedAt = doc.getLong("updatedAt") ?: System.currentTimeMillis()
                    )
                    syncScope.launch { quizAppDao.insertUser(user) }
                }
            }
        }

        // Quizzes
        registrations += db.collection("quizzes").addSnapshotListener { snapshot, e ->
            if (e != null) {
                if (currentUid() == uid) handleFirestoreError(e, OperationType.LIST, "quizzes")
                return@addSnapshotListener
            }
            snapshot?.documentChanges?.forEach { change ->
                when (change.type) {
                    DocumentChange.Type.ADDED, DocumentChange.Type.MODIFIED -> {
                        val doc = change.document
                        val quiz = QuizEntity(
                            id = doc.id,
                            categoryId = doc.getString("categoryId") ?: "",
                            title = doc.getString("title") ?: "",
                            description = doc.getString("description") ?: "",
                            imageUrl = doc.getString("imageUrl") ?: "",
                            sponsorName = doc.getString("sponsorName") ?: "",
                            sponsorLogo = doc.getString("sponsorLogo") ?: "",
                            accessCode = doc.getString("accessCode") ?: "",
                            timeLimitMinutes = doc.getLong("timeLimitMinutes")?.toInt() ?: 15,
                            startDate = doc.getString("startDate") ?: "",
                            endDate = doc.getString("endDate") ?: "",
                            totalQuestions = doc.getLong("totalQuestions")?.toInt() ?: 10,
                            createdBy = doc.getString("createdBy") ?: "",
                            sponsorId = doc.getString("sponsorId") ?: "",
                            maxAttempts = doc.getLong("maxAttempts")?.toInt() ?: 3,
                            active = doc.getBoolean("active") ?: true
                        )
                        syncScope.launch { quizAppDao.insertQuiz(quiz) }
                    }
                    DocumentChange.Type.REMOVED -> {
                        syncScope.launch { quizAppDao.deleteQuizById(change.document.id) }
                    }
                }
            }
        }

        // Attempts (scoped to own UID for non-admins)
        val attemptsQuery = if (effectiveAdmin) {
            db.collection("attempts")
        } else {
            db.collection("attempts").whereEqualTo("userId", uid)
        }
        registrations += attemptsQuery.addSnapshotListener { snapshot, e ->
            if (e != null) {
                if (currentUid() == uid) handleFirestoreError(e, OperationType.LIST, "attempts")
                return@addSnapshotListener
            }
            snapshot?.documentChanges?.forEach { change ->
                when (change.type) {
                    DocumentChange.Type.ADDED, DocumentChange.Type.MODIFIED -> {
                        val doc = change.document
                        val attempt = QuizAttemptEntity(
                            id = doc.id,
                            userId = doc.getString("userId") ?: "",
                            quizId = doc.getString("quizId") ?: "",
                            score = doc.getLong("score")?.toInt() ?: 0,
                            completionTimeSeconds = doc.getLong("completionTimeSeconds") ?: 0L,
                            startedAt = doc.getLong("startedAt") ?: 0L,
                            submittedAt = doc.getLong("submittedAt") ?: 0L
                        )
                        syncScope.launch { quizAppDao.insertAttempt(attempt) }
                    }
                    else -> Unit
                }
            }
        }

        // Leaderboard
        registrations += db.collection("leaderboard").addSnapshotListener { snapshot, e ->
            if (e != null) {
                if (currentUid() == uid) handleFirestoreError(e, OperationType.LIST, "leaderboard")
                return@addSnapshotListener
            }
            snapshot?.documentChanges?.forEach { change ->
                when (change.type) {
                    DocumentChange.Type.ADDED, DocumentChange.Type.MODIFIED -> {
                        val doc = change.document
                        val entry = LeaderboardEntity(
                            id = doc.id,
                            userId = doc.getString("userId") ?: "",
                            userFullName = doc.getString("userFullName") ?: "",
                            quizId = doc.getString("quizId"),
                            categoryId = doc.getString("categoryId"),
                            score = doc.getLong("score")?.toInt() ?: 0,
                            completionTimeSeconds = doc.getLong("completionTimeSeconds") ?: 0L,
                            ranking = doc.getLong("ranking")?.toInt() ?: 0,
                            timePeriod = doc.getString("timePeriod") ?: "Global",
                            region = doc.getString("region") ?: "",
                            constituency = doc.getString("constituency") ?: ""
                        )
                        syncScope.launch { quizAppDao.insertLeaderboardEntry(entry) }
                    }
                    DocumentChange.Type.REMOVED -> {
                        syncScope.launch { quizAppDao.deleteLeaderboardById(change.document.id) }
                    }
                }
            }
        }

        // App settings: Home banner carousel auto-slide timer
        registrations += db.collection("app_settings").document("banner_carousel")
            .addSnapshotListener { doc, e ->
                if (e != null) {
                    if (currentUid() == uid && e.code != com.google.firebase.firestore.FirebaseFirestoreException.Code.NOT_FOUND) {
                        handleFirestoreError(e, OperationType.GET, "app_settings/banner_carousel")
                    }
                    return@addSnapshotListener
                }
                if (doc != null && doc.exists()) {
                    val raw = doc.getLong("intervalSeconds")?.toInt()
                    if (raw != null && (raw == 0 || raw in 2..60)) {
                        _bannerSlideSecondsFlow.value = raw
                    }
                }
            }

        synchronized(activeListeners) {
            activeListeners.addAll(registrations)
        }
    }

    suspend fun pushBannerSlideSeconds(seconds: Int) {
        val clean = if (seconds <= 0) 0 else seconds.coerceIn(2, 60)
        val path = "app_settings/banner_carousel"
        try {
            val payload = mapOf(
                "intervalSeconds" to clean,
                "updatedAt" to System.currentTimeMillis()
            )
            requireDb().collection("app_settings").document("banner_carousel")
                .set(payload)
                .awaitTask()
            _bannerSlideSecondsFlow.value = clean
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            throw e
        }
    }

    suspend fun deleteSponsor(sponsorId: String) {
        val path = "sponsors/$sponsorId"
        try {
            requireDb().collection("sponsors").document(sponsorId).delete().awaitTask()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            throw e
        }
    }

    suspend fun deleteAnnouncement(announcementId: String) {
        val path = "announcements/$announcementId"
        try {
            requireDb().collection("announcements").document(announcementId).delete().awaitTask()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            throw e
        }
    }
}
