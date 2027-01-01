package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.QuizEntity
import com.example.data.local.SponsorEntity
import com.example.data.local.UserEntity
import com.example.data.remote.ChallengeCloudStore
import com.example.data.remote.ChallengeEntity
import com.example.data.remote.ChallengeGameType
import com.example.data.remote.ChallengeWinner
import com.example.data.remote.MnotifyCloudStore
import com.example.data.remote.MnotifySmsService
import com.example.data.remote.SmsLogItem
import com.example.data.remote.TimelineMilestone
import com.example.data.remote.formatChallengeCountdown
import kotlinx.coroutines.launch
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminChallengeManagerScreen(
    currentAdmin: UserEntity?,
    quizzes: List<QuizEntity>,
    sponsors: List<SponsorEntity>,
    users: List<UserEntity>,
    onAudit: (action: String, target: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val challenges by remember { ChallengeCloudStore.observeChallenges() }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val allEntries by remember { ChallengeCloudStore.observeAllEntries() }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val winners by remember { ChallengeCloudStore.observeWinners() }
        .collectAsStateWithLifecycle(initialValue = emptyList())

    var editingId by remember { mutableStateOf<String?>(null) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var gameType by remember { mutableStateOf(ChallengeGameType.CONSTITUENCY_CLASH) }
    var prizeText by remember { mutableStateOf("") }
    var sponsorName by remember { mutableStateOf("") }
    var isCustomSponsor by remember { mutableStateOf(false) }
    var sponsorDropdownExpanded by remember { mutableStateOf(false) }
    var durationSeconds by remember { mutableStateOf("90") }
    var maxAttempts by remember { mutableStateOf("3") }
    var windowUnit by remember { mutableStateOf("Days") } // "Hours" or "Days"
    var windowValueInput by remember { mutableStateOf("7") }
    var selectedQuizId by remember { mutableStateOf("") }
    var quizDropdownExpanded by remember { mutableStateOf(false) }
    var active by remember { mutableStateOf(true) }

    // Timeline Builder milestone editor state
    var milestones by remember { mutableStateOf<List<TimelineMilestone>>(emptyList()) }
    var newMilestoneTitle by remember { mutableStateOf("") }
    var newMilestoneYear by remember { mutableStateOf("") }
    var newMilestoneHint by remember { mutableStateOf("") }

    var isSaving by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<ChallengeEntity?>(null) }
    var pendingFinalize by remember { mutableStateOf<ChallengeEntity?>(null) }

    fun resetForm() {
        editingId = null
        title = ""
        description = ""
        gameType = ChallengeGameType.CONSTITUENCY_CLASH
        prizeText = ""
        sponsorName = ""
        isCustomSponsor = false
        sponsorDropdownExpanded = false
        durationSeconds = "90"
        maxAttempts = "3"
        windowUnit = "Days"
        windowValueInput = "7"
        selectedQuizId = ""
        active = true
        milestones = emptyList()
        newMilestoneTitle = ""
        newMilestoneYear = ""
        newMilestoneHint = ""
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = NDCSurfaceElevated,
        unfocusedContainerColor = NDCDarkBg,
        focusedTextColor = NDCOffWhite,
        unfocusedTextColor = NDCOffWhite,
        focusedBorderColor = NDCGreen,
        unfocusedBorderColor = NDCBorder
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        Column {
            Text(
                text = "PERIODIC CHALLENGES & AWARDS MANAGER",
                fontWeight = FontWeight.Bold,
                color = NDCGold,
                fontSize = 14.sp,
                letterSpacing = 0.6.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Schedule Constituency Clash or Timeline Builder events, track live entries, publish Top 3 winners to the Hall of Fame, and congratulate winners via mNotify SMS.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.5.sp,
                lineHeight = 16.sp
            )
        }

        // Quick Stats Strip
        val now = System.currentTimeMillis()
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BannerStatTile("Total", challenges.size.toString(), NDCOffWhite, Modifier.weight(1f))
            BannerStatTile("Live", challenges.count { it.isLive(now) }.toString(), NDCGreen, Modifier.weight(1f))
            BannerStatTile("Entries", allEntries.size.toString(), NDCGold, Modifier.weight(1f))
            BannerStatTile("Awarded", winners.size.toString(), Color(0xFF38BDF8), Modifier.weight(1f))
        }

        // Create / Edit Form
        Card(
            colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
            border = BorderStroke(1.dp, if (editingId != null) NDCGold else NDCBorder),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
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
                    Text(
                        text = if (editingId != null) "EDIT CHALLENGE" else "SCHEDULE NEW CHALLENGE",
                        color = if (editingId != null) NDCGold else NDCOffWhite,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    if (editingId != null) {
                        TextButton(onClick = { resetForm() }) {
                            Text("Cancel Edit", color = Color.LightGray, fontSize = 12.sp)
                        }
                    }
                }

                // Game Type Selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val types = listOf(
                        ChallengeGameType.CONSTITUENCY_CLASH to Icons.Default.Bolt,
                        ChallengeGameType.TIMELINE_BUILDER to Icons.Default.Timeline
                    )
                    types.forEach { (type, icon) ->
                        val selected = gameType == type
                        FilterChip(
                            selected = selected,
                            onClick = { gameType = type },
                            label = {
                                Text(
                                    ChallengeGameType.displayName(type),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = if (type == ChallengeGameType.TIMELINE_BUILDER) NDCGold.copy(alpha = 0.25f) else NDCGreen.copy(alpha = 0.25f),
                                selectedLabelColor = NDCOffWhite,
                                containerColor = NDCDarkBg,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(160) },
                    label = { Text("Challenge Title *") },
                    placeholder = { Text("e.g. Weekend Regional Clash Cup") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("admin_challenge_title_input"),
                    colors = fieldColors
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(1500) },
                    label = { Text("Rules / Description") },
                    minLines = 2,
                    maxLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = fieldColors
                )

                OutlinedTextField(
                    value = prizeText,
                    onValueChange = { prizeText = it.take(200) },
                    label = { Text("Prize / Award") },
                    placeholder = { Text("GH₵500 + Badge") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = fieldColors
                )

                // Registered Sponsor Picker (plus None or Custom)
                val sponsorDisplayLabel = when {
                    isCustomSponsor -> "Custom Sponsor"
                    sponsorName.isBlank() -> "No Sponsor"
                    else -> sponsorName
                }
                ExposedDropdownMenuBox(
                    expanded = sponsorDropdownExpanded,
                    onExpandedChange = { sponsorDropdownExpanded = !sponsorDropdownExpanded }
                ) {
                    OutlinedTextField(
                        value = sponsorDisplayLabel,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Sponsor (Pick Registered Sponsor)") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = sponsorDropdownExpanded) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor()
                            .testTag("admin_challenge_sponsor_dropdown"),
                        colors = fieldColors
                    )
                    ExposedDropdownMenu(
                        expanded = sponsorDropdownExpanded,
                        onDismissRequest = { sponsorDropdownExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("No Sponsor") },
                            onClick = {
                                isCustomSponsor = false
                                sponsorName = ""
                                sponsorDropdownExpanded = false
                            }
                        )
                        sponsors.forEach { sp ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        sp.name,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                onClick = {
                                    isCustomSponsor = false
                                    sponsorName = sp.name
                                    sponsorDropdownExpanded = false
                                }
                            )
                        }
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Custom Sponsor (type manually)…") },
                            onClick = {
                                isCustomSponsor = true
                                if (sponsors.any { it.name.equals(sponsorName, ignoreCase = true) }) {
                                    sponsorName = ""
                                }
                                sponsorDropdownExpanded = false
                            }
                        )
                    }
                }
                if (isCustomSponsor) {
                    OutlinedTextField(
                        value = sponsorName,
                        onValueChange = { sponsorName = it.take(160) },
                        label = { Text("Custom Sponsor Name") },
                        placeholder = { Text("Enter sponsor name") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_challenge_custom_sponsor_input"),
                        colors = fieldColors
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = durationSeconds,
                        onValueChange = { if (it.length <= 3 && it.all(Char::isDigit)) durationSeconds = it },
                        label = { Text("Timer (sec)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                        colors = fieldColors
                    )
                    OutlinedTextField(
                        value = maxAttempts,
                        onValueChange = { if (it.length <= 2 && it.all(Char::isDigit)) maxAttempts = it },
                        label = { Text("Max Tries (0=∞)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                        colors = fieldColors
                    )
                }

                // Active Window (Hours or Days + presets + custom input)
                val parsedWindowVal = (windowValueInput.toIntOrNull() ?: 1).let {
                    if (windowUnit == "Hours") it.coerceIn(1, 720) else it.coerceIn(1, 90)
                }
                val windowUnitLabel = if (windowUnit == "Hours") {
                    if (parsedWindowVal == 1) "hour" else "hours"
                } else {
                    if (parsedWindowVal == 1) "day" else "days"
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Challenge Window (Starts Now)",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "$parsedWindowVal $windowUnitLabel",
                            color = NDCGold,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf("Hours", "Days").forEach { unit ->
                            val selected = windowUnit == unit
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    if (windowUnit != unit) {
                                        windowUnit = unit
                                        windowValueInput = if (unit == "Hours") "6" else "7"
                                    }
                                },
                                label = { Text(unit, fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NDCGreen.copy(alpha = 0.28f),
                                    selectedLabelColor = NDCOffWhite,
                                    containerColor = NDCDarkBg,
                                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("admin_challenge_unit_${unit.lowercase()}")
                            )
                        }
                        OutlinedTextField(
                            value = windowValueInput,
                            onValueChange = { raw ->
                                if (raw.length <= 3 && raw.all(Char::isDigit)) {
                                    windowValueInput = raw
                                }
                            },
                            label = { Text(windowUnit) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_challenge_window_value_input"),
                            colors = fieldColors
                        )
                    }

                    val presets = if (windowUnit == "Hours") listOf(1, 2, 4, 6, 12, 24, 48) else listOf(1, 3, 7, 14, 30)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        presets.forEach { preset ->
                            val suffix = if (windowUnit == "Hours") "h" else "d"
                            FilterChip(
                                selected = parsedWindowVal == preset,
                                onClick = { windowValueInput = preset.toString() },
                                label = { Text("$preset$suffix", fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("admin_challenge_preset_${preset}$suffix")
                            )
                        }
                    }
                }

                // Game-specific settings
                if (gameType == ChallengeGameType.CONSTITUENCY_CLASH) {
                    val selectedQuizName = quizzes.find { it.id == selectedQuizId }?.title ?: "All Quizzes (Mixed Pool)"
                    ExposedDropdownMenuBox(
                        expanded = quizDropdownExpanded,
                        onExpandedChange = { quizDropdownExpanded = !quizDropdownExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedQuizName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Question Pool") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = quizDropdownExpanded) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().menuAnchor(),
                            colors = fieldColors
                        )
                        ExposedDropdownMenu(
                            expanded = quizDropdownExpanded,
                            onDismissRequest = { quizDropdownExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("All Quizzes (Mixed Pool)") },
                                onClick = { selectedQuizId = ""; quizDropdownExpanded = false }
                            )
                            quizzes.forEach { q ->
                                DropdownMenuItem(
                                    text = { Text(q.title) },
                                    onClick = { selectedQuizId = q.id; quizDropdownExpanded = false }
                                )
                            }
                        }
                    }
                } else {
                    // Timeline Builder Milestones Editor
                    Surface(
                        color = NDCDarkBg,
                        border = BorderStroke(1.dp, NDCGold.copy(alpha = 0.4f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "TIMELINE MILESTONES (ORDER: OLDEST → NEWEST)",
                                    color = NDCGold,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                AssistChip(
                                    onClick = {
                                        milestones = listOf(
                                            TimelineMilestone(title = "First Party Founding Congress", yearLabel = "1992", orderIndex = 0, hint = "Early democratic transition milestone"),
                                            TimelineMilestone(title = "First National Election Victory", yearLabel = "1992", orderIndex = 1, hint = "Fourth Republic kickoff"),
                                            TimelineMilestone(title = "Key Infrastructure Expansion Era", yearLabel = "2009–2016", orderIndex = 2, hint = "Schools, roads & health expansion"),
                                            TimelineMilestone(title = "National Digital Reset Agenda", yearLabel = "2024+", orderIndex = 3, hint = "Modernizing youth & governance")
                                        )
                                    },
                                    label = { Text("Sample", fontSize = 10.5.sp) },
                                    leadingIcon = { Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp), tint = NDCGold) }
                                )
                            }

                            milestones.forEachIndexed { idx, m ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(NDCCharcoal, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${idx + 1}.", color = NDCGold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(m.title, color = NDCOffWhite, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        if (m.yearLabel.isNotBlank()) {
                                            Text(m.yearLabel, color = NDCGreen, fontSize = 10.5.sp)
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            if (idx > 0) {
                                                val copy = milestones.toMutableList()
                                                val tmp = copy[idx - 1]; copy[idx - 1] = copy[idx]; copy[idx] = tmp
                                                milestones = copy
                                            }
                                        },
                                        enabled = idx > 0
                                    ) {
                                        Icon(Icons.Default.ArrowUpward, contentDescription = "Move up", tint = if (idx > 0) NDCGold else Color.Gray, modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(
                                        onClick = {
                                            if (idx < milestones.lastIndex) {
                                                val copy = milestones.toMutableList()
                                                val tmp = copy[idx + 1]; copy[idx + 1] = copy[idx]; copy[idx] = tmp
                                                milestones = copy
                                            }
                                        },
                                        enabled = idx < milestones.lastIndex
                                    ) {
                                        Icon(Icons.Default.ArrowDownward, contentDescription = "Move down", tint = if (idx < milestones.lastIndex) NDCGold else Color.Gray, modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(onClick = { milestones = milestones.filterIndexed { i, _ -> i != idx } }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Remove", tint = NDCRed, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = newMilestoneTitle,
                                onValueChange = { newMilestoneTitle = it.take(200) },
                                label = { Text("Event / Milestone Title") },
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                                colors = fieldColors
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = newMilestoneYear,
                                    onValueChange = { newMilestoneYear = it.take(40) },
                                    label = { Text("Year / Era") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(0.45f),
                                    colors = fieldColors
                                )
                                OutlinedTextField(
                                    value = newMilestoneHint,
                                    onValueChange = { newMilestoneHint = it.take(240) },
                                    label = { Text("Short Hint (optional)") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(0.55f),
                                    colors = fieldColors
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    val cleanTitle = newMilestoneTitle.trim()
                                    if (cleanTitle.isEmpty()) {
                                        Toast.makeText(context, "Enter a milestone title first.", Toast.LENGTH_SHORT).show()
                                        return@OutlinedButton
                                    }
                                    if (milestones.size >= 12) {
                                        Toast.makeText(context, "Maximum 12 milestones per challenge.", Toast.LENGTH_SHORT).show()
                                        return@OutlinedButton
                                    }
                                    milestones = milestones + TimelineMilestone(
                                        id = "m_${UUID.randomUUID().toString().take(8)}",
                                        title = cleanTitle,
                                        yearLabel = newMilestoneYear.trim(),
                                        orderIndex = milestones.size,
                                        hint = newMilestoneHint.trim()
                                    )
                                    newMilestoneTitle = ""
                                    newMilestoneYear = ""
                                    newMilestoneHint = ""
                                },
                                border = BorderStroke(1.dp, NDCGold),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = NDCGold),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("ADD MILESTONE (${milestones.size}/12)", fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Visible / Active Immediately", color = NDCOffWhite, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Switch(
                        checked = active,
                        onCheckedChange = { active = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = NDCGreen)
                    )
                }

                Button(
                    onClick = {
                        val cleanTitle = title.trim()
                        if (cleanTitle.isEmpty()) {
                            Toast.makeText(context, "Challenge title is required.", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        if (gameType == ChallengeGameType.TIMELINE_BUILDER && milestones.size < 3) {
                            Toast.makeText(context, "Add at least 3 milestones for a Timeline Builder challenge.", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        val dur = (durationSeconds.toIntOrNull() ?: 90).coerceIn(15, 600)
                        val tries = (maxAttempts.toIntOrNull() ?: 3).coerceIn(0, 100)
                        val startMs = System.currentTimeMillis()
                        val amount = (windowValueInput.toIntOrNull() ?: 1).let {
                            if (windowUnit == "Hours") it.coerceIn(1, 720) else it.coerceIn(1, 90)
                        }
                        val endMs = if (windowUnit == "Hours") {
                            startMs + amount.toLong() * 60L * 60L * 1000L
                        } else {
                            startMs + amount.toLong() * 24L * 60L * 60L * 1000L
                        }
                        val target = ChallengeEntity(
                            id = editingId ?: "chg_${UUID.randomUUID().toString().replace("-", "").take(12)}",
                            title = cleanTitle,
                            description = description.trim(),
                            gameType = gameType,
                            prizeText = prizeText.trim(),
                            sponsorName = sponsorName.trim(),
                            startTimeMillis = startMs,
                            endTimeMillis = endMs,
                            durationSeconds = dur,
                            maxAttempts = tries,
                            quizId = if (gameType == ChallengeGameType.CONSTITUENCY_CLASH) selectedQuizId else "",
                            timelineItems = if (gameType == ChallengeGameType.TIMELINE_BUILDER) {
                                milestones.mapIndexed { i, m -> m.copy(orderIndex = i) }
                            } else emptyList(),
                            active = active,
                            finalized = false,
                            createdBy = currentAdmin?.id ?: "admin",
                            createdAt = startMs
                        )
                        isSaving = true
                        scope.launch {
                            val res = ChallengeCloudStore.saveChallenge(target)
                            isSaving = false
                            res.fold(
                                onSuccess = {
                                    onAudit("CHALLENGE_SAVE", "Saved ${ChallengeGameType.displayName(target.gameType)}: ${target.title}")
                                    Toast.makeText(context, "Challenge published!", Toast.LENGTH_SHORT).show()
                                    resetForm()
                                },
                                onFailure = { err ->
                                    Toast.makeText(context, err.message ?: "Failed to save challenge.", Toast.LENGTH_LONG).show()
                                }
                            )
                        }
                    },
                    enabled = !isSaving,
                    colors = ButtonDefaults.buttonColors(containerColor = NDCGreen),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_save_challenge_button")
                ) {
                    Text(
                        if (isSaving) "SAVING…" else if (editingId != null) "UPDATE CHALLENGE" else "PUBLISH CHALLENGE",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Existing Challenges List
        Text("SCHEDULED & PAST CHALLENGES", color = NDCGold, fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 0.8.sp)

        if (challenges.isEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
                border = BorderStroke(1.dp, NDCBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "No challenges scheduled yet. Create your first Constituency Clash or Timeline Builder above.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(18.dp)
                )
            }
        } else {
            challenges.forEach { ch ->
                val entriesForCh = allEntries.filter { it.challengeId == ch.id }
                val bestRanked = ChallengeCloudStore.rankBestPlayers(allEntries, ch.id)
                Card(
                    colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
                    border = BorderStroke(1.dp, if (ch.finalized) NDCGold.copy(alpha = 0.5f) else NDCBorder),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ch.title, color = NDCOffWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(
                                    "${ChallengeGameType.displayName(ch.gameType)} • ${entriesForCh.size} plays • ${if (ch.finalized) "Finalized" else formatChallengeCountdown(ch.endTimeMillis)}",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 11.sp
                                )
                            }
                            Row {
                                IconButton(onClick = {
                                    scope.launch {
                                        val res = ChallengeCloudStore.saveChallenge(ch.copy(active = !ch.active))
                                        if (res.isSuccess) Toast.makeText(context, if (!ch.active) "Set Live" else "Hidden", Toast.LENGTH_SHORT).show()
                                    }
                                }) {
                                    Icon(
                                        if (ch.active) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                        contentDescription = "Toggle visibility",
                                        tint = if (ch.active) NDCGreen else Color.Gray
                                    )
                                }
                                IconButton(onClick = {
                                    editingId = ch.id
                                    title = ch.title
                                    description = ch.description
                                    gameType = ch.gameType
                                    prizeText = ch.prizeText
                                    sponsorName = ch.sponsorName
                                    sponsorDropdownExpanded = false
                                    isCustomSponsor = ch.sponsorName.isNotBlank() &&
                                        sponsors.none { it.name.equals(ch.sponsorName, ignoreCase = true) }
                                    durationSeconds = ch.durationSeconds.toString()
                                    maxAttempts = ch.maxAttempts.toString()
                                    val durationMs = (ch.endTimeMillis - ch.startTimeMillis).coerceAtLeast(3_600_000L)
                                    val dayMs = 86_400_000L
                                    val hourMs = 3_600_000L
                                    if (durationMs >= dayMs && durationMs % dayMs == 0L) {
                                        windowUnit = "Days"
                                        windowValueInput = (durationMs / dayMs).coerceIn(1L, 90L).toString()
                                    } else {
                                        windowUnit = "Hours"
                                        windowValueInput = ((durationMs + hourMs - 1L) / hourMs).coerceIn(1L, 720L).toString()
                                    }
                                    selectedQuizId = ch.quizId
                                    active = ch.active
                                    milestones = ch.timelineItems
                                }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit challenge", tint = NDCGold)
                                }
                                IconButton(onClick = { pendingDelete = ch }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete challenge", tint = NDCRed)
                                }
                            }
                        }

                        if (bestRanked.isNotEmpty() && !ch.finalized) {
                            Button(
                                onClick = { pendingFinalize = ch },
                                colors = ButtonDefaults.buttonColors(containerColor = NDCGold),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = com.example.ui.theme.LocalAppExtraColors.current.onGold, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("FINALIZE & AWARD TOP ${minOf(3, bestRanked.size)} WINNERS", color = com.example.ui.theme.LocalAppExtraColors.current.onGold, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                            }
                        }

                        // Awarded winners for this challenge with optional mNotify SMS alert
                        val chWinners = winners.filter { it.challengeId == ch.id }.sortedBy { it.rank }
                        if (chWinners.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                chWinners.forEach { w ->
                                    val userPhone = users.find { it.id == w.userId }?.phoneNumber.orEmpty()
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(NDCDarkBg, RoundedCornerShape(10.dp))
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("#${w.rank} ${w.userFullName} (${w.score} pts)", color = NDCGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            Text(w.prizeText, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.5.sp)
                                        }
                                        if (userPhone.isNotBlank() && MnotifySmsService.isConfigured()) {
                                            OutlinedButton(
                                                onClick = {
                                                    scope.launch {
                                                        val msg = "Congratulations ${w.userFullName}! You placed #${w.rank} in ${w.challengeTitle} (${w.score} pts) and won: ${w.prizeText}."
                                                        val sendRes = MnotifySmsService.sendQuickSms(listOf(userPhone), msg)
                                                        MnotifyCloudStore.saveSmsLog(
                                                            SmsLogItem(
                                                                id = "sms_${UUID.randomUUID().toString().take(12)}",
                                                                recipientCount = 1,
                                                                recipientsPreview = MnotifySmsService.maskPhone(userPhone),
                                                                senderId = MnotifySmsService.defaultSenderId(),
                                                                messageType = "SINGLE",
                                                                messagePreview = msg.take(280),
                                                                status = if (sendRes.isSuccess) "SENT" else "FAILED",
                                                                providerMessage = sendRes.fold({ it.message }, { it.message ?: "Error" }).take(280),
                                                                sentByUid = currentAdmin?.id ?: "admin",
                                                                sentByName = currentAdmin?.fullName ?: "Admin",
                                                                scheduledAt = "",
                                                                timestamp = System.currentTimeMillis()
                                                            )
                                                        )
                                                        Toast.makeText(
                                                            context,
                                                            sendRes.fold({ "Winner SMS sent!" }, { it.message ?: "SMS failed" }),
                                                            Toast.LENGTH_LONG
                                                        ).show()
                                                    }
                                                },
                                                border = BorderStroke(1.dp, NDCGreen),
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = NDCGreen),
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Icon(Icons.Default.Sms, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("SMS", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = NDCCharcoal,
            title = { Text("Delete Challenge?", color = NDCRed, fontWeight = FontWeight.Bold) },
            text = { Text("Remove '${target.title}'? Past Hall of Fame awards stay intact.", color = Color.LightGray) },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDelete = null
                        scope.launch {
                            val res = ChallengeCloudStore.deleteChallenge(target.id)
                            if (res.isSuccess) {
                                onAudit("CHALLENGE_DELETE", "Deleted challenge: ${target.title}")
                                Toast.makeText(context, "Challenge deleted.", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, res.exceptionOrNull()?.message ?: "Delete failed.", Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NDCRed),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("DELETE") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("CANCEL", color = Color.LightGray)
                }
            }
        )
    }

    pendingFinalize?.let { target ->
        val top3 = ChallengeCloudStore.rankBestPlayers(allEntries, target.id).take(3)
        AlertDialog(
            onDismissRequest = { pendingFinalize = null },
            containerColor = NDCCharcoal,
            title = { Text("Finalize & Award Winners?", color = NDCGold, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("This closes '${target.title}' and publishes these winners to the Hall of Fame:", color = Color.LightGray, fontSize = 12.5.sp)
                    top3.forEachIndexed { i, e ->
                        Text("#${i + 1} ${e.userFullName} — ${e.score} pts (${e.region})", color = NDCOffWhite, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingFinalize = null
                        scope.launch {
                            val res = ChallengeCloudStore.finalizeChallengeAndAwardWinners(
                                challenge = target,
                                topEntries = top3,
                                announcedByName = currentAdmin?.fullName ?: "Admin"
                            )
                            res.fold(
                                onSuccess = {
                                    onAudit("CHALLENGE_FINALIZE", "Finalized winners for ${target.title}")
                                    Toast.makeText(context, "Winners published to Hall of Fame!", Toast.LENGTH_LONG).show()
                                },
                                onFailure = { err ->
                                    Toast.makeText(context, err.message ?: "Failed to finalize.", Toast.LENGTH_LONG).show()
                                }
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NDCGreen),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("AWARD WINNERS") }
            },
            dismissButton = {
                TextButton(onClick = { pendingFinalize = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("CANCEL", color = Color.LightGray)
                }
            }
        )
    }
}
