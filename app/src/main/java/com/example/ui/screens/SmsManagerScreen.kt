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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.VerifiedUser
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
import com.example.data.local.UserEntity
import com.example.data.remote.MnotifyBalance
import com.example.data.remote.MnotifyCloudStore
import com.example.data.remote.MnotifySmsService
import com.example.data.remote.SmsLogItem
import com.example.data.remote.SmsTemplateItem
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@Composable
fun AdminSmsManagerScreen(
    currentAdmin: UserEntity?,
    users: List<UserEntity>,
    regionsList: List<String>
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isConfigured = remember { MnotifySmsService.isConfigured() }
    val defaultSender = remember { MnotifySmsService.defaultSenderId() }

    val smsLogs by remember { MnotifyCloudStore.observeSmsLogs() }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val templates by remember { MnotifyCloudStore.observeTemplates() }
        .collectAsStateWithLifecycle(initialValue = emptyList())

    // Balance state
    var balanceState by remember { mutableStateOf<MnotifyBalance?>(null) }
    var balanceError by remember { mutableStateOf<String?>(null) }
    var isCheckingBalance by remember { mutableStateOf(false) }

    // Composer state
    var targetMode by remember { mutableStateOf("Single") } // Single, All, Region
    var singlePhone by remember { mutableStateOf("") }
    var selectedRegion by remember { mutableStateOf(regionsList.firstOrNull() ?: "Greater Accra") }
    var regionMenuExpanded by remember { mutableStateOf(false) }
    var senderId by remember { mutableStateOf(defaultSender) }
    var messageBody by remember { mutableStateOf("") }
    var scheduleEnabled by remember { mutableStateOf(false) }
    var scheduleDate by remember { mutableStateOf("") }
    var isSendingSms by remember { mutableStateOf(false) }
    var sendFeedback by remember { mutableStateOf<String?>(null) }
    var sendIsError by remember { mutableStateOf(false) }
    var confirmBulkSend by remember { mutableStateOf(false) }

    // OTP Test state
    var otpPhone by remember { mutableStateOf("") }
    var otpCodeInput by remember { mutableStateOf("") }
    var otpSent by remember { mutableStateOf(false) }
    var otpCooldownSec by remember { mutableStateOf(0) }
    var otpStatus by remember { mutableStateOf<String?>(null) }
    var otpIsError by remember { mutableStateOf(false) }
    var isOtpBusy by remember { mutableStateOf(false) }

    // Template form state
    var templateName by remember { mutableStateOf("") }
    var templateCategory by remember { mutableStateOf("NOTICE") }
    var templateBody by remember { mutableStateOf("") }
    var isSavingTemplate by remember { mutableStateOf(false) }

    LaunchedEffect(otpCooldownSec) {
        if (otpCooldownSec > 0) {
            delay(1000L)
            otpCooldownSec -= 1
        }
    }

    val targetRecipients = remember(targetMode, singlePhone, selectedRegion, users) {
        when (targetMode) {
            "Single" -> listOfNotNull(MnotifySmsService.normalizePhoneNumber(singlePhone))
            "All" -> users
                .filter { it.status == "Active" && it.phoneNumber.isNotBlank() }
                .mapNotNull { MnotifySmsService.normalizePhoneNumber(it.phoneNumber) }
                .distinct()
            "Region" -> users
                .filter { it.status == "Active" && it.region.equals(selectedRegion, ignoreCase = true) && it.phoneNumber.isNotBlank() }
                .mapNotNull { MnotifySmsService.normalizePhoneNumber(it.phoneNumber) }
                .distinct()
            else -> emptyList()
        }
    }

    val smsSegments = remember(messageBody) { MnotifySmsService.calculateSmsSegments(messageBody) }

    fun dispatchSms() {
        if (targetRecipients.isEmpty()) {
            sendIsError = true
            sendFeedback = "No valid recipient phone numbers found."
            return
        }
        if (messageBody.isBlank()) {
            sendIsError = true
            sendFeedback = "SMS message cannot be empty."
            return
        }
        isSendingSms = true
        sendFeedback = null
        scope.launch {
            val sched = if (scheduleEnabled) scheduleDate.trim().ifBlank { null } else null
            val res = MnotifySmsService.sendQuickSms(
                recipients = targetRecipients,
                message = messageBody,
                senderId = senderId,
                scheduleDate = sched
            )
            res.fold(
                onSuccess = { out ->
                    sendIsError = false
                    sendFeedback = "Submitted to ${out.recipientCount} recipient(s): ${out.message}"
                    val log = SmsLogItem(
                        id = UUID.randomUUID().toString(),
                        recipientCount = out.recipientCount,
                        recipientsPreview = if (targetMode == "Single") {
                            MnotifySmsService.maskPhone(targetRecipients.first())
                        } else {
                            "${targetMode}: ${out.recipientCount} users"
                        },
                        senderId = senderId.trim().take(11).ifBlank { defaultSender },
                        messageType = if (targetMode == "Single") "SINGLE" else "BROADCAST",
                        messagePreview = messageBody.trim().take(180),
                        status = "SENT",
                        providerMessage = out.message,
                        sentByUid = currentAdmin?.id ?: "",
                        sentByName = currentAdmin?.fullName ?: "Admin",
                        scheduledAt = sched.orEmpty(),
                        timestamp = System.currentTimeMillis()
                    )
                    MnotifyCloudStore.saveSmsLog(log)
                    messageBody = ""
                    scheduleDate = ""
                    scheduleEnabled = false
                },
                onFailure = { err ->
                    sendIsError = true
                    sendFeedback = err.message ?: "Failed to send SMS."
                    val log = SmsLogItem(
                        id = UUID.randomUUID().toString(),
                        recipientCount = targetRecipients.size,
                        recipientsPreview = if (targetMode == "Single") {
                            MnotifySmsService.maskPhone(targetRecipients.first())
                        } else {
                            "${targetMode}: ${targetRecipients.size} users"
                        },
                        senderId = senderId.trim().take(11).ifBlank { defaultSender },
                        messageType = if (targetMode == "Single") "SINGLE" else "BROADCAST",
                        messagePreview = messageBody.trim().take(180),
                        status = "FAILED",
                        providerMessage = err.message?.take(250) ?: "Failed",
                        sentByUid = currentAdmin?.id ?: "",
                        sentByName = currentAdmin?.fullName ?: "Admin",
                        scheduledAt = sched.orEmpty(),
                        timestamp = System.currentTimeMillis()
                    )
                    MnotifyCloudStore.saveSmsLog(log)
                }
            )
            isSendingSms = false
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth().testTag("admin_sms_manager"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        Column {
            Text(
                text = "mNOTIFY SMS & OTP MANAGEMENT",
                fontWeight = FontWeight.Bold,
                color = NDCGold,
                fontSize = 14.sp,
                letterSpacing = 0.6.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Send single, regional, or bulk SMS alerts, test 6-digit OTP verification, manage reusable templates, and review delivery logs.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.5.sp,
                lineHeight = 16.sp
            )
        }

        // Gateway Status & Credit Balance Card
        Card(
            colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
            border = BorderStroke(1.dp, if (isConfigured) NDCGreen.copy(alpha = 0.55f) else NDCGold.copy(alpha = 0.55f)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = if (isConfigured) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = if (isConfigured) NDCGreen else NDCGold,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = if (isConfigured) "mNotify Gateway Ready" else "mNotify API Key Not Configured",
                                color = NDCOffWhite,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Text(
                                text = "Sender ID: $defaultSender • API v2.0",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.sp
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            isCheckingBalance = true
                            balanceError = null
                            scope.launch {
                                val res = MnotifySmsService.checkBalance()
                                res.fold(
                                    onSuccess = { balanceState = it },
                                    onFailure = { balanceError = it.message ?: "Unable to fetch balance." }
                                )
                                isCheckingBalance = false
                            }
                        },
                        enabled = !isCheckingBalance,
                        border = BorderStroke(1.dp, NDCGold.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NDCGold),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("sms_check_balance_button")
                    ) {
                        if (isCheckingBalance) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = NDCGold)
                        } else {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Balance", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (!isConfigured) {
                    Surface(
                        color = NDCGold.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Add MNOTIFY_API_KEY (and optional MNOTIFY_SENDER_ID) in the AI Studio Secrets panel, then rebuild. For public Play Store releases, route mNotify through a secure backend proxy (e.g. Cloud Functions) so keys are never inside the APK.",
                            color = NDCGold,
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                balanceState?.let { bal ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BannerStatTile("SMS Balance", bal.balance, NDCGreen, Modifier.weight(1f))
                        BannerStatTile("Bonus Credits", bal.bonus, NDCGold, Modifier.weight(1f))
                    }
                }

                balanceError?.let {
                    Text(it, color = NDCRed, fontSize = 11.5.sp)
                }
            }
        }

        // Compose & Broadcast SMS Card
        Card(
            colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
            border = BorderStroke(1.dp, NDCBorder),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Sms, contentDescription = null, tint = NDCGreen, modifier = Modifier.size(18.dp))
                    Text("COMPOSE & SEND SMS", color = NDCOffWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }

                // Target Mode Chips
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Single", "All", "Region").forEach { mode ->
                        val label = when (mode) {
                            "Single" -> "Single Phone"
                            "All" -> "All Active Users"
                            else -> "By Region"
                        }
                        FilterChip(
                            selected = targetMode == mode,
                            onClick = { targetMode = mode },
                            label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NDCGreen.copy(alpha = 0.25f),
                                selectedLabelColor = NDCGreen
                            )
                        )
                    }
                }

                when (targetMode) {
                    "Single" -> {
                        OutlinedTextField(
                            value = singlePhone,
                            onValueChange = { singlePhone = it },
                            label = { Text("Recipient Phone Number") },
                            placeholder = { Text("0241234567 or +233241234567") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("sms_single_phone_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = NDCSurfaceElevated,
                                unfocusedContainerColor = NDCDarkBg,
                                focusedTextColor = NDCOffWhite,
                                unfocusedTextColor = NDCOffWhite,
                                focusedBorderColor = NDCGreen,
                                unfocusedBorderColor = NDCBorder
                            )
                        )
                    }
                    "Region" -> {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { regionMenuExpanded = true },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                border = BorderStroke(1.dp, NDCBorder),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Region: $selectedRegion (${targetRecipients.size} phones)", color = NDCOffWhite, fontSize = 12.sp)
                            }
                            DropdownMenu(
                                expanded = regionMenuExpanded,
                                onDismissRequest = { regionMenuExpanded = false }
                            ) {
                                regionsList.forEach { reg ->
                                    DropdownMenuItem(
                                        text = { Text(reg) },
                                        onClick = {
                                            selectedRegion = reg
                                            regionMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                    "All" -> {
                        Surface(
                            color = NDCDarkBg,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, NDCBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Targeting ${targetRecipients.size} active user phone number(s) from the directory.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.5.sp,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = senderId,
                    onValueChange = { senderId = it.take(11) },
                    label = { Text("Sender ID (max 11 chars)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("sms_sender_id_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = NDCSurfaceElevated,
                        unfocusedContainerColor = NDCDarkBg,
                        focusedTextColor = NDCOffWhite,
                        unfocusedTextColor = NDCOffWhite,
                        focusedBorderColor = NDCGreen,
                        unfocusedBorderColor = NDCBorder
                    )
                )

                OutlinedTextField(
                    value = messageBody,
                    onValueChange = { messageBody = it.take(918) },
                    label = { Text("Message Body") },
                    placeholder = { Text("Type your SMS announcement...") },
                    minLines = 3,
                    maxLines = 5,
                    supportingText = {
                        Text(
                            "${messageBody.length} chars • $smsSegments SMS segment(s) per recipient",
                            color = if (smsSegments > 1) NDCGold else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 10.5.sp
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("sms_message_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = NDCSurfaceElevated,
                        unfocusedContainerColor = NDCDarkBg,
                        focusedTextColor = NDCOffWhite,
                        unfocusedTextColor = NDCOffWhite,
                        focusedBorderColor = NDCGreen,
                        unfocusedBorderColor = NDCBorder
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Schedule, contentDescription = null, tint = NDCGold, modifier = Modifier.size(16.dp))
                        Text("Schedule Delivery", color = NDCOffWhite, fontSize = 12.sp)
                    }
                    Switch(
                        checked = scheduleEnabled,
                        onCheckedChange = { scheduleEnabled = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = NDCGreen)
                    )
                }

                if (scheduleEnabled) {
                    OutlinedTextField(
                        value = scheduleDate,
                        onValueChange = { scheduleDate = it },
                        label = { Text("Schedule Date & Time") },
                        placeholder = { Text("YYYY-MM-DD HH:mm") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = NDCSurfaceElevated,
                            unfocusedContainerColor = NDCDarkBg,
                            focusedTextColor = NDCOffWhite,
                            unfocusedTextColor = NDCOffWhite,
                            focusedBorderColor = NDCGreen,
                            unfocusedBorderColor = NDCBorder
                        )
                    )
                }

                sendFeedback?.let { msg ->
                    Surface(
                        color = if (sendIsError) NDCRed.copy(alpha = 0.16f) else NDCGreen.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, if (sendIsError) NDCRed.copy(alpha = 0.5f) else NDCGreen.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = msg,
                            color = if (sendIsError) NDCRed else NDCGreen,
                            fontSize = 11.5.sp,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Button(
                    onClick = {
                        if (targetMode != "Single" && targetRecipients.size > 1) {
                            confirmBulkSend = true
                        } else {
                            dispatchSms()
                        }
                    },
                    enabled = !isSendingSms,
                    colors = ButtonDefaults.buttonColors(containerColor = NDCGreen),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("sms_send_button")
                ) {
                    if (isSendingSms) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sending...", color = Color.White, fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Default.Send, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (targetMode == "Single") "SEND SMS" else "SEND TO ${targetRecipients.size} RECIPIENTS",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // OTP Test & Verification Card
        Card(
            colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
            border = BorderStroke(1.dp, NDCGold.copy(alpha = 0.45f)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = NDCGold, modifier = Modifier.size(18.dp))
                    Text("mNOTIFY OTP TEST & VERIFICATION", color = NDCGold, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                Text(
                    text = "Sends a cryptographically random 6-digit OTP (5-min expiry, 60s resend cooldown, max 5 tries).",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp
                )
                OutlinedTextField(
                    value = otpPhone,
                    onValueChange = { otpPhone = it },
                    label = { Text("Test Phone Number") },
                    placeholder = { Text("0241234567") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("otp_test_phone_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = NDCSurfaceElevated,
                        unfocusedContainerColor = NDCDarkBg,
                        focusedTextColor = NDCOffWhite,
                        unfocusedTextColor = NDCOffWhite,
                        focusedBorderColor = NDCGold,
                        unfocusedBorderColor = NDCBorder
                    )
                )
                Button(
                    onClick = {
                        isOtpBusy = true
                        otpStatus = null
                        scope.launch {
                            val res = MnotifySmsService.sendOtp(otpPhone, senderId = senderId)
                            res.fold(
                                onSuccess = { info ->
                                    otpSent = true
                                    otpCooldownSec = 60
                                    otpIsError = false
                                    otpStatus = "OTP sent to ${MnotifySmsService.maskPhone(info.normalizedPhone)}."
                                    MnotifyCloudStore.saveSmsLog(
                                        SmsLogItem(
                                            id = UUID.randomUUID().toString(),
                                            recipientCount = 1,
                                            recipientsPreview = MnotifySmsService.maskPhone(info.normalizedPhone),
                                            senderId = senderId.trim().take(11).ifBlank { defaultSender },
                                            messageType = "OTP",
                                            messagePreview = "6-digit OTP verification code sent",
                                            status = "SENT",
                                            providerMessage = info.providerMessage,
                                            sentByUid = currentAdmin?.id ?: "",
                                            sentByName = currentAdmin?.fullName ?: "Admin"
                                        )
                                    )
                                },
                                onFailure = { err ->
                                    otpIsError = true
                                    otpStatus = err.message ?: "Failed to send OTP."
                                }
                            )
                            isOtpBusy = false
                        }
                    },
                    enabled = !isOtpBusy && otpCooldownSec == 0,
                    colors = ButtonDefaults.buttonColors(containerColor = NDCGold),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("otp_send_test_button")
                ) {
                    Text(
                        text = if (otpCooldownSec > 0) "RESEND OTP IN ${otpCooldownSec}S" else "SEND TEST OTP",
                        color = com.example.ui.theme.LocalAppExtraColors.current.onGold,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (otpSent) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = otpCodeInput,
                            onValueChange = { otpCodeInput = it.filter(Char::isDigit).take(6) },
                            label = { Text("6-Digit Code") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = NDCGold) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).testTag("otp_verify_code_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = NDCSurfaceElevated,
                                unfocusedContainerColor = NDCDarkBg,
                                focusedTextColor = NDCOffWhite,
                                unfocusedTextColor = NDCOffWhite,
                                focusedBorderColor = NDCGreen,
                                unfocusedBorderColor = NDCBorder
                            )
                        )
                        Button(
                            onClick = {
                                val check = MnotifySmsService.verifyOtp(otpPhone, otpCodeInput)
                                check.fold(
                                    onSuccess = {
                                        otpIsError = false
                                        otpStatus = "OTP verified successfully!"
                                        otpSent = false
                                        otpCodeInput = ""
                                    },
                                    onFailure = { err ->
                                        otpIsError = true
                                        otpStatus = err.message ?: "Verification failed."
                                    }
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NDCGreen),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("otp_verify_button")
                        ) {
                            Text("VERIFY", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                otpStatus?.let { msg ->
                    Text(msg, color = if (otpIsError) NDCRed else NDCGreen, fontSize = 11.5.sp)
                }
            }
        }

        // Reusable SMS Templates
        Card(
            colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
            border = BorderStroke(1.dp, NDCBorder),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("SMS TEMPLATES (${templates.size})", color = NDCOffWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("NOTICE", "QUIZ", "REMINDER", "OTP").forEach { cat ->
                        FilterChip(
                            selected = templateCategory == cat,
                            onClick = { templateCategory = cat },
                            label = { Text(cat, fontSize = 10.sp) }
                        )
                    }
                }
                OutlinedTextField(
                    value = templateName,
                    onValueChange = { templateName = it.take(120) },
                    label = { Text("Template Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = NDCSurfaceElevated,
                        unfocusedContainerColor = NDCDarkBg,
                        focusedTextColor = NDCOffWhite,
                        unfocusedTextColor = NDCOffWhite,
                        focusedBorderColor = NDCGreen,
                        unfocusedBorderColor = NDCBorder
                    )
                )
                OutlinedTextField(
                    value = templateBody,
                    onValueChange = { templateBody = it.take(918) },
                    label = { Text("Template Message") },
                    placeholder = { Text("Use {CODE} placeholder for OTP templates") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = NDCSurfaceElevated,
                        unfocusedContainerColor = NDCDarkBg,
                        focusedTextColor = NDCOffWhite,
                        unfocusedTextColor = NDCOffWhite,
                        focusedBorderColor = NDCGreen,
                        unfocusedBorderColor = NDCBorder
                    )
                )
                Button(
                    onClick = {
                        if (templateName.isBlank() || templateBody.isBlank()) {
                            Toast.makeText(context, "Template name and message are required.", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        isSavingTemplate = true
                        scope.launch {
                            val res = MnotifyCloudStore.saveTemplate(
                                SmsTemplateItem(
                                    id = "tpl_${UUID.randomUUID()}",
                                    name = templateName.trim(),
                                    category = templateCategory,
                                    body = templateBody.trim()
                                )
                            )
                            res.fold(
                                onSuccess = {
                                    templateName = ""
                                    templateBody = ""
                                    Toast.makeText(context, "Template saved to Firestore!", Toast.LENGTH_SHORT).show()
                                },
                                onFailure = { Toast.makeText(context, it.message ?: "Save failed", Toast.LENGTH_SHORT).show() }
                            )
                            isSavingTemplate = false
                        }
                    },
                    enabled = !isSavingTemplate,
                    colors = ButtonDefaults.buttonColors(containerColor = NDCGreen),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text("SAVE TEMPLATE", color = Color.White, fontWeight = FontWeight.Bold)
                }

                templates.forEach { tpl ->
                    Surface(
                        color = NDCDarkBg,
                        border = BorderStroke(1.dp, NDCBorder.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${tpl.name} • ${tpl.category}", color = NDCGold, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                                Text(tpl.body, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = { messageBody = tpl.body }) {
                                    Text("Use", color = NDCGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                IconButton(
                                    onClick = {
                                        scope.launch { MnotifyCloudStore.deleteTemplate(tpl.id) }
                                    }
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete template", tint = NDCRed, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Delivery Log History
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Default.History, contentDescription = null, tint = NDCGold, modifier = Modifier.size(16.dp))
            Text("SMS DELIVERY LOGS (${smsLogs.size})", color = NDCOffWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
        if (smsLogs.isEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                    Text("No SMS or OTP logs yet.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                }
            }
        } else {
            val fmt = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }
            smsLogs.forEach { log ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
                    border = BorderStroke(1.dp, if (log.status == "SENT") NDCGreen.copy(alpha = 0.35f) else NDCRed.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${log.messageType} • ${log.recipientsPreview}",
                                color = NDCGold,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp
                            )
                            Text(
                                text = log.status,
                                color = if (log.status == "SENT") NDCGreen else NDCRed,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                        }
                        Text(log.messagePreview, color = NDCOffWhite, fontSize = 11.5.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = "${fmt.format(Date(log.timestamp))} • By ${log.sentByName} • ${log.providerMessage}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    if (confirmBulkSend) {
        AlertDialog(
            onDismissRequest = { confirmBulkSend = false },
            containerColor = NDCCharcoal,
            title = { Text("Confirm Bulk SMS", color = NDCOffWhite, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Send this $smsSegments-segment SMS to ${targetRecipients.size} recipient(s) via mNotify?",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmBulkSend = false
                        dispatchSms()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NDCGreen)
                ) {
                    Text("Send Now", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmBulkSend = false }) {
                    Text("Cancel", color = Color.LightGray)
                }
            }
        )
    }
}
