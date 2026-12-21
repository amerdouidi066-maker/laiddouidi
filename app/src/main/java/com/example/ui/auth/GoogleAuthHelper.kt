package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.SystemClock
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import androidx.credentials.exceptions.NoCredentialException
import com.example.data.AppLanguage
import com.example.security.SecurityGuard
import com.example.ui.theme.QuestTheme
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

data class AuthErrorInfo(
    val message: String,
    val diagnosticSha1: String? = null,
    val technicalDetail: String? = null,
    val isUserCancel: Boolean = false
)

private const val FAST_CANCEL_THRESHOLD_MS = 1_500L
private val ERROR_CODE_10_REGEX = Regex("""\b10\b|code[:\s=]*10\b|\[10\]""", RegexOption.IGNORE_CASE)

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun resolveWebClientId(context: Context): String? {
    val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
    if (resId == 0) return null
    return try {
        context.getString(resId).takeIf { it.isNotBlank() }
    } catch (_: Exception) {
        null
    }
}

private fun readSha1OrNull(context: Context): String? =
    SecurityGuard.readSigningCertificateSha1(context).takeIf { it.isNotBlank() }

private fun buildAuthErrorInfo(
    context: Context,
    error: Throwable,
    abortedImmediately: Boolean = false
): AuthErrorInfo {
    val raw = error.localizedMessage.orEmpty().trim()
    val isConfigError = ERROR_CODE_10_REGEX.containsMatchIn(raw) ||
        raw.contains("DEVELOPER_ERROR", ignoreCase = true) ||
        raw.contains("caller", ignoreCase = true) ||
        raw.contains("SHA", ignoreCase = true) ||
        raw.contains("reauth", ignoreCase = true) ||
        raw.contains("misconfigured", ignoreCase = true) ||
        raw.contains("unauthorized", ignoreCase = true) ||
        (error is GetCredentialCancellationException && abortedImmediately)

    return when {
        isConfigError -> AuthErrorInfo(
            message = "رفضت خدمات Google نافذة تسجيل الدخول تلقائياً. غالباً بصمة SHA-1 لهذا الإصدار غير مضافة في Firebase أو لا تطابق بصمة المشروع.",
            diagnosticSha1 = readSha1OrNull(context),
            technicalDetail = raw.ifBlank { error::class.java.simpleName }
        )

        error is NoCredentialException || raw.contains("no credential", ignoreCase = true) -> AuthErrorInfo(
            message = "لا يوجد حساب Google متاح حالياً. تأكد من تسجيل الدخول في Google Play ثم أعد المحاولة.",
            diagnosticSha1 = readSha1OrNull(context),
            technicalDetail = raw.ifBlank { null }
        )

        error is GetCredentialCancellationException -> AuthErrorInfo(
            message = "أُلغيت عملية تسجيل الدخول عبر Google. اضغط مرة أخرى للمتابعة.",
            isUserCancel = true
        )

        raw.contains("network", ignoreCase = true) -> AuthErrorInfo(
            message = "تعذّر الاتصال بخوادم Google. تحقق من الإنترنت وحاول مجدداً."
        )

        else -> AuthErrorInfo(
            message = "تعذّر تسجيل الدخول عبر Google. يرجى المحاولة مرة أخرى.",
            diagnosticSha1 = readSha1OrNull(context),
            technicalDetail = raw.ifBlank { error::class.java.simpleName }
        )
    }
}

private suspend fun requestGoogleCredentialWithFallback(
    activity: Activity,
    credentialManager: CredentialManager,
    clientId: String
): CustomCredential? {
    val startMs = SystemClock.elapsedRealtime()
    val rawCredential = try {
        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        credentialManager.getCredential(
            activity,
            GetCredentialRequest.Builder().addCredentialOption(signInOption).build()
        ).credential
    } catch (e: CancellationException) {
        throw e
    } catch (primaryError: Throwable) {
        val elapsedMs = SystemClock.elapsedRealtime() - startMs
        val shouldRetryWithGoogleId = primaryError is NoCredentialException ||
            (primaryError is GetCredentialCancellationException && elapsedMs < FAST_CANCEL_THRESHOLD_MS)
        if (!shouldRetryWithGoogleId) throw primaryError

        Log.w(
            "Auth",
            "Primary GetSignInWithGoogleOption failed in ${elapsedMs}ms (${primaryError::class.java.simpleName}); retrying with GetGoogleIdOption",
            primaryError
        )
        val fallbackStartMs = SystemClock.elapsedRealtime()
        try {
            val fallbackOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(clientId)
                .setAutoSelectEnabled(false)
                .build()
            credentialManager.getCredential(
                activity,
                GetCredentialRequest.Builder().addCredentialOption(fallbackOption).build()
            ).credential
        } catch (e: CancellationException) {
            throw e
        } catch (fallbackError: Throwable) {
            val fallbackElapsedMs = SystemClock.elapsedRealtime() - fallbackStartMs
            val abortedFast = elapsedMs < FAST_CANCEL_THRESHOLD_MS && fallbackElapsedMs < FAST_CANCEL_THRESHOLD_MS
            if (fallbackError is GetCredentialCancellationException && abortedFast) {
                throw FastCredentialAbortException(fallbackError.message ?: primaryError.message, fallbackError)
            }
            throw fallbackError
        }
    }
    return rawCredential as? CustomCredential
}

private class FastCredentialAbortException(message: String?, cause: Throwable) : Exception(message, cause)

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = resolveWebClientId(context) ?: run {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(
                    GoogleAuthProvider.getCredential(token, null)
                ).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (AuthErrorInfo) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val activity = context.findActivity() ?: run {
        onAuthError(AuthErrorInfo("تعذّر تشغيل نافذة تسجيل الدخول (Activity غير متوفرة)."))
        return
    }
    val clientId = resolveWebClientId(context) ?: run {
        onAuthError(
            AuthErrorInfo(
                message = "ملف إعداد Google غير مكتمل (default_web_client_id مفقود). تأكد من وجود google-services.json الصحيح وتفعيل Google Sign-In في Firebase.",
                diagnosticSha1 = readSha1OrNull(context)
            )
        )
        return
    }
    scope.launch {
        try {
            val cred = requestGoogleCredentialWithFallback(
                activity = activity,
                credentialManager = credentialManager,
                clientId = clientId
            )

            if (cred != null && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(
                    GoogleAuthProvider.getCredential(token, null)
                ).await()
                onAuthSuccess()
            } else {
                onAuthError(AuthErrorInfo("نوع بيانات الاعتماد غير متوقع. حاول مرة أخرى."))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: FastCredentialAbortException) {
            Log.e("Auth", "Google Sign-In aborted immediately by Play Services", e)
            val root = e.cause ?: e
            onAuthError(buildAuthErrorInfo(context, root, abortedImmediately = true))
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In cancelled by user: ${e.message}", e)
            onAuthCancelled()
            onAuthError(buildAuthErrorInfo(context, e, abortedImmediately = false))
        } catch (e: GetCredentialException) {
            Log.e("Auth", "CredentialManager failed", e)
            onAuthError(buildAuthErrorInfo(context, e, abortedImmediately = false))
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(buildAuthErrorInfo(context, e, abortedImmediately = false))
        }
    }
}

fun signOut(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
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

/**
 * Opens Android's official Google account chooser via Credential Manager to pick a real
 * Google account to add/switch inside tracked profiles — without signing out the active
 * Firebase Auth user.
 */
fun pickGoogleAccountForTracking(
    context: Context,
    scope: CoroutineScope,
    onAccountPicked: (email: String, displayName: String) -> Unit,
    onError: (String) -> Unit
) {
    val activity = context.findActivity() ?: run {
        onError("تعذّر فتح نافذة اختيار حساب Google حالياً.")
        return
    }
    val clientId = resolveWebClientId(context) ?: run {
        onError("ملف إعداد Google غير مكتمل. تأكد من وجود google-services.json الصحيح.")
        return
    }
    val credentialManager = runCatching { CredentialManager.create(context) }.getOrNull() ?: run {
        onError("خدمات Google Play غير متاحة على هذا الجهاز.")
        return
    }

    scope.launch {
        try {
            val cred = requestGoogleCredentialWithFallback(
                activity = activity,
                credentialManager = credentialManager,
                clientId = clientId
            )

            if (cred != null && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
                val email = googleCred.id.trim()
                val displayName = googleCred.displayName?.trim().orEmpty()
                if (email.contains("@")) {
                    onAccountPicked(email, displayName)
                } else {
                    onError("لم يتم استلام بريد إلكتروني صالح من Google.")
                }
            } else {
                onError("نوع بيانات الحساب غير متوقع. حاول مرة أخرى.")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: FastCredentialAbortException) {
            Log.e("Auth", "Account picker aborted immediately by Play Services", e)
            onError(buildAuthErrorInfo(context, e.cause ?: e, abortedImmediately = true).message)
        } catch (e: GetCredentialCancellationException) {
            Log.i("Auth", "Account picker cancelled by user")
        } catch (e: Exception) {
            Log.e("Auth", "Official Google account picker failed", e)
            onError(buildAuthErrorInfo(context, e).message)
        }
    }
}

@Composable
fun GoogleSignInButton(
    language: AppLanguage,
    onAuthSuccess: () -> Unit,
    onAuthError: (AuthErrorInfo) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) {
        runCatching { CredentialManager.create(context) }.getOrNull()
    }
    var isLoading by remember { mutableStateOf(false) }
    val qc = QuestTheme.colors

    Button(
        onClick = {
            if (credentialManager == null) {
                onAuthError(AuthErrorInfo("خدمات Google Play / Credential Manager غير متاحة على هذا الجهاز."))
                return@Button
            }
            isLoading = true
            onGoogleSignInClicked(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    isLoading = false
                    onAuthSuccess()
                },
                onAuthError = { info ->
                    isLoading = false
                    onAuthError(info)
                },
                scope = scope,
                onAuthCancelled = {
                    isLoading = false
                }
            )
        },
        enabled = !isLoading,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (qc.isDark) qc.accentBlue.copy(alpha = 0.55f) else Color(0xFFDADCE0)),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (qc.isDark) qc.accentBlue else Color.White,
            contentColor = if (qc.isDark) Color.White else qc.textPrimary,
            disabledContainerColor = if (qc.isDark) qc.cardElevated.copy(alpha = 0.7f) else Color(0xFFF1F3F4)
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("google_sign_in_button")
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                color = if (qc.isDark) Color.White else qc.accentBlue,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(22.dp)
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccountCircle,
                    contentDescription = null,
                    tint = if (qc.isDark) Color.White else qc.accentBlue,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = if (language.isArabic) "تسجيل الدخول عبر Google" else "Sign in with Google",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
