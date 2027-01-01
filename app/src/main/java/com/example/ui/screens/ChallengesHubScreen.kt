package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.remote.ChallengeCloudStore
import com.example.data.remote.ChallengeEntity
import com.example.data.remote.ChallengeEntry
import com.example.data.remote.ChallengeGameType
import com.example.data.remote.ChallengeWinner
import com.example.data.remote.RegionStanding
import com.example.data.remote.formatChallengeCountdown
import com.example.ui.viewmodel.AuthViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ChallengesHubScreen(
    authViewModel: AuthViewModel,
    onBack: () -> Unit,
    onPlayChallenge: (ChallengeEntity) -> Unit
) {
    val currentUser by authViewModel.currentUser.collectAsStateWithLifecycle()
    val challenges by remember { ChallengeCloudStore.observeChallenges() }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val allEntries by remember { ChallengeCloudStore.observeAllEntries() }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val winners by remember { ChallengeCloudStore.observeWinners() }
        .collectAsStateWithLifecycle(initialValue = emptyList())

    var selectedTab by remember { mutableIntStateOf(0) } // 0=Challenges, 1=Regional Clash, 2=Hall of Fame
    var standingsChallenge by remember { mutableStateOf<ChallengeEntity?>(null) }

    val now = System.currentTimeMillis()
    val liveChallenges = remember(challenges, now) { challenges.filter { it.isLive(now) } }
    val upcomingChallenges = remember(challenges, now) { challenges.filter { it.isUpcoming(now) } }
    val closedChallenges = remember(challenges, now) { challenges.filter { it.isClosed(now) } }
    val regionStandings = remember(allEntries) { ChallengeCloudStore.computeRegionStandings(allEntries) }

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NDCCharcoal)
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("challenges_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = NDCOffWhite
                        )
                    }
                    Column {
                        Text(
                            text = "CHALLENGES ARENA",
                            color = NDCOffWhite,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            letterSpacing = 0.5.sp
                        )
                        Text(
                            text = "Constituency Clash & Timeline Builder",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp
                        )
                    }
                }
                if (liveChallenges.isNotEmpty()) {
                    Surface(
                        color = NDCGreen.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, NDCGreen.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(99.dp),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text(
                            text = "${liveChallenges.size} LIVE",
                            color = NDCGreen,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        },
        containerColor = NDCDarkBg
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Segmented Tabs
            val tabs = listOf("Challenges", "Regional Clash", "Hall of Fame")
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = NDCCharcoal,
                contentColor = NDCGold
            ) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium,
                                color = if (selectedTab == idx) NDCGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("challenges_tab_$idx")
                    )
                }
            }

            when (selectedTab) {
                0 -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (challenges.isEmpty()) {
                            item {
                                EmptyChallengesCard(
                                    icon = Icons.Default.EmojiEvents,
                                    title = "No Active Challenges Yet",
                                    subtitle = "Periodic Constituency Clash and Timeline Builder events scheduled by admins will appear here with prizes and countdowns."
                                )
                            }
                        } else {
                            if (liveChallenges.isNotEmpty()) {
                                item {
                                    SectionHeader("LIVE NOW", NDCGreen)
                                }
                                items(liveChallenges, key = { it.id }) { ch ->
                                    val userAttempts = allEntries.count {
                                        it.challengeId == ch.id && it.userId == currentUser?.id
                                    }
                                    val topScore = ChallengeCloudStore
                                        .rankBestPlayers(allEntries, ch.id)
                                        .firstOrNull()?.score
                                    ChallengeCard(
                                        challenge = ch,
                                        statusLabel = "LIVE • ${formatChallengeCountdown(ch.endTimeMillis, now)} left",
                                        statusColor = NDCGreen,
                                        attemptsUsed = userAttempts,
                                        topScore = topScore,
                                        canPlay = ch.maxAttempts == 0 || userAttempts < ch.maxAttempts,
                                        onPlay = { onPlayChallenge(ch) },
                                        onViewStandings = { standingsChallenge = ch }
                                    )
                                }
                            }
                            if (upcomingChallenges.isNotEmpty()) {
                                item {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    SectionHeader("UPCOMING", NDCGold)
                                }
                                items(upcomingChallenges, key = { it.id }) { ch ->
                                    ChallengeCard(
                                        challenge = ch,
                                        statusLabel = "STARTS IN ${formatChallengeCountdown(ch.startTimeMillis, now)}",
                                        statusColor = NDCGold,
                                        attemptsUsed = 0,
                                        topScore = null,
                                        canPlay = false,
                                        onPlay = {},
                                        onViewStandings = { standingsChallenge = ch }
                                    )
                                }
                            }
                            if (closedChallenges.isNotEmpty()) {
                                item {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    SectionHeader("COMPLETED & CLOSED", MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                items(closedChallenges, key = { it.id }) { ch ->
                                    val userAttempts = allEntries.count {
                                        it.challengeId == ch.id && it.userId == currentUser?.id
                                    }
                                    val topScore = ChallengeCloudStore
                                        .rankBestPlayers(allEntries, ch.id)
                                        .firstOrNull()?.score
                                    ChallengeCard(
                                        challenge = ch,
                                        statusLabel = if (ch.finalized) "WINNERS AWARDED" else "ENDED",
                                        statusColor = if (ch.finalized) NDCGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                        attemptsUsed = userAttempts,
                                        topScore = topScore,
                                        canPlay = false,
                                        onPlay = {},
                                        onViewStandings = { standingsChallenge = ch }
                                    )
                                }
                            }
                        }
                    }
                }

                1 -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
                                border = BorderStroke(1.dp, NDCGreen.copy(alpha = 0.45f)),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Groups,
                                        contentDescription = null,
                                        tint = NDCGreen,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "NATIONAL REGIONAL CLASH BOARD",
                                            color = NDCOffWhite,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                        Text(
                                            text = "Every challenge you play adds points straight to your Region and Constituency total.",
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 11.5.sp
                                        )
                                    }
                                }
                            }
                        }

                        if (regionStandings.isEmpty()) {
                            item {
                                EmptyChallengesCard(
                                    icon = Icons.Default.Leaderboard,
                                    title = "No Regional Points Yet",
                                    subtitle = "Be the first to play a challenge and put your Region on top of the board!"
                                )
                            }
                        } else {
                            val maxPts = regionStandings.first().totalPoints.coerceAtLeast(1)
                            itemsIndexed(regionStandings) { idx, standing ->
                                val isUserRegion = !currentUser?.region.isNullOrBlank() &&
                                    standing.region.equals(currentUser?.region, ignoreCase = true)
                                RegionStandingCard(
                                    rank = idx + 1,
                                    standing = standing,
                                    fraction = standing.totalPoints.toFloat() / maxPts.toFloat(),
                                    highlight = isUserRegion
                                )
                            }
                        }
                    }
                }

                2 -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (winners.isEmpty()) {
                            item {
                                EmptyChallengesCard(
                                    icon = Icons.Default.WorkspacePremium,
                                    title = "Hall of Fame Awaits",
                                    subtitle = "When admins finalize periodic challenges, official winners, prizes, and badges are celebrated here."
                                )
                            }
                        } else {
                            items(winners, key = { it.id }) { winner ->
                                WinnerHallOfFameCard(winner = winner)
                            }
                        }
                    }
                }
            }
        }
    }

    standingsChallenge?.let { target ->
        val ranked = remember(allEntries, target.id) {
            ChallengeCloudStore.rankBestPlayers(allEntries, target.id)
        }
        AlertDialog(
            onDismissRequest = { standingsChallenge = null },
            containerColor = NDCCharcoal,
            title = {
                Column {
                    Text(target.title, color = NDCOffWhite, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(
                        text = "${ChallengeGameType.displayName(target.gameType)} Standings",
                        color = NDCGold,
                        fontSize = 11.5.sp
                    )
                }
            },
            text = {
                if (ranked.isEmpty()) {
                    Text("No submissions yet. Be the first to play!", color = Color.LightGray, fontSize = 13.sp)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ranked.take(10).forEachIndexed { idx, entry ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(NDCDarkBg, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "#${idx + 1}",
                                        color = when (idx) {
                                            0 -> NDCGold
                                            1 -> Color(0xFF64748B)
                                            2 -> Color(0xFFCD7F32)
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                    Column {
                                        Text(
                                            text = entry.userFullName,
                                            color = NDCOffWhite,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = listOf(entry.region, entry.constituency).filter { it.isNotBlank() }.joinToString(" • "),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 10.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("${entry.score} pts", color = NDCGreen, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                    Text("${entry.timeUsedSeconds}s", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { standingsChallenge = null },
                    colors = ButtonDefaults.buttonColors(containerColor = NDCGreen),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("CLOSE")
                }
            }
        )
    }
}

@Composable
private fun SectionHeader(label: String, color: Color) {
    Text(
        text = label,
        color = color,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
        modifier = Modifier.padding(top = 4.dp)
    )
}

@Composable
private fun ChallengeCard(
    challenge: ChallengeEntity,
    statusLabel: String,
    statusColor: Color,
    attemptsUsed: Int,
    topScore: Int?,
    canPlay: Boolean,
    onPlay: () -> Unit,
    onViewStandings: () -> Unit
) {
    val isTimeline = challenge.gameType == ChallengeGameType.TIMELINE_BUILDER
    val gameAccent = if (isTimeline) NDCGold else NDCGreen

    Card(
        colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("challenge_card_${challenge.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = gameAccent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, gameAccent.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(99.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isTimeline) Icons.Default.Timeline else Icons.Default.Bolt,
                            contentDescription = null,
                            tint = gameAccent,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = ChallengeGameType.shortLabel(challenge.gameType),
                            color = gameAccent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Text(
                    text = statusLabel,
                    color = statusColor,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = challenge.title,
                    color = NDCOffWhite,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                if (challenge.description.isNotBlank()) {
                    Text(
                        text = challenge.description,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Prize & metadata row
            if (challenge.prizeText.isNotBlank() || challenge.sponsorName.isNotBlank()) {
                Surface(
                    color = NDCGold.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, NDCGold.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = NDCGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = buildString {
                                if (challenge.prizeText.isNotBlank()) append("Prize: ${challenge.prizeText}")
                                if (challenge.sponsorName.isNotBlank()) {
                                    if (isNotEmpty()) append(" • ")
                                    append("By ${challenge.sponsorName}")
                                }
                            },
                            color = NDCGold,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Default.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                    Text("${challenge.durationSeconds}s", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                }
                val attemptsText = if (challenge.maxAttempts == 0) {
                    "Attempts: $attemptsUsed / Unlimited"
                } else {
                    "Attempts: $attemptsUsed / ${challenge.maxAttempts}"
                }
                Text(attemptsText, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                if (topScore != null) {
                    Text("Best: $topScore pts", color = NDCGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (canPlay) {
                    Button(
                        onClick = onPlay,
                        colors = ButtonDefaults.buttonColors(containerColor = NDCGreen),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("play_challenge_${challenge.id}")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("PLAY NOW", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                } else if (challenge.isLive() && challenge.maxAttempts > 0 && attemptsUsed >= challenge.maxAttempts) {
                    OutlinedButton(
                        onClick = {},
                        enabled = false,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Text("MAX ATTEMPTS USED", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                OutlinedButton(
                    onClick = onViewStandings,
                    border = BorderStroke(1.dp, NDCGold.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NDCGold),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .let { if (canPlay || (challenge.isLive() && challenge.maxAttempts > 0 && attemptsUsed >= challenge.maxAttempts)) it else it.fillMaxWidth() }
                        .heightIn(min = 48.dp)
                        .testTag("standings_challenge_${challenge.id}")
                ) {
                    Icon(Icons.Default.Leaderboard, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("STANDINGS", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun RegionStandingCard(
    rank: Int,
    standing: RegionStanding,
    fraction: Float,
    highlight: Boolean
) {
    val accent = when (rank) {
        1 -> NDCGold
        2 -> Color(0xFF64748B)
        3 -> Color(0xFFCD7F32)
        else -> NDCGreen
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = if (highlight) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else NDCCharcoal),
        border = BorderStroke(1.dp, if (highlight) NDCGreen else NDCBorder),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("#$rank", color = accent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(standing.region, color = NDCOffWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            if (highlight) {
                                Text("YOURS", color = NDCGreen, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Text(
                            text = "${standing.entryCount} plays" +
                                if (standing.topConstituency.isNotBlank()) " • Lead: ${standing.topConstituency}" else "",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp
                        )
                    }
                }
                Text(
                    text = "${standing.totalPoints} pts",
                    color = accent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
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
                        .fillMaxWidth(fraction.coerceIn(0.05f, 1f))
                        .clip(RoundedCornerShape(99.dp))
                        .background(Brush.horizontalGradient(listOf(NDCGreen, accent)))
                )
            }
        }
    }
}

@Composable
private fun WinnerHallOfFameCard(winner: ChallengeWinner) {
    val rankColor = when (winner.rank) {
        1 -> NDCGold
        2 -> Color(0xFF64748B)
        3 -> Color(0xFFCD7F32)
        else -> NDCGreen
    }
    val dateLabel = remember(winner.awardedAt) {
        SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(winner.awardedAt))
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
        border = BorderStroke(1.dp, rankColor.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(rankColor.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.MilitaryTech,
                    contentDescription = "Rank ${winner.rank}",
                    tint = rankColor,
                    modifier = Modifier.size(28.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "#${winner.rank} ${winner.userFullName}",
                    color = NDCOffWhite,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Text(
                    text = "${winner.challengeTitle} (${ChallengeGameType.shortLabel(winner.gameType)})",
                    color = rankColor,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = listOf(winner.region, winner.constituency, dateLabel).filter { it.isNotBlank() }.joinToString(" • "),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 10.5.sp
                )
                if (winner.prizeText.isNotBlank()) {
                    Text(
                        text = "Award: ${winner.prizeText}",
                        color = NDCGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("${winner.score}", color = NDCGold, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("PTS", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun EmptyChallengesCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
        border = BorderStroke(1.dp, NDCBorder),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = NDCGold.copy(alpha = 0.8f), modifier = Modifier.size(40.dp))
            Text(title, color = NDCOffWhite, fontWeight = FontWeight.Bold, fontSize = 15.sp, textAlign = TextAlign.Center)
            Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, textAlign = TextAlign.Center, lineHeight = 17.sp)
        }
    }
}
