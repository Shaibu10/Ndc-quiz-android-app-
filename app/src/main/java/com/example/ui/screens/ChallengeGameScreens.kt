package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.QuestionEntity
import com.example.data.remote.ChallengeCloudStore
import com.example.data.remote.ChallengeEntity
import com.example.data.remote.ChallengeEntry
import com.example.data.remote.ChallengeGameType
import com.example.data.remote.TimelineMilestone
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.QuizViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
fun ChallengePlayRouteScreen(
    challengeId: String,
    authViewModel: AuthViewModel,
    quizViewModel: QuizViewModel,
    onExit: () -> Unit
) {
    var challenge by remember { mutableStateOf<ChallengeEntity?>(null) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(challengeId) {
        isLoading = true
        challenge = ChallengeCloudStore.getChallengeById(challengeId)
        isLoading = false
    }

    when {
        isLoading -> {
            Box(
                modifier = Modifier.fillMaxSize().background(NDCDarkBg),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator(color = NDCGold)
                    Text("Loading challenge…", color = NDCOffWhite, fontSize = 13.sp)
                }
            }
        }
        challenge == null -> {
            Box(
                modifier = Modifier.fillMaxSize().background(NDCDarkBg).padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Challenge not found or unavailable.", color = NDCOffWhite, fontWeight = FontWeight.Bold)
                    Button(
                        onClick = onExit,
                        colors = ButtonDefaults.buttonColors(containerColor = NDCGreen),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Back to Challenges")
                    }
                }
            }
        }
        challenge!!.gameType == ChallengeGameType.TIMELINE_BUILDER -> {
            TimelineBuilderGameScreen(
                challenge = challenge!!,
                authViewModel = authViewModel,
                onExit = onExit
            )
        }
        else -> {
            ConstituencyClashGameScreen(
                challenge = challenge!!,
                authViewModel = authViewModel,
                quizViewModel = quizViewModel,
                onExit = onExit
            )
        }
    }
}

@Composable
fun ConstituencyClashGameScreen(
    challenge: ChallengeEntity,
    authViewModel: AuthViewModel,
    quizViewModel: QuizViewModel,
    onExit: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentUser by authViewModel.currentUser.collectAsStateWithLifecycle()

    var questions by remember { mutableStateOf<List<QuestionEntity>>(emptyList()) }
    var isLoadingQuestions by remember { mutableStateOf(true) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var correctCount by remember { mutableIntStateOf(0) }
    var answeredCount by remember { mutableIntStateOf(0) }
    var streak by remember { mutableIntStateOf(0) }
    var maxStreak by remember { mutableIntStateOf(0) }
    var timeLeft by remember { mutableIntStateOf(challenge.durationSeconds.coerceIn(15, 600)) }
    var selectedOption by remember { mutableStateOf<String?>(null) }
    var isFinished by remember { mutableStateOf(false) }
    var isSavingScore by remember { mutableStateOf(false) }
    var saveStatus by remember { mutableStateOf<String?>(null) }

    val totalTime = challenge.durationSeconds.coerceIn(15, 600)
    val multiplier = when {
        streak >= 6 -> 3
        streak >= 3 -> 2
        else -> 1
    }

    LaunchedEffect(challenge.id) {
        isLoadingQuestions = true
        questions = quizViewModel.loadQuestionsForChallenge(challenge.quizId)
        isLoadingQuestions = false
    }

    fun finishGame() {
        if (isFinished) return
        isFinished = true
        val user = currentUser ?: return
        val usedSeconds = (totalTime - timeLeft).coerceIn(1, totalTime)
        isSavingScore = true
        scope.launch {
            val entry = ChallengeEntry(
                id = "ent_${UUID.randomUUID().toString().replace("-", "").take(16)}",
                challengeId = challenge.id,
                userId = user.id,
                userFullName = user.fullName.ifBlank { "Player" },
                region = user.region.ifBlank { "Unspecified" },
                constituency = user.constituency,
                gameType = ChallengeGameType.CONSTITUENCY_CLASH,
                score = score,
                correctCount = correctCount,
                totalItems = answeredCount,
                maxStreak = maxStreak,
                timeUsedSeconds = usedSeconds,
                submittedAt = System.currentTimeMillis()
            )
            val res = ChallengeCloudStore.submitEntry(entry)
            isSavingScore = false
            res.fold(
                onSuccess = {
                    saveStatus = "Score saved! +$score pts added to ${user.region.ifBlank { "your region" }}."
                },
                onFailure = { err ->
                    saveStatus = err.message ?: "Could not save score to leaderboard."
                }
            )
        }
    }

    LaunchedEffect(isLoadingQuestions, isFinished, questions.size) {
        if (isLoadingQuestions || isFinished || questions.isEmpty()) return@LaunchedEffect
        while (timeLeft > 0 && !isFinished) {
            delay(1_000L)
            timeLeft--
        }
        if (timeLeft == 0 && !isFinished) finishGame()
    }

    Scaffold(
        topBar = {
            GameTopBar(
                title = challenge.title,
                subtitle = "Constituency Clash • ${currentUser?.region?.ifBlank { "All Regions" } ?: "Player"}",
                icon = Icons.Default.Bolt,
                accent = NDCGreen,
                onExit = onExit
            )
        },
        containerColor = NDCDarkBg
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
        ) {
            when {
                isLoadingQuestions -> {
                    CircularProgressIndicator(color = NDCGold, modifier = Modifier.align(Alignment.Center))
                }
                questions.isEmpty() -> {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
                        border = BorderStroke(1.dp, NDCBorder),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.align(Alignment.Center).fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("No Questions Available", color = NDCOffWhite, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text(
                                "Ask an admin to add questions to this challenge's quiz before playing.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 12.5.sp,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = onExit,
                                colors = ButtonDefaults.buttonColors(containerColor = NDCGreen),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("BACK")
                            }
                        }
                    }
                }
                isFinished -> {
                    ChallengeResultCard(
                        title = "Clash Complete!",
                        gameLabel = "Constituency Clash",
                        score = score,
                        stat1Label = "Correct",
                        stat1Value = "$correctCount / $answeredCount",
                        stat2Label = "Max Streak",
                        stat2Value = "${maxStreak}x",
                        stat3Label = "Region",
                        stat3Value = currentUser?.region?.ifBlank { "—" } ?: "—",
                        isSaving = isSavingScore,
                        statusText = saveStatus,
                        onDone = onExit
                    )
                }
                else -> {
                    val q = questions[currentIndex % questions.size]
                    val timeFraction = (timeLeft.toFloat() / totalTime.toFloat()).coerceIn(0f, 1f)
                    val timerColor = when {
                        timeLeft <= 10 -> NDCRed
                        timeLeft <= 25 -> NDCGold
                        else -> NDCGreen
                    }

                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // HUD Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = timerColor.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, timerColor.copy(alpha = 0.55f)),
                                shape = RoundedCornerShape(99.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(Icons.Default.Timer, contentDescription = null, tint = timerColor, modifier = Modifier.size(16.dp))
                                    Text("${timeLeft}s", color = timerColor, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }
                            }

                            Surface(
                                color = if (multiplier > 1) NDCGold.copy(alpha = 0.2f) else NDCCharcoal,
                                border = BorderStroke(1.dp, if (multiplier > 1) NDCGold else NDCBorder),
                                shape = RoundedCornerShape(99.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Default.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = if (multiplier > 1) NDCGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "x$multiplier • $streak streak",
                                        color = if (multiplier > 1) NDCGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text("$score", color = NDCGold, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                                Text("PTS", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        // Countdown Bar
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(timeFraction)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(timerColor)
                            )
                        }

                        // Question Card
                        Card(
                            colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
                            border = BorderStroke(1.dp, NDCBorder),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "QUESTION ${answeredCount + 1}",
                                    color = NDCGold,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                                Text(
                                    text = q.questionText,
                                    color = NDCOffWhite,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    lineHeight = 23.sp
                                )
                            }
                        }

                        // Options
                        val options = listOf(
                            "A" to q.optionA,
                            "B" to q.optionB,
                            "C" to q.optionC,
                            "D" to q.optionD
                        )
                        val correctKey = q.correctAnswer.trim().uppercase()

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            options.forEach { (key, text) ->
                                val isChosen = selectedOption == key
                                val isCorrectOpt = key == correctKey
                                val bg = when {
                                    selectedOption == null -> NDCCharcoal
                                    isCorrectOpt -> NDCGreen.copy(alpha = 0.25f)
                                    isChosen -> NDCRed.copy(alpha = 0.25f)
                                    else -> NDCCharcoal.copy(alpha = 0.6f)
                                }
                                val borderColor = when {
                                    selectedOption == null -> NDCBorder
                                    isCorrectOpt -> NDCGreen
                                    isChosen -> NDCRed
                                    else -> NDCBorder.copy(alpha = 0.4f)
                                }
                                Surface(
                                    color = bg,
                                    border = BorderStroke(1.5.dp, borderColor),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .clickable(enabled = selectedOption == null) {
                                            selectedOption = key
                                            answeredCount++
                                            if (key == correctKey) {
                                                val newStreak = streak + 1
                                                streak = newStreak
                                                if (newStreak > maxStreak) maxStreak = newStreak
                                                val appliedMult = when {
                                                    newStreak >= 6 -> 3
                                                    newStreak >= 3 -> 2
                                                    else -> 1
                                                }
                                                score += 100 * appliedMult
                                                correctCount++
                                            } else {
                                                streak = 0
                                            }
                                            scope.launch {
                                                delay(600L)
                                                if (!isFinished) {
                                                    if (currentIndex + 1 >= questions.size) {
                                                        // Keep rapid-fire going by looping shuffled if time remains, or finish if user answered all
                                                        finishGame()
                                                    } else {
                                                        selectedOption = null
                                                        currentIndex++
                                                    }
                                                }
                                            }
                                        }
                                        .testTag("clash_option_$key")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(borderColor.copy(alpha = 0.25f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(key, color = NDCOffWhite, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        }
                                        Text(
                                            text = text,
                                            color = NDCOffWhite,
                                            fontSize = 14.sp,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }

                        if (selectedOption != null && q.explanation.isNotBlank()) {
                            Surface(
                                color = NDCSurfaceElevated,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = q.explanation,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        OutlinedButton(
                            onClick = { finishGame() },
                            border = BorderStroke(1.dp, NDCGold.copy(alpha = 0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NDCGold),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Text("FINISH & SUBMIT SCORE", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TimelineBuilderGameScreen(
    challenge: ChallengeEntity,
    authViewModel: AuthViewModel,
    onExit: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val currentUser by authViewModel.currentUser.collectAsStateWithLifecycle()

    val correctOrder = remember(challenge.id) {
        challenge.timelineItems.sortedBy { it.orderIndex }
    }
    var playerOrder by remember(challenge.id) {
        mutableStateOf(
            if (correctOrder.size <= 1) correctOrder
            else {
                var shuffled = correctOrder.shuffled()
                var guard = 0
                while (shuffled.map { it.id } == correctOrder.map { it.id } && guard < 8) {
                    shuffled = correctOrder.shuffled()
                    guard++
                }
                shuffled
            }
        )
    }

    var selectedSwapIndex by remember { mutableStateOf<Int?>(null) }
    val totalTime = challenge.durationSeconds.coerceIn(15, 600)
    var timeLeft by remember { mutableIntStateOf(totalTime) }
    var isFinished by remember { mutableStateOf(false) }
    var finalScore by remember { mutableIntStateOf(0) }
    var correctPositions by remember { mutableIntStateOf(0) }
    var isSavingScore by remember { mutableStateOf(false) }
    var saveStatus by remember { mutableStateOf<String?>(null) }

    fun submitOrder() {
        if (isFinished || correctOrder.isEmpty()) return
        isFinished = true
        val matched = playerOrder.indices.count { idx ->
            playerOrder[idx].id == correctOrder.getOrNull(idx)?.id
        }
        correctPositions = matched
        val isPerfect = matched == correctOrder.size
        val basePoints = matched * 100
        val perfectBonus = if (isPerfect) 200 else 0
        val speedBonus = if (matched > 0) timeLeft * 2 else 0
        val totalPts = basePoints + perfectBonus + speedBonus
        finalScore = totalPts

        val user = currentUser ?: return
        val usedSeconds = (totalTime - timeLeft).coerceIn(1, totalTime)
        isSavingScore = true
        scope.launch {
            val entry = ChallengeEntry(
                id = "ent_${UUID.randomUUID().toString().replace("-", "").take(16)}",
                challengeId = challenge.id,
                userId = user.id,
                userFullName = user.fullName.ifBlank { "Player" },
                region = user.region.ifBlank { "Unspecified" },
                constituency = user.constituency,
                gameType = ChallengeGameType.TIMELINE_BUILDER,
                score = totalPts,
                correctCount = matched,
                totalItems = correctOrder.size,
                maxStreak = if (isPerfect) correctOrder.size else 0,
                timeUsedSeconds = usedSeconds,
                submittedAt = System.currentTimeMillis()
            )
            val res = ChallengeCloudStore.submitEntry(entry)
            isSavingScore = false
            res.fold(
                onSuccess = {
                    saveStatus = "Score saved! +$totalPts pts added to ${user.region.ifBlank { "your region" }}."
                },
                onFailure = { err ->
                    saveStatus = err.message ?: "Could not save score."
                }
            )
        }
    }

    LaunchedEffect(isFinished, correctOrder.size) {
        if (isFinished || correctOrder.isEmpty()) return@LaunchedEffect
        while (timeLeft > 0 && !isFinished) {
            delay(1_000L)
            timeLeft--
        }
        if (timeLeft == 0 && !isFinished) submitOrder()
    }

    Scaffold(
        topBar = {
            GameTopBar(
                title = challenge.title,
                subtitle = "Timeline Builder • Oldest (Top) to Newest (Bottom)",
                icon = Icons.Default.Timeline,
                accent = NDCGold,
                onExit = onExit
            )
        },
        containerColor = NDCDarkBg
    ) { innerPadding ->
        if (correctOrder.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding).padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("No timeline milestones added yet.", color = NDCOffWhite, fontWeight = FontWeight.Bold)
                    Button(
                        onClick = onExit,
                        colors = ButtonDefaults.buttonColors(containerColor = NDCGreen),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("BACK")
                    }
                }
            }
            return@Scaffold
        }

        val timerColor = when {
            timeLeft <= 10 -> NDCRed
            timeLeft <= 25 -> NDCGold
            else -> NDCGreen
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!isFinished) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Tap arrows or tap two cards to swap order",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.5.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            color = timerColor.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, timerColor.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(99.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.Timer, contentDescription = null, tint = timerColor, modifier = Modifier.size(15.dp))
                                Text("${timeLeft}s", color = timerColor, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "EARLIEST / FIRST EVENT ↑",
                        color = NDCGold,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                }

                itemsIndexed(playerOrder, key = { _, item -> item.id }) { idx, item ->
                    val isSelectedSwap = selectedSwapIndex == idx
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelectedSwap) NDCGold.copy(alpha = 0.15f) else NDCCharcoal
                        ),
                        border = BorderStroke(
                            if (isSelectedSwap) 2.dp else 1.dp,
                            if (isSelectedSwap) NDCGold else NDCBorder
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val prev = selectedSwapIndex
                                if (prev == null) {
                                    selectedSwapIndex = idx
                                } else if (prev == idx) {
                                    selectedSwapIndex = null
                                } else {
                                    val copy = playerOrder.toMutableList()
                                    val tmp = copy[prev]
                                    copy[prev] = copy[idx]
                                    copy[idx] = tmp
                                    playerOrder = copy
                                    selectedSwapIndex = null
                                }
                            }
                            .testTag("timeline_item_$idx")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelectedSwap) NDCGold else NDCGreen.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${idx + 1}",
                                    color = if (isSelectedSwap) Color.Black else NDCGreen,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, color = NDCOffWhite, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                                if (item.hint.isNotBlank()) {
                                    Text(item.hint, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, lineHeight = 15.sp)
                                }
                            }
                            Column {
                                IconButton(
                                    onClick = {
                                        if (idx > 0) {
                                            val copy = playerOrder.toMutableList()
                                            val tmp = copy[idx - 1]
                                            copy[idx - 1] = copy[idx]
                                            copy[idx] = tmp
                                            playerOrder = copy
                                            selectedSwapIndex = null
                                        }
                                    },
                                    enabled = idx > 0
                                ) {
                                    Icon(
                                        Icons.Default.ArrowUpward,
                                        contentDescription = "Move up",
                                        tint = if (idx > 0) NDCGold else Color.Gray.copy(alpha = 0.4f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (idx < playerOrder.lastIndex) {
                                            val copy = playerOrder.toMutableList()
                                            val tmp = copy[idx + 1]
                                            copy[idx + 1] = copy[idx]
                                            copy[idx] = tmp
                                            playerOrder = copy
                                            selectedSwapIndex = null
                                        }
                                    },
                                    enabled = idx < playerOrder.lastIndex
                                ) {
                                    Icon(
                                        Icons.Default.ArrowDownward,
                                        contentDescription = "Move down",
                                        tint = if (idx < playerOrder.lastIndex) NDCGold else Color.Gray.copy(alpha = 0.4f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "LATEST / MOST RECENT EVENT ↓",
                        color = NDCGold,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = { submitOrder() },
                        colors = ButtonDefaults.buttonColors(containerColor = NDCGreen),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("submit_timeline_button")
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("CHECK ORDER & SUBMIT", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            } else {
                item {
                    ChallengeResultCard(
                        title = if (correctPositions == correctOrder.size) "Perfect Timeline!" else "Timeline Complete!",
                        gameLabel = "Timeline Builder",
                        score = finalScore,
                        stat1Label = "Placed",
                        stat1Value = "$correctPositions / ${correctOrder.size}",
                        stat2Label = "Time Bonus",
                        stat2Value = if (correctPositions > 0) "+${timeLeft * 2}" else "0",
                        stat3Label = "Region",
                        stat3Value = currentUser?.region?.ifBlank { "—" } ?: "—",
                        isSaving = isSavingScore,
                        statusText = saveStatus,
                        onDone = onExit
                    )
                }
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "CORRECT CHRONOLOGICAL ORDER",
                        color = NDCGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }
                itemsIndexed(correctOrder) { idx, item ->
                    val wasRight = playerOrder.getOrNull(idx)?.id == item.id
                    Surface(
                        color = if (wasRight) NDCGreen.copy(alpha = 0.14f) else NDCRed.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, if (wasRight) NDCGreen else NDCRed),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "#${idx + 1}",
                                color = if (wasRight) NDCGreen else NDCRed,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, color = NDCOffWhite, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                if (item.yearLabel.isNotBlank()) {
                                    Text(item.yearLabel, color = NDCGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                if (item.hint.isNotBlank()) {
                                    Text(item.hint, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GameTopBar(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    onExit: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(NDCCharcoal)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onExit) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Exit challenge", tint = NDCOffWhite)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = NDCOffWhite, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = accent, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.padding(end = 12.dp))
    }
}

@Composable
private fun ChallengeResultCard(
    title: String,
    gameLabel: String,
    score: Int,
    stat1Label: String,
    stat1Value: String,
    stat2Label: String,
    stat2Value: String,
    stat3Label: String,
    stat3Value: String,
    isSaving: Boolean,
    statusText: String?,
    onDone: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
        border = BorderStroke(
            1.5.dp,
            Brush.linearGradient(listOf(NDCGold, NDCGreen))
        ),
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(NDCGold.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = NDCGold, modifier = Modifier.size(36.dp))
            }
            Text(title, color = NDCOffWhite, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Text(gameLabel, color = NDCGold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)

            Text("$score PTS", color = NDCGreen, fontWeight = FontWeight.ExtraBold, fontSize = 32.sp)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ResultStatPill(stat1Label, stat1Value, Modifier.weight(1f))
                ResultStatPill(stat2Label, stat2Value, Modifier.weight(1f))
                ResultStatPill(stat3Label, stat3Value, Modifier.weight(1f))
            }

            if (isSaving) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(color = NDCGold, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    Text("Saving score to standings…", color = Color.LightGray, fontSize = 12.sp)
                }
            } else if (statusText != null) {
                Text(statusText, color = NDCGreen, fontSize = 12.sp, textAlign = TextAlign.Center)
            }

            Button(
                onClick = onDone,
                colors = ButtonDefaults.buttonColors(containerColor = NDCGreen),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("challenge_result_done_button")
            ) {
                Text("BACK TO CHALLENGES HUB", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ResultStatPill(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = NDCDarkBg,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, color = NDCOffWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
        }
    }
}
