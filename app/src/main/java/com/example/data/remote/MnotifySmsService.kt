package com.example.data.remote

import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class MnotifyBalance(
    val balance: String,
    val bonus: String,
    val status: String
)

data class MnotifySendResult(
    val status: String,
    val code: String,
    val message: String,
    val recipientCount: Int,
    val campaignId: String? = null
)

data class OtpChallengeInfo(
    val normalizedPhone: String,
    val expiresAtMillis: Long,
    val resendAvailableAtMillis: Long,
    val providerMessage: String
)

private data class StoredOtp(
    val salt: ByteArray,
    val hash: ByteArray,
    val expiresAtMillis: Long,
    val createdAtMillis: Long,
    var attempts: Int = 0
)

/**
 * Real mNotify BMS API v2.0 client for SMS broadcasts and 6-digit OTP verification.
 * Reads MNOTIFY_API_KEY and MNOTIFY_SENDER_ID from BuildConfig (configured via AI Studio Secrets).
 * Never hardcodes or logs API keys or plaintext OTP codes.
 */
object MnotifySmsService {
    private const val TAG = "MnotifySms"
    private const val BASE_URL = "https://api.mnotify.com/api"
    private const val OTP_TTL_MS = 5 * 60 * 1000L
    private const val OTP_COOLDOWN_MS = 60 * 1000L
    private const val MAX_OTP_ATTEMPTS = 5
    private const val MAX_RECIPIENTS_PER_BATCH = 500
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    private val secureRandom = SecureRandom()
    private val activeOtps = ConcurrentHashMap<String, StoredOtp>()

    private fun readApiKey(): String {
        return try {
            BuildConfig.MNOTIFY_API_KEY.trim()
        } catch (_: Exception) {
            ""
        }
    }

    fun defaultSenderId(): String {
        return try {
            BuildConfig.MNOTIFY_SENDER_ID.trim().take(11).ifBlank { "NDCQuizApp" }
        } catch (_: Exception) {
            "NDCQuizApp"
        }
    }

    fun isConfigured(): Boolean {
        val key = readApiKey()
        return key.isNotBlank() && !key.startsWith("MY_")
    }

    /**
     * Normalizes Ghana and international phone numbers to digits suitable for mNotify (e.g. 0241234567 or 233241234567).
     * Returns null when invalid.
     */
    fun normalizePhoneNumber(raw: String): String? {
        val digits = raw.filter { it.isDigit() }
        return when {
            digits.length == 10 && digits.startsWith("0") -> "233${digits.substring(1)}"
            digits.length == 9 -> "233$digits"
            digits.length in 10..15 -> digits
            else -> null
        }
    }

    fun maskPhone(phone: String): String {
        return if (phone.length <= 4) "****" else "${phone.take(3)}****${phone.takeLast(3)}"
    }

    fun calculateSmsSegments(message: String): Int {
        if (message.isEmpty()) return 0
        val isGsm = message.all { it.code in 0x20..0x7E || it == '\n' || it == '\r' }
        val singleLimit = if (isGsm) 160 else 70
        val multiLimit = if (isGsm) 153 else 67
        return if (message.length <= singleLimit) 1 else (message.length + multiLimit - 1) / multiLimit
    }

    private fun hashOtp(code: String, salt: ByteArray): ByteArray {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt)
        return digest.digest(code.toByteArray(Charsets.UTF_8))
    }

    private fun generateSixDigitOtp(): String {
        val value = secureRandom.nextInt(900_000) + 100_000
        return value.toString()
    }

    suspend fun checkBalance(): Result<MnotifyBalance> = withContext(Dispatchers.IO) {
        val key = readApiKey()
        if (!isConfigured()) {
            return@withContext Result.failure(
                Exception("mNotify is not configured. Add MNOTIFY_API_KEY in AI Studio Secrets and rebuild.")
            )
        }
        try {
            val encodedKey = URLEncoder.encode(key, "UTF-8")
            val request = Request.Builder()
                .url("$BASE_URL/sms/balance?key=$encodedKey")
                .addHeader("Accept", "application/json")
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val hint = runCatching { JSONObject(body).optString("message") }.getOrNull().orEmpty()
                    return@withContext Result.failure(
                        Exception(hint.ifBlank { "mNotify balance check failed (HTTP ${response.code})." })
                    )
                }
                val json = JSONObject(body.ifBlank { "{}" })
                val balance = when {
                    json.has("balance") -> json.optString("balance", "0")
                    json.has("sms_balance") -> json.optString("sms_balance", "0")
                    else -> "0"
                }
                val bonus = json.optString("bonus", "0")
                val status = json.optString("status", "success")
                Result.success(MnotifyBalance(balance = balance, bonus = bonus, status = status))
            }
        } catch (e: Exception) {
            Log.e(TAG, "mNotify balance request error: ${e.javaClass.simpleName}")
            Result.failure(Exception("Could not reach mNotify: ${e.localizedMessage ?: "network error"}"))
        }
    }

    suspend fun sendQuickSms(
        recipients: List<String>,
        message: String,
        senderId: String? = null,
        scheduleDate: String? = null
    ): Result<MnotifySendResult> = withContext(Dispatchers.IO) {
        val key = readApiKey()
        if (!isConfigured()) {
            return@withContext Result.failure(
                Exception("mNotify is not configured. Add MNOTIFY_API_KEY in AI Studio Secrets and rebuild.")
            )
        }
        val cleanRecipients = recipients
            .mapNotNull { normalizePhoneNumber(it) }
            .distinct()
            .take(MAX_RECIPIENTS_PER_BATCH)
        if (cleanRecipients.isEmpty()) {
            return@withContext Result.failure(Exception("Provide at least one valid phone number."))
        }
        val cleanMessage = message.trim()
        if (cleanMessage.isEmpty()) {
            return@withContext Result.failure(Exception("SMS message cannot be empty."))
        }
        if (cleanMessage.length > 918) {
            return@withContext Result.failure(Exception("Message is too long (maximum 918 characters)."))
        }
        val cleanSender = (senderId?.trim().takeUnless { it.isNullOrBlank() } ?: defaultSenderId())
            .filter { it.isLetterOrDigit() || it == ' ' || it == '-' || it == '_' }
            .take(11)
            .ifBlank { "NDCQuizApp" }

        val cleanSchedule = scheduleDate?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanSchedule != null && !Regex("""^\d{4}-\d{2}-\d{2} \d{2}:\d{2}$""").matches(cleanSchedule)) {
            return@withContext Result.failure(Exception("Schedule format must be YYYY-MM-DD HH:mm"))
        }

        try {
            val payload = JSONObject().apply {
                put("recipient", JSONArray(cleanRecipients))
                put("sender", cleanSender)
                put("message", cleanMessage)
                put("is_schedule", cleanSchedule != null)
                if (cleanSchedule != null) {
                    put("schedule_date", cleanSchedule)
                }
            }

            val encodedKey = URLEncoder.encode(key, "UTF-8")
            val request = Request.Builder()
                .url("$BASE_URL/sms/quick?key=$encodedKey")
                .addHeader("Content-Type", "application/json")
                .addHeader("Accept", "application/json")
                .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()

            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                val json = runCatching { JSONObject(body) }.getOrNull()
                val status = json?.optString("status").orEmpty()
                val code = json?.optString("code").orEmpty()
                val providerMsg = json?.optString("message").orEmpty()
                val campaignId = json?.optJSONObject("summary")?.optString("_id")

                if (!response.isSuccessful || status.equals("error", ignoreCase = true)) {
                    val errorMsg = providerMsg.ifBlank { "mNotify rejected SMS request (HTTP ${response.code})." }
                    return@withContext Result.failure(Exception(errorMsg))
                }
                Result.success(
                    MnotifySendResult(
                        status = status.ifBlank { "success" },
                        code = code.ifBlank { "2000" },
                        message = providerMsg.ifBlank { "SMS submitted successfully." },
                        recipientCount = cleanRecipients.size,
                        campaignId = campaignId?.takeIf { it.isNotBlank() }
                    )
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "mNotify send error: ${e.javaClass.simpleName}")
            Result.failure(Exception("SMS delivery failed: ${e.localizedMessage ?: "network error"}"))
        }
    }

    suspend fun sendOtp(
        rawPhoneNumber: String,
        senderId: String? = null,
        customTemplate: String? = null
    ): Result<OtpChallengeInfo> {
        val normalized = normalizePhoneNumber(rawPhoneNumber)
            ?: return Result.failure(Exception("Enter a valid phone number (e.g. 0241234567 or +233241234567)."))
        val now = System.currentTimeMillis()
        val existing = activeOtps[normalized]
        if (existing != null && now - existing.createdAtMillis < OTP_COOLDOWN_MS) {
            val waitSeconds = ((OTP_COOLDOWN_MS - (now - existing.createdAtMillis)) / 1000L).coerceAtLeast(1L)
            return Result.failure(Exception("Please wait ${waitSeconds}s before requesting another OTP."))
        }

        val code = generateSixDigitOtp()
        val template = customTemplate?.trim().takeUnless { it.isNullOrBlank() }
            ?: "Your NDC Quiz App verification code is: {CODE}. Valid for 5 minutes. Do not share this code."
        val message = if (template.contains("{CODE}")) {
            template.replace("{CODE}", code)
        } else {
            "$template $code"
        }

        val sendResult = sendQuickSms(
            recipients = listOf(normalized),
            message = message,
            senderId = senderId
        )
        return sendResult.fold(
            onSuccess = { res ->
                val salt = ByteArray(16).also { secureRandom.nextBytes(it) }
                activeOtps[normalized] = StoredOtp(
                    salt = salt,
                    hash = hashOtp(code, salt),
                    expiresAtMillis = now + OTP_TTL_MS,
                    createdAtMillis = now,
                    attempts = 0
                )
                Result.success(
                    OtpChallengeInfo(
                        normalizedPhone = normalized,
                        expiresAtMillis = now + OTP_TTL_MS,
                        resendAvailableAtMillis = now + OTP_COOLDOWN_MS,
                        providerMessage = res.message
                    )
                )
            },
            onFailure = { err -> Result.failure(err) }
        )
    }

    fun verifyOtp(rawPhoneNumber: String, enteredCode: String): Result<Boolean> {
        val normalized = normalizePhoneNumber(rawPhoneNumber)
            ?: return Result.failure(Exception("Invalid phone number."))
        val challenge = activeOtps[normalized]
            ?: return Result.failure(Exception("No active OTP found. Request a new code."))
        val now = System.currentTimeMillis()
        if (now > challenge.expiresAtMillis) {
            activeOtps.remove(normalized)
            return Result.failure(Exception("OTP expired. Please request a new verification code."))
        }
        if (challenge.attempts >= MAX_OTP_ATTEMPTS) {
            activeOtps.remove(normalized)
            return Result.failure(Exception("Too many incorrect attempts. Please request a new OTP."))
        }
        val cleanCode = enteredCode.trim()
        if (cleanCode.length != 6 || !cleanCode.all { it.isDigit() }) {
            return Result.failure(Exception("Enter the 6-digit verification code."))
        }
        challenge.attempts++
        val candidateHash = hashOtp(cleanCode, challenge.salt)
        return if (MessageDigest.isEqual(candidateHash, challenge.hash)) {
            activeOtps.remove(normalized)
            Result.success(true)
        } else {
            val remaining = (MAX_OTP_ATTEMPTS - challenge.attempts).coerceAtLeast(0)
            if (remaining == 0) {
                activeOtps.remove(normalized)
                Result.failure(Exception("Incorrect code. Maximum attempts reached; request a new OTP."))
            } else {
                Result.failure(Exception("Incorrect verification code ($remaining attempts left)."))
            }
        }
    }
}
