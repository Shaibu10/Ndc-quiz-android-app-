package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import java.security.MessageDigest
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.gms.tasks.Task
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Suppress("DEPRECATION")
private fun getInstalledApkSha1(context: Context): String {
    return try {
        val pm = context.packageManager
        val pkg = context.packageName
        val certBytes: ByteArray? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNING_CERTIFICATES)
            val signingInfo = info.signingInfo
            val sig = if (signingInfo?.hasMultipleSigners() == true) {
                signingInfo.apkContentsSigners?.firstOrNull()
            } else {
                signingInfo?.signingCertificateHistory?.firstOrNull()
            }
            sig?.toByteArray()
        } else {
            val info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNATURES)
            info.signatures?.firstOrNull()?.toByteArray()
        }
        if (certBytes == null) {
            "unavailable"
        } else {
            MessageDigest.getInstance("SHA-1")
                .digest(certBytes)
                .joinToString(":") { "%02X".format(it) }
        }
    } catch (e: Exception) {
        "error (${e.javaClass.simpleName})"
    }
}

private const val REGISTERED_DEBUG_SHA1 = "5F:5F:82:74:9A:A6:28:32:C9:0C:40:45:C3:10:34:57:B8:1F:35:AA"

private fun buildSha1Hint(context: Context): String {
    val appSha1 = getInstalledApkSha1(context)
    val status = when {
        appSha1.equals(REGISTERED_DEBUG_SHA1, ignoreCase = true) -> "matches registered debug key"
        appSha1 == "unavailable" || appSha1.startsWith("error") -> "could not verify"
        else -> "MISMATCH — add this SHA-1 in Firebase Console!"
    }
    return "Package: ${context.packageName}\nApp SHA-1: $appSha1 ($status)"
}

private suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { continuation ->
    addOnCompleteListener { task ->
        if (!continuation.isActive) return@addOnCompleteListener
        if (task.isSuccessful) {
            continuation.resume(task.result)
        } else {
            continuation.resumeWithException(task.exception ?: RuntimeException("Task failed"))
        }
    }
}

private fun formatFirebaseAuthError(e: FirebaseAuthException): String {
    return when (e.errorCode) {
        "ERROR_OPERATION_NOT_ALLOWED" ->
            "Google Sign-In is not enabled in Firebase Authentication for this project."
        "ERROR_USER_DISABLED" ->
            "This Google account has been disabled. Contact an administrator."
        "ERROR_INVALID_CREDENTIAL" ->
            "Google credential expired or is invalid. Please try signing in again."
        "ERROR_NETWORK_REQUEST_FAILED" ->
            "Network error while signing in with Google. Check your internet connection."
        else ->
            e.localizedMessage ?: "Firebase Google Sign-In failed (${e.errorCode})."
    }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: (FirebaseUser) -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
): Job? {
    val existing = try {
        Firebase.auth.currentUser
    } catch (_: Exception) {
        null
    }
    if (existing != null) {
        onAuthSuccess(existing)
        return null
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return null
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onUnauthenticated()
        return null
    }
    if (clientId.isBlank()) {
        onUnauthenticated()
        return null
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()
    return scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                val authResult = Firebase.auth
                    .signInWithCredential(GoogleAuthProvider.getCredential(token, null))
                    .awaitTask()
                val user = authResult.user
                if (user != null) {
                    onAuthSuccess(user)
                } else {
                    onUnauthenticated()
                }
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.d("Auth", "Silent auto sign-in skipped: ${e.message}")
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: (FirebaseUser) -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: (String?) -> Unit = {},
    onStatusChange: (String?) -> Unit = {}
) {
    val activity = context.findActivity() ?: run {
        onStatusChange(null)
        onAuthError("Unable to launch Google Sign-In without an Activity context.")
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onStatusChange(null)
        onAuthError("Google Sign-In configuration missing: default_web_client_id not found.")
        return
    }
    if (clientId.isBlank()) {
        onStatusChange(null)
        onAuthError("Google Sign-In configuration missing: Web Client ID is empty.")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()
    val launchScope = (activity as? ComponentActivity)?.lifecycleScope ?: scope
    onStatusChange("Opening Google account picker…")
    launchScope.launch {
        try {
            Log.i("Auth", "Starting Credential Manager Google Sign-In request...")
            val credentialResponse = withTimeoutOrNull(90_000L) {
                credentialManager.getCredential(activity, request)
            } ?: run {
                Log.w("Auth", "Credential Manager getCredential timed out after 90s")
                onStatusChange(null)
                onAuthError("Google Sign-In timed out waiting for Google Play Services. Make sure Play Services is updated and try again.")
                return@launch
            }
            val cred = credentialResponse.credential
            Log.i("Auth", "Credential received: type=${cred.type}")
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                onStatusChange("Verifying account with Firebase…")
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                val authResult = withTimeoutOrNull(15_000L) {
                    Firebase.auth
                        .signInWithCredential(GoogleAuthProvider.getCredential(token, null))
                        .awaitTask()
                } ?: run {
                    Log.w("Auth", "Firebase signInWithCredential timed out after 15s")
                    onStatusChange(null)
                    onAuthError("Google Sign-In timed out while contacting Firebase. Check your internet connection and try again.")
                    return@launch
                }
                val user = authResult.user
                if (user != null) {
                    Log.i("Auth", "Firebase Auth sign-in succeeded for uid=${user.uid}")
                    onStatusChange("Loading your profile…")
                    onAuthSuccess(user)
                } else {
                    onStatusChange(null)
                    onAuthError("Google Sign-In completed without a user session.")
                }
            } else {
                onStatusChange(null)
                onAuthError("Unexpected credential type received (${cred.type}).")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: type=${e.type}, errorMessage=${e.errorMessage}, message=${e.message}", e)
            onStatusChange(null)
            val msg = e.errorMessage?.toString()?.takeIf { it.isNotBlank() }
                ?: e.message?.takeIf { it.isNotBlank() }
                ?: "No detail returned by Play Services"
            val sha1Hint = buildSha1Hint(context)
            onAuthCancelled("Google Sign-In did not complete.\nDetail: $msg\n$sha1Hint")
        } catch (e: NoCredentialException) {
            Log.w("Auth", "No Google credential available: ${e.message}", e)
            onStatusChange(null)
            val sha1Hint = buildSha1Hint(context)
            onAuthError("No Google credential available. Add a Google account on this device and verify this APK's SHA-1 is registered in Firebase.\n$sha1Hint")
        } catch (e: GetCredentialUnsupportedException) {
            Log.e("Auth", "Credential Manager unsupported on this device", e)
            onStatusChange(null)
            onAuthError("Google Sign-In is not supported on this device (Credential Manager unavailable). Update Google Play Services and try again.")
        } catch (e: GetCredentialProviderConfigurationException) {
            Log.e("Auth", "Credential provider configuration error", e)
            onStatusChange(null)
            onAuthError("Google Play Services is not configured or needs an update to use Google Sign-In.")
        } catch (e: GoogleIdTokenParsingException) {
            Log.e("Auth", "Failed to parse Google ID token", e)
            onStatusChange(null)
            onAuthError("Could not read your Google Sign-In token. Please try again.")
        } catch (e: FirebaseAuthException) {
            Log.e("Auth", "Firebase Auth rejected Google credential: ${e.errorCode}", e)
            onStatusChange(null)
            onAuthError(formatFirebaseAuthError(e))
        } catch (e: GetCredentialException) {
            Log.e("Auth", "Google Sign-In credential error: ${e.type} - ${e.message}", e)
            onStatusChange(null)
            val detail = e.errorMessage?.toString()?.takeIf { it.isNotBlank() } ?: e.localizedMessage
            onAuthError(detail ?: "Google Sign-In failed (${e.type}).")
        } catch (e: CancellationException) {
            onStatusChange(null)
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onStatusChange(null)
            onAuthError(e.localizedMessage ?: "Google Sign-In failed. Please try again.")
        }
    }
}

fun signOutFromGoogle(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    beforeSignOut: () -> Unit = {},
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            beforeSignOut()
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}

@Composable
fun GoogleSignInButton(
    onAuthSuccess: (FirebaseUser) -> Unit,
    onAuthError: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Sign in with Google",
    contentColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    onBeforeSignIn: () -> Unit = {},
    onStatusChange: (String?) -> Unit = {},
    onAuthCancelled: (String?) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }

    OutlinedButton(
        onClick = {
            if (isLoading) return@OutlinedButton
            onBeforeSignIn()
            isLoading = true
            onGoogleSignInClicked(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { user ->
                    isLoading = false
                    onAuthSuccess(user)
                },
                onAuthError = { msg ->
                    isLoading = false
                    onAuthError(msg)
                },
                scope = scope,
                onAuthCancelled = { reason ->
                    isLoading = false
                    onAuthCancelled(reason)
                },
                onStatusChange = onStatusChange
            )
        },
        enabled = !isLoading,
        colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(contentColor = contentColor),
        border = androidx.compose.foundation.BorderStroke(1.dp, contentColor.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("google_sign_in_button")
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = contentColor,
                strokeWidth = 2.dp
            )
        } else {
            Icon(
                imageVector = Icons.Default.AccountCircle,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
