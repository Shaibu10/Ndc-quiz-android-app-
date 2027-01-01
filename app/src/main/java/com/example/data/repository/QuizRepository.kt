package com.example.data.repository

import com.example.data.local.*
import com.example.data.remote.FirebaseFirestoreSync
import com.example.data.security.PasswordHasher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.auth
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

interface QuizRepository {
    // Current active session
    val currentUserState: StateFlow<UserEntity?>
    suspend fun getSessionUser(): UserEntity?

    // Auth
    suspend fun loginWithEmail(email: String, rawPassword: String): Result<UserEntity>
    suspend fun loginWithPhone(phone: String, rawPassword: String): Result<UserEntity>
    suspend fun loginWithUserId(userId: String): Result<UserEntity>
    suspend fun signInWithGoogle(
        firebaseUid: String,
        email: String,
        fullName: String,
        photoUrl: String,
        isEmailVerified: Boolean
    ): Result<UserEntity>
    suspend fun registerUser(
        fullName: String,
        email: String,
        phoneNumber: String,
        region: String,
        constituency: String,
        passwordHash: String
    ): Result<UserEntity>
    suspend fun logout()
    suspend fun deleteCurrentAccount(): Result<Unit>
    suspend fun updateProfile(fullName: String, email: String, region: String, constituency: String, languagePreference: String, profilePhoto: String): Result<UserEntity>
    suspend fun changePassword(oldRawPassword: String, newRawPassword: String): Result<Unit>

    // Categories
    val categoriesFlow: Flow<List<CategoryEntity>>
    suspend fun createCategory(category: CategoryEntity)
    suspend fun deleteCategory(categoryId: String)

    // Quizzes
    val quizzesFlow: Flow<List<QuizEntity>>
    fun getQuizzesByCategory(categoryId: String): Flow<List<QuizEntity>>
    suspend fun getQuizById(quizId: String): QuizEntity?
    suspend fun createQuiz(quiz: QuizEntity)
    suspend fun deleteQuiz(quizId: String)
    suspend fun toggleQuizActive(quizId: String): Result<Unit>

    // Questions
    fun getQuestionsForQuiz(quizId: String): Flow<List<QuestionEntity>>
    suspend fun getQuestionsForQuizList(quizId: String): List<QuestionEntity>
    suspend fun insertQuestions(questions: List<QuestionEntity>)
    suspend fun insertQuestion(question: QuestionEntity)
    suspend fun deleteQuestion(id: String)

    // Attempts and Leaderboard
    val attemptsFlow: Flow<List<QuizAttemptEntity>>
    fun getLeaderboard(quizId: String? = null, categoryId: String? = null, period: String = "Global"): Flow<List<LeaderboardEntity>>
    suspend fun submitQuizAttempt(userId: String, quizId: String, score: Int, timeUsedSeconds: Long): Result<QuizAttemptEntity>
    suspend fun getAttemptsByQuizAndUser(quizId: String, userId: String): List<QuizAttemptEntity>
    suspend fun clearLeaderboard(quizId: String?, categoryId: String?): Result<Unit>
    suspend fun deleteLeaderboardEntry(id: String): Result<Unit>

    // Sponsors
    val sponsorsFlow: Flow<List<SponsorEntity>>
    suspend fun createSponsor(sponsor: SponsorEntity)
    suspend fun deleteSponsor(id: String)

    // Announcements / Home Banners
    val announcementsFlow: Flow<List<AnnouncementEntity>>
    suspend fun createAnnouncement(
        title: String,
        content: String,
        imageUrl: String? = null,
        linkUrl: String? = null,
        linkLabel: String? = null,
        active: Boolean = true
    ): Result<AnnouncementEntity>
    suspend fun updateAnnouncement(
        id: String,
        title: String,
        content: String,
        imageUrl: String? = null,
        linkUrl: String? = null,
        linkLabel: String? = null,
        active: Boolean = true
    ): Result<AnnouncementEntity>
    suspend fun deleteAnnouncement(id: String)
    suspend fun toggleAnnouncementActive(id: String): Result<Unit>

    // Sync
    val syncErrorFlow: StateFlow<String?>
    fun clearSyncError()
    suspend fun syncWithRemoteDatabase(): Result<Unit>

    // Analytics / Admin
    val allUsersFlow: Flow<List<UserEntity>>
    val auditLogsFlow: Flow<List<AuditLogEntity>>
    suspend fun updateUserStatus(userId: String, status: String): Result<Unit>
    suspend fun updateUserRole(userId: String, role: String): Result<Unit>
    suspend fun adminResetUserPassword(userId: String, newRawPassword: String): Result<Unit>
    suspend fun deleteUser(userId: String): Result<Unit>
    suspend fun addAuditLog(action: String, target: String)
    suspend fun clearAllAuditLogs(): Result<Unit>
    suspend fun runFirebaseDiagnostics(): Result<String>
    suspend fun forceUploadAllToFirebase(): Result<String>
}

class SupabaseOfflineFirstQuizRepository(
    private val quizAppDao: QuizAppDao
) : QuizRepository {

    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _currentUserState = MutableStateFlow<UserEntity?>(null)
    override val currentUserState: StateFlow<UserEntity?> = _currentUserState.asStateFlow()

    private val _syncErrorFlow = MutableStateFlow<String?>(null)
    override val syncErrorFlow: StateFlow<String?> = _syncErrorFlow.asStateFlow()

    override fun clearSyncError() {
        _syncErrorFlow.value = null
    }

    private fun launchCloudWrite(label: String, block: suspend () -> Unit) {
        if (!FirebaseFirestoreSync.hasAuthenticatedUser()) {
            Log.i("QuizRepository", "Skipping cloud sync ($label): no authenticated Firebase session.")
            return
        }
        repoScope.launch {
            try {
                block()
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (e: Exception) {
                Log.e("QuizRepository", "Cloud sync failed ($label): ${e.message}", e)
                _syncErrorFlow.value = "Could not sync $label to the cloud. Changes are saved locally; check your internet connection."
            }
        }
    }

    override suspend fun getSessionUser(): UserEntity? = _currentUserState.value

    private suspend fun verifyAndUpgradePassword(user: UserEntity, rawPassword: String): UserEntity? {
        if (!PasswordHasher.verify(rawPassword, user.passwordHash)) return null
        return if (!PasswordHasher.isHashed(user.passwordHash)) {
            val upgraded = user.copy(
                passwordHash = PasswordHasher.hash(rawPassword),
                updatedAt = System.currentTimeMillis()
            )
            quizAppDao.insertUser(upgraded)
            launchCloudWrite("security upgrade") { FirebaseFirestoreSync.pushUser(upgraded) }
            upgraded
        } else {
            user
        }
    }

    override suspend fun loginWithEmail(email: String, rawPassword: String): Result<UserEntity> {
        val candidate = quizAppDao.getUserByEmail(email)
            ?: return Result.failure(Exception("Invalid email or password."))
        val verifiedUser = verifyAndUpgradePassword(candidate, rawPassword)
            ?: return Result.failure(Exception("Invalid email or password."))
        return if (verifiedUser.status == "Suspended") {
            Result.failure(Exception("This account is suspended. Contact Admin."))
        } else {
            _currentUserState.value = verifiedUser
            addAuditLog("USER_LOGIN", "Email Login: ${verifiedUser.fullName}")
            Result.success(verifiedUser)
        }
    }

    override suspend fun loginWithPhone(phone: String, rawPassword: String): Result<UserEntity> {
        val candidate = quizAppDao.getUserByPhone(phone)
            ?: return Result.failure(Exception("Invalid phone number or password."))
        val verifiedUser = verifyAndUpgradePassword(candidate, rawPassword)
            ?: return Result.failure(Exception("Invalid phone number or password."))
        return if (verifiedUser.status == "Suspended") {
            Result.failure(Exception("This account is suspended. Contact Admin."))
        } else {
            _currentUserState.value = verifiedUser
            addAuditLog("USER_LOGIN", "Phone Login: ${verifiedUser.fullName}")
            Result.success(verifiedUser)
        }
    }

    override suspend fun loginWithUserId(userId: String): Result<UserEntity> {
        val user = quizAppDao.getUserById(userId)
            ?: return Result.failure(Exception("User not found."))
        if (user.status == "Suspended") {
            return Result.failure(Exception("This account is suspended. Contact Admin."))
        }
        _currentUserState.value = user
        val isAdmin = user.role == "Admin" || user.role == "Super Admin"
        FirebaseFirestoreSync.startRealtimeSync(quizAppDao, isAdmin = isAdmin)
        return Result.success(user)
    }

    override suspend fun signInWithGoogle(
        firebaseUid: String,
        email: String,
        fullName: String,
        photoUrl: String,
        isEmailVerified: Boolean
    ): Result<UserEntity> {
        if (firebaseUid.isBlank()) {
            return Result.failure(Exception("Missing Firebase user identifier."))
        }
        return try {
            val remoteUser = kotlinx.coroutines.withTimeoutOrNull(6_000L) {
                FirebaseFirestoreSync.fetchUserById(firebaseUid)
            }
            val localUser = quizAppDao.getUserById(firebaseUid)
            val existing = remoteUser ?: localUser

            val isVerifiedOwner = isEmailVerified && FirebaseFirestoreSync.isBootstrappedAdminEmail(email)

            val user = if (existing != null) {
                if (!isVerifiedOwner && existing.status == "Suspended") {
                    return Result.failure(Exception("This account is suspended. Contact Admin."))
                }
                val desiredRole = if (isVerifiedOwner) "Super Admin" else existing.role
                val desiredStatus = if (isVerifiedOwner) "Active" else existing.status
                val mergedPhoto = if (existing.profilePhoto.isBlank()) photoUrl else existing.profilePhoto
                val mergedEmail = if (existing.email.isBlank() && email.isNotBlank()) email else existing.email
                val roleOrStatusChanged = desiredRole != existing.role || desiredStatus != existing.status
                if (roleOrStatusChanged || mergedPhoto != existing.profilePhoto || mergedEmail != existing.email) {
                    val updated = existing.copy(
                        email = mergedEmail,
                        role = desiredRole,
                        status = desiredStatus,
                        profilePhoto = mergedPhoto,
                        updatedAt = System.currentTimeMillis()
                    )
                    quizAppDao.insertUser(updated)
                    if (roleOrStatusChanged) {
                        try {
                            val synced = kotlinx.coroutines.withTimeoutOrNull(6_000L) {
                                FirebaseFirestoreSync.pushUser(updated)
                                true
                            }
                            if (synced != true) {
                                _syncErrorFlow.value = "Signed in as Super Admin; cloud sync is still catching up."
                            }
                        } catch (ce: kotlinx.coroutines.CancellationException) {
                            throw ce
                        } catch (e: Exception) {
                            Log.e("QuizRepository", "Failed pushing owner role promotion: ${e.message}", e)
                            _syncErrorFlow.value = "Signed in as Super Admin, but could not sync role to the cloud yet."
                        }
                    } else {
                        launchCloudWrite("profile photo") { FirebaseFirestoreSync.pushUser(updated) }
                    }
                    updated
                } else {
                    quizAppDao.insertUser(existing)
                    existing
                }
            } else {
                val created = UserEntity(
                    id = firebaseUid,
                    fullName = fullName.ifBlank { email.substringBefore("@").ifBlank { "Participant" } },
                    phoneNumber = "",
                    email = email,
                    region = "",
                    constituency = "",
                    role = if (isVerifiedOwner) "Super Admin" else "User",
                    status = "Active",
                    profilePhoto = photoUrl,
                    passwordHash = ""
                )
                quizAppDao.insertUser(created)
                try {
                    val synced = kotlinx.coroutines.withTimeoutOrNull(6_000L) {
                        FirebaseFirestoreSync.pushUser(created)
                        true
                    }
                    if (synced != true) {
                        _syncErrorFlow.value = "Signed in; saving your profile to the cloud in the background."
                    }
                } catch (ce: kotlinx.coroutines.CancellationException) {
                    throw ce
                } catch (e: Exception) {
                    Log.e("QuizRepository", "Failed pushing new Google user profile: ${e.message}", e)
                    _syncErrorFlow.value = "Signed in, but could not save profile to the cloud yet."
                }
                created
            }

            _currentUserState.value = user
            val isAdmin = user.role == "Admin" || user.role == "Super Admin"
            try {
                FirebaseFirestoreSync.startRealtimeSync(quizAppDao, isAdmin = isAdmin)
            } catch (e: Exception) {
                Log.w("QuizRepository", "Realtime sync failed to start on login: ${e.message}", e)
            }
            try {
                addAuditLog("USER_LOGIN", "Google Sign-In: ${user.fullName}")
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (e: Exception) {
                Log.w("QuizRepository", "Audit log insert failed on login: ${e.message}", e)
            }
            launchCloudWrite("initial sync") {
                FirebaseFirestoreSync.performanceCompleteSync(quizAppDao, isAdmin = isAdmin)
            }
            Result.success(user)
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(Exception(e.localizedMessage ?: "Failed to complete Google Sign-In."))
        }
    }

    override suspend fun registerUser(
        fullName: String,
        email: String,
        phoneNumber: String,
        region: String,
        constituency: String,
        passwordHash: String
    ): Result<UserEntity> {
        val existingEmail = quizAppDao.getUserByEmail(email)
        if (existingEmail != null) {
            return Result.failure(Exception("Email is already registered!"))
        }
        val existingPhone = quizAppDao.getUserByPhone(phoneNumber)
        if (existingPhone != null) {
            return Result.failure(Exception("Phone number is already registered!"))
        }

        // Security: self-registrations always receive the standard User role.
        // Admin / Super Admin roles must be granted by an existing Super Admin or server-side.
        val hashed = if (PasswordHasher.isHashed(passwordHash)) {
            passwordHash
        } else {
            PasswordHasher.hash(passwordHash)
        }

        val newUser = UserEntity(
            id = UUID.randomUUID().toString(),
            fullName = fullName,
            phoneNumber = phoneNumber,
            email = email,
            region = region,
            constituency = constituency,
            role = "User",
            status = "Active",
            profilePhoto = "",
            passwordHash = hashed
        )

        quizAppDao.insertUser(newUser)
        _currentUserState.value = newUser
        addAuditLog("USER_REGISTER", "Registered User: $fullName (User)")
        launchCloudWrite("user registration") { FirebaseFirestoreSync.pushUser(newUser) }
        return Result.success(newUser)
    }

    override suspend fun logout() {
        val user = _currentUserState.value
        if (user != null) {
            addAuditLog("USER_LOGOUT", "Logout: ${user.fullName}")
        }
        FirebaseFirestoreSync.stopRealtimeSync()
        _currentUserState.value = null
    }

    override suspend fun deleteCurrentAccount(): Result<Unit> {
        val currentUser = _currentUserState.value
            ?: return Result.failure(Exception("No active account session found."))
        val firebaseUser = try {
            Firebase.auth.currentUser
        } catch (_: Exception) {
            null
        }

        // Delete the cloud user profile first while the auth token is still valid.
        if (firebaseUser != null && FirebaseFirestoreSync.hasAuthenticatedUser()) {
            try {
                FirebaseFirestoreSync.deleteUser(firebaseUser.uid)
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (e: Exception) {
                Log.w("QuizRepository", "Cloud profile delete warning: ${e.message}")
                val msg = e.message.orEmpty()
                if (!msg.contains("NOT_FOUND", ignoreCase = true)) {
                    return Result.failure(
                        Exception("Could not remove your cloud profile. Check your connection and try again.")
                    )
                }
            }
        }

        // Delete Firebase Auth record if signed in via Firebase.
        if (firebaseUser != null) {
            try {
                suspendCancellableCoroutine<Unit> { continuation ->
                    firebaseUser.delete().addOnCompleteListener { task ->
                        if (!continuation.isActive) return@addOnCompleteListener
                        if (task.isSuccessful) {
                            continuation.resume(Unit)
                        } else {
                            continuation.resumeWithException(
                                task.exception ?: RuntimeException("Unable to delete authentication record.")
                            )
                        }
                    }
                }
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (_: FirebaseAuthRecentLoginRequiredException) {
                return Result.failure(
                    Exception("Your cloud profile was removed, but please sign out, sign back in with Google, and tap Delete Account again to finalize removal.")
                )
            } catch (e: Exception) {
                return Result.failure(
                    Exception("Failed to delete authentication account: ${e.localizedMessage ?: "please try again"}")
                )
            }
        }

        // Clean up local session and profile data.
        FirebaseFirestoreSync.stopRealtimeSync()
        quizAppDao.deleteUserById(currentUser.id)
        try {
            Firebase.auth.signOut()
        } catch (_: Exception) {
        }
        _currentUserState.value = null
        return Result.success(Unit)
    }

    override suspend fun updateProfile(
        fullName: String,
        email: String,
        region: String,
        constituency: String,
        languagePreference: String,
        profilePhoto: String
    ): Result<UserEntity> {
        val currentUser = _currentUserState.value ?: return Result.failure(Exception("No active session."))
        val updatedUser = currentUser.copy(
            fullName = fullName,
            email = email,
            region = region,
            constituency = constituency,
            languagePreference = languagePreference,
            profilePhoto = profilePhoto,
            updatedAt = System.currentTimeMillis()
        )
        quizAppDao.insertUser(updatedUser)
        _currentUserState.value = updatedUser
        addAuditLog("PROFILE_UPDATE", "Updated details for $fullName")
        launchCloudWrite("profile update") { FirebaseFirestoreSync.pushUser(updatedUser) }
        return Result.success(updatedUser)
    }

    override suspend fun changePassword(oldRawPassword: String, newRawPassword: String): Result<Unit> {
        val currentUser = _currentUserState.value ?: return Result.failure(Exception("No active session."))
        if (!PasswordHasher.verify(oldRawPassword, currentUser.passwordHash)) {
            return Result.failure(Exception("Incorrect current password."))
        }
        if (newRawPassword.length < 6) {
            return Result.failure(Exception("New password must be at least 6 characters."))
        }
        val updatedUser = currentUser.copy(
            passwordHash = PasswordHasher.hash(newRawPassword),
            updatedAt = System.currentTimeMillis()
        )
        quizAppDao.insertUser(updatedUser)
        _currentUserState.value = updatedUser
        addAuditLog("PASSWORD_CHANGE", "Changed password")
        launchCloudWrite("password update") { FirebaseFirestoreSync.pushUser(updatedUser) }
        return Result.success(Unit)
    }

    // Categories
    override val categoriesFlow: Flow<List<CategoryEntity>> = quizAppDao.getAllCategoriesFlow()

    override suspend fun createCategory(category: CategoryEntity) {
        quizAppDao.insertCategory(category)
        addAuditLog("CATEGORY_CREATE", "Created: ${category.categoryName}")
        launchCloudWrite("category") { FirebaseFirestoreSync.pushCategory(category) }
    }

    override suspend fun deleteCategory(categoryId: String) {
        quizAppDao.deleteCategoryById(categoryId)
        addAuditLog("CATEGORY_DELETE", "Deleted Category ID: $categoryId")
        launchCloudWrite("category deletion") {
            FirebaseFirestoreSync.deleteCategory(categoryId)
            FirebaseFirestoreSync.deleteLeaderboardByCategory(categoryId)
        }
    }

    // Quizzes
    override val quizzesFlow: Flow<List<QuizEntity>> = quizAppDao.getAllQuizzesFlow()

    override fun getQuizzesByCategory(categoryId: String): Flow<List<QuizEntity>> {
        return quizAppDao.getQuizzesByCategoryFlow(categoryId)
    }

    override suspend fun getQuizById(quizId: String): QuizEntity? {
        return quizAppDao.getQuizById(quizId)
    }

    override suspend fun createQuiz(quiz: QuizEntity) {
        quizAppDao.insertQuiz(quiz)
        addAuditLog("QUIZ_CREATE", "Created Quiz: ${quiz.title}")
        launchCloudWrite("quiz") { FirebaseFirestoreSync.pushQuiz(quiz) }
    }

    override suspend fun deleteQuiz(quizId: String) {
        quizAppDao.deleteQuizById(quizId)
        quizAppDao.deleteQuestionsByQuizId(quizId)
        addAuditLog("QUIZ_DELETE", "Deleted Quiz ID: $quizId")
        launchCloudWrite("quiz deletion") {
            FirebaseFirestoreSync.deleteQuiz(quizId)
            FirebaseFirestoreSync.deleteQuestionsByQuiz(quizId)
            FirebaseFirestoreSync.deleteLeaderboardByQuiz(quizId)
        }
    }

    override suspend fun toggleQuizActive(quizId: String): Result<Unit> {
        val quiz = quizAppDao.getQuizById(quizId) ?: return Result.failure(Exception("Quiz match not found"))
        val updated = quiz.copy(active = !quiz.active)
        quizAppDao.insertQuiz(updated)
        addAuditLog("QUIZ_TOGGLE_ACTIVE", "Toggled active state of Quiz ID: $quizId to ${updated.active}")
        launchCloudWrite("quiz status") { FirebaseFirestoreSync.pushQuiz(updated) }
        return Result.success(Unit)
    }

    // Questions
    override fun getQuestionsForQuiz(quizId: String): Flow<List<QuestionEntity>> {
        return quizAppDao.getQuestionsByQuizFlow(quizId)
    }

    override suspend fun getQuestionsForQuizList(quizId: String): List<QuestionEntity> {
        return quizAppDao.getQuestionsByQuiz(quizId)
    }

    override suspend fun insertQuestions(questions: List<QuestionEntity>) {
        quizAppDao.insertQuestions(questions)
        launchCloudWrite("questions batch") {
            questions.forEach { FirebaseFirestoreSync.pushQuestion(it) }
        }
    }

    override suspend fun insertQuestion(question: QuestionEntity) {
        quizAppDao.insertQuestion(question)
        launchCloudWrite("question") { FirebaseFirestoreSync.pushQuestion(question) }
    }

    override suspend fun deleteQuestion(id: String) {
        quizAppDao.deleteQuestionById(id)
        launchCloudWrite("question deletion") { FirebaseFirestoreSync.deleteQuestion(id) }
    }

    // Attempts and Leaderboard
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    override val attemptsFlow: Flow<List<QuizAttemptEntity>> = _currentUserState.flatMapLatest { user ->
        if (user == null) {
            kotlinx.coroutines.flow.flowOf(emptyList())
        } else {
            quizAppDao.getAttemptsByUserFlow(user.id)
        }
    }

    override fun getLeaderboard(quizId: String?, categoryId: String?, period: String): Flow<List<LeaderboardEntity>> {
        val sourceFlow = when {
            quizId != null -> quizAppDao.getLeaderboardByQuizFlow(quizId)
            categoryId != null -> quizAppDao.getLeaderboardByCategoryFlow(categoryId)
            else -> quizAppDao.getGlobalLeaderboardFlow()
        }
        return sourceFlow.map { entries ->
            val sorted = entries.sortedWith(
                compareByDescending<LeaderboardEntity> { it.score }
                    .thenBy { it.completionTimeSeconds }
            )
            sorted.mapIndexed { index, entry ->
                entry.copy(ranking = index + 1)
            }
        }
    }

    override suspend fun submitQuizAttempt(
        userId: String,
        quizId: String,
        score: Int,
        timeUsedSeconds: Long
    ): Result<QuizAttemptEntity> {
        val quiz = quizAppDao.getQuizById(quizId) ?: return Result.failure(Exception("Quiz not found"))
        val user = quizAppDao.getUserById(userId) ?: return Result.failure(Exception("User not found"))

        // Enforce max attempts using synced attempts history
        val previousAttempts = quizAppDao.getAttemptsByQuizAndUser(quizId, userId)
        if (quiz.maxAttempts > 0 && previousAttempts.size >= quiz.maxAttempts) {
            return Result.failure(Exception("Maximum attempt limit (${quiz.maxAttempts}) reached for this quiz."))
        }

        val safeTime = timeUsedSeconds.coerceAtLeast(0L)
        val safeScore = score.coerceAtLeast(0)
        val attempt = QuizAttemptEntity(
            id = UUID.randomUUID().toString(),
            userId = userId,
            quizId = quizId,
            score = safeScore,
            completionTimeSeconds = safeTime,
            startedAt = System.currentTimeMillis() - (safeTime * 1000),
            submittedAt = System.currentTimeMillis()
        )
        quizAppDao.insertAttempt(attempt)

        // Compute true rank sorted by highest score, then fastest time
        val quizBoard = quizAppDao.getLeaderboardByQuizFlow(quizId).first()
        val betterCount = quizBoard.count {
            it.score > safeScore || (it.score == safeScore && it.completionTimeSeconds < safeTime)
        }
        val trueRank = betterCount + 1

        val leaderboardEntry = LeaderboardEntity(
            id = UUID.randomUUID().toString(),
            userId = userId,
            userFullName = user.fullName,
            quizId = quizId,
            categoryId = quiz.categoryId,
            score = safeScore,
            completionTimeSeconds = safeTime,
            ranking = trueRank,
            timePeriod = "Global",
            region = user.region,
            constituency = user.constituency
        )
        quizAppDao.insertLeaderboardEntry(leaderboardEntry)

        // Await Firestore writes only when signed into Firebase Auth
        if (!FirebaseFirestoreSync.hasAuthenticatedUser()) {
            Log.i("QuizRepository", "Quiz attempt saved locally; skipping cloud upload without Firebase Auth session.")
            _syncErrorFlow.value = "Your quiz result was saved locally. Sign in with Google to upload scores to the cloud leaderboard."
        } else {
            try {
                FirebaseFirestoreSync.pushQuizAttempt(attempt)
                FirebaseFirestoreSync.pushLeaderboardEntry(leaderboardEntry)
                _syncErrorFlow.value = null
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (e: Exception) {
                Log.e("QuizRepository", "Failed syncing quiz submission to Firestore: ${e.message}", e)
                _syncErrorFlow.value = "Your quiz result was saved locally, but failed to upload to the leaderboard. Please reconnect and sync."
            }
        }

        return Result.success(attempt)
    }

    override suspend fun getAttemptsByQuizAndUser(quizId: String, userId: String): List<QuizAttemptEntity> {
        return quizAppDao.getAttemptsByQuizAndUser(quizId, userId)
    }

    override suspend fun clearLeaderboard(quizId: String?, categoryId: String?): Result<Unit> {
        when {
            quizId != null -> {
                quizAppDao.deleteLeaderboardByQuiz(quizId)
                launchCloudWrite("leaderboard cleanup") { FirebaseFirestoreSync.deleteLeaderboardByQuiz(quizId) }
            }
            categoryId != null -> {
                quizAppDao.deleteLeaderboardByCategory(categoryId)
                launchCloudWrite("leaderboard cleanup") { FirebaseFirestoreSync.deleteLeaderboardByCategory(categoryId) }
            }
            else -> {
                quizAppDao.clearAllLeaderboard()
                launchCloudWrite("leaderboard reset") { FirebaseFirestoreSync.clearAllLeaderboard() }
            }
        }
        addAuditLog("LEADERBOARD_CLEAR", "Cleared matches for Quiz: $quizId, Cat: $categoryId")
        return Result.success(Unit)
    }

    override suspend fun deleteLeaderboardEntry(id: String): Result<Unit> {
        quizAppDao.deleteLeaderboardById(id)
        addAuditLog("LEADERBOARD_ENTRY_DEL", "Deleted specific leaderboard record ID: $id")
        launchCloudWrite("leaderboard entry deletion") { FirebaseFirestoreSync.deleteLeaderboardEntry(id) }
        return Result.success(Unit)
    }

    // Sponsors
    override val sponsorsFlow: Flow<List<SponsorEntity>> = quizAppDao.getAllSponsorsFlow()

    override suspend fun createSponsor(sponsor: SponsorEntity) {
        quizAppDao.insertSponsor(sponsor)
        addAuditLog("SPONSOR_CREATE", "Added Sponsor: ${sponsor.name}")
        launchCloudWrite("sponsor") { FirebaseFirestoreSync.pushSponsor(sponsor) }
    }

    override suspend fun deleteSponsor(id: String) {
        quizAppDao.deleteSponsorById(id)
        addAuditLog("SPONSOR_DELETE", "Deleted Sponsor ID: $id")
        launchCloudWrite("sponsor deletion") { FirebaseFirestoreSync.deleteSponsor(id) }
    }

    // Announcements / Home Banners
    override val announcementsFlow: Flow<List<AnnouncementEntity>> = quizAppDao.getAllAnnouncementsFlow()

    override suspend fun createAnnouncement(
        title: String,
        content: String,
        imageUrl: String?,
        linkUrl: String?,
        linkLabel: String?,
        active: Boolean
    ): Result<AnnouncementEntity> {
        val cleanTitle = title.trim().take(200)
        if (cleanTitle.isEmpty()) {
            return Result.failure(Exception("Banner title is required."))
        }
        val announcement = AnnouncementEntity(
            id = UUID.randomUUID().toString(),
            title = cleanTitle,
            content = content.trim().take(2000),
            imageUrl = imageUrl?.trim()?.takeIf { it.isNotEmpty() }?.take(1000),
            linkUrl = linkUrl?.trim()?.takeIf { it.isNotEmpty() }?.take(1000),
            linkLabel = linkLabel?.trim()?.takeIf { it.isNotEmpty() }?.take(120),
            active = active
        )
        quizAppDao.insertAnnouncement(announcement)
        addAuditLog("ANNOUNCEMENT_CREATE", "Created Banner/Alert: $cleanTitle")
        launchCloudWrite("announcement") { FirebaseFirestoreSync.pushAnnouncement(announcement) }
        return Result.success(announcement)
    }

    override suspend fun updateAnnouncement(
        id: String,
        title: String,
        content: String,
        imageUrl: String?,
        linkUrl: String?,
        linkLabel: String?,
        active: Boolean
    ): Result<AnnouncementEntity> {
        val existing = quizAppDao.getAnnouncementById(id)
            ?: return Result.failure(Exception("Banner not found."))
        val cleanTitle = title.trim().take(200)
        if (cleanTitle.isEmpty()) {
            return Result.failure(Exception("Banner title is required."))
        }
        val updated = existing.copy(
            title = cleanTitle,
            content = content.trim().take(2000),
            imageUrl = imageUrl?.trim()?.takeIf { it.isNotEmpty() }?.take(1000),
            linkUrl = linkUrl?.trim()?.takeIf { it.isNotEmpty() }?.take(1000),
            linkLabel = linkLabel?.trim()?.takeIf { it.isNotEmpty() }?.take(120),
            active = active
        )
        quizAppDao.insertAnnouncement(updated)
        addAuditLog("ANNOUNCEMENT_UPDATE", "Updated Banner/Alert: $cleanTitle")
        launchCloudWrite("announcement update") { FirebaseFirestoreSync.pushAnnouncement(updated) }
        return Result.success(updated)
    }

    override suspend fun deleteAnnouncement(id: String) {
        quizAppDao.deleteAnnouncementById(id)
        addAuditLog("ANNOUNCEMENT_DELETE", "Deleted Announcement ID: $id")
        launchCloudWrite("announcement deletion") { FirebaseFirestoreSync.deleteAnnouncement(id) }
    }

    override suspend fun toggleAnnouncementActive(id: String): Result<Unit> {
        val announcement = quizAppDao.getAnnouncementById(id) ?: return Result.failure(Exception("Announcement match not found"))
        val updated = announcement.copy(active = !announcement.active)
        quizAppDao.insertAnnouncement(updated)
        addAuditLog("ANNOUNCEMENT_TOGGLE_ACTIVE", "Toggled active state of Announcement ID: $id to ${updated.active}")
        launchCloudWrite("announcement status") { FirebaseFirestoreSync.pushAnnouncement(updated) }
        return Result.success(Unit)
    }

    // Analytics / Admin
    override val allUsersFlow: Flow<List<UserEntity>> = quizAppDao.getAllUsersFlow()
    override val auditLogsFlow: Flow<List<AuditLogEntity>> = quizAppDao.getAllAuditLogsFlow()

    override suspend fun updateUserStatus(userId: String, status: String): Result<Unit> {
        val user = quizAppDao.getUserById(userId) ?: return Result.failure(Exception("User not found"))
        val updated = user.copy(status = status, updatedAt = System.currentTimeMillis())
        quizAppDao.insertUser(updated)
        addAuditLog("SUPER_ADMIN_ACTION", "Set status of ${user.fullName} to $status")
        launchCloudWrite("user status") { FirebaseFirestoreSync.pushUser(updated) }
        return Result.success(Unit)
    }

    override suspend fun updateUserRole(userId: String, role: String): Result<Unit> {
        val actor = _currentUserState.value
            ?: return Result.failure(Exception("You must be signed in as a Super Admin."))
        if (actor.role != "Super Admin") {
            return Result.failure(Exception("Only a Super Admin can change user roles."))
        }
        if (role !in setOf("User", "Admin", "Super Admin")) {
            return Result.failure(Exception("Invalid role selected."))
        }
        val user = quizAppDao.getUserById(userId) ?: return Result.failure(Exception("User not found"))
        if (FirebaseFirestoreSync.isBootstrappedAdminEmail(user.email) && role != "Super Admin") {
            return Result.failure(Exception("Protected owner/backup admin accounts must remain Super Admin."))
        }
        val updated = user.copy(role = role, updatedAt = System.currentTimeMillis())
        quizAppDao.insertUser(updated)
        if (actor.id == user.id) {
            _currentUserState.value = updated
        }
        addAuditLog("SUPER_ADMIN_ACTION", "Promoted/Changed ${user.fullName} to $role")
        launchCloudWrite("user role") { FirebaseFirestoreSync.pushUser(updated) }
        return Result.success(Unit)
    }

    override suspend fun adminResetUserPassword(userId: String, newRawPassword: String): Result<Unit> {
        val actor = _currentUserState.value
            ?: return Result.failure(Exception("You must be signed in as a Super Admin."))
        if (actor.role != "Super Admin") {
            return Result.failure(Exception("Only a Super Admin can reset another user's password."))
        }
        if (newRawPassword.length < 6) {
            return Result.failure(Exception("Temporary password must be at least 6 characters."))
        }
        val targetUser = quizAppDao.getUserById(userId)
            ?: return Result.failure(Exception("User not found."))
        val updated = targetUser.copy(
            passwordHash = PasswordHasher.hash(newRawPassword),
            updatedAt = System.currentTimeMillis()
        )
        quizAppDao.insertUser(updated)
        if (actor.id == targetUser.id) {
            _currentUserState.value = updated
        }
        addAuditLog("ADMIN_PASSWORD_RESET", "Reset password for ${targetUser.fullName}")
        if (!FirebaseFirestoreSync.hasAuthenticatedUser()) {
            Log.i("QuizRepository", "Admin password reset saved locally; skipping cloud sync without Firebase Auth session.")
            _syncErrorFlow.value = "Password updated locally. Sign in with Google to sync changes to the cloud."
            return Result.success(Unit)
        }
        return try {
            FirebaseFirestoreSync.pushUser(updated)
            _syncErrorFlow.value = null
            Result.success(Unit)
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.e("QuizRepository", "Failed syncing admin password reset: ${e.message}", e)
            _syncErrorFlow.value = "Password updated locally, but could not sync to the cloud."
            Result.failure(Exception("Updated locally, but failed to sync to cloud: ${e.localizedMessage ?: "check connection"}"))
        }
    }

    override suspend fun deleteUser(userId: String): Result<Unit> {
        quizAppDao.deleteUserById(userId)
        addAuditLog("SUPER_ADMIN_ACTION", "Permanently deleted user: $userId")
        launchCloudWrite("user deletion") { FirebaseFirestoreSync.deleteUser(userId) }
        return Result.success(Unit)
    }

    override suspend fun addAuditLog(action: String, target: String) {
        val currentAdmin = _currentUserState.value
        val log = AuditLogEntity(
            id = UUID.randomUUID().toString(),
            adminId = currentAdmin?.id ?: "SYSTEM",
            adminName = currentAdmin?.fullName ?: "Guest / System",
            action = action,
            target = target
        )
        quizAppDao.insertAuditLog(log)
        launchCloudWrite("audit log") { FirebaseFirestoreSync.pushAuditLog(log) }
    }

    override suspend fun clearAllAuditLogs(): Result<Unit> {
        return try {
            quizAppDao.clearAllAuditLogs()
            addAuditLog("AUDIT_CLEAR", "All historic audit logs cleared from system.")
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun runFirebaseDiagnostics(): Result<String> {
        return FirebaseFirestoreSync.runDiagnostics()
    }

    override suspend fun forceUploadAllToFirebase(): Result<String> {
        return FirebaseFirestoreSync.forceUploadAll(quizAppDao)
    }

    override suspend fun syncWithRemoteDatabase(): Result<Unit> {
        if (!FirebaseFirestoreSync.hasAuthenticatedUser()) {
            val msg = "Sign in with Google to sync with the cloud database."
            _syncErrorFlow.value = msg
            return Result.failure(Exception(msg))
        }
        val role = _currentUserState.value?.role
        val isAdmin = role == "Admin" || role == "Super Admin"
        val res = FirebaseFirestoreSync.performanceCompleteSync(quizAppDao, isAdmin = isAdmin)
        res.fold(
            onSuccess = { _syncErrorFlow.value = null },
            onFailure = { e ->
                Log.e("QuizRepository", "Remote database sync failed: ${e.message}")
                _syncErrorFlow.value = "Unable to sync latest records from the server. Check your internet connection."
            }
        )
        return res
    }
}
