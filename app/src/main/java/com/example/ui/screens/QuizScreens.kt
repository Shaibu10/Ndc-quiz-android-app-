package com.example.ui.screens

import android.app.Activity
import android.net.Uri
import android.view.WindowManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil.compose.AsyncImage
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.example.auth.GoogleSignInButton
import com.example.auth.attemptAutoSignIn
import com.example.auth.signOutFromGoogle
import com.example.data.local.*
import com.example.ui.util.exportAuditLogsToPdf
import com.example.ui.util.exportLeaderboardToPdf
import com.example.ui.util.exportUsersToPdf
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.QuizViewModel
import com.example.util.NetworkUtils
import androidx.credentials.CredentialManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// NDC Brand Colors (aligned with obsidian-emerald Theme.kt)
val NDCGreen = Color(0xFF008F3C)          // Vibrant NDC Emerald
val NDCRed = Color(0xFFE02D37)            // Bold NDC Crimson
val NDCOffWhite = Color(0xFFF8FAFC)
val NDCCharcoal = Color(0xFF111B2E)       // Elevated slate card surface
val NDCSurfaceElevated = Color(0xFF192740)// Elevated input / chip surface
val NDCDarkBg = Color(0xFF070D19)         // Deep obsidian navy background
val NDCGold = Color(0xFFF5C518)           // Victory gold accent
val NDCBorder = Color(0xFF283A5A)         // Crisp subtle slate border

fun Modifier.atmosphericBackdrop(): Modifier = this.drawBehind {
    drawRect(color = NDCDarkBg)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(NDCGreen.copy(alpha = 0.22f), Color.Transparent),
            center = Offset(size.width * 0.12f, size.height * 0.08f),
            radius = size.maxDimension * 0.58f
        )
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(NDCGold.copy(alpha = 0.10f), Color.Transparent),
            center = Offset(size.width * 0.92f, size.height * 0.88f),
            radius = size.maxDimension * 0.50f
        )
    )
}

@Composable
fun NDCLogo(modifier: Modifier = Modifier, size: Int = 80) {
    Surface(
        modifier = modifier.size(size.dp),
        shape = CircleShape,
        color = Color(0xFFFBFBFB),
        shadowElevation = 10.dp,
        border = BorderStroke(2.5.dp, Brush.linearGradient(listOf(NDCGold, NDCGreen, NDCRed)))
    ) {
        androidx.compose.foundation.Image(
            painter = androidx.compose.ui.res.painterResource(id = com.example.R.drawable.ndc_ghana_quiz_icon),
            contentDescription = "NDC Quiz App Logo",
            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .padding((size * 0.06f).dp)
                .clip(CircleShape)
        )
    }
}

// 1. SPLASH SCREEN
@Composable
fun SplashScreen(
    authViewModel: AuthViewModel,
    onSplashFinished: () -> Unit
) {
    val user by authViewModel.currentUser.collectAsStateWithLifecycle()
    val onboardingCompleted by authViewModel.onboardingCompleted.collectAsStateWithLifecycle()
    val isCheckingAuth by authViewModel.isCheckingAuth.collectAsStateWithLifecycle()

    LaunchedEffect(isCheckingAuth) {
        if (!isCheckingAuth) {
            delay(500) // Small buffer
            onSplashFinished()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .atmosphericBackdrop(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 32.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(148.dp)
                    .background(NDCGreen.copy(alpha = 0.14f), CircleShape)
                    .border(1.dp, NDCGold.copy(alpha = 0.35f), CircleShape)
            ) {
                NDCLogo(size = 118)
            }
            Spacer(modifier = Modifier.height(28.dp))
            Text(
                text = "NDC QUIZ APP",
                style = MaterialTheme.typography.headlineLarge,
                color = NDCOffWhite,
                letterSpacing = 2.sp
            )
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                color = NDCGreen.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, NDCGreen.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    text = "Unity • Stability • Development",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF9BF0B8),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
            Spacer(modifier = Modifier.height(48.dp))
            LinearProgressIndicator(
                color = NDCGold,
                trackColor = Color.White.copy(alpha = 0.12f),
                modifier = Modifier
                    .width(140.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
            )
        }
    }
}

// 2. ONBOARDING SCREEN
@Composable
fun OnboardingScreen(
    authViewModel: AuthViewModel,
    onOnboardingFinished: () -> Unit
) {
    var step by remember { mutableStateOf(1) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .atmosphericBackdrop()
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "NDC Quiz App",
                    style = MaterialTheme.typography.titleMedium,
                    color = NDCGold
                )
                TextButton(onClick = {
                    authViewModel.completeOnboarding()
                    onOnboardingFinished()
                }) {
                    Text("SKIP", color = Color(0xFFCBD5E1), fontWeight = FontWeight.SemiBold)
                }
            }

            AnimatedContent(
                targetState = step,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "OnboardingStep"
            ) { currentStep ->
                Surface(
                    color = NDCCharcoal.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 36.dp)
                    ) {
                        when (currentStep) {
                            1 -> {
                                NDCLogo(size = 104)
                                Spacer(modifier = Modifier.height(24.dp))
                                Text(
                                    "Welcome, Comrade!",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = NDCOffWhite,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    "Join the NDC Quiz App league. Test your knowledge of Ghana's progressive party history and democratic milestones.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Color(0xFF94A3B8),
                                    textAlign = TextAlign.Center
                                )
                            }
                            2 -> {
                                Box(
                                    modifier = Modifier
                                        .size(100.dp)
                                        .background(NDCGold.copy(alpha = 0.14f), CircleShape)
                                        .border(1.5.dp, NDCGold.copy(alpha = 0.45f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.School, contentDescription = "How quizzes work", tint = NDCGold, modifier = Modifier.size(50.dp))
                                }
                                Spacer(modifier = Modifier.height(24.dp))
                                Text(
                                    "Focused Quiz Arena",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = NDCOffWhite,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    "Pick a category, unlock private quizzes with an access code, and beat the countdown timer with built-in fair-play checks.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Color(0xFF94A3B8),
                                    textAlign = TextAlign.Center
                                )
                            }
                            3 -> {
                                Box(
                                    modifier = Modifier
                                        .size(100.dp)
                                        .background(NDCGreen.copy(alpha = 0.16f), CircleShape)
                                        .border(1.5.dp, NDCGreen.copy(alpha = 0.5f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.EmojiEvents, contentDescription = "Leaderboard and prizes", tint = NDCGreen, modifier = Modifier.size(50.dp))
                                }
                                Spacer(modifier = Modifier.height(24.dp))
                                Text(
                                    "Climb the Leaderboard",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = NDCOffWhite,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    "Earn points, represent your region and constituency, and compete for top honors and sponsored prizes.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Color(0xFF94A3B8),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 24.dp)
                ) {
                    repeat(3) { index ->
                        val active = step == index + 1
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .size(width = if (active) 28.dp else 8.dp, height = 8.dp)
                                .clip(CircleShape)
                                .background(if (active) NDCGold else Color.White.copy(alpha = 0.2f))
                        )
                    }
                }

                Button(
                    onClick = {
                        if (step < 3) {
                            step++
                        } else {
                            authViewModel.completeOnboarding()
                            onOnboardingFinished()
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NDCGreen),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("onboarding_next_button")
                ) {
                    Text(
                        text = if (step == 3) "GET STARTED" else "NEXT",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        letterSpacing = 1.sp
                    )
                }
            }
        }
    }
}

// 3. LOGIN SCREEN
@Composable
fun LoginScreen(
    authViewModel: AuthViewModel,
    onLoginSuccess: (UserEntity) -> Unit,
    onNavigateToRegister: () -> Unit
) {
    var emailOrPhone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var rememberMe by remember { mutableStateOf(false) }
    var showForgotPasswordDialog by remember { mutableStateOf(false) }
    var resetEmail by remember { mutableStateOf("") }
    var isSendingReset by remember { mutableStateOf(false) }
    var resetFeedback by remember { mutableStateOf<String?>(null) }
    var resetIsError by remember { mutableStateOf(false) }

    val isLoading by authViewModel.isLoading.collectAsStateWithLifecycle()
    val authError by authViewModel.authError.collectAsStateWithLifecycle()
    val authStatus by authViewModel.authStatus.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Note: Returning Firebase Auth sessions are restored automatically in AuthViewModel.init.
    // Avoiding a concurrent silent Credential Manager request here prevents bottom-sheet locks
    // and silent cancellations when the user taps "Sign in with Google".

    Box(
        modifier = Modifier
            .fillMaxSize()
            .atmosphericBackdrop()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 480.dp)
                .align(Alignment.Center)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            NDCLogo(size = 94)
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "NDC QUIZ APP",
                style = MaterialTheme.typography.headlineLarge,
                color = NDCOffWhite,
                letterSpacing = 1.5.sp
            )
            Text(
                text = "Sign in to continue to the quiz arena",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF94A3B8),
                modifier = Modifier.padding(top = 6.dp)
            )

            Spacer(modifier = Modifier.height(28.dp))

            // Elevated glass inputs card
            Card(
                colors = CardDefaults.cardColors(containerColor = NDCCharcoal.copy(alpha = 0.94f)),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                shape = RoundedCornerShape(22.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {

                    OutlinedTextField(
                        value = emailOrPhone,
                        onValueChange = { emailOrPhone = it },
                        label = { Text("Email or Phone Number") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = NDCGold) },
                        modifier = Modifier.fillMaxWidth().testTag("username_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = NDCSurfaceElevated,
                            unfocusedContainerColor = NDCDarkBg.copy(alpha = 0.7f),
                            focusedTextColor = NDCOffWhite,
                            unfocusedTextColor = NDCOffWhite,
                            focusedBorderColor = NDCGreen,
                            unfocusedBorderColor = NDCBorder,
                            focusedLabelColor = NDCGold,
                            unfocusedLabelColor = Color(0xFF94A3B8)
                        )
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = NDCGold) },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                    tint = Color(0xFF94A3B8)
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("password_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = NDCSurfaceElevated,
                            unfocusedContainerColor = NDCDarkBg.copy(alpha = 0.7f),
                            focusedTextColor = NDCOffWhite,
                            unfocusedTextColor = NDCOffWhite,
                            focusedBorderColor = NDCGreen,
                            unfocusedBorderColor = NDCBorder,
                            focusedLabelColor = NDCGold,
                            unfocusedLabelColor = Color(0xFF94A3B8)
                        )
                    )

                    authError?.let {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            color = NDCRed.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, NDCRed.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().testTag("login_error_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ErrorOutline,
                                    contentDescription = "Error",
                                    tint = Color(0xFFFCA5A5),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                androidx.compose.foundation.text.selection.SelectionContainer {
                                    Text(
                                        text = it,
                                        color = Color(0xFFFECACA),
                                        fontSize = 12.5.sp,
                                        lineHeight = 17.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = rememberMe,
                                onCheckedChange = { rememberMe = it },
                                colors = CheckboxDefaults.colors(checkedColor = NDCGreen, uncheckedColor = Color.White)
                            )
                            Text("Remember Me", color = Color.White, fontSize = 14.sp)
                        }
                        TextButton(
                            onClick = {
                                resetEmail = if (emailOrPhone.contains("@")) emailOrPhone.trim() else ""
                                resetFeedback = null
                                resetIsError = false
                                showForgotPasswordDialog = true
                            },
                            modifier = Modifier.testTag("forgot_password_button")
                        ) {
                            Text(
                                text = "Forgot Password?",
                                color = NDCGold,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    if (isLoading) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(
                                color = NDCGold,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = authStatus ?: "Signing in…",
                                color = NDCGold,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.testTag("login_status_text")
                            )
                        }
                    } else {
                        Button(
                            onClick = {
                                if (emailOrPhone.isEmpty() || password.isEmpty()) {
                                    Toast.makeText(context, "Credentials cannot be empty", Toast.LENGTH_SHORT).show()
                                } else {
                                    authViewModel.login(emailOrPhone, password, rememberMe) { user ->
                                        onLoginSuccess(user)
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NDCGreen),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("login_button")
                        ) {
                            Text("LOG IN", color = Color.White, fontWeight = FontWeight.Bold)
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HorizontalDivider(modifier = Modifier.weight(1f), color = Color.White.copy(alpha = 0.2f))
                            Text(
                                text = "  OR  ",
                                color = Color.LightGray,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                            HorizontalDivider(modifier = Modifier.weight(1f), color = Color.White.copy(alpha = 0.2f))
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        GoogleSignInButton(
                            onAuthSuccess = { firebaseUser ->
                                authViewModel.onGoogleAuthenticated(firebaseUser) { user ->
                                    onLoginSuccess(user)
                                }
                            },
                            onAuthError = { errorMsg ->
                                authViewModel.setAuthStatus(null)
                                authViewModel.setAuthError(errorMsg)
                                Toast.makeText(context, errorMsg, Toast.LENGTH_LONG).show()
                            },
                            onAuthCancelled = { reason ->
                                authViewModel.setAuthStatus(null)
                                if (!reason.isNullOrBlank()) {
                                    authViewModel.setAuthError(reason)
                                    Toast.makeText(context, reason, Toast.LENGTH_LONG).show()
                                }
                            },
                            onStatusChange = { status ->
                                authViewModel.setAuthStatus(status)
                            },
                            onBeforeSignIn = {
                                authViewModel.setAuthError(null)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            contentColor = Color.White
                        )

                        authStatus?.let { statusMsg ->
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = statusMsg,
                                color = NDCGold,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("google_signin_status_text")
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            TextButton(onClick = onNavigateToRegister) {
                Text("Don't have an account? Register Here", color = NDCGold, fontWeight = FontWeight.SemiBold)
            }
        }
    }

    if (showForgotPasswordDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!isSendingReset) {
                    showForgotPasswordDialog = false
                }
            },
            containerColor = NDCCharcoal,
            title = {
                Text(
                    text = "Reset Password",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Enter your email address to request a password reset link. If you sign in with Google, use Sign in with Google instead. For phone or locally created accounts, ask a Super Admin to set a temporary password in the Admin Portal.",
                        color = Color.LightGray,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                    TextField(
                        value = resetEmail,
                        onValueChange = {
                            resetEmail = it
                            resetFeedback = null
                        },
                        label = { Text("Registered Email") },
                        singleLine = true,
                        enabled = !isSendingReset,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("forgot_password_email_input"),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = NDCDarkBg,
                            unfocusedContainerColor = NDCDarkBg,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        )
                    )
                    resetFeedback?.let { message ->
                        Surface(
                            color = if (resetIsError) NDCRed.copy(alpha = 0.18f) else NDCGreen.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = message,
                                color = if (resetIsError) Color(0xFFFFB4AB) else Color(0xFF9EE6B8),
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        isSendingReset = true
                        resetFeedback = null
                        authViewModel.sendPasswordResetEmail(resetEmail) { result ->
                            isSendingReset = false
                            result.fold(
                                onSuccess = { msg ->
                                    resetIsError = false
                                    resetFeedback = msg
                                },
                                onFailure = { err ->
                                    resetIsError = true
                                    resetFeedback = err.message ?: "Unable to send password reset email."
                                }
                            )
                        }
                    },
                    enabled = !isSendingReset,
                    colors = ButtonDefaults.buttonColors(containerColor = NDCGreen),
                    modifier = Modifier.testTag("send_reset_link_button")
                ) {
                    if (isSendingReset) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("SEND RESET LINK", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showForgotPasswordDialog = false },
                    enabled = !isSendingReset
                ) {
                    Text("CLOSE", color = Color.LightGray)
                }
            }
        )
    }
}

// 4. REGISTRATION SCREEN
@Composable
fun RegisterScreen(
    authViewModel: AuthViewModel,
    onRegisterSuccess: (UserEntity) -> Unit,
    onNavigateToLogin: () -> Unit
) {
    val fullName by authViewModel.regFullName.collectAsStateWithLifecycle()
    val email by authViewModel.regEmail.collectAsStateWithLifecycle()
    val phone by authViewModel.regPhone.collectAsStateWithLifecycle()
    val region by authViewModel.regRegion.collectAsStateWithLifecycle()
    val constituency by authViewModel.regConstituency.collectAsStateWithLifecycle()
    val password by authViewModel.regPassword.collectAsStateWithLifecycle()

    val regionsList = authViewModel.regionsList
    var dropdownExpanded by remember { mutableStateOf(false) }

    val isLoading by authViewModel.isLoading.collectAsStateWithLifecycle()
    val authError by authViewModel.authError.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .atmosphericBackdrop()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        NDCLogo(size = 82)
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                "Create Your Account",
                style = MaterialTheme.typography.headlineMedium,
                color = NDCOffWhite
            )
            Text(
                "Join NDC Quiz App today",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF94A3B8),
                modifier = Modifier.padding(top = 4.dp)
            )

            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                color = NDCGold.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, NDCGold.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().widthIn(max = 480.dp)
            ) {
                Text(
                    text = "Manual registration creates a local standard User account. For cloud sync or Admin access, use Sign in with Google on the Login screen.",
                    color = Color(0xFFFDE68A),
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Card(
                colors = CardDefaults.cardColors(containerColor = NDCCharcoal.copy(alpha = 0.94f)),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth().widthIn(max = 480.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    TextField(
                        value = fullName,
                        onValueChange = { authViewModel.regFullName.value = it },
                        label = { Text("Full Name") },
                        leadingIcon = { Icon(Icons.Default.Badge, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth().testTag("reg_name"),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = NDCCharcoal, unfocusedContainerColor = NDCCharcoal,
                            focusedTextColor = Color.White, unfocusedTextColor = Color.White
                        )
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    TextField(
                        value = email,
                        onValueChange = { authViewModel.regEmail.value = it },
                        label = { Text("Email Address") },
                        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth().testTag("reg_email"),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = NDCCharcoal, unfocusedContainerColor = NDCCharcoal,
                            focusedTextColor = Color.White, unfocusedTextColor = Color.White
                        )
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    TextField(
                        value = phone,
                        onValueChange = { authViewModel.regPhone.value = it },
                        label = { Text("Phone Number") },
                        leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth().testTag("reg_phone"),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = NDCCharcoal, unfocusedContainerColor = NDCCharcoal,
                            focusedTextColor = Color.White, unfocusedTextColor = Color.White
                        )
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Region Selector Dropdown
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { dropdownExpanded = true },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            modifier = Modifier.fillMaxWidth().height(56.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(region.ifEmpty { "Select Region" }, color = Color.White)
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                            }
                        }
                        DropdownMenu(
                            expanded = dropdownExpanded,
                            onDismissRequest = { dropdownExpanded = false },
                            modifier = Modifier.background(NDCCharcoal).fillMaxWidth(0.8f)
                        ) {
                            regionsList.forEach { r ->
                                DropdownMenuItem(
                                    text = { Text(r, color = Color.White) },
                                    onClick = {
                                        authViewModel.regRegion.value = r
                                        dropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    TextField(
                        value = constituency,
                        onValueChange = { authViewModel.regConstituency.value = it },
                        label = { Text("Constituency") },
                        leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth().testTag("reg_constituency"),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = NDCCharcoal, unfocusedContainerColor = NDCCharcoal,
                            focusedTextColor = Color.White, unfocusedTextColor = Color.White
                        )
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    TextField(
                        value = password,
                        onValueChange = { authViewModel.regPassword.value = it },
                        label = { Text("Hashed Security Code / Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth().testTag("reg_password"),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = NDCCharcoal, unfocusedContainerColor = NDCCharcoal,
                            focusedTextColor = Color.White, unfocusedTextColor = Color.White
                        )
                    )

                    authError?.let {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(it, color = Color.Red, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    if (isLoading) {
                        CircularProgressIndicator(
                            color = NDCGold,
                            modifier = Modifier.align(Alignment.CenterHorizontally).size(28.dp)
                        )
                    } else {
                        Button(
                            onClick = {
                                authViewModel.register(onRegisterSuccess)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NDCGreen),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("register_submit_button")
                        ) {
                            Text("CREATE SECURE ID", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            TextButton(onClick = onNavigateToLogin) {
                Text("Already registered? Login", color = NDCGold, fontWeight = FontWeight.SemiBold)
            }
        }
}

// 5. HOME SCREEN
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    authViewModel: AuthViewModel,
    quizViewModel: QuizViewModel,
    navController: NavController,
    onNavigateToQuiz: (QuizEntity) -> Unit
) {
    val currentUser by authViewModel.currentUser.collectAsStateWithLifecycle()
    val categories by quizViewModel.categories.collectAsStateWithLifecycle()
    val quizzes by quizViewModel.quizzes.collectAsStateWithLifecycle()
    val announcements by quizViewModel.announcements.collectAsStateWithLifecycle()
    val sponsors by quizViewModel.sponsors.collectAsStateWithLifecycle()
    val searchQuery by quizViewModel.searchQuery.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf("Quizzes") }
    var expanded by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    val context = LocalContext.current
    val isConnected by remember(context) { NetworkUtils.observeIsConnected(context) }
        .collectAsStateWithLifecycle(initialValue = NetworkUtils.isConnected(context))
    val syncError by quizViewModel.syncError.collectAsStateWithLifecycle()

    Scaffold(
        bottomBar = {
            Column(
                modifier = Modifier
                    .background(NDCCharcoal)
                    .navigationBarsPadding()
            ) {
                HorizontalDivider(color = NDCBorder.copy(alpha = 0.6f), thickness = 1.dp)
                NavigationBar(
                    containerColor = NDCCharcoal,
                    tonalElevation = 0.dp
                ) {
                    val navColors = NavigationBarItemDefaults.colors(
                        selectedIconColor = NDCGold,
                        selectedTextColor = NDCOffWhite,
                        indicatorColor = NDCGreen.copy(alpha = 0.24f),
                        unselectedIconColor = Color(0xFF8DA0BC),
                        unselectedTextColor = Color(0xFF8DA0BC)
                    )
                    NavigationBarItem(
                        selected = activeTab == "Quizzes",
                        onClick = { activeTab = "Quizzes" },
                        icon = { Icon(Icons.Default.Quiz, contentDescription = "Quizzes") },
                        label = { Text("Quizzes", fontWeight = if (activeTab == "Quizzes") FontWeight.SemiBold else FontWeight.Normal) },
                        colors = navColors
                    )
                    NavigationBarItem(
                        selected = activeTab == "Leaderboard",
                        onClick = {
                            activeTab = "Leaderboard"
                            navController.navigate("leaderboard")
                        },
                        icon = { Icon(Icons.Default.Leaderboard, contentDescription = "Leaders") },
                        label = { Text("Leaders", fontWeight = if (activeTab == "Leaderboard") FontWeight.SemiBold else FontWeight.Normal) },
                        colors = navColors
                    )
                    if (currentUser?.role == "Admin" || currentUser?.role == "Super Admin") {
                        NavigationBarItem(
                            selected = activeTab == "Admin",
                            onClick = {
                                activeTab = "Admin"
                                navController.navigate("admin_dashboard")
                            },
                            icon = { Icon(Icons.Default.AdminPanelSettings, contentDescription = "Admin") },
                            label = { Text("Admin", fontWeight = if (activeTab == "Admin") FontWeight.SemiBold else FontWeight.Normal) },
                            colors = navColors
                        )
                    }
                    NavigationBarItem(
                        selected = activeTab == "Profile",
                        onClick = {
                            activeTab = "Profile"
                            navController.navigate("profile")
                        },
                        icon = { Icon(Icons.Default.Person, contentDescription = "Profile") },
                        label = { Text("Profile", fontWeight = if (activeTab == "Profile") FontWeight.SemiBold else FontWeight.Normal) },
                        colors = navColors
                    )
                }
            }
        },
        containerColor = NDCDarkBg
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .atmosphericBackdrop()
        ) {
            // Header
            Surface(
                color = NDCCharcoal.copy(alpha = 0.92f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            NDCLogo(size = 46)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "NDC QUIZ APP",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NDCGold,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.4.sp
                                )
                                Text(
                                    text = currentUser?.fullName ?: "Guest Comrade",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = NDCOffWhite,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        val logoutScope = rememberCoroutineScope()
                        val logoutCredentialManager = remember(context) { CredentialManager.create(context) }
                        Surface(
                            color = NDCRed.copy(alpha = 0.14f),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, NDCRed.copy(alpha = 0.35f))
                        ) {
                            IconButton(
                                onClick = {
                                    signOutFromGoogle(
                                        credentialManager = logoutCredentialManager,
                                        scope = logoutScope,
                                        beforeSignOut = {
                                            com.example.data.remote.FirebaseFirestoreSync.stopRealtimeSync()
                                        },
                                        onSignOutComplete = {
                                            authViewModel.logout {
                                                navController.navigate("login") {
                                                    popUpTo("home") { inclusive = true }
                                                }
                                            }
                                        }
                                    )
                                }
                            ) {
                                Icon(
                                    Icons.Default.Logout,
                                    contentDescription = "Logout",
                                    tint = NDCRed,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = NDCBorder.copy(alpha = 0.6f), thickness = 1.dp)
                }
            }

            // Persistent Offline / Sync Warning Banners
            AnimatedVisibility(visible = !isConnected) {
                Surface(
                    color = NDCRed.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, NDCRed.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.WifiOff,
                            contentDescription = "Offline",
                            tint = NDCRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "No validated internet connection. Live syncing and starting new quizzes are paused.",
                            color = NDCOffWhite,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            AnimatedVisibility(visible = isConnected && !syncError.isNullOrBlank()) {
                Surface(
                    color = NDCGold.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, NDCGold.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.SyncProblem,
                            contentDescription = "Sync warning",
                            tint = NDCGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = syncError.orEmpty(),
                            color = NDCOffWhite,
                            fontSize = 11.5.sp,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { quizViewModel.clearSyncError() }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Dismiss sync warning",
                                tint = Color(0xFFB0C0D8),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Body
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                item {
                    Spacer(modifier = Modifier.height(16.dp))

                    // Global Search Bar
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { quizViewModel.updateSearchQuery(it) },
                        placeholder = { Text("Search quizzes or categories...", color = Color(0xFF8DA0BC)) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = NDCGold) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { quizViewModel.updateSearchQuery("") }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear search", tint = Color(0xFF8DA0BC))
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = NDCSurfaceElevated,
                            unfocusedContainerColor = NDCCharcoal,
                            focusedTextColor = NDCOffWhite,
                            unfocusedTextColor = NDCOffWhite,
                            focusedBorderColor = NDCGreen,
                            unfocusedBorderColor = NDCBorder,
                            cursorColor = NDCGold
                        )
                    )

                    Spacer(modifier = Modifier.height(20.dp))
                }

                // Announcements
                val activeAnnouncements = announcements.filter { it.active }
                if (activeAnnouncements.isNotEmpty() && searchQuery.isEmpty()) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.Campaign, contentDescription = null, tint = NDCGold, modifier = Modifier.size(16.dp))
                            Text(
                                "ANNOUNCEMENTS",
                                style = MaterialTheme.typography.labelMedium,
                                color = NDCGold,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(activeAnnouncements) { announce ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, NDCGreen.copy(alpha = 0.55f)),
                                    modifier = Modifier.width(288.dp)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        if (!announce.imageUrl.isNullOrBlank()) {
                                            AsyncImage(
                                                model = announce.imageUrl,
                                                contentDescription = "Announcement Image",
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(120.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(NDCDarkBg),
                                                contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                            )
                                            Spacer(modifier = Modifier.height(10.dp))
                                        }
                                        Text(
                                            announce.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = NDCOffWhite
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            announce.content,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFFB8C7DC),
                                            maxLines = 4,
                                            overflow = TextOverflow.Ellipsis
                                        )

                                        if (!announce.linkUrl.isNullOrBlank()) {
                                            val currentUriHandler = androidx.compose.ui.platform.LocalUriHandler.current
                                            val currentContext = androidx.compose.ui.platform.LocalContext.current
                                            Button(
                                                onClick = {
                                                    val rawUrl = announce.linkUrl
                                                    val cleanUrl = if (!rawUrl.startsWith("http://") && !rawUrl.startsWith("https://")) {
                                                        "https://$rawUrl"
                                                    } else {
                                                        rawUrl
                                                    }
                                                    try {
                                                        currentUriHandler.openUri(cleanUrl)
                                                    } catch (e: Exception) {
                                                        Toast.makeText(currentContext, "Could not open link", Toast.LENGTH_SHORT).show()
                                                    }
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = NDCGreen),
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 10.dp)
                                                    .heightIn(min = 40.dp)
                                            ) {
                                                Text(
                                                    text = if (!announce.linkLabel.isNullOrBlank()) announce.linkLabel.uppercase() else "LEARN MORE",
                                                    color = Color.White,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(22.dp))
                    }
                }

                // Categories Filter
                item {
                    Text(
                        "FILTER BY CATEGORY",
                        style = MaterialTheme.typography.labelMedium,
                        color = NDCGold,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    ExposedDropdownMenuBox(
                        expanded = expanded,
                        onExpandedChange = { expanded = !expanded }
                    ) {
                        OutlinedTextField(
                            value = selectedCategory?.categoryName ?: "All Categories",
                            onValueChange = {},
                            readOnly = true,
                            leadingIcon = {
                                Icon(Icons.Default.Category, contentDescription = null, tint = NDCGreen, modifier = Modifier.size(18.dp))
                            },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = NDCSurfaceElevated,
                                unfocusedContainerColor = NDCCharcoal,
                                focusedTextColor = NDCOffWhite,
                                unfocusedTextColor = NDCOffWhite,
                                focusedBorderColor = NDCGreen,
                                unfocusedBorderColor = NDCBorder
                            )
                        )
                        ExposedDropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false },
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(NDCCharcoal)
                        ) {
                            DropdownMenuItem(
                                text = { Text("All Categories", color = NDCOffWhite) },
                                onClick = {
                                    selectedCategory = null
                                    expanded = false
                                }
                            )
                            categories.forEach { category ->
                                DropdownMenuItem(
                                    text = { Text(category.categoryName, color = NDCOffWhite) },
                                    onClick = {
                                        selectedCategory = category
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                }

                // Quizzes List filtered by Search Query and Category
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "ACTIVE LEAGUE QUIZZES",
                            style = MaterialTheme.typography.labelMedium,
                            color = NDCGold,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                val filteredQuizzes = quizzes.filter {
                    val matchesSearch = it.title.contains(searchQuery, ignoreCase = true) || it.description.contains(searchQuery, ignoreCase = true)
                    val matchesCategory = selectedCategory == null || it.categoryId == selectedCategory?.id
                    it.active && matchesSearch && matchesCategory
                }

                if (filteredQuizzes.isEmpty()) {
                    item {
                        Surface(
                            color = NDCCharcoal,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, NDCBorder.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    Icons.Default.SearchOff,
                                    contentDescription = null,
                                    tint = Color(0xFF8DA0BC),
                                    modifier = Modifier.size(40.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    "No quizzes found matching your filter.",
                                    color = Color(0xFFB8C7DC),
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(filteredQuizzes) { quiz ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                                .clickable {
                                    if (NetworkUtils.isConnected(context)) {
                                        onNavigateToQuiz(quiz)
                                    } else {
                                        Toast.makeText(
                                            context,
                                            "No internet connection. Please connect before starting a quiz.",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                                .testTag("quiz_card_${quiz.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AsyncImage(
                                    model = quiz.imageUrl,
                                    contentDescription = quiz.title,
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                    modifier = Modifier
                                        .size(76.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(NDCSurfaceElevated)
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            quiz.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = NDCOffWhite,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (quiz.accessCode.isNotEmpty()) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Icon(
                                                Icons.Default.Lock,
                                                contentDescription = "Locked",
                                                tint = NDCGold,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        quiz.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFB8C7DC),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            color = NDCGold.copy(alpha = 0.14f),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            ) {
                                                Icon(Icons.Default.Timer, contentDescription = null, tint = NDCGold, modifier = Modifier.size(12.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("${quiz.timeLimitMinutes} Mins", color = NDCGold, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                        Surface(
                                            color = NDCGreen.copy(alpha = 0.18f),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            ) {
                                                Icon(Icons.Default.HelpCenter, contentDescription = null, tint = Color(0xFF4ADE80), modifier = Modifier.size(12.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("${quiz.totalQuestions} Qs", color = Color(0xFF4ADE80), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    tint = Color(0xFF8DA0BC),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // Sponsors Row
                if (sponsors.isNotEmpty() && searchQuery.isEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(24.dp))
                        Text(
                            "SUPPORTED BY OFFICIAL SPONSORS",
                            style = MaterialTheme.typography.labelSmall,
                            color = NDCGold,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(sponsors) { sp ->
                                Surface(
                                    color = NDCCharcoal,
                                    shape = RoundedCornerShape(24.dp),
                                    border = BorderStroke(1.dp, NDCBorder.copy(alpha = 0.6f))
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        AsyncImage(
                                            model = sp.logoUrl,
                                            contentDescription = sp.name,
                                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                            modifier = Modifier.size(24.dp).clip(CircleShape)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(sp.name, color = NDCOffWhite, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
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

// 6. QUIZ ACCESS SCREEN
@Composable
fun QuizAccessScreen(
    quiz: QuizEntity,
    quizViewModel: QuizViewModel,
    userId: String,
    onCodeValidated: () -> Unit,
    onBack: () -> Unit
) {
    var enteredCode by remember { mutableStateOf("") }
    var codeError by remember { mutableStateOf<String?>(null) }
    val coroutineScope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NDCCharcoal)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Default.Lock, contentDescription = null, tint = NDCGold, modifier = Modifier.size(72.dp))
        Spacer(modifier = Modifier.height(16.dp))
        Text("Protected Battle Entry", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            "This quiz requires a participant Access Code to compete. Provided by sponsors.",
            color = Color.LightGray,
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        TextField(
            value = enteredCode,
            onValueChange = { enteredCode = it; codeError = null },
            placeholder = { Text("Enter Access Code") },
            modifier = Modifier.fillMaxWidth().testTag("access_code_input"),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = NDCDarkBg,
                unfocusedContainerColor = NDCDarkBg,
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White
            )
        )

        codeError?.let {
            Spacer(modifier = Modifier.height(8.dp))
            Text(it, color = Color.Red, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = {
                coroutineScope.launch {
                    val attempts = quizViewModel.getAttemptsForQuizAndUser(quiz.id, userId)
                    if (attempts.size >= quiz.maxAttempts) {
                        codeError = "Maximum attempts reached (${attempts.size}/${quiz.maxAttempts})!"
                    } else if (enteredCode.trim().equals(quiz.accessCode, ignoreCase = true)) {
                        onCodeValidated()
                    } else {
                        codeError = "Incorrect Passcode. Try Again (e.g. NDC2026)"
                    }
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = NDCGreen),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("validate_code_button")
        ) {
            Text("UNLOCK & COMMENCE BATTLE", color = Color.White, fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(12.dp))

        TextButton(onClick = onBack) {
            Text("Return to Camp", color = Color.LightGray)
        }
    }
}

// 7. ACTIVE QUIZ GAME COMPOSABLE
@Composable
fun QuizScreen(
    quizViewModel: QuizViewModel,
    authViewModel: AuthViewModel,
    onNavigateToResults: (score: Int, total: Int, timeUsed: Long) -> Unit,
    onBack: () -> Unit
) {
    val activeQuiz by quizViewModel.activeQuiz.collectAsStateWithLifecycle()
    val questions by quizViewModel.quizQuestions.collectAsStateWithLifecycle()
    val currentIndex by quizViewModel.currentQuestionIndex.collectAsStateWithLifecycle()
    val selectedAnswers by quizViewModel.selectedAnswers.collectAsStateWithLifecycle()
    val timeLeft by quizViewModel.timeLeftSeconds.collectAsStateWithLifecycle()
    val warnCount by quizViewModel.cheatAttemptCount.collectAsStateWithLifecycle()

    val currentSessionUser by authViewModel.currentUser.collectAsStateWithLifecycle()
    val isQuizCompleted by quizViewModel.isQuizCompleted.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val sponsors by quizViewModel.sponsors.collectAsStateWithLifecycle()
    var showSponsorScreen by remember { mutableStateOf(true) }

    LaunchedEffect(activeQuiz, sponsors) {
        if (activeQuiz != null) {
            val sponsor = sponsors.find { it.id == activeQuiz?.sponsorId || (it.name.isNotEmpty() && it.name == activeQuiz?.sponsorName) }
            val hasSponsor = sponsor != null || !activeQuiz?.sponsorName.isNullOrBlank()
            if (!hasSponsor) {
                showSponsorScreen = false
                quizViewModel.startTimer()
            }
        }
    }

    // SCREENSHOT BLOCK: Secure Window Protection
    val activity = context as? Activity
    DisposableEffect(Unit) {
        activity?.window?.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    // APP SWITCHING DETECTION: use ON_STOP (ignores incoming call overlays, notification shade, permission dialogs)
    // and skip configuration changes (screen rotation).
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, isQuizCompleted, showSponsorScreen, activeQuiz) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                val isConfigChange = activity?.isChangingConfigurations == true
                if (!isConfigChange && !isQuizCompleted && !showSponsorScreen && activeQuiz != null) {
                    quizViewModel.detectAppSwitching()
                    val currentWarnings = quizViewModel.cheatAttemptCount.value
                    if (currentWarnings in 1..2) {
                        Toast.makeText(
                            context,
                            "Warning $currentWarnings/3: Leaving the quiz will auto-submit on the 3rd attempt.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Auto navigate to outcome result (persistent auto-submit reason is displayed on ResultsScreen)
    LaunchedEffect(isQuizCompleted) {
        if (isQuizCompleted) {
            val correct = questions.count { selectedAnswers[it.id] == it.correctAnswer }
            onNavigateToResults(
                correct,
                questions.size,
                ((activeQuiz?.timeLimitMinutes ?: 0) * 60 - timeLeft).coerceAtLeast(0).toLong()
            )
        }
    }

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .background(NDCCharcoal)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = NDCOffWhite)
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Column {
                            Text(
                                "NDC QUIZ APP",
                                style = MaterialTheme.typography.labelSmall,
                                color = NDCGold,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp
                            )
                            Text(
                                if (showSponsorScreen) "Battle Invitation" else "Active Quiz",
                                style = MaterialTheme.typography.titleMedium,
                                color = NDCOffWhite,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (!showSponsorScreen) {
                        Surface(
                            color = if (timeLeft <= 30) NDCRed.copy(alpha = 0.2f) else NDCGreen.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, if (timeLeft <= 30) NDCRed else NDCGreen),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    Icons.Default.HourglassEmpty,
                                    contentDescription = "Time remaining",
                                    tint = if (timeLeft <= 30) NDCRed else Color(0xFF4ADE80),
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                val mins = timeLeft / 60
                                val secs = timeLeft % 60
                                Text(
                                    String.format("%02d:%02d", mins, secs),
                                    color = NDCOffWhite,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = NDCBorder.copy(alpha = 0.6f), thickness = 1.dp)
            }
        },
        containerColor = NDCDarkBg
    ) { innerPadding ->
        if (showSponsorScreen) {
            val sponsor = sponsors.find { it.id == activeQuiz?.sponsorId || (it.name.isNotEmpty() && it.name == activeQuiz?.sponsorName) }
            val sponsorName = sponsor?.name ?: activeQuiz?.sponsorName ?: "NDC Patriot"
            val sponsorLogo = sponsor?.logoUrl ?: activeQuiz?.sponsorLogo ?: ""
            val sponsorDescription = sponsor?.description ?: "Official Sponsor of this Combat Battle Module."

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, NDCGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Campaign,
                            contentDescription = null,
                            tint = NDCGold,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "OFFICIAL COMBAT SPONSOR",
                            color = NDCGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        if (sponsorLogo.isNotEmpty()) {
                            androidx.compose.foundation.Image(
                                painter = coil.compose.rememberAsyncImagePainter(sponsorLogo),
                                contentDescription = null,
                                modifier = Modifier
                                    .size(120.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(NDCDarkBg)
                                    .padding(4.dp),
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(120.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(NDCDarkBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Business,
                                    contentDescription = null,
                                    tint = Color.Gray,
                                    modifier = Modifier.size(64.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Text(
                            text = sponsorName,
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = sponsorDescription,
                            color = Color.LightGray,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 22.sp
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))

                Button(
                    onClick = {
                        showSponsorScreen = false
                        quizViewModel.startTimer()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NDCGreen),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                ) {
                    Text(
                        text = "START QUIZ BATTLE",
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 16.sp
                    )
                }
            }
        } else if (questions.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = NDCGold)
            }
        } else {
            val currentQuestion = questions[currentIndex]
            val chosenOption = selectedAnswers[currentQuestion.id]

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .atmosphericBackdrop()
                    .padding(16.dp)
            ) {
                // Anti cheating alert row
                if (warnCount > 0) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = NDCRed.copy(alpha = 0.16f)),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, NDCRed.copy(alpha = 0.8f)),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Warning, contentDescription = "Security warning", tint = NDCRed)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "SECURITY WARNING ($warnCount/3): App switching flagged. Zero tolerance for auxiliary aids.",
                                color = NDCOffWhite,
                                fontSize = 11.5.sp
                            )
                        }
                    }
                }

                // Progress Indicator
                val progress = (currentIndex + 1).toFloat() / questions.size
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Question ${currentIndex + 1} of ${questions.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = NDCOffWhite,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "${(progress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = NDCGold,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    color = NDCGreen,
                    trackColor = NDCSurfaceElevated,
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(6.dp))
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Question Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, NDCBorder.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth().weight(1f)
                ) {
                    Column(
                        modifier = Modifier
                            .padding(20.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            currentQuestion.questionText,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = NDCOffWhite,
                            lineHeight = 26.sp
                        )

                        if (currentQuestion.imageUrl.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(16.dp))
                            androidx.compose.foundation.Image(
                                painter = coil.compose.rememberAsyncImagePainter(currentQuestion.imageUrl),
                                contentDescription = "Question Graphic",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(200.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(NDCDarkBg),
                                contentScale = androidx.compose.ui.layout.ContentScale.Fit
                            )
                        }

                        Spacer(modifier = Modifier.height(22.dp))

                        // Options list
                        val options = listOf(
                            "A" to currentQuestion.optionA,
                            "B" to currentQuestion.optionB,
                            "C" to currentQuestion.optionC,
                            "D" to currentQuestion.optionD
                        )

                        options.forEach { (code, text) ->
                            val isSelected = chosenOption == code
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isSelected) NDCGreen.copy(alpha = 0.25f) else NDCSurfaceElevated.copy(alpha = 0.65f))
                                    .border(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) NDCGold else NDCBorder.copy(alpha = 0.8f),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable { quizViewModel.selectAnswer(currentQuestion.id, code) }
                                    .heightIn(min = 56.dp)
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .background(if (isSelected) NDCGold else NDCCharcoal, CircleShape)
                                        .border(
                                            1.dp,
                                            if (isSelected) NDCGold else NDCBorder,
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        code,
                                        color = if (isSelected) Color.Black else NDCOffWhite,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text,
                                    color = NDCOffWhite,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Bottom Nav Buttons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { quizViewModel.previousQuestion() },
                        enabled = currentIndex > 0,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, if (currentIndex > 0) NDCBorder else NDCBorder.copy(alpha = 0.35f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = NDCOffWhite,
                            disabledContentColor = Color(0xFF64748B)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Text("PREVIOUS", fontWeight = FontWeight.SemiBold)
                    }

                    if (currentIndex == questions.size - 1) {
                        Button(
                            onClick = {
                                quizViewModel.submitQuiz(
                                    autoSubmit = false,
                                    userId = currentSessionUser?.id ?: ""
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NDCGold),
                            modifier = Modifier
                                .weight(1.3f)
                                .height(50.dp)
                        ) {
                            Text("SUBMIT QUIZ", color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Button(
                            onClick = { quizViewModel.nextQuestion() },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NDCGreen),
                            modifier = Modifier
                                .weight(1.3f)
                                .height(50.dp)
                        ) {
                            Text("NEXT", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

// 8. RESULTS SCREEN WITH EXPLANATION
@Composable
fun ResultsScreen(
    score: Int,
    total: Int,
    timeUsedSeconds: Long,
    quizViewModel: QuizViewModel,
    onNavigateBackToHome: () -> Unit
) {
    val activeQuiz by quizViewModel.activeQuiz.collectAsStateWithLifecycle()
    val questions by quizViewModel.quizQuestions.collectAsStateWithLifecycle()
    val selectedAnswers by quizViewModel.selectedAnswers.collectAsStateWithLifecycle()
    val autoSubmitReason by quizViewModel.autoSubmitReason.collectAsStateWithLifecycle()
    val syncError by quizViewModel.syncError.collectAsStateWithLifecycle()

    val percentage = if (total > 0) ((score.toFloat() / total) * 100).toInt() else 0

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    "QUIZ OUTCOME ANALYSIS",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                if (!autoSubmitReason.isNullOrBlank()) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = NDCRed.copy(alpha = 0.14f)),
                        border = BorderStroke(1.5.dp, NDCRed),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 14.dp)
                            .testTag("auto_submit_reason_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.ReportProblem,
                                contentDescription = "Automatic submission notice",
                                tint = NDCRed,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "AUTOMATIC SUBMISSION NOTICE",
                                    color = NDCRed,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = autoSubmitReason.orEmpty(),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 12.5.sp,
                                    lineHeight = 17.sp
                                )
                            }
                        }
                    }
                }

                if (!syncError.isNullOrBlank()) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = NDCGold.copy(alpha = 0.16f)),
                        border = BorderStroke(1.dp, NDCGold),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 14.dp)
                            .testTag("results_sync_warning_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.SyncProblem,
                                contentDescription = "Sync warning",
                                tint = NDCGold,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = syncError.orEmpty(),
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 12.sp,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                NDCLogo(size = 70)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    activeQuiz?.title ?: "NDC Quiz App",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))

                // Score Ring / Visual Circular Progress
                Box(
                    modifier = Modifier.size(140.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(130.dp)) {
                        drawCircle(color = Color.Gray.copy(alpha = 0.2f), style = Stroke(width = 12f))
                        drawArc(
                            color = if (percentage >= 50) NDCGreen else NDCRed,
                            startAngle = -90f,
                            sweepAngle = (360 * (percentage / 100f)),
                            useCenter = false,
                            style = Stroke(width = 12f, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$percentage%", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                        Text("$score / $total Correct", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Summary Stats
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("TIME USED", color = NDCGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("${timeUsedSeconds}s", color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("RANK FLAG", color = NDCGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(if (percentage >= 80) "GOLDEN EAGLE" else "PATRIOT", color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))
                Text("QUESTION DEBRIEF & EXPLANATIONS", fontSize = 13.sp, color = NDCGold, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(10.dp))
            }

            // Question Explanations List
            items(questions) { qn ->
                val userAns = selectedAnswers[qn.id]
                val correctAns = qn.correctAnswer
                val isCorrect = userAns == correctAns

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, if (isCorrect) NDCGreen else NDCRed),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(qn.questionText, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        if (qn.imageUrl.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            androidx.compose.foundation.Image(
                                painter = coil.compose.rememberAsyncImagePainter(qn.imageUrl),
                                contentDescription = "Question Graphic",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.background),
                                contentScale = androidx.compose.ui.layout.ContentScale.Fit
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Your Answer: ${userAns ?: "None"} ${if (isCorrect) "✓" else "✗"}", color = if (isCorrect) NDCGreen else NDCRed, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        if (!isCorrect) {
                            Text("Correct Answer: $correctAns", color = NDCGreen, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Debrief: ${qn.explanation}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                            lineHeight = 18.sp
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = onNavigateBackToHome,
                    colors = ButtonDefaults.buttonColors(containerColor = NDCGreen),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("RETURN TO BASE", color = Color.White, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(40.dp))
            }
        }
    }
}

// 9. LEADERBOARD SCREEN
@Composable
fun LeaderboardScreen(
    quizViewModel: QuizViewModel,
    onBack: () -> Unit
) {
    var filterPeriod by remember { mutableStateOf("Global") } // Global, Weekly, Monthly
    val categories by quizViewModel.categories.collectAsStateWithLifecycle()
    var selectedCategoryId by remember { mutableStateOf<String?>(null) }
    val leaderboardEntries by quizViewModel.fetchLeaderboard(null, selectedCategoryId, filterPeriod).collectAsStateWithLifecycle(emptyList())

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .background(NDCCharcoal)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = NDCOffWhite)
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Column {
                            Text(
                                "NDC QUIZ APP",
                                style = MaterialTheme.typography.labelSmall,
                                color = NDCGold,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp
                            )
                            Text(
                                "Leaderboard",
                                style = MaterialTheme.typography.titleMedium,
                                color = NDCOffWhite,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Surface(
                        color = NDCGold.copy(alpha = 0.14f),
                        shape = CircleShape,
                        modifier = Modifier.padding(end = 6.dp)
                    ) {
                        Icon(
                            Icons.Default.Leaderboard,
                            contentDescription = "Leaderboard",
                            tint = NDCGold,
                            modifier = Modifier.padding(8.dp).size(20.dp)
                        )
                    }
                }
                HorizontalDivider(color = NDCBorder.copy(alpha = 0.6f), thickness = 1.dp)
            }
        },
        containerColor = NDCDarkBg
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .atmosphericBackdrop()
        ) {
            // Period selector segmented pill bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NDCCharcoal.copy(alpha = 0.85f))
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Surface(
                    color = NDCDarkBg,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, NDCBorder.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val periods = listOf("Global", "Weekly", "Monthly")
                        periods.forEach { p ->
                            val isSelected = filterPeriod == p
                            Surface(
                                color = if (isSelected) NDCGreen else Color.Transparent,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 42.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { filterPeriod = p }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                                    Text(
                                        p,
                                        color = if (isSelected) Color.White else Color(0xFF94A3B8),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "FILTER BY CATEGORY",
                    style = MaterialTheme.typography.labelSmall,
                    color = NDCGold,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        val isSelected = selectedCategoryId == null
                        Surface(
                            color = if (isSelected) NDCGreen else NDCSurfaceElevated,
                            shape = RoundedCornerShape(24.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) NDCGold else NDCBorder.copy(alpha = 0.7f)
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(24.dp))
                                .clickable { selectedCategoryId = null }
                        ) {
                            Text(
                                text = "ALL CATEGORIES",
                                color = if (isSelected) Color.White else Color(0xFFCBD5E1),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                            )
                        }
                    }

                    items(categories) { cat ->
                        val isSelected = selectedCategoryId == cat.id
                        Surface(
                            color = if (isSelected) NDCGreen else NDCSurfaceElevated,
                            shape = RoundedCornerShape(24.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) NDCGold else NDCBorder.copy(alpha = 0.7f)
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(24.dp))
                                .clickable { selectedCategoryId = cat.id }
                        ) {
                            Text(
                                text = cat.categoryName.uppercase(),
                                color = if (isSelected) Color.White else Color(0xFFCBD5E1),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = NDCBorder.copy(alpha = 0.5f), thickness = 1.dp)

            // Entries List
            if (leaderboardEntries.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Diversity3, contentDescription = null, tint = Color(0xFF64748B), modifier = Modifier.size(64.dp))
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "No participants recorded for $filterPeriod.",
                            color = Color(0xFF94A3B8),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(leaderboardEntries) { index, entry ->
                        val rankAccent = when (index) {
                            0 -> NDCGold
                            1 -> Color(0xFFCBD5E1)
                            2 -> Color(0xFFD97706)
                            else -> null
                        }
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (index < 3) NDCGreen.copy(alpha = 0.16f) else NDCCharcoal
                            ),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(
                                width = if (index < 3) 1.2.dp else 1.dp,
                                color = rankAccent?.copy(alpha = 0.85f) ?: Color.White.copy(alpha = 0.07f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .background(
                                                color = rankAccent ?: NDCSurfaceElevated,
                                                shape = CircleShape
                                            )
                                            .border(
                                                1.dp,
                                                rankAccent ?: NDCBorder,
                                                CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            "${index + 1}",
                                            color = if (index < 3) Color.Black else NDCOffWhite,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column {
                                        Text(
                                            entry.userFullName,
                                            color = NDCOffWhite,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            "${entry.region} • ${entry.constituency}",
                                            color = Color(0xFF94A3B8),
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        "${entry.score} Pts",
                                        color = NDCGold,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        "${entry.completionTimeSeconds}s",
                                        color = Color(0xFF94A3B8),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// 10. USER PROFILE & SETTINGS
@Composable
fun ProfileScreen(
    authViewModel: AuthViewModel,
    quizViewModel: QuizViewModel,
    onBack: () -> Unit
) {
    val currentUser by authViewModel.currentUser.collectAsStateWithLifecycle()
    val attempts by quizViewModel.attemptsFlow.collectAsStateWithLifecycle(emptyList())

    var isEditing by remember { mutableStateOf(false) }
    var editName by remember { mutableStateOf(currentUser?.fullName ?: "") }
    var editEmail by remember { mutableStateOf(currentUser?.email ?: "") }
    var editRegion by remember { mutableStateOf(currentUser?.region ?: "") }
    var editConstituency by remember { mutableStateOf(currentUser?.constituency ?: "") }
    var editLang by remember { mutableStateOf(currentUser?.languagePreference ?: "English") }

    var isChangingPassword by remember { mutableStateOf(false) }
    var oldPass by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }

    val context = LocalContext.current

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NDCCharcoal)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = null, tint = Color.White)
                    }
                    Text("COMRADE DOSSIER & PROFILE", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
                Icon(Icons.Default.Badge, contentDescription = null, tint = NDCGold)
            }
        },
        containerColor = NDCDarkBg
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                // Profile Avatar Photo URL
                NDCLogo(size = 90)
                Spacer(modifier = Modifier.height(12.dp))
                Text(currentUser?.fullName ?: "", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text("Role: ${currentUser?.role} • Status: ${currentUser?.status}", fontSize = 12.sp, color = NDCGold, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(16.dp))

                // User Stats Cards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Card(colors = CardDefaults.cardColors(containerColor = NDCCharcoal)) {
                        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("BATTLES FOUGHT", color = NDCGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("${attempts.size}", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Card(colors = CardDefaults.cardColors(containerColor = NDCCharcoal)) {
                        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("AVG SCORE", color = NDCGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            val avg = if (attempts.isNotEmpty()) attempts.map { it.score }.average().toInt() else 0
                            Text("$avg Pts", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Dark Mode", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        val isDarkTheme by quizViewModel.isDarkTheme.collectAsStateWithLifecycle()
                        Switch(
                            checked = isDarkTheme,
                            onCheckedChange = { quizViewModel.toggleDarkTheme() },
                            colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colorScheme.primary)
                        )
                    }
                }
            }

            if (isEditing) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Edit Security Dossier", color = NDCGold, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(12.dp))

                            TextField(
                                value = editName,
                                onValueChange = { editName = it },
                                label = { Text("Full Name") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            TextField(
                                value = editEmail,
                                onValueChange = { editEmail = it },
                                label = { Text("Email") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            TextField(
                                value = editConstituency,
                                onValueChange = { editConstituency = it },
                                label = { Text("Constituency") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            // Interactive Dropdowns
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Button(
                                    onClick = {
                                        authViewModel.updateProfile(
                                            fullName = editName,
                                            email = editEmail,
                                            region = editRegion,
                                            constituency = editConstituency,
                                            language = editLang,
                                            photo = ""
                                        )
                                        isEditing = false
                                        Toast.makeText(context, "Dossier Securely Updated", Toast.LENGTH_SHORT).show()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = NDCGreen)
                                ) {
                                    Text("SAVE")
                                }
                                Button(
                                    onClick = { isEditing = false },
                                    colors = ButtonDefaults.buttonColors(containerColor = NDCRed)
                                ) {
                                    Text("CANCEL")
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
            } else {
                item {
                    Button(
                        onClick = { isEditing = true },
                        colors = ButtonDefaults.buttonColors(containerColor = NDCGreen),
                        modifier = Modifier.fillMaxWidth().height(46.dp)
                    ) {
                        Text("EDIT DOSSIER", fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }

            // Change Password Dialogue Segment
            if (isChangingPassword) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Update Cryptographic Key", color = NDCGold, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(12.dp))

                            TextField(
                                value = oldPass,
                                onValueChange = { oldPass = it },
                                label = { Text("Current Password") },
                                visualTransformation = PasswordVisualTransformation(),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            TextField(
                                value = newPass,
                                onValueChange = { newPass = it },
                                label = { Text("New Secure Password") },
                                visualTransformation = PasswordVisualTransformation(),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            Row {
                                Button(
                                    onClick = {
                                        authViewModel.changePassword(oldPass, newPass) { res ->
                                            res.fold(
                                                onSuccess = {
                                                    oldPass = ""
                                                    newPass = ""
                                                    isChangingPassword = false
                                                    Toast.makeText(context, "Cryptographic Key Rotated Successfully", Toast.LENGTH_LONG).show()
                                                },
                                                onFailure = {
                                                    Toast.makeText(context, it.message ?: "Rotation Failed", Toast.LENGTH_SHORT).show()
                                                }
                                            )
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = NDCGreen)
                                ) {
                                    Text("PIN ROTATE")
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Button(
                                    onClick = { isChangingPassword = false },
                                    colors = ButtonDefaults.buttonColors(containerColor = NDCRed)
                                ) {
                                    Text("DISMISS")
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
            } else {
                item {
                    Button(
                        onClick = { isChangingPassword = true },
                        colors = ButtonDefaults.buttonColors(containerColor = NDCCharcoal),
                        modifier = Modifier.fillMaxWidth().height(46.dp)
                    ) {
                        Text("ROTATE PASS CODE", fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }

            // Historical Battles logs
            item {
                Text("HISTORIC BATTLE RECORDS", fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start)
                Spacer(modifier = Modifier.height(10.dp))
            }

            if (attempts.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().background(NDCCharcoal, RoundedCornerShape(12.dp)).padding(20.dp), contentAlignment = Alignment.Center) {
                        Text("No historic records found. Head to campsite to begin.", color = Color.Gray)
                    }
                }
            } else {
                items(attempts) { item ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text("Quiz Code Flag ID", color = NDCGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text("Quiz ID: ${item.quizId}", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Score: ${item.score} Correct", color = NDCGreen, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Text("${item.completionTimeSeconds}s Used", color = Color.LightGray, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

// PDF export utilities moved to com.example.ui.util.PdfExportUtils

@Composable
fun AdminDashboardScreen(
    authViewModel: AuthViewModel,
    quizViewModel: QuizViewModel,
    onBack: () -> Unit
) {
    val currentAdmin by authViewModel.currentUser.collectAsStateWithLifecycle()
    val users by quizViewModel.allUsers.collectAsStateWithLifecycle()
    val categories by quizViewModel.categories.collectAsStateWithLifecycle()
    val quizzes by quizViewModel.quizzes.collectAsStateWithLifecycle()
    val sponsors by quizViewModel.sponsors.collectAsStateWithLifecycle()
    val announcements by quizViewModel.announcements.collectAsStateWithLifecycle()
    val auditLogs by quizViewModel.auditLogs.collectAsStateWithLifecycle()
    var resetTargetUser by remember { mutableStateOf<UserEntity?>(null) }
    var tempPasswordInput by remember { mutableStateOf("") }
    var tempPasswordVisible by remember { mutableStateOf(false) }
    var isResettingUserPassword by remember { mutableStateOf(false) }

    var activeAdminTab by remember { mutableStateOf("Analytics") } // Analytics, Quizzes, Users, Sponsors & Categories, Audit

    // Regional Analytics Interactivity States
    var analyticsSelectedRegion by remember { mutableStateOf<String?>(null) }
    var analyticsRegionViewMode by remember { mutableStateOf("Bar Chart") } // "Bar Chart" vs "Ranked List"
    var analyticsRegionSortMode by remember { mutableStateOf("Users") } // "Users" vs "Submissions" vs "Alphabetical"

    // Admin Leaderboard states
    var adminLeaderboardSelectedQuizId by remember { mutableStateOf<String?>(null) }
    var adminLeaderboardSelectedCategoryId by remember { mutableStateOf<String?>(null) }
    var adminLeaderboardPeriod by remember { mutableStateOf("Global") } // Global, Weekly, Monthly
    var adminLeaderboardSearchQuery by remember { mutableStateOf("") }
    var adminLeaderboardSelectedRegion by remember { mutableStateOf("All Regions") }
    
    var showConfirmClearAllLeaderboard by remember { mutableStateOf(false) }
    var showConfirmClearQuizLeaderboard by remember { mutableStateOf<String?>(null) }
    var showConfirmClearCategoryLeaderboard by remember { mutableStateOf<String?>(null) }
    var showConfirmDeleteLeaderboardEntryId by remember { mutableStateOf<String?>(null) }
    
    val adminLeaderboardEntries by quizViewModel.fetchLeaderboard(
        adminLeaderboardSelectedQuizId,
        adminLeaderboardSelectedCategoryId,
        adminLeaderboardPeriod
    ).collectAsStateWithLifecycle(emptyList())

    // Dropdown open states
    var adminQuizDropdownExpanded by remember { mutableStateOf(false) }
    var adminCategoryDropdownExpanded by remember { mutableStateOf(false) }
    var adminRegionDropdownExpanded by remember { mutableStateOf(false) }

    // User management filtering & bulk action variables
    var userSearchQuery by remember { mutableStateOf("") }
    var userFilterRole by remember { mutableStateOf("All") } // All, Admin, User
    var userFilterStatus by remember { mutableStateOf("All") } // All, Active, Suspended
    var selectedUserIds by remember { mutableStateOf(setOf<String>()) }
    var showConfirmBulkDelete by remember { mutableStateOf(false) }

    var auditLogSearchQuery by remember { mutableStateOf("") }
    var auditLogSelectedAction by remember { mutableStateOf("All") }
    var auditLogDropdownExpanded by remember { mutableStateOf(false) }
    var showConfirmClearAuditLogs by remember { mutableStateOf(false) }

    var configProvider by remember { mutableStateOf("Firebase") }
    var configDbUrl by remember { mutableStateOf("https://firestore.googleapis.com/v1/projects/ndc-quiz-android-app/databases/(default)/documents") }
    var configProjectId by remember { mutableStateOf("ndc-quiz-android-app") }
    var isConnected by remember { mutableStateOf(true) }
    
    var addQuizTitle by remember { mutableStateOf("") }
    var addQuizDesc by remember { mutableStateOf("") }
    var addQuizImg by remember { mutableStateOf("") }
    var addQuizSponsor by remember { mutableStateOf("") }
    var addQuizSponsorLogo by remember { mutableStateOf("") }
    var addQuizAccessCode by remember { mutableStateOf("") }
    var addQuizMinutes by remember { mutableStateOf("5") }
    var addQuizQnNum by remember { mutableStateOf("4") }
    var addQuizMaxAttempts by remember { mutableStateOf("1") }
    var addQuizSelectedCat by remember { mutableStateOf("") }
    var addQuizSelectedSponsorId by remember { mutableStateOf("") }
    var categoryDropdownExpanded by remember { mutableStateOf(false) }
    var sponsorDropdownExpanded by remember { mutableStateOf(false) }

    // Sponsor creation states lifted for local pickers
    var spName by remember { mutableStateOf("") }
    var spDesc by remember { mutableStateOf("") }
    var spLogo by remember { mutableStateOf("") }

    val quizImagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            addQuizImg = it.toString()
        }
    }

    val sponsorLogoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            spLogo = it.toString()
        }
    }

    // CSV imports variables
    var csvText by remember { mutableStateOf("") }
    val cvsPreview by quizViewModel.csvPreviewQuestions.collectAsStateWithLifecycle()
    val cvsErr by quizViewModel.csvImportError.collectAsStateWithLifecycle()

    // Manual question builder states
    var selectedQuizIdForQuestions by remember { mutableStateOf<String?>(null) }
    var manualQnText by remember { mutableStateOf("") }
    var manualQnOptA by remember { mutableStateOf("") }
    var manualQnOptB by remember { mutableStateOf("") }
    var manualQnOptC by remember { mutableStateOf("") }
    var manualQnOptD by remember { mutableStateOf("") }
    var manualQnCorrectAnswer by remember { mutableStateOf("A") }
    var manualQnCorrectDropdownExpanded by remember { mutableStateOf(false) }
    var manualQnExplanation by remember { mutableStateOf("") }
    var manualQnImageUrl by remember { mutableStateOf("") }
    var editingQuestionId by remember { mutableStateOf<String?>(null) }
    var selectQuizDropdownExpanded by remember { mutableStateOf(false) }

    // Broadcast system overlay variables
    var broadcastTitle by remember { mutableStateOf("") }
    var broadcastContent by remember { mutableStateOf("") }
    var broadcastImageUrl by remember { mutableStateOf("") }
    var broadcastLinkUrl by remember { mutableStateOf("") }
    var broadcastLinkLabel by remember { mutableStateOf("") }

    val broadcastImagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            broadcastImageUrl = it.toString()
        }
    }

    val context = LocalContext.current

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NDCCharcoal)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = null, tint = Color.White)
                    }
                    Text("CENTRAL CONTROL CONSOLE", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
                Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = NDCRed)
            }
        },
        containerColor = NDCDarkBg
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Dashboard Drawer Selector Row styled beautifully
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NDCCharcoal)
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 10.dp, horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val tabs = listOf("Analytics", "Quizzes", "Leaderboards", "Broadcast Alerts", "Users", "Sponsors & Categories", "Audit Logs", "Database")
                tabs.forEach { t ->
                    val isSelected = activeAdminTab == t
                    Button(
                        onClick = { activeAdminTab = t },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSelected) NDCRed else Color.Gray.copy(alpha = 0.2f)
                        )
                    ) {
                        Text(t, color = if (isSelected) Color.White else Color.LightGray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Segment containers
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                when (activeAdminTab) {
                    "Analytics" -> {
                        item {
                            // Page Header
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        "EXECUTIVE PERFORMANCE & INSIGHTS",
                                        fontWeight = FontWeight.Bold,
                                        color = NDCOffWhite,
                                        fontSize = 15.sp,
                                        letterSpacing = 0.5.sp
                                    )
                                    Text(
                                        "Real-time participation statistics and system engagement metrics.",
                                        color = Color.LightGray,
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            // Dynamic Statistics Summary
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    // Card 1: Total Users
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
                                        border = BorderStroke(1.dp, Color.Gray.copy(alpha = 0.15f)),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("TOTAL USERS", color = NDCGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text("${users.size}", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                                Text("Registered participants", color = Color.LightGray, fontSize = 9.sp)
                                            }
                                            Icon(Icons.Default.Person, contentDescription = null, tint = NDCGold, modifier = Modifier.size(24.dp))
                                        }
                                    }

                                    // Card 2: Quiz Modules
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
                                        border = BorderStroke(1.dp, Color.Gray.copy(alpha = 0.15f)),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("ACTIVE QUIZZES", color = NDCGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text("${quizzes.size}", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                                Text("Educational modules", color = Color.LightGray, fontSize = 9.sp)
                                            }
                                            Icon(Icons.Default.School, contentDescription = null, tint = NDCGreen, modifier = Modifier.size(24.dp))
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    // Card 3: Total Submissions (Attempts)
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
                                        border = BorderStroke(1.dp, Color.Gray.copy(alpha = 0.15f)),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("QUIZ ATTEMPTS", color = MaterialTheme.colorScheme.primary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text("${adminLeaderboardEntries.size}", color = MaterialTheme.colorScheme.onSurface, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                                Text("Completed submissions", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp)
                                            }
                                            Icon(Icons.Default.Leaderboard, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                                        }
                                    }

                                    // Card 4: Sponsors
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                        border = BorderStroke(1.dp, Color.Gray.copy(alpha = 0.15f)),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("PARTNERS", color = MaterialTheme.colorScheme.primary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text("${sponsors.size}", color = MaterialTheme.colorScheme.onSurface, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                                Text("Supporting brands", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp)
                                            }
                                            Icon(Icons.Default.Business, contentDescription = null, tint = NDCRed, modifier = Modifier.size(24.dp))
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(24.dp))

                            // Performance metrics section
                            val totalAttempts = adminLeaderboardEntries.size
                            val avgScore = if (totalAttempts > 0) adminLeaderboardEntries.map { it.score }.average() else 0.0
                            val formattedAvgScore = String.format("%.1f", avgScore)
                            val maxScore = if (totalAttempts > 0) adminLeaderboardEntries.maxOfOrNull { it.score } ?: 0 else 0
                            val avgTime = if (totalAttempts > 0) adminLeaderboardEntries.map { it.completionTimeSeconds }.average() else 0.0
                            val formattedAvgTime = String.format("%.1fs", avgTime)

                            Text(
                                "PERFORMANCE QUALITY DEEP-DIVE",
                                fontWeight = FontWeight.Bold,
                                color = NDCOffWhite,
                                fontSize = 13.sp,
                                letterSpacing = 0.5.sp
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            Card(
                                colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
                                border = BorderStroke(1.dp, Color.Gray.copy(alpha = 0.15f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        // Average Score Column
                                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = NDCGold, modifier = Modifier.size(22.dp))
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text("Avg Score", color = Color.LightGray, fontSize = 11.sp)
                                            Text("$formattedAvgScore%", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                        }

                                        // Divider
                                        Box(modifier = Modifier.width(1.dp).height(50.dp).background(Color.Gray.copy(alpha = 0.2f)))

                                        // Highest Score Column
                                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                            Icon(Icons.Default.School, contentDescription = null, tint = NDCGreen, modifier = Modifier.size(22.dp))
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text("Highest Score", color = Color.LightGray, fontSize = 11.sp)
                                            Text("$maxScore%", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                        }

                                        // Divider
                                        Box(modifier = Modifier.width(1.dp).height(50.dp).background(Color.Gray.copy(alpha = 0.2f)))

                                        // Average Speed Column
                                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                            Icon(Icons.Default.Timer, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(22.dp))
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text("Avg Time", color = Color.LightGray, fontSize = 11.sp)
                                            Text(formattedAvgTime, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(14.dp))
                                    Divider(color = Color.Gray.copy(alpha = 0.15f))
                                    Spacer(modifier = Modifier.height(10.dp))

                                    // Top performing user info
                                    val topAttempt = adminLeaderboardEntries.maxByOrNull { it.score }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Current Lead Contestant:", color = Color.LightGray, fontSize = 11.sp)
                                        Text(
                                            text = topAttempt?.let { "${it.userFullName.uppercase()} (${it.score}%)" } ?: "N/A",
                                            color = NDCGold,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(24.dp))

                             // Comprehensive Interactive Regional Analytics for ALL 16 Regions
                             val officialRegionsList = listOf(
                                 Triple("Greater Accra", "ACC", "G. Accra"),
                                 Triple("Ashanti", "ASH", "Ashanti"),
                                 Triple("Eastern", "EST", "Eastern"),
                                 Triple("Central", "CEN", "Central"),
                                 Triple("Western", "WST", "Western"),
                                 Triple("Western North", "WN", "W. North"),
                                 Triple("Volta", "VOL", "Volta"),
                                 Triple("Oti", "OTI", "Oti"),
                                 Triple("Northern", "NOR", "Northern"),
                                 Triple("Savannah", "SAV", "Savannah"),
                                 Triple("North East", "NE", "N. East"),
                                 Triple("Upper East", "UE", "U. East"),
                                 Triple("Upper West", "UW", "U. West"),
                                 Triple("Bono", "BNO", "Bono"),
                                 Triple("Bono East", "BE", "Bono East"),
                                 Triple("Ahafo", "AHF", "Ahafo")
                             )

                             fun mapToOfficialRegion(raw: String): String {
                                 val r = raw.trim().uppercase()
                                 return when {
                                     r.contains("ACCRA") || r == "GAR" || r.contains("GREATER") -> "Greater Accra"
                                     r.contains("ASHANTI") || r == "ASH" -> "Ashanti"
                                     r.contains("WESTERN NORTH") || r == "WN" -> "Western North"
                                     r.contains("WESTERN") || r == "WR" || r == "WST" -> "Western"
                                     r.contains("EASTERN") || r == "ER" || r == "EST" -> "Eastern"
                                     r.contains("CENTRAL") || r == "CR" || r == "CEN" -> "Central"
                                     r.contains("VOLTA") || r == "VR" || r == "VOL" -> "Volta"
                                     r.contains("OTI") || r == "OR" -> "Oti"
                                     r.contains("NORTH EAST") || r.contains("NORTHEAST") || r == "NER" -> "North East"
                                     r.contains("NORTHERN") || r == "NR" || r == "NOR" -> "Northern"
                                     r.contains("SAVANNAH") || r == "SR" || r == "SAV" -> "Savannah"
                                     r.contains("UPPER EAST") || r == "UER" || r == "UE" -> "Upper East"
                                     r.contains("UPPER WEST") || r == "UWR" || r == "UW" -> "Upper West"
                                     r.contains("BONO EAST") || r == "BER" || r == "BE" -> "Bono East"
                                     r.contains("BONO") || r == "BR" || r == "BNO" -> "Bono"
                                     r.contains("AHAFO") || r == "AR" || r == "AHF" -> "Ahafo"
                                     else -> raw.ifBlank { "Other" }
                                 }
                             }

                             // Build Region Statistics
                             val allRegionStats = officialRegionsList.map { (fullName, shortCode, displayLabel) ->
                                 val regUsers = users.filter { mapToOfficialRegion(it.region) == fullName }
                                 val regUserIds = regUsers.map { it.id }.toSet()
                                 val regUserNames = regUsers.map { it.fullName.uppercase() }.toSet()
                                 val regSubmissions = adminLeaderboardEntries.filter { it.userId in regUserIds || it.userFullName.uppercase() in regUserNames }
                                 val avgSc = if (regSubmissions.isNotEmpty()) regSubmissions.map { it.score }.average() else 0.0
                                 val topPerf = regSubmissions.maxByOrNull { it.score }
                                 
                                 data class RegionAnalyticsData(
                                     val fullName: String,
                                     val shortCode: String,
                                     val displayLabel: String,
                                     val userCount: Int,
                                     val submissionCount: Int,
                                     val avgScore: Double,
                                     val topPerformer: LeaderboardEntity?
                                 )
                                 
                                 RegionAnalyticsData(
                                     fullName = fullName,
                                     shortCode = shortCode,
                                     displayLabel = displayLabel,
                                     userCount = regUsers.size,
                                     submissionCount = regSubmissions.size,
                                     avgScore = avgSc,
                                     topPerformer = topPerf
                                 )
                             }

                             val sortedRegionStats = when (analyticsRegionSortMode) {
                                 "Submissions" -> allRegionStats.sortedByDescending { it.submissionCount }
                                 "Alphabetical" -> allRegionStats.sortedBy { it.fullName }
                                 else -> allRegionStats.sortedByDescending { it.userCount }
                             }

                             val maxRegionUserCount = allRegionStats.maxOfOrNull { it.userCount }?.coerceAtLeast(1) ?: 1
                             val activeRegionsCount = allRegionStats.count { it.userCount > 0 }

                             Card(
                                 colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
                                 border = BorderStroke(1.dp, Color.Gray.copy(alpha = 0.15f)),
                                 modifier = Modifier.fillMaxWidth()
                             ) {
                                 Column(modifier = Modifier.padding(16.dp)) {
                                     // Title & Overview Header
                                     Row(
                                         modifier = Modifier.fillMaxWidth(),
                                         horizontalArrangement = Arrangement.SpaceBetween,
                                         verticalAlignment = Alignment.CenterVertically
                                     ) {
                                         Column(modifier = Modifier.weight(1f)) {
                                             Text(
                                                 "NATIONAL REGIONAL DENSITY (ALL 16 REGIONS)",
                                                 fontWeight = FontWeight.Bold,
                                                 color = NDCOffWhite,
                                                 fontSize = 12.sp,
                                                 letterSpacing = 0.5.sp
                                             )
                                             Text(
                                                 "Live distribution & participation breakdown across all regions of Ghana.",
                                                 color = Color.LightGray,
                                                 fontSize = 10.sp
                                             )
                                         }
                                         
                                         Surface(
                                             color = NDCGreen.copy(alpha = 0.2f),
                                             shape = RoundedCornerShape(12.dp),
                                             border = BorderStroke(1.dp, NDCGreen.copy(alpha = 0.4f))
                                         ) {
                                             Text(
                                                 "$activeRegionsCount / 16 Active",
                                                 color = NDCGreen,
                                                 fontSize = 10.sp,
                                                 fontWeight = FontWeight.Bold,
                                                 modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                             )
                                         }
                                     }

                                     Spacer(modifier = Modifier.height(14.dp))

                                     // View Mode & Sort Controls
                                     Row(
                                         modifier = Modifier.fillMaxWidth(),
                                         horizontalArrangement = Arrangement.SpaceBetween,
                                         verticalAlignment = Alignment.CenterVertically
                                     ) {
                                         // View Mode Toggle (Bar Chart vs Ranked List)
                                         Row(
                                             modifier = Modifier
                                                 .background(NDCDarkBg, RoundedCornerShape(8.dp))
                                                 .border(1.dp, Color.Gray.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                                                 .padding(2.dp),
                                             verticalAlignment = Alignment.CenterVertically
                                         ) {
                                             Surface(
                                                 color = if (analyticsRegionViewMode == "Bar Chart") NDCGreen else Color.Transparent,
                                                 shape = RoundedCornerShape(6.dp),
                                                 modifier = Modifier.clickable { analyticsRegionViewMode = "Bar Chart" }
                                             ) {
                                                 Row(
                                                     modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                     verticalAlignment = Alignment.CenterVertically
                                                 ) {
                                                     Icon(
                                                         Icons.Default.BarChart,
                                                         contentDescription = null,
                                                         tint = if (analyticsRegionViewMode == "Bar Chart") Color.Black else Color.Gray,
                                                         modifier = Modifier.size(13.dp)
                                                     )
                                                     Spacer(modifier = Modifier.width(4.dp))
                                                     Text(
                                                         "Graph",
                                                         fontSize = 10.sp,
                                                         fontWeight = FontWeight.Bold,
                                                         color = if (analyticsRegionViewMode == "Bar Chart") Color.Black else Color.Gray
                                                     )
                                                 }
                                             }

                                             Surface(
                                                 color = if (analyticsRegionViewMode == "Ranked List") NDCGreen else Color.Transparent,
                                                 shape = RoundedCornerShape(6.dp),
                                                 modifier = Modifier.clickable { analyticsRegionViewMode = "Ranked List" }
                                             ) {
                                                 Row(
                                                     modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                     verticalAlignment = Alignment.CenterVertically
                                                 ) {
                                                     Icon(
                                                         Icons.Default.FormatListNumbered,
                                                         contentDescription = null,
                                                         tint = if (analyticsRegionViewMode == "Ranked List") Color.Black else Color.Gray,
                                                         modifier = Modifier.size(13.dp)
                                                     )
                                                     Spacer(modifier = Modifier.width(4.dp))
                                                     Text(
                                                         "List",
                                                         fontSize = 10.sp,
                                                         fontWeight = FontWeight.Bold,
                                                         color = if (analyticsRegionViewMode == "Ranked List") Color.Black else Color.Gray
                                                     )
                                                 }
                                             }
                                         }

                                         // Sort Options
                                         Row(verticalAlignment = Alignment.CenterVertically) {
                                             Text("Sort: ", color = Color.Gray, fontSize = 10.sp)
                                             listOf("Users", "Submissions", "Alphabetical").forEach { mode ->
                                                 val isSel = analyticsRegionSortMode == mode
                                                 Text(
                                                     text = mode,
                                                     color = if (isSel) NDCGold else Color.Gray,
                                                     fontSize = 10.sp,
                                                     fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                                     modifier = Modifier
                                                         .padding(horizontal = 4.dp)
                                                         .clickable { analyticsRegionSortMode = mode }
                                                 )
                                             }
                                         }
                                     }

                                     Spacer(modifier = Modifier.height(16.dp))

                                     // Render View based on analyticsRegionViewMode
                                     if (analyticsRegionViewMode == "Bar Chart") {
                                         // Interactive Horizontal Scroll Bar Chart showing ALL 16 Regions
                                         Text(
                                             "👉 Swipe horizontally to view all 16 regions • Tap any bar to view details",
                                             color = Color.LightGray.copy(alpha = 0.7f),
                                             fontSize = 9.sp,
                                             modifier = Modifier.padding(bottom = 8.dp)
                                         )

                                         Box(
                                             modifier = Modifier
                                                 .fillMaxWidth()
                                                 .background(NDCDarkBg.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                                 .border(1.dp, Color.Gray.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                                                 .padding(vertical = 12.dp, horizontal = 4.dp)
                                         ) {
                                             Row(
                                                 modifier = Modifier
                                                     .fillMaxWidth()
                                                     .height(170.dp)
                                                     .horizontalScroll(rememberScrollState()),
                                                 horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                 verticalAlignment = Alignment.Bottom
                                             ) {
                                                 Spacer(modifier = Modifier.width(4.dp))
                                                 sortedRegionStats.forEachIndexed { index, stat ->
                                                     val isSelected = analyticsSelectedRegion == stat.fullName
                                                     val barFraction = (stat.userCount.toFloat() / maxRegionUserCount.toFloat()).coerceIn(0.04f, 1.0f)

                                                     Column(
                                                         horizontalAlignment = Alignment.CenterHorizontally,
                                                         modifier = Modifier
                                                             .width(48.dp)
                                                             .fillMaxHeight()
                                                             .clickable {
                                                                 analyticsSelectedRegion = if (isSelected) null else stat.fullName
                                                             }
                                                     ) {
                                                         // Count label on top
                                                         Text(
                                                             text = "${stat.userCount}",
                                                             color = if (isSelected) NDCGold else if (stat.userCount > 0) Color.White else Color.Gray,
                                                             fontSize = 10.sp,
                                                             fontWeight = FontWeight.Bold
                                                         )

                                                         Spacer(modifier = Modifier.height(4.dp))

                                                         // Bar container with height proportion
                                                         Box(
                                                             modifier = Modifier
                                                                 .weight(1f)
                                                                 .fillMaxWidth(),
                                                             contentAlignment = Alignment.BottomCenter
                                                         ) {
                                                             Box(
                                                                 modifier = Modifier
                                                                     .fillMaxWidth(0.85f)
                                                                     .fillMaxHeight(barFraction)
                                                                     .background(
                                                                         brush = Brush.verticalGradient(
                                                                             colors = when {
                                                                                 isSelected -> listOf(NDCGold, NDCGold.copy(alpha = 0.7f))
                                                                                 stat.userCount == maxRegionUserCount && stat.userCount > 0 -> listOf(NDCGreen, NDCGreen.copy(alpha = 0.6f))
                                                                                 index % 2 == 0 -> listOf(NDCGreen.copy(alpha = 0.85f), NDCGreen.copy(alpha = 0.4f))
                                                                                 else -> listOf(NDCRed.copy(alpha = 0.85f), NDCRed.copy(alpha = 0.4f))
                                                                             }
                                                                         ),
                                                                         shape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)
                                                                     )
                                                                     .border(
                                                                         width = if (isSelected) 2.dp else 1.dp,
                                                                         color = if (isSelected) NDCGold else Color.Gray.copy(alpha = 0.3f),
                                                                         shape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)
                                                                     )
                                                             )
                                                         }

                                                         Spacer(modifier = Modifier.height(6.dp))

                                                         // Short Code Label
                                                         Text(
                                                             text = stat.shortCode,
                                                             color = if (isSelected) NDCGold else Color.LightGray,
                                                             fontSize = 10.sp,
                                                             fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                             maxLines = 1
                                                         )

                                                         // Indicator dot if selected
                                                         Box(
                                                             modifier = Modifier
                                                                 .padding(top = 2.dp)
                                                                 .size(4.dp)
                                                                 .background(if (isSelected) NDCGold else Color.Transparent, CircleShape)
                                                         )
                                                     }
                                                 }
                                                 Spacer(modifier = Modifier.width(4.dp))
                                             }
                                         }
                                     } else {
                                         // Ranked List View Mode
                                         Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                             sortedRegionStats.forEachIndexed { rankIdx, stat ->
                                                 val isSelected = analyticsSelectedRegion == stat.fullName
                                                 Card(
                                                     colors = CardDefaults.cardColors(
                                                         containerColor = if (isSelected) NDCGreen.copy(alpha = 0.15f) else NDCDarkBg.copy(alpha = 0.6f)
                                                     ),
                                                     border = BorderStroke(
                                                         width = 1.dp,
                                                         color = if (isSelected) NDCGold else Color.Gray.copy(alpha = 0.2f)
                                                     ),
                                                     modifier = Modifier
                                                         .fillMaxWidth()
                                                         .clickable {
                                                             analyticsSelectedRegion = if (isSelected) null else stat.fullName
                                                         }
                                                 ) {
                                                     Row(
                                                         modifier = Modifier
                                                             .fillMaxWidth()
                                                             .padding(10.dp),
                                                         verticalAlignment = Alignment.CenterVertically,
                                                         horizontalArrangement = Arrangement.SpaceBetween
                                                     ) {
                                                         Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                                             Surface(
                                                                 color = if (rankIdx < 3 && stat.userCount > 0) NDCGold else NDCCharcoal,
                                                                 shape = CircleShape,
                                                                 modifier = Modifier.size(22.dp)
                                                             ) {
                                                                 Box(contentAlignment = Alignment.Center) {
                                                                     Text(
                                                                         "#${rankIdx + 1}",
                                                                         fontSize = 9.sp,
                                                                         fontWeight = FontWeight.Bold,
                                                                         color = if (rankIdx < 3 && stat.userCount > 0) Color.Black else Color.White
                                                                     )
                                                                 }
                                                             }

                                                             Spacer(modifier = Modifier.width(10.dp))

                                                             Column {
                                                                 Text(
                                                                     stat.fullName,
                                                                     color = Color.White,
                                                                     fontSize = 12.sp,
                                                                     fontWeight = FontWeight.Bold
                                                                 )
                                                                 Text(
                                                                     "${stat.submissionCount} quiz attempts • Avg ${String.format("%.1f", stat.avgScore)}%",
                                                                     color = Color.LightGray,
                                                                     fontSize = 10.sp
                                                                 )
                                                             }
                                                         }

                                                         Surface(
                                                             color = NDCGreen.copy(alpha = 0.2f),
                                                             shape = RoundedCornerShape(6.dp)
                                                         ) {
                                                             Text(
                                                                 "${stat.userCount} Users",
                                                                 color = NDCGreen,
                                                                 fontSize = 10.sp,
                                                                 fontWeight = FontWeight.Bold,
                                                                 modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                             )
                                                         }
                                                     }
                                                 }
                                             }
                                         }
                                     }

                                     // Selected Region Details Card Popup
                                     val selStat = sortedRegionStats.find { it.fullName == analyticsSelectedRegion }
                                     AnimatedVisibility(visible = selStat != null) {
                                         selStat?.let { stat ->
                                             Spacer(modifier = Modifier.height(14.dp))
                                             Card(
                                                 colors = CardDefaults.cardColors(containerColor = NDCDarkBg),
                                                 border = BorderStroke(1.5.dp, NDCGold),
                                                 modifier = Modifier.fillMaxWidth()
                                             ) {
                                                 Column(modifier = Modifier.padding(14.dp)) {
                                                     Row(
                                                         modifier = Modifier.fillMaxWidth(),
                                                         horizontalArrangement = Arrangement.SpaceBetween,
                                                         verticalAlignment = Alignment.CenterVertically
                                                     ) {
                                                         Row(verticalAlignment = Alignment.CenterVertically) {
                                                             Icon(
                                                                 Icons.Default.LocationOn,
                                                                 contentDescription = null,
                                                                 tint = NDCGold,
                                                                 modifier = Modifier.size(18.dp)
                                                             )
                                                             Spacer(modifier = Modifier.width(6.dp))
                                                             Text(
                                                                 "${stat.fullName.uppercase()} REGION (${stat.shortCode})",
                                                                 fontWeight = FontWeight.Bold,
                                                                 color = NDCGold,
                                                                 fontSize = 12.sp
                                                             )
                                                         }

                                                         IconButton(
                                                             onClick = { analyticsSelectedRegion = null },
                                                             modifier = Modifier.size(24.dp)
                                                         ) {
                                                             Icon(
                                                                 Icons.Default.Close,
                                                                 contentDescription = "Close",
                                                                 tint = Color.Gray,
                                                                 modifier = Modifier.size(16.dp)
                                                             )
                                                         }
                                                     }

                                                     Spacer(modifier = Modifier.height(10.dp))
                                                     Divider(color = Color.Gray.copy(alpha = 0.2f))
                                                     Spacer(modifier = Modifier.height(10.dp))

                                                     // 4 metrics grid
                                                     Row(
                                                         modifier = Modifier.fillMaxWidth(),
                                                         horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                     ) {
                                                         Card(
                                                             colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
                                                             modifier = Modifier.weight(1f)
                                                         ) {
                                                             Column(modifier = Modifier.padding(10.dp)) {
                                                                 Text("REGISTRATION", color = Color.Gray, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                                                 Text("${stat.userCount} Users", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                                                 val pct = if (users.isNotEmpty()) (stat.userCount.toDouble() / users.size.toDouble()) * 100.0 else 0.0
                                                                 Text("${String.format("%.1f", pct)}% of total", color = NDCGreen, fontSize = 9.sp)
                                                             }
                                                         }

                                                         Card(
                                                             colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
                                                             modifier = Modifier.weight(1f)
                                                         ) {
                                                             Column(modifier = Modifier.padding(10.dp)) {
                                                                 Text("QUIZ ATTEMPTS", color = Color.Gray, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                                                 Text("${stat.submissionCount}", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                                                 Text("Completed", color = Color.LightGray, fontSize = 9.sp)
                                                             }
                                                         }
                                                     }

                                                     Spacer(modifier = Modifier.height(8.dp))

                                                     Row(
                                                         modifier = Modifier.fillMaxWidth(),
                                                         horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                     ) {
                                                         Card(
                                                             colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
                                                             modifier = Modifier.weight(1f)
                                                         ) {
                                                             Column(modifier = Modifier.padding(10.dp)) {
                                                                 Text("AVG ACCURACY", color = Color.Gray, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                                                 Text("${String.format("%.1f", stat.avgScore)}%", color = NDCGold, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                                                 Text("Region average", color = Color.LightGray, fontSize = 9.sp)
                                                             }
                                                         }

                                                         Card(
                                                             colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
                                                             modifier = Modifier.weight(1f)
                                                         ) {
                                                             Column(modifier = Modifier.padding(10.dp)) {
                                                                 Text("TOP CONTESTANT", color = Color.Gray, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                                                 Text(
                                                                     stat.topPerformer?.userFullName ?: "None yet",
                                                                     color = Color.White,
                                                                     fontSize = 11.sp,
                                                                     fontWeight = FontWeight.Bold,
                                                                     maxLines = 1
                                                                 )
                                                                 Text(
                                                                     stat.topPerformer?.let { "${it.score}% Score" } ?: "N/A",
                                                                     color = Color.LightGray,
                                                                     fontSize = 9.sp
                                                                 )
                                                             }
                                                         }
                                                     }

                                                     Spacer(modifier = Modifier.height(12.dp))

                                                     // Action: Filter Leaderboard by this Region
                                                     Button(
                                                         onClick = {
                                                             adminLeaderboardSelectedRegion = stat.fullName
                                                             activeAdminTab = "Leaderboards"
                                                         },
                                                         colors = ButtonDefaults.buttonColors(containerColor = NDCGreen),
                                                         modifier = Modifier.fillMaxWidth(),
                                                         shape = RoundedCornerShape(8.dp)
                                                     ) {
                                                         Icon(Icons.Default.FilterList, contentDescription = null, modifier = Modifier.size(16.dp))
                                                         Spacer(modifier = Modifier.width(6.dp))
                                                         Text("VIEW ${stat.fullName.uppercase()} LEADERBOARD", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                                     }
                                                 }
                                             }
                                         }
                                     }
                                 }
                             }

                            Spacer(modifier = Modifier.height(24.dp))

                            // Popular modules / Activity breakdown
                            Text(
                                "POPULAR CHALLENGES & ENGAGEMENT",
                                fontWeight = FontWeight.Bold,
                                color = NDCOffWhite,
                                fontSize = 13.sp,
                                letterSpacing = 0.5.sp
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            Card(
                                colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
                                border = BorderStroke(1.dp, Color.Gray.copy(alpha = 0.15f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    val topQuizzes = quizzes.map { q ->
                                        val attempts = adminLeaderboardEntries.filter { it.quizId == q.id }
                                        val quizAvg = if (attempts.isNotEmpty()) attempts.map { it.score }.average() else 0.0
                                        q to Pair(attempts.size, quizAvg)
                                    }.sortedByDescending { it.second.first }.take(4)

                                    if (topQuizzes.isEmpty()) {
                                        Text("No quiz submissions registered yet.", color = Color.Gray, fontSize = 12.sp, modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                                    } else {
                                        topQuizzes.forEachIndexed { idx, pair ->
                                            val q = pair.first
                                            val stats = pair.second
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(24.dp)
                                                            .background(if (idx == 0) NDCGold else if (idx == 1) Color.LightGray else NDCCharcoal, CircleShape)
                                                            .border(1.dp, Color.Gray.copy(alpha = 0.3f), CircleShape),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text("${idx + 1}", color = if (idx < 2) Color.Black else Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                    Spacer(modifier = Modifier.width(10.dp))
                                                    Column {
                                                        Text(q.title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                                        Text("Average accuracy: ${String.format("%.1f", stats.second)}%", color = Color.LightGray, fontSize = 10.sp)
                                                    }
                                                }
                                                Column(horizontalAlignment = Alignment.End) {
                                                    Text("${stats.first} plays", color = NDCGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                    Text("Completed", color = Color.Gray, fontSize = 9.sp)
                                                }
                                            }
                                            if (idx < topQuizzes.size - 1) {
                                                Divider(color = Color.Gray.copy(alpha = 0.1f), modifier = Modifier.padding(vertical = 4.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    "Quizzes" -> {
                        item {
                            Text("ESTABLISH NEW BATTLE MODULE", fontWeight = FontWeight.Bold, color = NDCGold, fontSize = 14.sp)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text("Configure high-quality educational challenges for your users.", color = Color.Gray, fontSize = 11.sp)
                            Spacer(modifier = Modifier.height(12.dp))

                            // Main wrapped container card for clean form structure
                            Card(
                                colors = CardDefaults.cardColors(containerColor = NDCCharcoal.copy(alpha = 0.45f)),
                                border = BorderStroke(1.dp, Color.Gray.copy(alpha = 0.2f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    
                                    // SECTION 1: IDENTITY
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Edit, contentDescription = null, tint = NDCGold, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("1. IDENTITY & DETAILS", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 12.sp)
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))

                                    TextField(
                                        value = addQuizTitle,
                                        onValueChange = { addQuizTitle = it },
                                        label = { Text("Quiz Title") },
                                        placeholder = { Text("e.g. Modern Web Development") },
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                        colors = TextFieldDefaults.colors(
                                            focusedContainerColor = NDCDarkBg,
                                            unfocusedContainerColor = NDCDarkBg,
                                            focusedTextColor = Color.White,
                                            unfocusedTextColor = Color.White,
                                            focusedLabelColor = NDCGold,
                                            unfocusedLabelColor = Color.Gray,
                                            focusedIndicatorColor = NDCGreen,
                                            unfocusedIndicatorColor = Color.Gray.copy(alpha = 0.3f)
                                        ),
                                        shape = RoundedCornerShape(8.dp)
                                    )

                                    TextField(
                                        value = addQuizDesc,
                                        onValueChange = { addQuizDesc = it },
                                        label = { Text("Short Description") },
                                        placeholder = { Text("Provide clear guidance of what this quiz covers...") },
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                        colors = TextFieldDefaults.colors(
                                            focusedContainerColor = NDCDarkBg,
                                            unfocusedContainerColor = NDCDarkBg,
                                            focusedTextColor = Color.White,
                                            unfocusedTextColor = Color.White,
                                            focusedLabelColor = NDCGold,
                                            unfocusedLabelColor = Color.Gray,
                                            focusedIndicatorColor = NDCGreen,
                                            unfocusedIndicatorColor = Color.Gray.copy(alpha = 0.3f)
                                        ),
                                        shape = RoundedCornerShape(8.dp),
                                        maxLines = 3
                                    )

                                    Spacer(modifier = Modifier.height(16.dp))
                                    Divider(color = Color.Gray.copy(alpha = 0.2f))
                                    Spacer(modifier = Modifier.height(12.dp))

                                    // SECTION 2: PARAMETERS & SECURITY
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Timer, contentDescription = null, tint = NDCGold, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("2. PARAMETERS & ACCESS CONTROL", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 12.sp)
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))

                                    Row(modifier = Modifier.fillMaxWidth()) {
                                        TextField(
                                            value = addQuizMinutes,
                                            onValueChange = { addQuizMinutes = it },
                                            label = { Text("Duration (Mins)") },
                                            placeholder = { Text("10") },
                                            modifier = Modifier.weight(1f).padding(end = 4.dp),
                                            colors = TextFieldDefaults.colors(
                                                focusedContainerColor = NDCDarkBg,
                                                unfocusedContainerColor = NDCDarkBg,
                                                focusedTextColor = Color.White,
                                                unfocusedTextColor = Color.White,
                                                focusedLabelColor = NDCGold,
                                                unfocusedLabelColor = Color.Gray,
                                                focusedIndicatorColor = NDCGreen,
                                                unfocusedIndicatorColor = Color.Gray.copy(alpha = 0.3f)
                                            ),
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        TextField(
                                            value = addQuizQnNum,
                                            onValueChange = { addQuizQnNum = it },
                                            label = { Text("Total Qns") },
                                            placeholder = { Text("5") },
                                            modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
                                            colors = TextFieldDefaults.colors(
                                                focusedContainerColor = NDCDarkBg,
                                                unfocusedContainerColor = NDCDarkBg,
                                                focusedTextColor = Color.White,
                                                unfocusedTextColor = Color.White,
                                                focusedLabelColor = NDCGold,
                                                unfocusedLabelColor = Color.Gray,
                                                focusedIndicatorColor = NDCGreen,
                                                unfocusedIndicatorColor = Color.Gray.copy(alpha = 0.3f)
                                            ),
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        TextField(
                                            value = addQuizMaxAttempts,
                                            onValueChange = { addQuizMaxAttempts = it },
                                            label = { Text("Max Attempts") },
                                            placeholder = { Text("1") },
                                            modifier = Modifier.weight(1f).padding(start = 4.dp),
                                            colors = TextFieldDefaults.colors(
                                                focusedContainerColor = NDCDarkBg,
                                                unfocusedContainerColor = NDCDarkBg,
                                                focusedTextColor = Color.White,
                                                unfocusedTextColor = Color.White,
                                                focusedLabelColor = NDCGold,
                                                unfocusedLabelColor = Color.Gray,
                                                focusedIndicatorColor = NDCGreen,
                                                unfocusedIndicatorColor = Color.Gray.copy(alpha = 0.3f)
                                            ),
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    TextField(
                                        value = addQuizAccessCode,
                                        onValueChange = { addQuizAccessCode = it },
                                        label = { Text("Access Passcode") },
                                        placeholder = { Text("Leave blank if open for public access") },
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                        colors = TextFieldDefaults.colors(
                                            focusedContainerColor = NDCDarkBg,
                                            unfocusedContainerColor = NDCDarkBg,
                                            focusedTextColor = Color.White,
                                            unfocusedTextColor = Color.White,
                                            focusedLabelColor = NDCGold,
                                            unfocusedLabelColor = Color.Gray,
                                            focusedIndicatorColor = NDCGreen,
                                            unfocusedIndicatorColor = Color.Gray.copy(alpha = 0.3f)
                                        ),
                                        shape = RoundedCornerShape(8.dp)
                                    )

                                    Spacer(modifier = Modifier.height(16.dp))
                                    Divider(color = Color.Gray.copy(alpha = 0.2f))
                                    Spacer(modifier = Modifier.height(12.dp))

                                    // SECTION 3: CATEGORY & PARTNER BRANDING
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.List, contentDescription = null, tint = NDCGold, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("3. CATEGORIZATION & BRANDING", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 12.sp)
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))

                                    // Interactive Category Horizontal Scroller
                                    Text("SELECT THE CATEGORY *", fontWeight = FontWeight.Bold, color = NDCGold, fontSize = 11.sp)
                                    Spacer(modifier = Modifier.height(6.dp))

                                    if (categories.isEmpty()) {
                                        Text("No categories available. Please create one.", color = Color.Gray, fontSize = 11.sp, modifier = Modifier.padding(vertical = 4.dp))
                                    } else {
                                        LazyRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            items(categories) { cat ->
                                                val isSelected = addQuizSelectedCat == cat.id
                                                Box(
                                                    modifier = Modifier
                                                        .background(if (isSelected) NDCGreen.copy(alpha = 0.15f) else NDCDarkBg, RoundedCornerShape(12.dp))
                                                        .border(
                                                            width = 1.5.dp,
                                                            color = if (isSelected) NDCGreen else Color.Gray.copy(alpha = 0.3f),
                                                            shape = RoundedCornerShape(12.dp)
                                                        )
                                                        .clickable { addQuizSelectedCat = cat.id }
                                                        .padding(horizontal = 14.dp, vertical = 9.dp)
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        if (isSelected) {
                                                            Icon(Icons.Default.Check, contentDescription = null, tint = NDCGreen, modifier = Modifier.size(13.dp))
                                                            Spacer(modifier = Modifier.width(6.dp))
                                                        }
                                                        Text(
                                                            text = cat.categoryName,
                                                            color = if (isSelected) Color.White else Color.LightGray,
                                                            fontSize = 11.sp,
                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    // Interactive Sponsor Selector Scroller
                                    Text("SELECT SPONSOR PARTNER (OPTIONAL)", fontWeight = FontWeight.Bold, color = NDCOffWhite, fontSize = 11.sp)
                                    Spacer(modifier = Modifier.height(6.dp))

                                    LazyRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        // Option for None
                                        item {
                                            val isSelected = addQuizSelectedSponsorId.isEmpty()
                                            Box(
                                                modifier = Modifier
                                                    .background(if (isSelected) NDCGreen.copy(alpha = 0.15f) else NDCDarkBg, RoundedCornerShape(12.dp))
                                                    .border(
                                                        width = 1.5.dp,
                                                        color = if (isSelected) NDCGreen else Color.Gray.copy(alpha = 0.3f),
                                                        shape = RoundedCornerShape(12.dp)
                                                    )
                                                    .clickable {
                                                        addQuizSelectedSponsorId = ""
                                                        addQuizSponsor = ""
                                                        addQuizSponsorLogo = ""
                                                    }
                                                    .padding(horizontal = 14.dp, vertical = 9.dp)
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    if (isSelected) {
                                                        Icon(Icons.Default.Check, contentDescription = null, tint = NDCGreen, modifier = Modifier.size(13.dp))
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                    }
                                                    Text(
                                                        text = "NO SPONSOR",
                                                        color = if (isSelected) Color.White else Color.LightGray,
                                                        fontSize = 11.sp,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                                    )
                                                }
                                            }
                                        }

                                        items(sponsors) { sp ->
                                            val isSelected = addQuizSelectedSponsorId == sp.id
                                            Box(
                                                modifier = Modifier
                                                    .background(if (isSelected) NDCGreen.copy(alpha = 0.15f) else NDCDarkBg, RoundedCornerShape(12.dp))
                                                    .border(
                                                        width = 1.5.dp,
                                                        color = if (isSelected) NDCGreen else Color.Gray.copy(alpha = 0.3f),
                                                        shape = RoundedCornerShape(12.dp)
                                                    )
                                                    .clickable {
                                                        addQuizSelectedSponsorId = sp.id
                                                        addQuizSponsor = sp.name
                                                        addQuizSponsorLogo = sp.logoUrl
                                                    }
                                                    .padding(horizontal = 14.dp, vertical = 9.dp)
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    if (!sp.logoUrl.isNullOrBlank()) {
                                                        AsyncImage(
                                                            model = sp.logoUrl,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(14.dp).clip(RoundedCornerShape(2.dp))
                                                        )
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                    }
                                                    if (isSelected) {
                                                        Icon(Icons.Default.Check, contentDescription = null, tint = NDCGreen, modifier = Modifier.size(13.dp))
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                    }
                                                    Text(
                                                        text = sp.name,
                                                        color = if (isSelected) Color.White else Color.LightGray,
                                                        fontSize = 11.sp,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(14.dp))

                                    // Banner Image Upload/Viewer
                                    Text("BATTLE MODULE BANNER IMAGE (OPTIONAL)", fontWeight = FontWeight.Bold, color = NDCOffWhite, fontSize = 11.sp)
                                    Spacer(modifier = Modifier.height(6.dp))

                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = NDCDarkBg),
                                        border = BorderStroke(1.dp, Color.Gray.copy(alpha = 0.15f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            if (addQuizImg.isNotEmpty()) {
                                                AsyncImage(
                                                    model = addQuizImg,
                                                    contentDescription = "Selected Banner",
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(115.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(NDCCharcoal),
                                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                                )
                                                Spacer(modifier = Modifier.height(8.dp))
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.Center
                                                ) {
                                                    OutlinedButton(
                                                        onClick = { quizImagePickerLauncher.launch("image/*") },
                                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NDCGreen),
                                                        border = BorderStroke(1.dp, NDCGreen),
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                                        modifier = Modifier.height(28.dp)
                                                    ) {
                                                        Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(12.dp))
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text("Change", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    OutlinedButton(
                                                        onClick = { addQuizImg = "" },
                                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NDCRed),
                                                        border = BorderStroke(1.dp, NDCRed),
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                                        modifier = Modifier.height(28.dp)
                                                    ) {
                                                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(12.dp))
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text("Remove", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Default.Image,
                                                    contentDescription = null,
                                                    tint = Color.Gray,
                                                    modifier = Modifier.size(32.dp)
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text("No image uploaded", color = Color.Gray, fontSize = 11.sp)
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Button(
                                                    onClick = { quizImagePickerLauncher.launch("image/*") },
                                                    colors = ButtonDefaults.buttonColors(containerColor = NDCGreen),
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                                    modifier = Modifier.height(30.dp)
                                                ) {
                                                    Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(14.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Upload Banner", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(16.dp))

                                    // Submit Button
                                    Button(
                                        onClick = {
                                            if (addQuizTitle.trim().isEmpty() || addQuizSelectedCat.isEmpty()) {
                                                Toast.makeText(context, "Fill in the quiz title and select a category", Toast.LENGTH_SHORT).show()
                                            } else {
                                                quizViewModel.createQuiz(
                                                    title = addQuizTitle.trim(),
                                                    desc = addQuizDesc.trim(),
                                                    imageUrl = addQuizImg,
                                                    sponsor = addQuizSponsor,
                                                    sponsorLogo = addQuizSponsorLogo,
                                                    categoryId = addQuizSelectedCat,
                                                    accessCode = addQuizAccessCode.trim(),
                                                    timeLimit = addQuizMinutes.toIntOrNull() ?: 5,
                                                    totalQuests = addQuizQnNum.toIntOrNull() ?: 5,
                                                    sponsorId = addQuizSelectedSponsorId,
                                                    maxAttempts = addQuizMaxAttempts.toIntOrNull() ?: 1,
                                                    onCreated = { newQuiz ->
                                                        selectedQuizIdForQuestions = newQuiz.id
                                                    }
                                                )
                                                addQuizTitle = ""
                                                addQuizDesc = ""
                                                addQuizImg = ""
                                                addQuizSelectedCat = ""
                                                addQuizSelectedSponsorId = ""
                                                addQuizSponsor = ""
                                                addQuizSponsorLogo = ""
                                                addQuizMinutes = "5"
                                                addQuizQnNum = "5"
                                                addQuizMaxAttempts = "1"
                                                addQuizAccessCode = ""
                                                Toast.makeText(context, "Quiz Module Established! Proceed to add questions below.", Toast.LENGTH_LONG).show()
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = NDCGreen),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.fillMaxWidth().height(44.dp)
                                    ) {
                                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("ESTABLISH BATTLE MODULE & PROCEED TO QUESTIONS", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 12.sp)
                                    }

                                }
                            }

                            Spacer(modifier = Modifier.height(24.dp))
                            Divider(color = Color.LightGray.copy(alpha = 0.2f))
                            Spacer(modifier = Modifier.height(24.dp))

                            // CSV & Manual Questions Manager
                            Text("MANAGE BATTLE QUESTIONS & CONTENT", fontWeight = FontWeight.Bold, color = NDCGold, fontSize = 13.sp)
                            Spacer(modifier = Modifier.height(6.dp))

                            if (selectedQuizIdForQuestions == null) {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                    border = BorderStroke(1.dp, Color.Gray.copy(alpha = 0.5f))
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.HelpOutline, contentDescription = null, tint = NDCGold, modifier = Modifier.size(20.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("SELECT A BATTLE MODULE TO MANAGE QUESTIONS", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 13.sp)
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text("Select an existing module below or establish a new quiz module above to add, edit, or import questions:", color = Color.LightGray, fontSize = 11.sp)
                                        Spacer(modifier = Modifier.height(12.dp))

                                        if (quizzes.isEmpty()) {
                                            Text("No quiz modules established yet. Create one above to get started!", color = Color.Gray, fontSize = 11.sp)
                                        } else {
                                            Box(modifier = Modifier.fillMaxWidth()) {
                                                OutlinedButton(
                                                    onClick = { selectQuizDropdownExpanded = true },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                                    border = BorderStroke(1.dp, NDCGold),
                                                    shape = RoundedCornerShape(8.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text("Select Quiz Module to Add/Manage Questions...", color = Color.White, fontSize = 12.sp)
                                                        Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = NDCGold)
                                                    }
                                                }
                                                DropdownMenu(
                                                    expanded = selectQuizDropdownExpanded,
                                                    onDismissRequest = { selectQuizDropdownExpanded = false },
                                                    modifier = Modifier.background(NDCCharcoal).fillMaxWidth(0.9f)
                                                ) {
                                                    quizzes.forEach { qz ->
                                                        DropdownMenuItem(
                                                            text = {
                                                                Column {
                                                                    Text(qz.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                                    Text("${qz.totalQuestions} target questions • ${qz.timeLimitMinutes} mins", color = Color.Gray, fontSize = 10.sp)
                                                                }
                                                            },
                                                            onClick = {
                                                                selectedQuizIdForQuestions = qz.id
                                                                selectQuizDropdownExpanded = false
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                val targetQuizSelected = quizzes.find { it.id == selectedQuizIdForQuestions }
                                if (targetQuizSelected == null) {
                                    selectedQuizIdForQuestions = null
                                } else {
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = NDCCharcoal.copy(alpha = 0.5f)),
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                        border = BorderStroke(1.dp, NDCGold)
                                    ) {
                                        Column(modifier = Modifier.padding(16.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Surface(
                                                            color = NDCGreen,
                                                            shape = RoundedCornerShape(4.dp),
                                                            modifier = Modifier.padding(end = 6.dp)
                                                        ) {
                                                            Text("STEP 2", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                                        }
                                                        Text("ACTIVE MODULE TARGET:", color = NDCGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                    Spacer(modifier = Modifier.height(2.dp))
                                                    Text(targetQuizSelected.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                                }
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    OutlinedButton(
                                                        onClick = { selectQuizDropdownExpanded = true },
                                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NDCGold),
                                                        border = BorderStroke(1.dp, NDCGold),
                                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                        modifier = Modifier.height(32.dp)
                                                    ) {
                                                        Text("Switch Quiz", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    IconButton(onClick = {
                                                        selectedQuizIdForQuestions = null
                                                        editingQuestionId = null
                                                        manualQnText = ""
                                                        manualQnOptA = ""
                                                        manualQnOptB = ""
                                                        manualQnOptC = ""
                                                        manualQnOptD = ""
                                                        manualQnCorrectAnswer = "A"
                                                        manualQnExplanation = ""
                                                        manualQnImageUrl = ""
                                                    }) {
                                                        Icon(Icons.Default.Close, contentDescription = "Deselect", tint = NDCRed)
                                                    }
                                                }
                                            }
                                            Box(modifier = Modifier.fillMaxWidth()) {
                                                DropdownMenu(
                                                    expanded = selectQuizDropdownExpanded,
                                                    onDismissRequest = { selectQuizDropdownExpanded = false },
                                                    modifier = Modifier.background(NDCCharcoal).fillMaxWidth(0.9f)
                                                ) {
                                                    quizzes.forEach { qz ->
                                                        DropdownMenuItem(
                                                            text = {
                                                                Column {
                                                                    Text(qz.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                                    Text("${qz.totalQuestions} target questions • ${qz.timeLimitMinutes} mins", color = Color.Gray, fontSize = 10.sp)
                                                                }
                                                            },
                                                            onClick = {
                                                                selectedQuizIdForQuestions = qz.id
                                                                selectQuizDropdownExpanded = false
                                                            }
                                                        )
                                                    }
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(16.dp))
                                            Divider(color = Color.Gray.copy(alpha = 0.5f))
                                            Spacer(modifier = Modifier.height(12.dp))

                                            // Sub-Section A: Manual Question Builder
                                            Text(
                                                text = if (editingQuestionId == null) "METHOD A: MANUAL QUESTION CREATION" else "METHOD A: EDITING ACTIVE QUESTION",
                                                color = NDCGold,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp
                                            )
                                            Spacer(modifier = Modifier.height(8.dp))

                                            TextField(
                                                value = manualQnText,
                                                onValueChange = { manualQnText = it },
                                                label = { Text("Question Text") },
                                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                            )

                                            Row(modifier = Modifier.fillMaxWidth()) {
                                                TextField(
                                                    value = manualQnOptA,
                                                    onValueChange = { manualQnOptA = it },
                                                    label = { Text("Option A") },
                                                    modifier = Modifier.weight(1f).padding(horizontal = 4.dp, vertical = 4.dp)
                                                )
                                                TextField(
                                                    value = manualQnOptB,
                                                    onValueChange = { manualQnOptB = it },
                                                    label = { Text("Option B") },
                                                    modifier = Modifier.weight(1f).padding(horizontal = 4.dp, vertical = 4.dp)
                                                )
                                            }

                                            Row(modifier = Modifier.fillMaxWidth()) {
                                                TextField(
                                                    value = manualQnOptC,
                                                    onValueChange = { manualQnOptC = it },
                                                    label = { Text("Option C") },
                                                    modifier = Modifier.weight(1f).padding(horizontal = 4.dp, vertical = 4.dp)
                                                )
                                                TextField(
                                                    value = manualQnOptD,
                                                    onValueChange = { manualQnOptD = it },
                                                    label = { Text("Option D") },
                                                    modifier = Modifier.weight(1f).padding(horizontal = 4.dp, vertical = 4.dp)
                                                )
                                            }

                                            // Correct Answer Dropdown
                                            Text("CORRECT ANSWER CHOICE", color = NDCOffWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
                                            Box(modifier = Modifier.fillMaxWidth()) {
                                                OutlinedButton(
                                                    onClick = { manualQnCorrectDropdownExpanded = true },
                                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                                    border = BorderStroke(1.dp, Color.Gray),
                                                    shape = RoundedCornerShape(12.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text("Option $manualQnCorrectAnswer", color = Color.White)
                                                        Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = NDCGold)
                                                    }
                                                }
                                                DropdownMenu(
                                                    expanded = manualQnCorrectDropdownExpanded,
                                                    onDismissRequest = { manualQnCorrectDropdownExpanded = false },
                                                    modifier = Modifier.background(NDCCharcoal)
                                                ) {
                                                    listOf("A", "B", "C", "D").forEach { opt ->
                                                        DropdownMenuItem(
                                                            text = { Text("Option $opt", color = Color.White) },
                                                            onClick = {
                                                                manualQnCorrectAnswer = opt
                                                                manualQnCorrectDropdownExpanded = false
                                                            }
                                                        )
                                                    }
                                                }
                                            }

                                            TextField(
                                                value = manualQnExplanation,
                                                onValueChange = { manualQnExplanation = it },
                                                label = { Text("Explanation (Optional but recommended)") },
                                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                            )

                                            TextField(
                                                value = manualQnImageUrl,
                                                onValueChange = { manualQnImageUrl = it },
                                                label = { Text("Question Image URL (Optional)") },
                                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                            )

                                            // Fast presets
                                            Text("CHOOSE AN IMAGE PRESET:", color = NDCGold, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp, bottom = 4.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                val presets = listOf(
                                                    "Math Graph" to "https://images.unsplash.com/photo-1635070041078-e363dbe005cb?auto=format&fit=crop&w=400&q=80",
                                                    "Chemistry" to "https://images.unsplash.com/photo-1603126857599-f6e157fa2fe6?auto=format&fit=crop&w=400&q=80",
                                                    "Geography Map" to "https://images.unsplash.com/photo-1524661135-423995f22d0b?auto=format&fit=crop&w=400&q=80",
                                                    "Technology Code" to "https://images.unsplash.com/photo-1607799279861-4dd421887fb3?auto=format&fit=crop&w=400&q=80",
                                                    "Astro Nebula" to "https://images.unsplash.com/photo-1506318137071-a8e063b4bec0?auto=format&fit=crop&w=400&q=80"
                                                )
                                                presets.forEach { (name, url) ->
                                                    AssistChip(
                                                        onClick = { manualQnImageUrl = url },
                                                        label = { Text(name, fontSize = 10.sp) },
                                                        colors = AssistChipDefaults.assistChipColors(
                                                            labelColor = Color.White,
                                                            containerColor = if (manualQnImageUrl == url) NDCGreen.copy(alpha = 0.4f) else NDCCharcoal
                                                        )
                                                    )
                                                }
                                            }

                                            if (manualQnImageUrl.isNotEmpty()) {
                                                Spacer(modifier = Modifier.height(4.dp))
                                                androidx.compose.foundation.Image(
                                                    painter = coil.compose.rememberAsyncImagePainter(manualQnImageUrl),
                                                    contentDescription = "Preview",
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(120.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(NDCDarkBg),
                                                    contentScale = androidx.compose.ui.layout.ContentScale.Fit
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                            }

                                            Spacer(modifier = Modifier.height(10.dp))

                                            if (editingQuestionId == null) {
                                                Button(
                                                    onClick = {
                                                        if (manualQnText.isEmpty() || manualQnOptA.isEmpty() || manualQnOptB.isEmpty()) {
                                                            Toast.makeText(context, "Filled questions and at least options A & B", Toast.LENGTH_SHORT).show()
                                                        } else {
                                                            quizViewModel.addManualQuestion(
                                                                quizId = selectedQuizIdForQuestions!!,
                                                                questionText = manualQnText,
                                                                optionA = manualQnOptA,
                                                                optionB = manualQnOptB,
                                                                optionC = manualQnOptC,
                                                                optionD = manualQnOptD,
                                                                correctAnswer = manualQnCorrectAnswer,
                                                                explanation = manualQnExplanation,
                                                                imageUrl = manualQnImageUrl
                                                            )
                                                            manualQnText = ""
                                                            manualQnOptA = ""
                                                            manualQnOptB = ""
                                                            manualQnOptC = ""
                                                            manualQnOptD = ""
                                                            manualQnCorrectAnswer = "A"
                                                            manualQnExplanation = ""
                                                            manualQnImageUrl = ""
                                                            Toast.makeText(context, "Question added securely", Toast.LENGTH_SHORT).show()
                                                        }
                                                    },
                                                    colors = ButtonDefaults.buttonColors(containerColor = NDCGreen),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Text("RECORD MANUAL QUESTION", fontWeight = FontWeight.Bold)
                                                }
                                            } else {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Button(
                                                        onClick = {
                                                            editingQuestionId = null
                                                            manualQnText = ""
                                                            manualQnOptA = ""
                                                            manualQnOptB = ""
                                                            manualQnOptC = ""
                                                            manualQnOptD = ""
                                                            manualQnCorrectAnswer = "A"
                                                            manualQnExplanation = ""
                                                            manualQnImageUrl = ""
                                                        },
                                                        colors = ButtonDefaults.buttonColors(containerColor = Color.Gray),
                                                        modifier = Modifier.weight(0.4f)
                                                    ) {
                                                        Text("CANCEL")
                                                    }
                                                    Button(
                                                        onClick = {
                                                            if (manualQnText.isEmpty() || manualQnOptA.isEmpty() || manualQnOptB.isEmpty()) {
                                                                Toast.makeText(context, "Filled questions and at least options A & B", Toast.LENGTH_SHORT).show()
                                                            } else {
                                                                quizViewModel.updateManualQuestion(
                                                                    id = editingQuestionId!!,
                                                                    quizId = selectedQuizIdForQuestions!!,
                                                                    questionText = manualQnText,
                                                                    optionA = manualQnOptA,
                                                                    optionB = manualQnOptB,
                                                                    optionC = manualQnOptC,
                                                                    optionD = manualQnOptD,
                                                                    correctAnswer = manualQnCorrectAnswer,
                                                                    explanation = manualQnExplanation,
                                                                    imageUrl = manualQnImageUrl
                                                                )
                                                                editingQuestionId = null
                                                                manualQnText = ""
                                                                manualQnOptA = ""
                                                                manualQnOptB = ""
                                                                manualQnOptC = ""
                                                                manualQnOptD = ""
                                                                manualQnCorrectAnswer = "A"
                                                                manualQnExplanation = ""
                                                                manualQnImageUrl = ""
                                                                Toast.makeText(context, "Question updated securely", Toast.LENGTH_SHORT).show()
                                                            }
                                                        },
                                                        colors = ButtonDefaults.buttonColors(containerColor = NDCGold),
                                                        modifier = Modifier.weight(0.6f)
                                                    ) {
                                                        Text("SAVE CHANGES", fontWeight = FontWeight.Bold, color = Color.Black)
                                                    }
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(16.dp))
                                            Divider(color = Color.Gray.copy(alpha = 0.5f))
                                            Spacer(modifier = Modifier.height(16.dp))

                                            // Sub-Section B: CSV Batch Importer
                                            Text("METHOD B: CSV QUESTIONS BATCH IMPORT", color = NDCGold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                            Text("Format: Question,OptionA,OptionB,OptionC,OptionD,Answer,Explanation", color = Color.LightGray, fontSize = 11.sp)
                                            Spacer(modifier = Modifier.height(8.dp))

                                            TextField(
                                                value = csvText,
                                                onValueChange = { csvText = it },
                                                placeholder = { Text("Paste CSV formatted lines here...") },
                                                modifier = Modifier.fillMaxWidth().height(100.dp),
                                                maxLines = 5,
                                                colors = TextFieldDefaults.colors(
                                                    focusedContainerColor = NDCCharcoal, unfocusedContainerColor = NDCCharcoal,
                                                    focusedTextColor = Color.White, unfocusedTextColor = Color.White
                                                )
                                            )

                                            Spacer(modifier = Modifier.height(8.dp))

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Button(
                                                    onClick = { quizViewModel.parseAndPreviewCSV(csvText) },
                                                    colors = ButtonDefaults.buttonColors(containerColor = NDCGreen)
                                                ) {
                                                    Text("PREVIEW CSV")
                                                }
                                                Button(
                                                    onClick = {
                                                        quizViewModel.saveImportedQuestions(selectedQuizIdForQuestions!!)
                                                        csvText = ""
                                                        Toast.makeText(context, "Batch uploaded to secure datastore", Toast.LENGTH_SHORT).show()
                                                    },
                                                    enabled = cvsErr == null && cvsPreview.isNotEmpty(),
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = NDCGold,
                                                        disabledContainerColor = Color.Gray
                                                    )
                                                ) {
                                                    Text("COMMIT CSV LOAD")
                                                }
                                            }

                                            cvsErr?.let {
                                                Spacer(modifier = Modifier.height(8.dp))
                                                Text("Error: $it", color = Color.Red, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }

                                            if (cvsPreview.isNotEmpty()) {
                                                Spacer(modifier = Modifier.height(8.dp))
                                                Text("PREVIEW BATCH (${cvsPreview.size} Rows):", color = NDCGreen, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                                cvsPreview.forEach { q ->
                                                    Text("• ${q.questionText} (Ans: ${q.correctAnswer})", color = Color.White, fontSize = 10.sp)
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(16.dp))
                                            Divider(color = Color.Gray.copy(alpha = 0.5f))
                                            Spacer(modifier = Modifier.height(16.dp))

                                            // Sub-Section C: Live Active Question logs
                                            val liveQuestionsFlow = remember(selectedQuizIdForQuestions) { quizViewModel.getQuestionsForQuiz(selectedQuizIdForQuestions!!) }
                                            val liveQuestions by liveQuestionsFlow.collectAsStateWithLifecycle(initialValue = emptyList())

                                            Text("ACTIVE QUESTIONS IN THIS MODULE (${liveQuestions.size})", color = NDCGold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                            Spacer(modifier = Modifier.height(8.dp))

                                            if (liveQuestions.isEmpty()) {
                                                Text("No questions recorded in this module yet. Add using Method A or B.", color = Color.LightGray, fontSize = 11.sp)
                                            } else {
                                                liveQuestions.forEachIndexed { index, q ->
                                                    Card(
                                                        colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
                                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                                        border = BorderStroke(1.dp, Color.Gray.copy(alpha = 0.3f))
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(8.dp),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Column(modifier = Modifier.weight(1f)) {
                                                                Text("${index + 1}. ${q.questionText}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                                                if (q.imageUrl.isNotEmpty()) {
                                                                    Spacer(modifier = Modifier.height(4.dp))
                                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                                        Icon(Icons.Default.Image, contentDescription = null, tint = NDCGold, modifier = Modifier.size(12.dp))
                                                                        Spacer(modifier = Modifier.width(4.dp))
                                                                        Text("Attachment Included", color = NDCGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                                    }
                                                                }
                                                                Text("Correct: Option ${q.correctAnswer} • A: ${q.optionA} • B: ${q.optionB}", color = Color.LightGray, fontSize = 10.sp)
                                                            }
                                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                                IconButton(onClick = {
                                                                    editingQuestionId = q.id
                                                                    manualQnText = q.questionText
                                                                    manualQnOptA = q.optionA
                                                                    manualQnOptB = q.optionB
                                                                    manualQnOptC = q.optionC
                                                                    manualQnOptD = q.optionD
                                                                    manualQnCorrectAnswer = q.correctAnswer
                                                                    manualQnExplanation = q.explanation
                                                                    manualQnImageUrl = q.imageUrl
                                                                    Toast.makeText(context, "Populated question details above for editing.", Toast.LENGTH_SHORT).show()
                                                                }) {
                                                                    Icon(Icons.Default.Edit, contentDescription = "Edit Question", tint = NDCGold, modifier = Modifier.size(16.dp))
                                                                }
                                                                IconButton(onClick = { quizViewModel.deleteManualQuestion(q.id, selectedQuizIdForQuestions!!) }) {
                                                                    Icon(Icons.Default.Delete, contentDescription = "Delete Question", tint = NDCRed, modifier = Modifier.size(16.dp))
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

                            Spacer(modifier = Modifier.height(24.dp))
                            Divider(color = Color.LightGray)
                            Spacer(modifier = Modifier.height(16.dp))

                            Text("CURRENT REGISTERED BATTLES", fontWeight = FontWeight.Bold, color = NDCOffWhite, fontSize = 13.sp)
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        // Curremt quizzes list
                        items(quizzes) { q ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(q.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text("Access Code: ${q.accessCode.ifEmpty { "None (Public)" }}", color = NDCGold, fontSize = 11.sp)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Box(
                                                modifier = Modifier
                                                    .background(if (q.active) NDCGreen.copy(alpha = 0.2f) else Color.Gray.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = if (q.active) "ACTIVE" else "DEACTIVATED",
                                                    color = if (q.active) NDCGreen else Color.Gray,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = { quizViewModel.toggleQuizActive(q.id) }) {
                                            Icon(
                                                imageVector = if (q.active) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                                contentDescription = if (q.active) "Deactivate" else "Activate",
                                                tint = if (q.active) NDCGreen else Color.Gray
                                            )
                                        }
                                        IconButton(onClick = { selectedQuizIdForQuestions = q.id }) {
                                            Icon(Icons.Default.Build, contentDescription = "Manage Questions", tint = NDCGold)
                                        }
                                        IconButton(onClick = { quizViewModel.deleteQuiz(q.id) }) {
                                            Icon(Icons.Default.Delete, contentDescription = null, tint = NDCRed)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    "Leaderboards" -> {
                        item {
                            Text("ADMIN LEADERBOARD CONTROL CENTER", fontWeight = FontWeight.Bold, color = NDCGold, fontSize = 14.sp)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text("Analyze participant performance, apply custom security filters, and manage score records dynamically.", color = Color.Gray, fontSize = 11.sp)
                            Spacer(modifier = Modifier.height(16.dp))

                            // Action & Control Panel
                            Card(
                                colors = CardDefaults.cardColors(containerColor = NDCCharcoal.copy(alpha = 0.45f)),
                                border = BorderStroke(1.dp, Color.Gray.copy(alpha = 0.2f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.FilterList, contentDescription = null, tint = NDCGold, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("ADVANCED DATABASE FILTERS", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 12.sp)
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))

                                    // Filter Row 1: Quiz & Category Dropdowns
                                    Row(modifier = Modifier.fillMaxWidth()) {
                                        // Quiz Filter
                                        Box(modifier = Modifier.weight(1f).padding(end = 4.dp)) {
                                            OutlinedButton(
                                                onClick = { adminQuizDropdownExpanded = true },
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                                border = BorderStroke(1.dp, Color.Gray.copy(alpha = 0.4f)),
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier.fillMaxWidth().height(42.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                                            ) {
                                                val selQuizName = quizzes.find { it.id == adminLeaderboardSelectedQuizId }?.title ?: "All Quizzes"
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = if (selQuizName.length > 15) selQuizName.take(12) + "..." else selQuizName,
                                                        color = Color.White,
                                                        fontSize = 11.sp
                                                    )
                                                    Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = NDCGold, modifier = Modifier.size(14.dp))
                                                }
                                            }
                                            DropdownMenu(
                                                expanded = adminQuizDropdownExpanded,
                                                onDismissRequest = { adminQuizDropdownExpanded = false },
                                                modifier = Modifier.background(NDCCharcoal)
                                            ) {
                                                DropdownMenuItem(
                                                    text = { Text("All Quizzes", color = Color.White, fontSize = 12.sp) },
                                                    onClick = {
                                                        adminLeaderboardSelectedQuizId = null
                                                        adminQuizDropdownExpanded = false
                                                    }
                                                )
                                                quizzes.forEach { q ->
                                                    DropdownMenuItem(
                                                        text = { Text(q.title, color = Color.White, fontSize = 12.sp) },
                                                        onClick = {
                                                            adminLeaderboardSelectedQuizId = q.id
                                                            // Clear category filter to prevent conflicts in default DAO flow
                                                            adminLeaderboardSelectedCategoryId = null
                                                            adminQuizDropdownExpanded = false
                                                        }
                                                    )
                                                }
                                            }
                                        }

                                        // Category Filter
                                        Box(modifier = Modifier.weight(1f).padding(start = 4.dp)) {
                                            OutlinedButton(
                                                onClick = { adminCategoryDropdownExpanded = true },
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                                border = BorderStroke(1.dp, Color.Gray.copy(alpha = 0.4f)),
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier.fillMaxWidth().height(42.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                                            ) {
                                                val selCatName = categories.find { it.id == adminLeaderboardSelectedCategoryId }?.categoryName ?: "All Categories"
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = if (selCatName.length > 15) selCatName.take(12) + "..." else selCatName,
                                                        color = Color.White,
                                                        fontSize = 11.sp
                                                    )
                                                    Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = NDCGold, modifier = Modifier.size(14.dp))
                                                }
                                            }
                                            DropdownMenu(
                                                expanded = adminCategoryDropdownExpanded,
                                                onDismissRequest = { adminCategoryDropdownExpanded = false },
                                                modifier = Modifier.background(NDCCharcoal)
                                            ) {
                                                DropdownMenuItem(
                                                    text = { Text("All Categories", color = Color.White, fontSize = 12.sp) },
                                                    onClick = {
                                                        adminLeaderboardSelectedCategoryId = null
                                                        adminCategoryDropdownExpanded = false
                                                    }
                                                )
                                                categories.forEach { c ->
                                                    DropdownMenuItem(
                                                        text = { Text(c.categoryName, color = Color.White, fontSize = 12.sp) },
                                                        onClick = {
                                                            adminLeaderboardSelectedCategoryId = c.id
                                                            // Clear quiz selection to prevent conflicts in default DAO flow
                                                            adminLeaderboardSelectedQuizId = null
                                                            adminCategoryDropdownExpanded = false
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    // Filter Row 2: Regions & Timeframe Filters
                                    Row(modifier = Modifier.fillMaxWidth()) {
                                        // Region Selector Dropdown
                                        Box(modifier = Modifier.weight(1f).padding(end = 4.dp)) {
                                            OutlinedButton(
                                                onClick = { adminRegionDropdownExpanded = true },
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                                border = BorderStroke(1.dp, Color.Gray.copy(alpha = 0.4f)),
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier.fillMaxWidth().height(42.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = adminLeaderboardSelectedRegion,
                                                        color = Color.White,
                                                        fontSize = 11.sp
                                                    )
                                                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = NDCGold, modifier = Modifier.size(14.dp))
                                                }
                                            }
                                            DropdownMenu(
                                                expanded = adminRegionDropdownExpanded,
                                                onDismissRequest = { adminRegionDropdownExpanded = false },
                                                modifier = Modifier.background(NDCCharcoal)
                                            ) {
                                                DropdownMenuItem(
                                                    text = { Text("All Regions", color = Color.White, fontSize = 12.sp) },
                                                    onClick = {
                                                        adminLeaderboardSelectedRegion = "All Regions"
                                                        adminRegionDropdownExpanded = false
                                                    }
                                                )
                                                authViewModel.regionsList.forEach { r ->
                                                    DropdownMenuItem(
                                                        text = { Text(r, color = Color.White, fontSize = 12.sp) },
                                                        onClick = {
                                                            adminLeaderboardSelectedRegion = r
                                                            adminRegionDropdownExpanded = false
                                                        }
                                                    )
                                                }
                                            }
                                        }

                                        // Period selection Segment Row inside Outlined Box
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(start = 4.dp)
                                                .background(NDCDarkBg, RoundedCornerShape(8.dp))
                                                .border(1.dp, Color.Gray.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                                .padding(2.dp),
                                            horizontalArrangement = Arrangement.SpaceEvenly
                                        ) {
                                            val prds = listOf("Global", "Weekly", "Monthly")
                                            prds.forEach { p ->
                                                val isSelected = adminLeaderboardPeriod == p
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .background(if (isSelected) NDCGreen else Color.Transparent, RoundedCornerShape(6.dp))
                                                        .clickable { adminLeaderboardPeriod = p }
                                                        .padding(vertical = 8.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(p, color = if (isSelected) Color.White else Color.Gray, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    // Participant / Location Text Filter
                                    TextField(
                                        value = adminLeaderboardSearchQuery,
                                        onValueChange = { adminLeaderboardSearchQuery = it },
                                        label = { Text("Search by Candidate Name or Constituency") },
                                        placeholder = { Text("e.g. Samuel, Tamale...") },
                                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = NDCGold, modifier = Modifier.size(16.dp)) },
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = TextFieldDefaults.colors(
                                            focusedContainerColor = NDCDarkBg,
                                            unfocusedContainerColor = NDCDarkBg,
                                            focusedTextColor = Color.White,
                                            unfocusedTextColor = Color.White,
                                            focusedLabelColor = NDCGold,
                                            unfocusedLabelColor = Color.Gray,
                                            focusedIndicatorColor = NDCGreen,
                                            unfocusedIndicatorColor = Color.Gray.copy(alpha = 0.3f)
                                        ),
                                        shape = RoundedCornerShape(8.dp),
                                        singleLine = true
                                    )

                                    Spacer(modifier = Modifier.height(14.dp))
                                    Divider(color = Color.Gray.copy(alpha = 0.15f))
                                    Spacer(modifier = Modifier.height(12.dp))

                                    // EXPORT & REPORT SHARING SECTION
                                    Text("REPORTS & EXPORTS", fontWeight = FontWeight.Bold, color = NDCGold, fontSize = 11.sp)
                                    Spacer(modifier = Modifier.height(6.dp))

                                    Button(
                                        onClick = {
                                            val filteredEntities = adminLeaderboardEntries.filter { item ->
                                                val matchesSearch = adminLeaderboardSearchQuery.isBlank() || 
                                                    item.userFullName.contains(adminLeaderboardSearchQuery, ignoreCase = true) ||
                                                    item.constituency.contains(adminLeaderboardSearchQuery, ignoreCase = true)
                                                
                                                val matchesRegion = adminLeaderboardSelectedRegion == "All Regions" || 
                                                    item.region.equals(adminLeaderboardSelectedRegion, ignoreCase = true)

                                                matchesSearch && matchesRegion
                                            }
                                            exportLeaderboardToPdf(
                                                context = context,
                                                leaderboardToExport = filteredEntities,
                                                users = users,
                                                quizzes = quizzes,
                                                categories = categories,
                                                filterQuizId = adminLeaderboardSelectedQuizId,
                                                filterCategoryId = adminLeaderboardSelectedCategoryId,
                                                filterRegion = adminLeaderboardSelectedRegion,
                                                filterPeriod = adminLeaderboardPeriod
                                            )
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = NDCGreen),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.fillMaxWidth().height(40.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(15.dp), tint = Color.White)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("SHARE FILTERED LEADERBOARD (PDF)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(14.dp))
                                    Divider(color = Color.Gray.copy(alpha = 0.15f))
                                    Spacer(modifier = Modifier.height(12.dp))

                                    // PURGING / CLEARING OPTIONS ROW
                                    Text("ADMINISTRATIVE PURGING ACTIONS", fontWeight = FontWeight.Bold, color = NDCRed, fontSize = 11.sp)
                                    Spacer(modifier = Modifier.height(6.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        // Option 1: Purge Current Filter View
                                        Button(
                                            onClick = {
                                                when {
                                                    adminLeaderboardSelectedQuizId != null -> {
                                                        showConfirmClearQuizLeaderboard = adminLeaderboardSelectedQuizId
                                                    }
                                                    adminLeaderboardSelectedCategoryId != null -> {
                                                        showConfirmClearCategoryLeaderboard = adminLeaderboardSelectedCategoryId
                                                    }
                                                    else -> {
                                                        showConfirmClearAllLeaderboard = true
                                                    }
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = NDCRed.copy(alpha = 0.15f), contentColor = NDCRed),
                                            border = BorderStroke(1.dp, NDCRed),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.weight(1f).height(36.dp),
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(13.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                val clearActionLabel = when {
                                                    adminLeaderboardSelectedQuizId != null -> "Purge Quiz Board"
                                                    adminLeaderboardSelectedCategoryId != null -> "Purge Category Board"
                                                    else -> "Purge All Records"
                                                }
                                                Text(clearActionLabel, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }

                                        // Option 2: Total Reset / Factory Purge
                                        if (adminLeaderboardSelectedQuizId != null || adminLeaderboardSelectedCategoryId != null) {
                                            Button(
                                                onClick = { showConfirmClearAllLeaderboard = true },
                                                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = Color.Gray),
                                                border = BorderStroke(1.dp, Color.Gray.copy(alpha = 0.5f)),
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier.weight(1f).height(36.dp),
                                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Default.Warning, contentDescription = null, modifier = Modifier.size(13.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Full DB Purge", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(20.dp))

                            // List entries count header
                            val filteredEntities = adminLeaderboardEntries.filter { item ->
                                val matchesSearch = adminLeaderboardSearchQuery.isBlank() || 
                                    item.userFullName.contains(adminLeaderboardSearchQuery, ignoreCase = true) ||
                                    item.constituency.contains(adminLeaderboardSearchQuery, ignoreCase = true)
                                
                                val matchesRegion = adminLeaderboardSelectedRegion == "All Regions" || 
                                    item.region.equals(adminLeaderboardSelectedRegion, ignoreCase = true)

                                matchesSearch && matchesRegion
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "LEADERBOARD REGISTRY (${filteredEntities.size} RECORDS)",
                                    fontWeight = FontWeight.Bold,
                                    color = NDCOffWhite,
                                    fontSize = 12.sp
                                )
                                if (filteredEntities.isNotEmpty()) {
                                    Text(
                                        text = "Top Rank 1st",
                                        color = NDCGold,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))

                            if (filteredEntities.isEmpty()) {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = NDCCharcoal.copy(alpha = 0.2f)),
                                    border = BorderStroke(1.dp, Color.Gray.copy(alpha = 0.15f)),
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(24.dp).fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(Icons.Default.Leaderboard, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(36.dp))
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text("No leaderboard records matches specified parameters.", color = Color.Gray, fontSize = 12.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                                    }
                                }
                            }

                            // ----------------------------------------
                            // Leaderboard Action Dialogs (Inside first item block of tab)
                            // ----------------------------------------
                            if (showConfirmClearAllLeaderboard) {
                                AlertDialog(
                                    onDismissRequest = { showConfirmClearAllLeaderboard = false },
                                    containerColor = NDCCharcoal,
                                    title = { Text("PURGE ALL LEADERBOARDS", color = NDCRed, fontWeight = FontWeight.Bold, fontSize = 16.sp) },
                                    text = { Text("Are you absolutely sure you want to permanently clear the ENTIRE leaderboard registry? This will wipe out all user exam scores, ranks, and records globally.", color = Color.White, fontSize = 13.sp) },
                                    confirmButton = {
                                        TextButton(
                                            onClick = {
                                                quizViewModel.clearLeaderboardRecords(null, null)
                                                Toast.makeText(context, "All leaderboard records cleared successfully", Toast.LENGTH_SHORT).show()
                                                showConfirmClearAllLeaderboard = false
                                            }
                                        ) {
                                            Text("CONFIRM PURGE", color = NDCRed, fontWeight = FontWeight.Bold)
                                        }
                                    },
                                    dismissButton = {
                                        TextButton(onClick = { showConfirmClearAllLeaderboard = false }) {
                                            Text("CANCEL", color = Color.White)
                                        }
                                    }
                                )
                            }

                            showConfirmClearQuizLeaderboard?.let { qId ->
                                val quizTitle = quizzes.find { it.id == qId }?.title ?: "Selected Quiz"
                                AlertDialog(
                                    onDismissRequest = { showConfirmClearQuizLeaderboard = null },
                                    containerColor = NDCCharcoal,
                                    title = { Text("CLEAR QUIZ LEADERBOARD", color = NDCRed, fontWeight = FontWeight.Bold, fontSize = 16.sp) },
                                    text = { Text("Are you sure you want to clear leaderboard records specifically for '$quizTitle'? Other quizzes will not be impacted.", color = Color.White, fontSize = 13.sp) },
                                    confirmButton = {
                                        TextButton(
                                            onClick = {
                                                quizViewModel.clearLeaderboardRecords(qId, null)
                                                Toast.makeText(context, "Quiz leaderboard cleared successfully", Toast.LENGTH_SHORT).show()
                                                showConfirmClearQuizLeaderboard = null
                                            }
                                        ) {
                                            Text("CLEAR RECORDS", color = NDCRed, fontWeight = FontWeight.Bold)
                                        }
                                    },
                                    dismissButton = {
                                        TextButton(onClick = { showConfirmClearQuizLeaderboard = null }) {
                                            Text("CANCEL", color = Color.White)
                                        }
                                    }
                                )
                            }

                            showConfirmClearCategoryLeaderboard?.let { cId ->
                                val catTitle = categories.find { it.id == cId }?.categoryName ?: "Selected Category"
                                AlertDialog(
                                    onDismissRequest = { showConfirmClearCategoryLeaderboard = null },
                                    containerColor = NDCCharcoal,
                                    title = { Text("CLEAR CATEGORY LEADERBOARD", color = NDCRed, fontWeight = FontWeight.Bold, fontSize = 16.sp) },
                                    text = { Text("Are you sure you want to clear leaderboards for all examinations under the '$catTitle' category?", color = Color.White, fontSize = 13.sp) },
                                    confirmButton = {
                                        TextButton(
                                            onClick = {
                                                quizViewModel.clearLeaderboardRecords(null, cId)
                                                Toast.makeText(context, "Category leaderboard cleared successfully", Toast.LENGTH_SHORT).show()
                                                showConfirmClearCategoryLeaderboard = null
                                            }
                                        ) {
                                            Text("CLEAR RECORDS", color = NDCRed, fontWeight = FontWeight.Bold)
                                        }
                                    },
                                    dismissButton = {
                                        TextButton(onClick = { showConfirmClearCategoryLeaderboard = null }) {
                                            Text("CANCEL", color = Color.White)
                                        }
                                    }
                                )
                            }

                            showConfirmDeleteLeaderboardEntryId?.let { entryId ->
                                AlertDialog(
                                    onDismissRequest = { showConfirmDeleteLeaderboardEntryId = null },
                                    containerColor = NDCCharcoal,
                                    title = { Text("DELETE SINGLE ENTRY", color = NDCRed, fontWeight = FontWeight.Bold, fontSize = 16.sp) },
                                    text = { Text("Do you want to permanently remove this participant's specific score record? Their rank will recalculate automatically.", color = Color.White, fontSize = 13.sp) },
                                    confirmButton = {
                                        TextButton(
                                            onClick = {
                                                quizViewModel.deleteLeaderboardEntry(entryId)
                                                Toast.makeText(context, "Record removed successfully", Toast.LENGTH_SHORT).show()
                                                showConfirmDeleteLeaderboardEntryId = null
                                            }
                                        ) {
                                            Text("DELETE ENTRY", color = NDCRed, fontWeight = FontWeight.Bold)
                                        }
                                    },
                                    dismissButton = {
                                        TextButton(onClick = { showConfirmDeleteLeaderboardEntryId = null }) {
                                            Text("CANCEL", color = Color.White)
                                        }
                                    }
                                )
                            }
                        }

                        // Rendered items of final filtered entities
                        val filteredEntities = adminLeaderboardEntries.filter { item ->
                            val matchesSearch = adminLeaderboardSearchQuery.isBlank() || 
                                item.userFullName.contains(adminLeaderboardSearchQuery, ignoreCase = true) ||
                                item.constituency.contains(adminLeaderboardSearchQuery, ignoreCase = true)
                            
                            val matchesRegion = adminLeaderboardSelectedRegion == "All Regions" || 
                                item.region.equals(adminLeaderboardSelectedRegion, ignoreCase = true)

                            matchesSearch && matchesRegion
                        }

                        itemsIndexed(filteredEntities) { idx, entry ->
                            val qTitle = quizzes.find { it.id == entry.quizId }?.title ?: "Individual Module"
                            val catTitle = categories.find { it.id == entry.categoryId }?.categoryName ?: "General"
                            
                            Card(
                                colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                border = BorderStroke(1.dp, Color.Gray.copy(alpha = 0.1f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp).fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        // Medallist indicator badge
                                        val (badgeColor, badgeText) = when (idx) {
                                            0 -> NDCGold to "#1"
                                            1 -> Color.LightGray to "#2"
                                            2 -> Color(0xFFCD7F32) to "#3"
                                            else -> Color.Gray.copy(alpha = 0.3f) to "#${idx + 1}"
                                        }

                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .background(badgeColor, RoundedCornerShape(6.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = badgeText,
                                                color = if (idx in 0..2) Color.Black else Color.White,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(12.dp))

                                        Column {
                                            Text(entry.userFullName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = "$qTitle • $catTitle",
                                                color = NDCGold,
                                                fontSize = 11.sp
                                            )
                                            Text(
                                                text = "${entry.region} • ${entry.constituency}",
                                                color = Color.LightGray,
                                                fontSize = 10.sp
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(6.dp))

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = "${entry.score} pts",
                                                color = NDCGreen,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp
                                            )
                                            Text(
                                                text = "${entry.completionTimeSeconds}s",
                                                color = Color.Gray,
                                                fontSize = 10.sp
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        IconButton(
                                            onClick = { showConfirmDeleteLeaderboardEntryId = entry.id },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete entry", tint = NDCRed.copy(alpha = 0.8f), modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    "Broadcast Alerts" -> {
                        item {
                            Text("BROADCAST ALERT MESSAGES ENGINE", fontWeight = FontWeight.Bold, color = NDCGold, fontSize = 14.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("As an administrator, issue global real-time notifications to all users on active screens. Warnings/Alerts won't pop up if they are in the active quiz session to protect user focus.", color = Color.LightGray, fontSize = 11.sp)
                            Spacer(modifier = Modifier.height(16.dp))

                            Card(
                                colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                border = BorderStroke(1.dp, Color.Gray.copy(alpha = 0.5f))
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("DISPATCH NEW BROADCAST ALERT", fontWeight = FontWeight.Bold, color = NDCOffWhite, fontSize = 13.sp)
                                    Spacer(modifier = Modifier.height(12.dp))

                                    TextField(
                                        value = broadcastTitle,
                                        onValueChange = { broadcastTitle = it },
                                        placeholder = { Text("Display Label Header (e.g. SERVER MAINTENANCE)") },
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                        colors = TextFieldDefaults.colors(
                                            focusedContainerColor = NDCCharcoal, unfocusedContainerColor = NDCCharcoal,
                                            focusedTextColor = Color.White, unfocusedTextColor = Color.White
                                        )
                                    )

                                    TextField(
                                        value = broadcastContent,
                                        onValueChange = { broadcastContent = it },
                                        placeholder = { Text("Full alert broadcast announcement content details...") },
                                        modifier = Modifier.fillMaxWidth().height(100.dp).padding(vertical = 4.dp),
                                        maxLines = 4,
                                        colors = TextFieldDefaults.colors(
                                            focusedContainerColor = NDCCharcoal, unfocusedContainerColor = NDCCharcoal,
                                            focusedTextColor = Color.White, unfocusedTextColor = Color.White
                                        )
                                    )

                                    Spacer(modifier = Modifier.height(12.dp))

                                    // Optional Broadcast Image Upload Button & Preview
                                    Text("OPTIONAL BANNER IMAGE (UPLOAD)", fontWeight = FontWeight.Bold, color = NDCOffWhite, fontSize = 11.sp, modifier = Modifier.padding(bottom = 4.dp))
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = NDCDarkBg),
                                        border = BorderStroke(1.dp, Color.Gray.copy(alpha = 0.3f)),
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            if (broadcastImageUrl.isNotEmpty()) {
                                                AsyncImage(
                                                    model = broadcastImageUrl,
                                                    contentDescription = "Selected Broadcast Banner",
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(115.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(NDCCharcoal),
                                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                                )
                                                Spacer(modifier = Modifier.height(8.dp))
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.Center
                                                ) {
                                                    OutlinedButton(
                                                        onClick = { broadcastImagePickerLauncher.launch("image/*") },
                                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NDCGreen),
                                                        border = BorderStroke(1.dp, NDCGreen),
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                                                    ) {
                                                        Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(14.dp))
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text("Change", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    OutlinedButton(
                                                        onClick = { broadcastImageUrl = "" },
                                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NDCRed),
                                                        border = BorderStroke(1.dp, NDCRed),
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                                                    ) {
                                                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(14.dp))
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text("Remove", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Default.Image,
                                                    contentDescription = null,
                                                    tint = Color.Gray,
                                                    modifier = Modifier.size(32.dp)
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text("No image uploaded", color = Color.Gray, fontSize = 11.sp)
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Button(
                                                    onClick = { broadcastImagePickerLauncher.launch("image/*") },
                                                    colors = ButtonDefaults.buttonColors(containerColor = NDCGreen),
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                                    modifier = Modifier.height(32.dp)
                                                ) {
                                                    Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(14.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Upload Image", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    // Action Link URL info
                                    Text("OPTIONAL ACTION BUTTON LINK", fontWeight = FontWeight.Bold, color = NDCOffWhite, fontSize = 11.sp, modifier = Modifier.padding(bottom = 4.dp))
                                    TextField(
                                        value = broadcastLinkUrl,
                                        onValueChange = { broadcastLinkUrl = it },
                                        placeholder = { Text("https://example.com/target-action-page") },
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                        colors = TextFieldDefaults.colors(
                                            focusedContainerColor = NDCCharcoal, unfocusedContainerColor = NDCCharcoal,
                                            focusedTextColor = Color.White, unfocusedTextColor = Color.White
                                        )
                                    )

                                    TextField(
                                        value = broadcastLinkLabel,
                                        onValueChange = { broadcastLinkLabel = it },
                                        placeholder = { Text("Button Text (e.g. PARTICIPATE NOW - defaults to VIEW LINK)") },
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                        colors = TextFieldDefaults.colors(
                                            focusedContainerColor = NDCCharcoal, unfocusedContainerColor = NDCCharcoal,
                                            focusedTextColor = Color.White, unfocusedTextColor = Color.White
                                        )
                                    )

                                    Spacer(modifier = Modifier.height(12.dp))

                                    Button(
                                        onClick = {
                                            if (broadcastTitle.isEmpty() || broadcastContent.isEmpty()) {
                                                Toast.makeText(context, "All alerts fields are mandatory", Toast.LENGTH_SHORT).show()
                                            } else {
                                                quizViewModel.createAnnouncement(
                                                    title = broadcastTitle,
                                                    content = broadcastContent,
                                                    imageUrl = broadcastImageUrl.ifBlank { null },
                                                    linkUrl = broadcastLinkUrl.ifBlank { null },
                                                    linkLabel = broadcastLinkLabel.ifBlank { null }
                                                )
                                                broadcastImageUrl = ""
                                                broadcastLinkUrl = ""
                                                broadcastLinkLabel = ""
                                                broadcastTitle = ""
                                                broadcastContent = ""
                                                Toast.makeText(context, "System announcement broadcast dispatched successfully!", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = NDCGreen),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("DISPATCH SYSTEM BROADCAST ALERT", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(24.dp))
                            Text("CURRENT LIVE SYSTEM BROADCASTS", fontWeight = FontWeight.Bold, color = NDCOffWhite, fontSize = 13.sp)
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        if (announcements.isEmpty()) {
                            item {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                ) {
                                    Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                                        Text("No live announcement alerts currently dispatched.", color = Color.Gray, fontSize = 12.sp)
                                    }
                                }
                            }
                        } else {
                            items(announcements) { a ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    border = BorderStroke(1.dp, Color.Gray.copy(alpha = 0.2f))
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.Top) {
                                                if (!a.imageUrl.isNullOrBlank()) {
                                                    AsyncImage(
                                                        model = a.imageUrl,
                                                        contentDescription = "Image Thumbnail",
                                                        modifier = Modifier
                                                            .size(50.dp)
                                                            .clip(RoundedCornerShape(4.dp))
                                                            .background(NDCDarkBg),
                                                        contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Text(a.title.uppercase(), color = NDCGold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        Box(
                                                            modifier = Modifier
                                                                .background(if (a.active) NDCGreen.copy(alpha = 0.2f) else Color.Gray.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                                        ) {
                                                            Text(
                                                                text = if (a.active) "ACTIVE" else "DEACTIVATED",
                                                                color = if (a.active) NDCGreen else Color.Gray,
                                                                fontSize = 9.sp,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        }
                                                    }
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(a.content, color = Color.White, fontSize = 12.sp)

                                                    if (!a.linkUrl.isNullOrBlank()) {
                                                        Spacer(modifier = Modifier.height(4.dp))
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            modifier = Modifier
                                                                .background(NDCGreen.copy(alpha = 0.1f), RoundedCornerShape(4.dp))
                                                                .border(1.dp, NDCGreen.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.Link,
                                                                contentDescription = null,
                                                                tint = NDCGreen,
                                                                modifier = Modifier.size(10.dp)
                                                            )
                                                            Spacer(modifier = Modifier.width(4.dp))
                                                            Text(
                                                                text = "${if (!a.linkLabel.isNullOrBlank()) a.linkLabel.uppercase() else "LEARN MORE"}: ${a.linkUrl}",
                                                                color = NDCGreen,
                                                                fontSize = 10.sp,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(onClick = { quizViewModel.toggleAnnouncementActive(a.id) }) {
                                                Icon(
                                                    imageVector = if (a.active) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                                    contentDescription = "Toggle Visibility",
                                                    tint = if (a.active) NDCGreen else Color.Gray
                                                )
                                            }
                                            IconButton(onClick = { quizViewModel.deleteAnnouncement(a.id) }) {
                                                Icon(Icons.Default.Delete, contentDescription = "Revoke Alert", tint = NDCRed)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    "Users" -> {
                        item {
                            Text("ACTIVE USER CADRE", fontWeight = FontWeight.Bold, color = NDCOffWhite, fontSize = 14.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Filter, bulk-select, promote, suspend or permanently delete cadres of the NDC party network.", color = Color.LightGray, fontSize = 11.sp)
                            Spacer(modifier = Modifier.height(16.dp))

                            // SEARCH & FILTERS CONTAINER
                            Card(
                                colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
                                border = BorderStroke(1.dp, Color.Gray.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("FILTERING & UTILITIES", color = NDCGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.height(8.dp))

                                    // Search Input
                                    TextField(
                                        value = userSearchQuery,
                                        onValueChange = { userSearchQuery = it },
                                        placeholder = { Text("Search by name, email, phone, location...") },
                                        modifier = Modifier.fillMaxWidth(),
                                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color.Gray) },
                                        colors = TextFieldDefaults.colors(
                                            focusedContainerColor = NDCDarkBg, unfocusedContainerColor = NDCDarkBg,
                                            focusedTextColor = Color.White, unfocusedTextColor = Color.White
                                        )
                                    )

                                    Spacer(modifier = Modifier.height(8.dp))

                                    // Filter category rows (Role & Status drop-down / rows of Chips)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        // Role filter
                                        Box(modifier = Modifier.weight(1f)) {
                                            var roleExpanded by remember { mutableStateOf(false) }
                                            Button(
                                                onClick = { roleExpanded = true },
                                                colors = ButtonDefaults.buttonColors(containerColor = NDCDarkBg),
                                                modifier = Modifier.fillMaxWidth(),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                            ) {
                                                Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                                    Text("Role: $userFilterRole", fontSize = 11.sp, color = NDCOffWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = NDCGold, modifier = Modifier.size(16.dp))
                                                }
                                            }
                                            DropdownMenu(
                                                expanded = roleExpanded,
                                                onDismissRequest = { roleExpanded = false },
                                                modifier = Modifier.background(NDCCharcoal)
                                            ) {
                                                listOf("All", "Admin", "User").forEach { role ->
                                                    DropdownMenuItem(
                                                        text = { Text(role, color = Color.White, fontSize = 11.sp) },
                                                        onClick = {
                                                            userFilterRole = role
                                                            roleExpanded = false
                                                        }
                                                    )
                                                }
                                            }
                                        }

                                        // Status filter
                                        Box(modifier = Modifier.weight(1f)) {
                                            var statusExpanded by remember { mutableStateOf(false) }
                                            Button(
                                                onClick = { statusExpanded = true },
                                                colors = ButtonDefaults.buttonColors(containerColor = NDCDarkBg),
                                                modifier = Modifier.fillMaxWidth(),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                            ) {
                                                Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                                    Text("Status: $userFilterStatus", fontSize = 11.sp, color = NDCOffWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = NDCGold, modifier = Modifier.size(16.dp))
                                                }
                                            }
                                            DropdownMenu(
                                                expanded = statusExpanded,
                                                onDismissRequest = { statusExpanded = false },
                                                modifier = Modifier.background(NDCCharcoal)
                                            ) {
                                                listOf("All", "Active", "Suspended").forEach { status ->
                                                    DropdownMenuItem(
                                                        text = { Text(status, color = Color.White, fontSize = 11.sp) },
                                                        onClick = {
                                                            userFilterStatus = status
                                                            statusExpanded = false
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Filtered active list
                            val filteredUsers = users.filter { u ->
                                val matchesSearch = u.fullName.contains(userSearchQuery, ignoreCase = true) ||
                                        u.email.contains(userSearchQuery, ignoreCase = true) ||
                                        u.phoneNumber.contains(userSearchQuery, ignoreCase = true) ||
                                        u.region.contains(userSearchQuery, ignoreCase = true) ||
                                        u.constituency.contains(userSearchQuery, ignoreCase = true)
                                
                                val matchesRole = userFilterRole == "All" || u.role.equals(userFilterRole, ignoreCase = true)
                                val matchesStatus = userFilterStatus == "All" || u.status.equals(userFilterStatus, ignoreCase = true)

                                matchesSearch && matchesRole && matchesStatus
                            }

                            // ACTIONS & EXPORT HEADER
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val allFilteredIds = filteredUsers.map { it.id }.toSet()
                                val isAllSelected = filteredUsers.isNotEmpty() && selectedUserIds.containsAll(allFilteredIds)

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = isAllSelected,
                                        onCheckedChange = { checked ->
                                            selectedUserIds = if (checked) {
                                                selectedUserIds + allFilteredIds
                                            } else {
                                                selectedUserIds - allFilteredIds
                                            }
                                        },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = NDCGreen,
                                            uncheckedColor = Color.Gray,
                                            checkmarkColor = Color.White
                                        )
                                    )
                                    Text("Select All (${filteredUsers.size})", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }

                                // Export & Delete actions
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    // PDF Export Button
                                    Button(
                                        onClick = {
                                            exportUsersToPdf(context, filteredUsers)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = NDCGreen),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Default.Share, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("EXPORT PDF", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }

                                    // Bulk Delete Button
                                    if (selectedUserIds.isNotEmpty()) {
                                        Button(
                                            onClick = { showConfirmBulkDelete = true },
                                            colors = ButtonDefaults.buttonColors(containerColor = NDCRed),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("DELETE (${selectedUserIds.size})", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }

                            if (showConfirmBulkDelete) {
                                AlertDialog(
                                    onDismissRequest = { showConfirmBulkDelete = false },
                                    containerColor = NDCCharcoal,
                                    title = { Text("CONFIRM BULK DELETION", color = NDCRed, fontWeight = FontWeight.Bold, fontSize = 16.sp) },
                                    text = { Text("Are absolutely sure you want to permanently delete ${selectedUserIds.size} selected users? This action is irreversible.", color = Color.White, fontSize = 13.sp) },
                                    confirmButton = {
                                        TextButton(
                                            onClick = {
                                                quizViewModel.deleteUsers(selectedUserIds.toList())
                                                Toast.makeText(context, "Successfully deleted ${selectedUserIds.size} users", Toast.LENGTH_SHORT).show()
                                                selectedUserIds = emptySet()
                                                showConfirmBulkDelete = false
                                            }
                                        ) {
                                            Text("DELETE CADRE", color = NDCRed, fontWeight = FontWeight.Bold)
                                        }
                                    },
                                    dismissButton = {
                                        TextButton(onClick = { showConfirmBulkDelete = false }) {
                                            Text("CANCEL", color = Color.White)
                                        }
                                    }
                                )
                            }
                        }

                        val filteredUsersList = users.filter { u ->
                            val matchesSearch = u.fullName.contains(userSearchQuery, ignoreCase = true) ||
                                    u.email.contains(userSearchQuery, ignoreCase = true) ||
                                    u.phoneNumber.contains(userSearchQuery, ignoreCase = true) ||
                                    u.region.contains(userSearchQuery, ignoreCase = true) ||
                                    u.constituency.contains(userSearchQuery, ignoreCase = true)
                            
                            val matchesRole = userFilterRole == "All" || u.role.equals(userFilterRole, ignoreCase = true)
                            val matchesStatus = userFilterStatus == "All" || u.status.equals(userFilterStatus, ignoreCase = true)

                            matchesSearch && matchesRole && matchesStatus
                        }

                        if (filteredUsersList.isEmpty()) {
                            item {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("No party cadres match the selected filter criteria.", color = Color.Gray, fontSize = 12.sp)
                                    }
                                }
                            }
                        } else {
                            items(filteredUsersList) { u ->
                                val isSelected = selectedUserIds.contains(u.id)
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = if (isSelected) NDCGreen.copy(alpha = 0.1f) else NDCCharcoal),
                                    border = BorderStroke(1.dp, if (isSelected) NDCGreen else Color.Gray.copy(alpha = 0.2f)),
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable {
                                        selectedUserIds = if (isSelected) {
                                            selectedUserIds - u.id
                                        } else {
                                            selectedUserIds + u.id
                                        }
                                    }
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                                Checkbox(
                                                    checked = isSelected,
                                                    onCheckedChange = { checked ->
                                                        selectedUserIds = if (checked) {
                                                            selectedUserIds + u.id
                                                        } else {
                                                            selectedUserIds - u.id
                                                        }
                                                    },
                                                    colors = CheckboxDefaults.colors(
                                                        checkedColor = NDCGreen,
                                                        uncheckedColor = Color.Gray,
                                                        checkmarkColor = Color.White
                                                    )
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Column {
                                                    Text(u.fullName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                                    Spacer(modifier = Modifier.height(2.dp))
                                                    Text("Role: ${u.role} • Status: ${u.status}", color = NDCGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                    Text("Region: ${u.region} • Constituency: ${u.constituency}", color = Color.LightGray, fontSize = 11.sp)
                                                    Text("Contact: ${u.phoneNumber} • ${u.email}", color = Color.Gray, fontSize = 10.sp)
                                                }
                                            }

                                            Row {
                                                // Super Admin temporary password reset button
                                                if (currentAdmin?.role == "Super Admin") {
                                                    IconButton(
                                                        onClick = {
                                                            tempPasswordInput = ""
                                                            tempPasswordVisible = false
                                                            resetTargetUser = u
                                                        },
                                                        modifier = Modifier.testTag("admin_reset_password_${u.id}")
                                                    ) {
                                                        Icon(Icons.Default.LockReset, contentDescription = "Reset password", tint = Color(0xFF93C5FD))
                                                    }
                                                }
                                                // Promotion button toggle (Super Admin only; owner protected)
                                                if (currentAdmin?.role == "Super Admin") {
                                                    val isProtectedAdmin = com.example.data.remote.FirebaseFirestoreSync.isBootstrappedAdminEmail(u.email)
                                                    IconButton(
                                                        enabled = !isProtectedAdmin,
                                                        onClick = {
                                                            val nextRole = if (u.role == "Admin" || u.role == "Super Admin") "User" else "Admin"
                                                            quizViewModel.updateUserRole(u.id, nextRole)
                                                            Toast.makeText(context, "${u.fullName} changed role to $nextRole", Toast.LENGTH_SHORT).show()
                                                        }
                                                    ) {
                                                        Icon(
                                                            Icons.Default.ArrowCircleUp,
                                                            contentDescription = if (isProtectedAdmin) "Protected Super Admin" else "Toggle admin role",
                                                            tint = if (isProtectedAdmin) Color.Gray else NDCGreen
                                                        )
                                                    }
                                                }
                                                // Suspend toggle button
                                                IconButton(onClick = {
                                                    val nextStatus = if (u.status == "Suspended") "Active" else "Suspended"
                                                    quizViewModel.updateUserStatus(u.id, nextStatus)
                                                    Toast.makeText(context, "${u.fullName} set status to $nextStatus", Toast.LENGTH_SHORT).show()
                                                }) {
                                                    Icon(Icons.Default.Block, contentDescription = "Suspend cadre", tint = NDCGold)
                                                }
                                                // General single delete button
                                                IconButton(onClick = {
                                                    quizViewModel.deleteUser(u.id)
                                                    Toast.makeText(context, "${u.fullName} permanently deleted", Toast.LENGTH_SHORT).show()
                                                }) {
                                                    Icon(Icons.Default.Delete, contentDescription = "Delete cadre", tint = NDCRed)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (resetTargetUser != null) {
                            item {
                                val target = resetTargetUser!!
                                AlertDialog(
                                    onDismissRequest = {
                                        if (!isResettingUserPassword) resetTargetUser = null
                                    },
                                    containerColor = NDCCharcoal,
                                    title = {
                                        Text("Reset Password", color = Color.White, fontWeight = FontWeight.Bold)
                                    },
                                    text = {
                                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Text(
                                                text = "Set a temporary password for ${target.fullName}. It will be securely hashed before saving.",
                                                color = Color.LightGray,
                                                fontSize = 13.sp
                                            )
                                            TextField(
                                                value = tempPasswordInput,
                                                onValueChange = { tempPasswordInput = it },
                                                label = { Text("New Temporary Password (min 6 chars)") },
                                                singleLine = true,
                                                enabled = !isResettingUserPassword,
                                                visualTransformation = if (tempPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                                trailingIcon = {
                                                    IconButton(onClick = { tempPasswordVisible = !tempPasswordVisible }) {
                                                        Icon(
                                                            imageVector = if (tempPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                                            contentDescription = if (tempPasswordVisible) "Hide password" else "Show password"
                                                        )
                                                    }
                                                },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("admin_temp_password_input"),
                                                colors = TextFieldDefaults.colors(
                                                    focusedContainerColor = NDCDarkBg,
                                                    unfocusedContainerColor = NDCDarkBg,
                                                    focusedTextColor = Color.White,
                                                    unfocusedTextColor = Color.White
                                                )
                                            )
                                        }
                                    },
                                    confirmButton = {
                                        Button(
                                            onClick = {
                                                val trimmed = tempPasswordInput.trim()
                                                if (trimmed.length < 6) {
                                                    Toast.makeText(context, "Password must be at least 6 characters.", Toast.LENGTH_SHORT).show()
                                                } else {
                                                    isResettingUserPassword = true
                                                    quizViewModel.adminResetUserPassword(target.id, trimmed) { result ->
                                                        isResettingUserPassword = false
                                                        result.fold(
                                                            onSuccess = {
                                                                Toast.makeText(context, "Temporary password saved for ${target.fullName}.", Toast.LENGTH_SHORT).show()
                                                                tempPasswordInput = ""
                                                                resetTargetUser = null
                                                            },
                                                            onFailure = { err ->
                                                                Toast.makeText(context, err.message ?: "Failed to reset password.", Toast.LENGTH_LONG).show()
                                                            }
                                                        )
                                                    }
                                                }
                                            },
                                            enabled = !isResettingUserPassword,
                                            colors = ButtonDefaults.buttonColors(containerColor = NDCGreen),
                                            modifier = Modifier.testTag("confirm_admin_reset_password_button")
                                        ) {
                                            Text(if (isResettingUserPassword) "SAVING..." else "SAVE PASSWORD", color = Color.White, fontWeight = FontWeight.Bold)
                                        }
                                    },
                                    dismissButton = {
                                        TextButton(
                                            onClick = { resetTargetUser = null },
                                            enabled = !isResettingUserPassword
                                        ) {
                                            Text("CANCEL", color = Color.LightGray)
                                        }
                                    }
                                )
                            }
                        }
                    }

                    "Sponsors & Categories" -> {
                        item {
                            Text("CATEGORY CONFIGURATIONS", fontWeight = FontWeight.Bold, color = NDCGold, fontSize = 13.sp)
                            Spacer(modifier = Modifier.height(10.dp))

                            var catName by remember { mutableStateOf("") }
                            var catDesc by remember { mutableStateOf("") }

                            TextField(
                                value = catName,
                                onValueChange = { catName = it },
                                label = { Text("Category Name") },
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                            )
                            TextField(
                                value = catDesc,
                                onValueChange = { catDesc = it },
                                label = { Text("Description") },
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Button(
                                onClick = {
                                    if (catName.isEmpty()) {
                                        Toast.makeText(context, "Fill category name", Toast.LENGTH_SHORT).show()
                                    } else {
                                        quizViewModel.addCategory(catName, catDesc, "")
                                        catName = ""
                                        catDesc = ""
                                        Toast.makeText(context, "New category added", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = NDCGreen),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("ESTABLISH CATEGORY")
                            }

                            Spacer(modifier = Modifier.height(16.dp))
                        }

                        items(categories) { cat ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(cat.categoryName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text(cat.description, color = Color.LightGray, fontSize = 11.sp, maxLines = 1)
                                    }
                                    IconButton(onClick = { quizViewModel.deleteCategory(cat.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = null, tint = NDCRed)
                                    }
                                }
                            }
                        }

                        // Sponsor creation section
                        item {
                            Spacer(modifier = Modifier.height(24.dp))
                            Divider(color = Color.LightGray)
                            Spacer(modifier = Modifier.height(24.dp))

                            Text("SPONSOR CONFIGURATIONS", fontWeight = FontWeight.Bold, color = NDCGold, fontSize = 13.sp)
                            Spacer(modifier = Modifier.height(10.dp))

                            TextField(
                                value = spName,
                                onValueChange = { spName = it },
                                label = { Text("Sponsor Name") },
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                            )
                            TextField(
                                value = spDesc,
                                onValueChange = { spDesc = it },
                                label = { Text("Description") },
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                            )

                            // Sponsor Logo Image Upload Button & Preview
                            Text("SPONSOR LOGO IMAGE", fontWeight = FontWeight.Bold, color = NDCOffWhite, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
                            Card(
                                colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
                                border = BorderStroke(1.dp, Color.Gray.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    if (spLogo.isNotEmpty()) {
                                        AsyncImage(
                                            model = spLogo,
                                            contentDescription = "Sponsor Logo",
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(120.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(NDCDarkBg),
                                            contentScale = androidx.compose.ui.layout.ContentScale.Fit
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            OutlinedButton(
                                                onClick = { sponsorLogoPickerLauncher.launch("image/*") },
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = NDCGreen),
                                                border = BorderStroke(1.dp, NDCGreen)
                                            ) {
                                                Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Change Logo", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            OutlinedButton(
                                                onClick = { spLogo = "" },
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = NDCRed),
                                                border = BorderStroke(1.dp, NDCRed)
                                            ) {
                                                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Remove", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Image,
                                            contentDescription = null,
                                            tint = Color.Gray,
                                            modifier = Modifier.size(40.dp)
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text("No logo uploaded yet", color = Color.Gray, fontSize = 12.sp)
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Button(
                                            onClick = { sponsorLogoPickerLauncher.launch("image/*") },
                                            colors = ButtonDefaults.buttonColors(containerColor = NDCGreen)
                                        ) {
                                            Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Upload Logo", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Button(
                                onClick = {
                                    if (spName.isEmpty()) {
                                        Toast.makeText(context, "Fill sponsor name", Toast.LENGTH_SHORT).show()
                                    } else {
                                        quizViewModel.addSponsor(spName, spDesc, spLogo)
                                        spName = ""
                                        spDesc = ""
                                        spLogo = ""
                                        Toast.makeText(context, "New sponsor added successfully", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = NDCGreen),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("ESTABLISH SPONSOR")
                            }

                            Spacer(modifier = Modifier.height(16.dp))
                        }

                        items(sponsors) { sp ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        if (sp.logoUrl.isNotEmpty()) {
                                            androidx.compose.foundation.Image(
                                                painter = coil.compose.rememberAsyncImagePainter(sp.logoUrl),
                                                contentDescription = null,
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.White)
                                                    .padding(2.dp),
                                                contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                        }
                                        Column {
                                            Text(sp.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                            Text(sp.description, color = Color.LightGray, fontSize = 11.sp, maxLines = 1)
                                        }
                                    }
                                    IconButton(onClick = { quizViewModel.deleteSponsor(sp.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = null, tint = NDCRed)
                                    }
                                }
                            }
                        }
                    }
                    "Audit Logs" -> {
                        item {
                            Text("COMPUTATIONAL SECURITY LOGGING EVENTS", fontWeight = FontWeight.Bold, color = NDCRed, fontSize = 13.sp)
                            Spacer(modifier = Modifier.height(10.dp))
                            
                            // Filters
                            TextField(
                                value = auditLogSearchQuery,
                                onValueChange = { auditLogSearchQuery = it },
                                placeholder = { Text("Search logs (action/target)...") },
                                modifier = Modifier.fillMaxWidth(),
                                colors = TextFieldDefaults.colors(focusedContainerColor = NDCDarkBg, unfocusedContainerColor = NDCDarkBg, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        val filteredLogs = auditLogs.filter { log ->
                                            (auditLogSearchQuery.isBlank() || log.action.contains(auditLogSearchQuery, true) || log.target.contains(auditLogSearchQuery, true))
                                        }
                                        exportAuditLogsToPdf(context, filteredLogs)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = NDCGreen),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("EXPORT TO PDF", maxLines = 1)
                                }
                                Button(
                                    onClick = { showConfirmClearAuditLogs = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = NDCRed),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("CLEAR ALL LOGS", maxLines = 1)
                                }
                            }

                            if (showConfirmClearAuditLogs) {
                                AlertDialog(
                                    onDismissRequest = { showConfirmClearAuditLogs = false },
                                    containerColor = NDCCharcoal,
                                    title = { Text("CLEAR ALL AUDIT LOGS", color = NDCRed, fontWeight = FontWeight.Bold, fontSize = 16.sp) },
                                    text = { Text("Are you absolutely sure you want to permanently clear all audit logs from this system? This action is irreversible.", color = Color.White, fontSize = 13.sp) },
                                    confirmButton = {
                                        TextButton(
                                            onClick = {
                                                quizViewModel.clearAllAuditLogs { success, msg ->
                                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                                }
                                                showConfirmClearAuditLogs = false
                                            }
                                        ) {
                                            Text("CONFIRM CLEAR", color = NDCRed, fontWeight = FontWeight.Bold)
                                        }
                                    },
                                    dismissButton = {
                                        TextButton(onClick = { showConfirmClearAuditLogs = false }) {
                                            Text("CANCEL", color = Color.White)
                                        }
                                    }
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        val filteredAuditLogs = auditLogs.filter { log ->
                            (auditLogSearchQuery.isBlank() || log.action.contains(auditLogSearchQuery, true) || log.target.contains(auditLogSearchQuery, true))
                        }

                        items(filteredAuditLogs) { log ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(log.action, color = if (log.action in listOf("SECURITY_ALERT", "LEADERBOARD_CLEAR", "LEADERBOARD_PURGE")) NDCRed else NDCGreen, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        Text(java.text.SimpleDateFormat("HH:mm:ss").format(java.util.Date(log.timestamp)), color = Color.Gray, fontSize = 11.sp)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(log.target, color = Color.White, fontSize = 12.sp)
                                    Text("By: ${log.adminName}", color = Color.LightGray, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                    "Database" -> {
                        item {
                            DatabaseSettingsScreen(
                                configProvider, { configProvider = it },
                                configDbUrl, { configDbUrl = it },
                                configProjectId, { configProjectId = it },
                                isConnected, { isConnected = !isConnected }, // Simple toggle for demonstration
                                quizViewModel = quizViewModel
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DatabaseSettingsScreen(
    configProvider: String,
    onProviderChange: (String) -> Unit,
    dbUrl: String,
    onDbUrlChange: (String) -> Unit,
    projectId: String,
    onProjectIdChange: (String) -> Unit,
    isConnected: Boolean,
    onTestConnection: () -> Unit,
    quizViewModel: QuizViewModel
) {
    val diagState by quizViewModel.firebaseDiagState.collectAsStateWithLifecycle()
    val syncState by quizViewModel.firebaseSyncState.collectAsStateWithLifecycle()
    val isLoading by quizViewModel.isFirebaseOpLoading.collectAsStateWithLifecycle()

    Column(modifier = Modifier.padding(16.dp)) {
        Text("Database Connection Management", style = MaterialTheme.typography.headlineMedium, color = Color.White)
        Spacer(modifier = Modifier.height(16.dp))
        
        // Status Indicator
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (isConnected) Icons.Default.CheckCircle else Icons.Default.Error,
                contentDescription = null,
                tint = if (isConnected) NDCGreen else NDCRed
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isConnected) "Connected to $configProvider" else "Disconnected",
                color = if (isConnected) NDCGreen else NDCRed,
                fontWeight = FontWeight.Bold
            )
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        if (isConnected) {
            Text("Active Connection Details", style = MaterialTheme.typography.titleMedium, color = Color.White)
            Text("Provider: $configProvider", color = Color.LightGray)
            Text("URL: $dbUrl", color = Color.LightGray)
            Text("Project ID: $projectId", color = Color.LightGray)
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = onTestConnection, colors = ButtonDefaults.buttonColors(containerColor = NDCRed)) {
                Text("DISCONNECT")
            }
        } else {
            Text("IMPORTANT: To keep your app secure, please enter sensitive API keys in the Secrets panel in AI Studio.", color = NDCGold, fontSize = 12.sp)
            Spacer(modifier = Modifier.height(16.dp))
            
            // Provider Selection
            Text("Database Provider", color = Color.Gray, fontSize = 12.sp)
            Row(modifier = Modifier.fillMaxWidth()) {
                val providers = listOf("Supabase", "Firebase", "Other")
                providers.forEach { p ->
                    RadioButton(
                        selected = configProvider == p,
                        onClick = { onProviderChange(p) },
                        colors = RadioButtonDefaults.colors(selectedColor = NDCGreen, unselectedColor = Color.Gray)
                    )
                    Text(p, color = Color.White, modifier = Modifier.align(Alignment.CenterVertically))
                    Spacer(modifier = Modifier.width(8.dp))
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            TextField(
                value = dbUrl,
                onValueChange = onDbUrlChange,
                label = { Text("Database URL / Endpoint") },
                modifier = Modifier.fillMaxWidth(),
                colors = TextFieldDefaults.colors(focusedContainerColor = NDCDarkBg, unfocusedContainerColor = NDCDarkBg, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            TextField(
                value = projectId,
                onValueChange = onProjectIdChange,
                label = { Text("Project ID") },
                modifier = Modifier.fillMaxWidth(),
                colors = TextFieldDefaults.colors(focusedContainerColor = NDCDarkBg, unfocusedContainerColor = NDCDarkBg, focusedTextColor = Color.White, unfocusedTextColor = Color.White)
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Button(onClick = onTestConnection, colors = ButtonDefaults.buttonColors(containerColor = NDCGreen), modifier = Modifier.fillMaxWidth()) {
                Text("TEST & CONNECT")
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Text("Setup Guide", style = MaterialTheme.typography.titleMedium, color = Color.White)
            Spacer(modifier = Modifier.height(8.dp))
            
            val guide = when (configProvider) {
                "Supabase" -> "1. Go to Supabase dashboard.\n2. Create a new project.\n3. Find your API URL and Project ID in Project Settings > API.\n4. Add API Key (ANON_KEY) to AI Studio Secrets panel."
                "Firebase" -> "1. Go to Firebase Console.\n2. Create a new project.\n3. Create a Firestore database.\n4. Get your Project ID from General settings.\n5. Add Service Account JSON credentials to AI Studio Secrets panel."
                else -> "Consult your database provider's documentation to find the required API URL/Endpoint and Project ID. Keep sensitive keys in the AI Studio Secrets panel."
            }
            Text(guide, color = Color.LightGray, fontSize = 14.sp)
        }

        Spacer(modifier = Modifier.height(24.dp))
        
        Card(
            colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.NotificationImportant,
                        contentDescription = null,
                        tint = NDCGold,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Firebase Connection & Sync Diagnostics",
                        style = MaterialTheme.typography.titleMedium,
                        color = NDCGreen,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "If you are running on a real phone and cannot see data in the Firebase Console, run these diagnostics to verify connection or force sync local data to remote.",
                    color = Color.LightGray,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { quizViewModel.runFirebaseDiagnostics() },
                        colors = ButtonDefaults.buttonColors(containerColor = NDCGreen),
                        modifier = Modifier.weight(1f),
                        enabled = !isLoading
                    ) {
                        Text("RUN DIAGNOSTICS", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { quizViewModel.forceUploadAllToFirebase() },
                        colors = ButtonDefaults.buttonColors(containerColor = NDCGold),
                        modifier = Modifier.weight(1f),
                        enabled = !isLoading
                    ) {
                        Text("FORCE SYNC REMOTE", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (isLoading) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        CircularProgressIndicator(color = NDCGreen, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Processing remote operation...", color = Color.White, fontSize = 13.sp)
                    }
                }

                diagState?.let { status ->
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Diagnostic Result:", style = MaterialTheme.typography.bodyMedium, color = NDCGold, fontWeight = FontWeight.Bold)
                    Card(
                        colors = CardDefaults.cardColors(containerColor = NDCDarkBg),
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                    ) {
                        Text(
                            text = status,
                            color = if (status.contains("Success", ignoreCase = true)) NDCGreen else NDCRed,
                            fontSize = 12.sp,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }

                syncState?.let { status ->
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Sync Result:", style = MaterialTheme.typography.bodyMedium, color = NDCGold, fontWeight = FontWeight.Bold)
                    Card(
                        colors = CardDefaults.cardColors(containerColor = NDCDarkBg),
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                    ) {
                        Text(
                            text = status,
                            color = if (status.contains("Sync failed", ignoreCase = true) || status.contains("Error", ignoreCase = true)) NDCRed else NDCGreen,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }

                if (diagState != null || syncState != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(
                        onClick = { quizViewModel.clearFirebaseStatusMessages() },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("CLEAR MESSAGES", color = Color.LightGray, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}
