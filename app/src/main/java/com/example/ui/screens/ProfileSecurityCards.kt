package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Policy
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.remote.MnotifySmsService
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ProfileOtpVerificationCard(
    initialPhone: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isConfigured = remember { MnotifySmsService.isConfigured() }

    var phoneInput by remember(initialPhone) { mutableStateOf(initialPhone) }
    var otpCode by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }
    var codeSent by remember { mutableStateOf(false) }
    var isVerified by remember { mutableStateOf(false) }
    var cooldownSeconds by remember { mutableIntStateOf(0) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    LaunchedEffect(cooldownSeconds) {
        if (cooldownSeconds > 0) {
            delay(1_000L)
            cooldownSeconds--
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
        border = BorderStroke(1.dp, if (isVerified) NDCGreen else NDCGold.copy(alpha = 0.4f)),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (isVerified) Icons.Default.VerifiedUser else Icons.Default.Sms,
                    contentDescription = null,
                    tint = if (isVerified) NDCGreen else NDCGold,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = if (isVerified) "Phone Verified (mNotify OTP)" else "Verify Phone with OTP",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (isConfigured) {
                    "Confirm your mobile number with a 6-digit SMS code sent via mNotify."
                } else {
                    "SMS OTP gateway is awaiting configuration (MNOTIFY_API_KEY in AI Studio Secrets)."
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp
            )

            if (!isVerified) {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = phoneInput,
                    onValueChange = { phoneInput = it },
                    label = { Text("Phone Number (e.g. 0241234567)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_otp_phone_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        focusedBorderColor = NDCGold,
                        unfocusedBorderColor = NDCBorder,
                        focusedLabelColor = NDCGold,
                        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        scope.launch {
                            isSending = true
                            statusMessage = null
                            isError = false
                            val result = MnotifySmsService.sendOtp(phoneInput)
                            isSending = false
                            result.fold(
                                onSuccess = { challenge ->
                                    codeSent = true
                                    cooldownSeconds = ((challenge.resendAvailableAtMillis - System.currentTimeMillis()) / 1000L)
                                        .toInt()
                                        .coerceIn(1, 60)
                                    statusMessage = "6-digit code sent to ${MnotifySmsService.maskPhone(challenge.normalizedPhone)}. Expires in 5 minutes."
                                    Toast.makeText(context, "OTP sent via mNotify", Toast.LENGTH_SHORT).show()
                                },
                                onFailure = { err ->
                                    isError = true
                                    statusMessage = err.message ?: "Failed to send OTP."
                                }
                            )
                        }
                    },
                    enabled = !isSending && cooldownSeconds == 0 && phoneInput.isNotBlank() && isConfigured,
                    colors = ButtonDefaults.buttonColors(containerColor = NDCGreen),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("profile_send_otp_button")
                ) {
                    if (isSending) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sending OTP…", fontWeight = FontWeight.Bold)
                    } else {
                        Text(
                            text = when {
                                cooldownSeconds > 0 -> "Resend OTP in ${cooldownSeconds}s"
                                codeSent -> "Resend OTP Code"
                                else -> "Send OTP Code"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (codeSent) {
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = otpCode,
                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) otpCode = it },
                        label = { Text("6-digit Verification Code") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_otp_code_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            focusedBorderColor = NDCGreen,
                            unfocusedBorderColor = NDCBorder,
                            focusedLabelColor = NDCGreen,
                            unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            val res = MnotifySmsService.verifyOtp(phoneInput, otpCode)
                            res.fold(
                                onSuccess = {
                                    isVerified = true
                                    isError = false
                                    statusMessage = "Phone number verified successfully."
                                    Toast.makeText(context, "Phone verified!", Toast.LENGTH_SHORT).show()
                                },
                                onFailure = { err ->
                                    isError = true
                                    statusMessage = err.message ?: "Invalid code."
                                }
                            )
                        },
                        enabled = otpCode.length == 6,
                        colors = ButtonDefaults.buttonColors(containerColor = NDCGold),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("profile_verify_otp_button")
                    ) {
                        Text("VERIFY CODE", color = com.example.ui.theme.LocalAppExtraColors.current.onGold, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = NDCGreen,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = MnotifySmsService.maskPhone(phoneInput),
                        color = NDCGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (statusMessage != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = statusMessage!!,
                    color = if (isError) NDCRed else NDCGreen,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
fun ProfileAccountActionsSection(
    isDeletingAccount: Boolean,
    onConfirmDeleteAccount: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedButton(
            onClick = { showPrivacyDialog = true },
            border = BorderStroke(1.dp, NDCBorder),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("privacy_policy_button")
        ) {
            Icon(Icons.Default.Policy, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Privacy Policy & Data Usage", fontWeight = FontWeight.SemiBold)
        }

        OutlinedButton(
            onClick = { showDeleteConfirm = true },
            enabled = !isDeletingAccount,
            border = BorderStroke(1.dp, NDCRed),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = NDCRed),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("delete_account_button")
        ) {
            if (isDeletingAccount) {
                CircularProgressIndicator(
                    color = NDCRed,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Deleting Account…", fontWeight = FontWeight.Bold)
            } else {
                Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("DELETE MY ACCOUNT", fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            containerColor = NDCCharcoal,
            title = {
                Text("Privacy Policy & Data Summary", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "1. Data We Collect",
                        color = NDCGold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Text(
                        "We store your name, email address, optional phone number, region, constituency, quiz attempts, and leaderboard scores to run quizzes and display rankings.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                    Text(
                        "2. Cloud Sync & Authentication",
                        color = NDCGold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Text(
                        "Google Sign-In and account data are securely handled with Firebase Authentication and Cloud Firestore with per-user access controls.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                    Text(
                        "3. SMS & OTP Messaging (mNotify)",
                        color = NDCGold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Text(
                        "When you request a verification code or an administrator sends an approved announcement, your phone number is transmitted over HTTPS to mNotify solely to deliver that SMS. OTP codes are never stored in plaintext.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                    Text(
                        "4. Your Control & Account Deletion",
                        color = NDCGold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Text(
                        "You may delete your account at any time using 'DELETE MY ACCOUNT' on this screen. Deletion removes your profile from Cloud Firestore, your authentication record, and cached local profile data.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showPrivacyDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = NDCGreen),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("CLOSE")
                }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = NDCCharcoal,
            title = {
                Text("Delete Account Permanently?", color = NDCRed, fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    "This permanently removes your profile from the cloud, signs you out, and clears your local account data. This action cannot be undone.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onConfirmDeleteAccount()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NDCRed),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("confirm_delete_account_button")
                ) {
                    Text("DELETE PERMANENTLY", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteConfirm = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("CANCEL", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }
}
