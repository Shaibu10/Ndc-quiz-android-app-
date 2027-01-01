package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.*
import com.example.data.preferences.UserPreferences
import com.example.data.remote.FirebaseFirestoreSync
import com.example.data.repository.QuizRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class AuthViewModel(
    private val repository: QuizRepository,
    private val userPreferences: UserPreferences
) : ViewModel() {

    // Auth states
    val currentUser = repository.currentUserState

    val onboardingCompleted = userPreferences.isOnboardedFlow.stateIn(viewModelScope, SharingStarted.Lazily, false)

    private val _authError = MutableStateFlow<String?>(null)
    val authError = _authError.asStateFlow()

    private val _authStatus = MutableStateFlow<String?>(null)
    val authStatus = _authStatus.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    private val _isCheckingAuth = MutableStateFlow(true)
    val isCheckingAuth = _isCheckingAuth.asStateFlow()

    // Registration UI states
    var regFullName = MutableStateFlow("")
    var regEmail = MutableStateFlow("")
    var regPhone = MutableStateFlow("")
    var regRegion = MutableStateFlow("")
    var regConstituency = MutableStateFlow("")
    var regPassword = MutableStateFlow("")

    val regionsList = listOf(
        "Greater Accra", "Ashanti", "Eastern", "Central", "Western", 
        "Western North", "Volta", "Oti", "Northern", "Savannah", 
        "North East", "Upper East", "Upper West", "Bono", "Bono East", "Ahafo"
    )

    init {
        viewModelScope.launch {
            val firebaseUser = try {
                Firebase.auth.currentUser
            } catch (_: Exception) {
                null
            }
            if (firebaseUser != null) {
                val res = repository.signInWithGoogle(
                    firebaseUid = firebaseUser.uid,
                    email = firebaseUser.email ?: "",
                    fullName = firebaseUser.displayName ?: "",
                    photoUrl = firebaseUser.photoUrl?.toString() ?: "",
                    isEmailVerified = firebaseUser.isEmailVerified
                )
                if (res.isFailure) {
                    _authError.value = res.exceptionOrNull()?.message
                    withContext(NonCancellable) {
                        FirebaseFirestoreSync.stopRealtimeSync()
                        try { Firebase.auth.signOut() } catch (_: Exception) {}
                    }
                    userPreferences.clearUserId()
                }
            } else {
                // Remember Me check once at startup (avoid re-login race on logout)
                val savedUserId = userPreferences.userIdFlow.firstOrNull()
                if (savedUserId != null && repository.currentUserState.value == null) {
                    val res = repository.loginWithUserId(savedUserId)
                    if (res.isFailure) {
                        userPreferences.clearUserId()
                    }
                }
            }
            _isCheckingAuth.value = false
        }
    }

    fun setAuthError(message: String?) {
        _authError.value = message
    }

    fun setAuthStatus(message: String?) {
        _authStatus.value = message
    }

    fun onGoogleAuthenticated(firebaseUser: FirebaseUser, onMainSuccess: (UserEntity) -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            _authError.value = null
            _authStatus.value = "Loading your profile…"
            var authenticatedUser: UserEntity? = null
            try {
                val result = repository.signInWithGoogle(
                    firebaseUid = firebaseUser.uid,
                    email = firebaseUser.email ?: "",
                    fullName = firebaseUser.displayName ?: "",
                    photoUrl = firebaseUser.photoUrl?.toString() ?: "",
                    isEmailVerified = firebaseUser.isEmailVerified
                )
                result.fold(
                    onSuccess = { user ->
                        try {
                            withTimeoutOrNull(3_000L) {
                                userPreferences.saveUserId(user.id)
                            }
                        } catch (ce: CancellationException) {
                            throw ce
                        } catch (e: Exception) {
                            Log.w("AuthViewModel", "Failed saving userId preference: ${e.message}")
                        }
                        authenticatedUser = user
                    },
                    onFailure = { error ->
                        _authError.value = error.message ?: "Google Sign-In failed."
                    }
                )
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                Log.e("AuthViewModel", "Unexpected error finalizing Google Sign-In", e)
                _authError.value = e.localizedMessage ?: "Failed to finish Google Sign-In."
            } finally {
                _authStatus.value = null
                _isLoading.value = false
            }
            authenticatedUser?.let { onMainSuccess(it) }
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            userPreferences.setOnboarded(true)
        }
    }

    fun login(emailOrPhone: String, passwordHash: String, rememberMe: Boolean, onMainSuccess: (UserEntity) -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            _authError.value = null
            
            val trimmedEmailOrPhone = emailOrPhone.trim()
            val trimmedPassword = passwordHash.trim()
            val isEmail = trimmedEmailOrPhone.contains("@")
            val result = if (isEmail) {
                repository.loginWithEmail(trimmedEmailOrPhone, trimmedPassword)
            } else {
                repository.loginWithPhone(trimmedEmailOrPhone, trimmedPassword)
            }

            result.fold(
                onSuccess = { user ->
                    _isLoading.value = false
                    if (rememberMe) {
                        viewModelScope.launch {
                            userPreferences.saveUserId(user.id)
                        }
                    }
                    onMainSuccess(user)
                },
                onFailure = { error ->
                    _isLoading.value = false
                    _authError.value = error.message ?: "Authentication failed."
                }
            )
        }
    }

    fun register(onMainSuccess: (UserEntity) -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            _authError.value = null

            val name = regFullName.value.trim()
            val email = regEmail.value.trim()
            val phone = regPhone.value.trim()
            val region = regRegion.value.trim()
            val constituency = regConstituency.value.trim()
            val pass = regPassword.value.trim()

            if (name.isEmpty() || email.isEmpty() || phone.isEmpty() || region.isEmpty() || constituency.isEmpty() || pass.isEmpty()) {
                _isLoading.value = false
                _authError.value = "All registration fields are required."
                return@launch
            }

            val result = repository.registerUser(
                fullName = name,
                email = email,
                phoneNumber = phone,
                region = region,
                constituency = constituency,
                passwordHash = pass
            )

            result.fold(
                onSuccess = { user ->
                    _isLoading.value = false
                    clearInputs()
                    onMainSuccess(user)
                },
                onFailure = { error ->
                    _isLoading.value = false
                    _authError.value = error.message ?: "Registration failed."
                }
            )
        }
    }

    fun logout(onSuccess: () -> Unit) {
        viewModelScope.launch {
            withContext(NonCancellable) {
                FirebaseFirestoreSync.stopRealtimeSync()
                userPreferences.clearUserId()
                repository.logout()
                try {
                    Firebase.auth.signOut()
                } catch (_: Exception) {
                }
            }
            onSuccess()
        }
    }

    fun deleteAccount(onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            val result = withContext(NonCancellable) {
                val res = repository.deleteCurrentAccount()
                if (res.isSuccess) {
                    userPreferences.clearUserId()
                }
                res
            }
            _isLoading.value = false
            onResult(result)
        }
    }

    fun updateProfile(fullName: String, email: String, region: String, constituency: String, language: String, photo: String) {
        viewModelScope.launch {
            _isLoading.value = true
            repository.updateProfile(fullName, email, region, constituency, language, photo)
            _isLoading.value = false
        }
    }

    fun changePassword(oldPass: String, newPass: String, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val res = repository.changePassword(oldPass, newPass)
            onDone(res)
        }
    }

    fun sendPasswordResetEmail(email: String, onResult: (Result<String>) -> Unit) {
        val trimmedEmail = email.trim()
        if (trimmedEmail.isEmpty() || !android.util.Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
            onResult(Result.failure(Exception("Please enter a valid email address.")))
            return
        }
        viewModelScope.launch {
            try {
                suspendCancellableCoroutine<Unit> { continuation ->
                    Firebase.auth.sendPasswordResetEmail(trimmedEmail)
                        .addOnCompleteListener { task ->
                            if (task.isSuccessful) {
                                continuation.resume(Unit)
                            } else {
                                continuation.resumeWithException(
                                    task.exception ?: RuntimeException("Unable to send password reset email.")
                                )
                            }
                        }
                }
                onResult(
                    Result.success(
                        "If an email/password account exists for $trimmedEmail, a reset link has been sent. Please check your inbox and spam folder."
                    )
                )
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: FirebaseAuthInvalidCredentialsException) {
                onResult(Result.failure(Exception("Please enter a valid email address.")))
            } catch (e: FirebaseAuthException) {
                val message = when (e.errorCode) {
                    "ERROR_OPERATION_NOT_ALLOWED" ->
                        "Email/password reset is not enabled for this project yet. Use Sign in with Google, or ask a Super Admin to set a temporary password."
                    "ERROR_TOO_MANY_REQUESTS" ->
                        "Too many reset attempts. Please wait a few minutes and try again."
                    else ->
                        e.localizedMessage ?: "Unable to send password reset email."
                }
                onResult(Result.failure(Exception(message)))
            } catch (e: Exception) {
                onResult(
                    Result.failure(
                        Exception(e.localizedMessage ?: "Unable to send reset email. Check your internet connection.")
                    )
                )
            }
        }
    }

    private fun clearInputs() {
        regFullName.value = ""
        regEmail.value = ""
        regPhone.value = ""
        regRegion.value = ""
        regConstituency.value = ""
        regPassword.value = ""
    }
}

class QuizViewModel(
    private val repository: QuizRepository,
    private val userPreferences: UserPreferences
) : ViewModel() {
    
    val isDarkTheme = userPreferences.isDarkThemeFlow.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    fun toggleDarkTheme() {
        viewModelScope.launch {
            userPreferences.setDarkTheme(!isDarkTheme.value)
        }
    }

    fun setDarkTheme(isDark: Boolean) {
        viewModelScope.launch {
            userPreferences.setDarkTheme(isDark)
        }
    }

    // Lists
    val categories = repository.categoriesFlow.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val quizzes = repository.quizzesFlow.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val sponsors = repository.sponsorsFlow.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val announcements = repository.announcementsFlow.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val bannerSlideSeconds = userPreferences.bannerSlideSecondsFlow.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        UserPreferences.DEFAULT_BANNER_SLIDE_SECONDS
    )
    val allUsers = repository.allUsersFlow.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val auditLogs = repository.auditLogsFlow.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val attemptsFlow = repository.attemptsFlow

    // Active quiz session states
    private val _activeQuiz = MutableStateFlow<QuizEntity?>(null)
    val activeQuiz = _activeQuiz.asStateFlow()

    private val _quizQuestions = MutableStateFlow<List<QuestionEntity>>(emptyList())
    val quizQuestions = _quizQuestions.asStateFlow()

    private val _currentQuestionIndex = MutableStateFlow(0)
    val currentQuestionIndex = _currentQuestionIndex.asStateFlow()

    private val _selectedAnswers = MutableStateFlow<Map<String, String>>(emptyMap()) // qnId -> Answer ("A", "B", etc)
    val selectedAnswers = _selectedAnswers.asStateFlow()

    private val _timeLeftSeconds = MutableStateFlow(0)
    val timeLeftSeconds = _timeLeftSeconds.asStateFlow()

    private val _cheatAttemptCount = MutableStateFlow(0)
    val cheatAttemptCount = _cheatAttemptCount.asStateFlow()

    private val _isQuizCompleted = MutableStateFlow(false)
    val isQuizCompleted = _isQuizCompleted.asStateFlow()

    private val _quizResult = MutableStateFlow<QuizAttemptEntity?>(null)
    val quizResult = _quizResult.asStateFlow()

    private val _autoSubmitReason = MutableStateFlow<String?>(null)
    val autoSubmitReason = _autoSubmitReason.asStateFlow()

    val syncError = repository.syncErrorFlow

    fun clearSyncError() {
        repository.clearSyncError()
    }

    private var timerJob: Job? = null
    private var quizStartTimeEpoch = 0L

    // Search query
    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    init {
        viewModelScope.launch {
            repository.syncWithRemoteDatabase()
        }
        viewModelScope.launch {
            FirebaseFirestoreSync.bannerSlideSecondsFlow
                .filterNotNull()
                .collect { remoteSeconds ->
                    userPreferences.setBannerSlideSeconds(remoteSeconds)
                }
        }
    }

    // Firebase diagnostics and sync states
    private val _firebaseDiagState = MutableStateFlow<String?>(null)
    val firebaseDiagState = _firebaseDiagState.asStateFlow()

    private val _firebaseSyncState = MutableStateFlow<String?>(null)
    val firebaseSyncState = _firebaseSyncState.asStateFlow()

    private val _isFirebaseOpLoading = MutableStateFlow(false)
    val isFirebaseOpLoading = _isFirebaseOpLoading.asStateFlow()

    fun forceSync(onComplete: (String) -> Unit) {
        viewModelScope.launch {
            _isFirebaseOpLoading.value = true
            _firebaseSyncState.value = "Synchronizing data with remote database..."
            val res = repository.syncWithRemoteDatabase()
            val msg = if (res.isSuccess) {
                "Sync complete."
            } else {
                "Sync failed: ${res.exceptionOrNull()?.message ?: "Check internet connection."}"
            }
            _firebaseSyncState.value = msg
            _isFirebaseOpLoading.value = false
            onComplete(msg)
        }
    }

    fun runFirebaseDiagnostics() {
        viewModelScope.launch {
            _isFirebaseOpLoading.value = true
            _firebaseDiagState.value = "Running diagnostics..."
            val result = repository.runFirebaseDiagnostics()
            result.fold(
                onSuccess = {
                    _firebaseDiagState.value = it
                    _isFirebaseOpLoading.value = false
                },
                onFailure = {
                    _firebaseDiagState.value = it.message
                    _isFirebaseOpLoading.value = false
                }
            )
        }
    }

    fun forceUploadAllToFirebase() {
        viewModelScope.launch {
            _isFirebaseOpLoading.value = true
            _firebaseSyncState.value = "Synchronizing data to remote database..."
            val result = repository.forceUploadAllToFirebase()
            result.fold(
                onSuccess = {
                    _firebaseSyncState.value = it
                    _isFirebaseOpLoading.value = false
                },
                onFailure = {
                    _firebaseSyncState.value = it.message
                    _isFirebaseOpLoading.value = false
                }
            )
        }
    }

    fun clearAllAuditLogs(onComplete: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val result = repository.clearAllAuditLogs()
            result.fold(
                onSuccess = {
                    onComplete(true, "Audit logs cleared successfully.")
                },
                onFailure = {
                    onComplete(false, it.message ?: "Failed to clear audit logs.")
                }
            )
        }
    }

    fun clearFirebaseStatusMessages() {
        _firebaseDiagState.value = null
        _firebaseSyncState.value = null
    }

    // Set search query
    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    // Admin CSV import previews
    private val _csvPreviewQuestions = MutableStateFlow<List<QuestionEntity>>(emptyList())
    val csvPreviewQuestions = _csvPreviewQuestions.asStateFlow()
    private val _csvImportError = MutableStateFlow<String?>(null)
    val csvImportError = _csvImportError.asStateFlow()

    // 1. Load active quiz
    fun startQuiz(quiz: QuizEntity) {
        viewModelScope.launch {
            _activeQuiz.value = quiz
            _selectedAnswers.value = emptyMap()
            _isQuizCompleted.value = false
            _quizResult.value = null
            _autoSubmitReason.value = null
            _cheatAttemptCount.value = 0
            _currentQuestionIndex.value = 0
            quizStartTimeEpoch = 0L

            val questions = repository.getQuestionsForQuizList(quiz.id)
            _quizQuestions.value = questions
            _timeLeftSeconds.value = quiz.timeLimitMinutes * 60
        }
    }

    fun startTimer() {
        quizStartTimeEpoch = System.currentTimeMillis()
        startCountdownTimer()
    }

    private fun startCountdownTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (_timeLeftSeconds.value > 0 && !_isQuizCompleted.value) {
                delay(1000)
                _timeLeftSeconds.value -= 1
            }
            if (_timeLeftSeconds.value <= 0 && !_isQuizCompleted.value) {
                submitQuiz(
                    autoSubmit = true,
                    userId = repository.currentUserState.value?.id ?: "",
                    reason = "Quiz submitted automatically because the time limit expired."
                )
            }
        }
    }

    // Question navigation
    fun selectAnswer(questionId: String, optionCode: String) {
        val current = _selectedAnswers.value.toMutableMap()
        current[questionId] = optionCode
        _selectedAnswers.value = current
        
        // Anti-Cheating: Local save progress
        saveProgressLocally()
    }

    fun nextQuestion() {
        if (_currentQuestionIndex.value < _quizQuestions.value.size - 1) {
            _currentQuestionIndex.value += 1
        }
    }

    fun previousQuestion() {
        if (_currentQuestionIndex.value > 0) {
            _currentQuestionIndex.value -= 1
        }
    }

    // Anti-cheating: detect real app switching (onStop when not changing configuration)
    fun detectAppSwitching() {
        if (_isQuizCompleted.value || _activeQuiz.value == null) return

        _cheatAttemptCount.value += 1
        val count = _cheatAttemptCount.value
        viewModelScope.launch {
            repository.addAuditLog("CHEAT_ATTEMPT", "App switching detected during active Quiz. Warn: $count")
        }
        if (count >= 3) {
            val user = repository.currentUserState.value
            if (user != null) {
                submitQuiz(
                    autoSubmit = true,
                    userId = user.id,
                    reason = "Quiz submitted automatically because you left the quiz screen 3 times."
                )
            }
        }
    }

    // Anti-cheating: verify timer manipulation
    private fun verifySystemTimeAccuracy(expectedSeconds: Int): Boolean {
        if (quizStartTimeEpoch <= 0L) return true
        val elapsedActual = (System.currentTimeMillis() - quizStartTimeEpoch) / 1000
        val discrepancy = Math.abs(elapsedActual - expectedSeconds)
        return discrepancy < 30 // Under 30-second discrepancy is normal
    }

    // Local save/resume progress
    private fun saveProgressLocally() {
        // Simulates saving draft state offline
    }

    fun submitQuiz(
        autoSubmit: Boolean,
        userId: String,
        reason: String? = null,
        onError: (String) -> Unit = {}
    ) {
        timerJob?.cancel()
        if (_isQuizCompleted.value) return
        if (autoSubmit && !reason.isNullOrBlank()) {
            _autoSubmitReason.value = reason
        }
        _isQuizCompleted.value = true

        viewModelScope.launch {
            val questions = _quizQuestions.value
            val selected = _selectedAnswers.value

            var correctCount = 0
            questions.forEach { qn ->
                if (selected[qn.id] == qn.correctAnswer) {
                    correctCount++
                }
            }

            val totalTimeSeconds = (_activeQuiz.value?.timeLimitMinutes ?: 0) * 60
            val timeUsedSeconds = (totalTimeSeconds - _timeLeftSeconds.value).coerceAtLeast(0)

            // Anti-cheating check
            if (!verifySystemTimeAccuracy(timeUsedSeconds)) {
                repository.addAuditLog("SECURITY_ALERT", "Timer manipulation detected on user: $userId.")
            }

            val res = repository.submitQuizAttempt(
                userId = userId,
                quizId = _activeQuiz.value?.id ?: "",
                score = correctCount,
                timeUsedSeconds = timeUsedSeconds.toLong()
            )

            res.fold(
                onSuccess = { attempt ->
                    _quizResult.value = attempt
                },
                onFailure = { err ->
                    onError(err.message ?: "Failed submitting attempt")
                }
            )
        }
    }

    // Leaderboard flow for specific quiz or category
    private val lastSeenRanksByFilter = mutableMapOf<String, Map<String, Int>>()
    private val lastRankDeltasByFilter = mutableMapOf<String, Map<String, Int?>>()

    fun fetchLeaderboard(quizId: String?, categoryId: String?, period: String) =
        repository.getLeaderboard(quizId, categoryId, period)

    /**
     * Compares incoming ordered leaderboard rows against the last recorded snapshot for [filterKey].
     * Returns a map of playerKey -> rank delta:
     *   - positive Int: moved up N places
     *   - negative Int: moved down N places
     *   - 0: unchanged
     *   - null: new entry on this leaderboard (only after an initial snapshot exists)
     */
    fun recordAndDiffLeaderboardRanks(filterKey: String, orderedPlayerKeys: List<String>): Map<String, Int?> {
        if (orderedPlayerKeys.isEmpty()) return emptyMap()
        val currentMap = orderedPlayerKeys.mapIndexed { index, key -> key to (index + 1) }.toMap()
        val previousMap = lastSeenRanksByFilter[filterKey]
        if (previousMap == null) {
            lastSeenRanksByFilter[filterKey] = currentMap
            lastRankDeltasByFilter[filterKey] = currentMap.keys.associateWith { 0 }
            return lastRankDeltasByFilter[filterKey].orEmpty()
        }
        // Only recompute deltas when the ranking order actually changes so re-composition preserves badges
        if (previousMap == currentMap) {
            return lastRankDeltasByFilter[filterKey] ?: currentMap.keys.associateWith { 0 }
        }
        val deltas = currentMap.mapValues { (key, newRank) ->
            val oldRank = previousMap[key]
            if (oldRank == null) null else (oldRank - newRank)
        }
        lastSeenRanksByFilter[filterKey] = currentMap
        lastRankDeltasByFilter[filterKey] = deltas
        return deltas
    }

    // Admin activities
    fun createQuiz(
        title: String,
        desc: String,
        imageUrl: String,
        sponsor: String,
        sponsorLogo: String,
        categoryId: String,
        accessCode: String,
        timeLimit: Int,
        totalQuests: Int,
        sponsorId: String = "",
        maxAttempts: Int = 1,
        onCreated: ((QuizEntity) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val quiz = QuizEntity(
                id = "quiz_${UUID.randomUUID()}",
                categoryId = categoryId,
                title = title,
                description = desc,
                imageUrl = imageUrl.ifEmpty { "https://images.unsplash.com/photo-1540910419892-4a36d2c3266c?q=80&w=400" },
                sponsorName = sponsor,
                sponsorLogo = sponsorLogo.ifEmpty { "https://images.unsplash.com/photo-1560179707-f14e90ef3623?q=80&w=100" },
                accessCode = accessCode,
                timeLimitMinutes = timeLimit,
                startDate = "2026-06-01",
                endDate = "2026-12-31",
                totalQuestions = totalQuests,
                createdBy = "admin",
                sponsorId = sponsorId,
                maxAttempts = maxAttempts
            )
            repository.createQuiz(quiz)
            onCreated?.invoke(quiz)
        }
    }

    fun deleteQuiz(quizId: String) {
        viewModelScope.launch {
            repository.deleteQuiz(quizId)
        }
    }

    fun toggleQuizActive(quizId: String) {
        viewModelScope.launch {
            repository.toggleQuizActive(quizId)
        }
    }

    fun parseAndPreviewCSV(csvContent: String) {
        _csvImportError.value = null
        // Always clear any previous preview so errors never leave stale valid rows ready to commit
        _csvPreviewQuestions.value = emptyList()
        try {
            val sanitized = csvContent.removePrefix("\uFEFF")
            val lines = sanitized.lines().filter { it.isNotBlank() }
            if (lines.size <= 1) {
                _csvImportError.value = "CSV must contain header row and at least one question."
                return
            }

            val parsedQuestions = mutableListOf<QuestionEntity>()
            // Expecting: Question,OptionA,OptionB,OptionC,OptionD,Answer,Explanation
            val header = parseCSVLine(lines[0])
            if (header.size < 6) {
                _csvImportError.value = "Invalid CSV format. Missing columns. Expected format: Question,OptionA,OptionB,OptionC,OptionD,Answer,Explanation"
                return
            }

            for (i in 1 until lines.size) {
                val line = lines[i]
                val cols = parseCSVLine(line)
                if (cols.size < 6) {
                    _csvImportError.value = "Row ${i + 1} does not have enough columns (minimum 6). Found: ${cols.size}."
                    return
                }

                val questText = cols[0]
                val optA = cols[1]
                val optB = cols[2]
                val optC = cols[3]
                val optD = cols[4]
                val answer = cols[5].uppercase().trim()
                val explanation = if (cols.size > 6 && cols[6].isNotBlank()) cols[6] else "No explanation available."

                if (questText.isBlank() || optA.isBlank() || optB.isBlank() || optC.isBlank() || optD.isBlank()) {
                    _csvImportError.value = "Row ${i + 1} has blank fields (Question or Options cannot be blank)."
                    return
                }

                if (answer !in listOf("A", "B", "C", "D")) {
                    _csvImportError.value = "Row ${i + 1} has invalid answer: '$answer'. Must be A, B, C, or D."
                    return
                }

                val qnEntity = QuestionEntity(
                    id = "qn_imported_${UUID.randomUUID()}",
                    quizId = "", // To be linked on save
                    questionText = questText,
                    optionA = optA,
                    optionB = optB,
                    optionC = optC,
                    optionD = optD,
                    correctAnswer = answer,
                    explanation = explanation,
                    imageUrl = ""
                )
                parsedQuestions.add(qnEntity)
            }

            _csvPreviewQuestions.value = parsedQuestions
        } catch (e: Exception) {
            _csvPreviewQuestions.value = emptyList()
            _csvImportError.value = "Parsing error: ${e.message}"
        }
    }

    fun saveImportedQuestions(quizId: String) {
        val list = _csvPreviewQuestions.value
        if (list.isNotEmpty()) {
            viewModelScope.launch {
                val prepared = list.map { it.copy(quizId = quizId) }
                repository.insertQuestions(prepared)
                _csvPreviewQuestions.value = emptyList()
                repository.addAuditLog("CSV_IMPORT", "Imported ${prepared.size} questions for Quiz: $quizId")
            }
        }
    }

    fun clearCSVPreview() {
        _csvPreviewQuestions.value = emptyList()
        _csvImportError.value = null
    }

    fun addManualQuestion(
        quizId: String,
        questionText: String,
        optionA: String,
        optionB: String,
        optionC: String,
        optionD: String,
        correctAnswer: String,
        explanation: String,
        imageUrl: String = ""
    ) {
        viewModelScope.launch {
            val q = QuestionEntity(
                id = java.util.UUID.randomUUID().toString(),
                quizId = quizId,
                questionText = questionText,
                optionA = optionA,
                optionB = optionB,
                optionC = optionC,
                optionD = optionD,
                correctAnswer = correctAnswer,
                explanation = explanation,
                imageUrl = imageUrl
            )
            repository.insertQuestion(q)
            repository.addAuditLog("MANUAL_QN_ADD", "Added question: '${if (questionText.length > 30) questionText.take(27) + "..." else questionText}' to Quiz ID: $quizId")
        }
    }

    fun updateManualQuestion(
        id: String,
        quizId: String,
        questionText: String,
        optionA: String,
        optionB: String,
        optionC: String,
        optionD: String,
        correctAnswer: String,
        explanation: String,
        imageUrl: String = ""
    ) {
        viewModelScope.launch {
            val q = QuestionEntity(
                id = id,
                quizId = quizId,
                questionText = questionText,
                optionA = optionA,
                optionB = optionB,
                optionC = optionC,
                optionD = optionD,
                correctAnswer = correctAnswer,
                explanation = explanation,
                imageUrl = imageUrl
            )
            repository.insertQuestion(q)
            repository.addAuditLog("MANUAL_QN_EDIT", "Updated question: '${if (questionText.length > 30) questionText.take(27) + "..." else questionText}' in Quiz ID: $quizId")
        }
    }

    fun deleteManualQuestion(id: String, quizId: String) {
        viewModelScope.launch {
            repository.deleteQuestion(id)
            repository.addAuditLog("MANUAL_QN_DEL", "Deleted question ID $id from Quiz ID: $quizId")
        }
    }

    fun getQuestionsForQuiz(quizId: String): kotlinx.coroutines.flow.Flow<List<QuestionEntity>> {
        return repository.getQuestionsForQuiz(quizId)
    }

    suspend fun loadQuestionsForChallenge(quizId: String): List<QuestionEntity> {
        return if (quizId.isNotBlank()) {
            repository.getQuestionsForQuizList(quizId).shuffled()
        } else {
            val allQuizIds = quizzes.value.map { it.id }
            allQuizIds.flatMap { id -> repository.getQuestionsForQuizList(id) }
                .distinctBy { it.questionText.trim().lowercase() }
                .shuffled()
        }
    }

    private fun parseCSVLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val cur = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> {
                    cur.append('"')
                    i++
                }
                ch == '"' -> inQuotes = !inQuotes
                ch == ',' && !inQuotes -> {
                    result.add(cur.toString().trim())
                    cur.setLength(0)
                }
                else -> cur.append(ch)
            }
            i++
        }
        result.add(cur.toString().trim())
        return result
    }

    // Sponsor actions
    fun addSponsor(name: String, description: String, logoUrl: String) {
        viewModelScope.launch {
            repository.createSponsor(
                SponsorEntity(
                    id = "sp_${UUID.randomUUID()}",
                    name = name,
                    logoUrl = logoUrl.ifEmpty { "https://images.unsplash.com/photo-1560179707-f14e90ef3623?q=80&w=100" },
                    description = description
                )
            )
        }
    }

    fun deleteSponsor(id: String) {
        viewModelScope.launch {
            repository.deleteSponsor(id)
        }
    }

    // Announcement / Home Banner actions
    fun createAnnouncement(
        title: String,
        content: String,
        imageUrl: String? = null,
        linkUrl: String? = null,
        linkLabel: String? = null,
        active: Boolean = true,
        onComplete: (Result<AnnouncementEntity>) -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = repository.createAnnouncement(title, content, imageUrl, linkUrl, linkLabel, active)
            onComplete(result)
        }
    }

    fun updateAnnouncement(
        id: String,
        title: String,
        content: String,
        imageUrl: String? = null,
        linkUrl: String? = null,
        linkLabel: String? = null,
        active: Boolean = true,
        onComplete: (Result<AnnouncementEntity>) -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = repository.updateAnnouncement(id, title, content, imageUrl, linkUrl, linkLabel, active)
            onComplete(result)
        }
    }

    fun deleteAnnouncement(id: String) {
        viewModelScope.launch {
            repository.deleteAnnouncement(id)
        }
    }

    fun toggleAnnouncementActive(id: String) {
        viewModelScope.launch {
            repository.toggleAnnouncementActive(id)
        }
    }

    fun updateBannerSlideSeconds(seconds: Int, onComplete: (Result<Int>) -> Unit = {}) {
        val clean = if (seconds <= 0) 0 else seconds.coerceIn(2, 60)
        viewModelScope.launch {
            try {
                userPreferences.setBannerSlideSeconds(clean)
                repository.addAuditLog(
                    "BANNER_TIMER_UPDATE",
                    if (clean == 0) "Turned off banner auto-slide (manual only)"
                    else "Set banner auto-slide timer to ${clean}s"
                )
                if (FirebaseFirestoreSync.hasAuthenticatedUser()) {
                    FirebaseFirestoreSync.pushBannerSlideSeconds(clean)
                }
                onComplete(Result.success(clean))
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                Log.e("QuizViewModel", "Failed updating banner timer: ${e.message}", e)
                onComplete(Result.failure(Exception("Saved locally, but could not sync timer to cloud: ${e.localizedMessage ?: "check connection"}")))
            }
        }
    }

    fun logAdminAction(action: String, target: String) {
        viewModelScope.launch {
            repository.addAuditLog(action, target)
        }
    }

    // Category actions
    fun addCategory(name: String, description: String, imageUrl: String) {
        viewModelScope.launch {
            repository.createCategory(
                CategoryEntity(
                    id = "cat_${UUID.randomUUID()}",
                    categoryName = name,
                    description = description,
                    categoryImage = imageUrl.ifEmpty { "https://images.unsplash.com/photo-1540910419892-4a36d2c3266c?q=80&w=260" }
                )
            )
        }
    }

    fun deleteCategory(id: String) {
        viewModelScope.launch {
            repository.deleteCategory(id)
        }
    }

    fun clearLeaderboardRecords(quizId: String?, categoryId: String?) {
        viewModelScope.launch {
            repository.clearLeaderboard(quizId, categoryId)
            val desc = when {
                quizId != null -> "Leaderboard cleared for Quiz ID: $quizId"
                categoryId != null -> "Leaderboard cleared for Category ID: $categoryId"
                else -> "All global leaderboard historical records purged"
            }
            repository.addAuditLog("LEADERBOARD_PURGE", desc)
        }
    }

    fun deleteLeaderboardEntry(id: String) {
        viewModelScope.launch {
            repository.deleteLeaderboardEntry(id)
        }
    }

    fun updateUserStatus(userId: String, status: String) {
        viewModelScope.launch {
            repository.updateUserStatus(userId, status)
        }
    }

    fun updateUserRole(userId: String, role: String) {
        viewModelScope.launch {
            repository.updateUserRole(userId, role)
        }
    }

    fun adminResetUserPassword(userId: String, newRawPassword: String, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val res = repository.adminResetUserPassword(userId, newRawPassword)
            onDone(res)
        }
    }

    fun deleteUser(userId: String) {
        viewModelScope.launch {
            repository.deleteUser(userId)
        }
    }

    fun deleteUsers(userIds: List<String>) {
        viewModelScope.launch {
            userIds.forEach { userId ->
                repository.deleteUser(userId)
            }
        }
    }

    suspend fun getAttemptsForQuizAndUser(quizId: String, userId: String): List<QuizAttemptEntity> {
        return repository.getAttemptsByQuizAndUser(quizId, userId)
    }
}
