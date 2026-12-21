package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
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

private fun buildFriendlyAuthError(context: Context, error: Throwable): String {
    val raw = error.localizedMessage.orEmpty()
    return when {
        raw.contains("10") ||
            raw.contains("DEVELOPER_ERROR", ignoreCase = true) ||
            raw.contains("caller", ignoreCase = true) ||
            raw.contains("SHA", ignoreCase = true) ->
            "تعذّر التحقق من إعداد تسجيل الدخول. يرجى تحديث التطبيق أو المحاولة لاحقاً."

        error is NoCredentialException || raw.contains("no credential", ignoreCase = true) ->
            "لا يوجد حساب Google متاح حالياً. تأكد من تسجيل الدخول في Google Play ثم أعد المحاولة."

        error is GetCredentialCancellationException ->
            "أُلغيت عملية تسجيل الدخول عبر Google. اضغط مرة أخرى للمتابعة."

        raw.contains("network", ignoreCase = true) ->
            "تعذّر الاتصال بخوادم Google. تحقق من الإنترنت وحاول مجدداً."

        else ->
            "تعذّر تسجيل الدخول عبر Google. يرجى المحاولة مرة أخرى."
    }
}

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
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val activity = context.findActivity() ?: run {
        onAuthError("تعذّر تشغيل نافذة تسجيل الدخول (Activity غير متوفرة).")
        return
    }
    val clientId = resolveWebClientId(context) ?: run {
        onAuthError("ملف إعداد Google غير مكتمل (default_web_client_id مفقود). تأكد من وجود google-services.json الصحيح وتفعيل Google Sign-In في Firebase.")
        return
    }
    scope.launch {
        try {
            val cred = try {
                val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
                credentialManager.getCredential(
                    activity,
                    GetCredentialRequest.Builder().addCredentialOption(signInOption).build()
                ).credential
            } catch (noCred: NoCredentialException) {
                Log.w("Auth", "Primary Google Sign-In returned NoCredential, retrying with GoogleIdOption", noCred)
                val fallbackOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(clientId)
                    .setAutoSelectEnabled(false)
                    .build()
                credentialManager.getCredential(
                    activity,
                    GetCredentialRequest.Builder().addCredentialOption(fallbackOption).build()
                ).credential
            }

            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(
                    GoogleAuthProvider.getCredential(token, null)
                ).await()
                onAuthSuccess()
            } else {
                onAuthError("نوع بيانات الاعتماد غير متوقع. حاول مرة أخرى.")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In cancelled/dismissed: ${e.message}", e)
            onAuthError(buildFriendlyAuthError(context, e))
        } catch (e: GetCredentialException) {
            Log.e("Auth", "CredentialManager failed", e)
            onAuthError(buildFriendlyAuthError(context, e))
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(buildFriendlyAuthError(context, e))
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
            val cred = try {
                val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
                credentialManager.getCredential(
                    activity,
                    GetCredentialRequest.Builder().addCredentialOption(signInOption).build()
                ).credential
            } catch (noCred: NoCredentialException) {
                Log.w("Auth", "Primary picker returned NoCredential, retrying with GoogleIdOption", noCred)
                val fallbackOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(clientId)
                    .setAutoSelectEnabled(false)
                    .build()
                credentialManager.getCredential(
                    activity,
                    GetCredentialRequest.Builder().addCredentialOption(fallbackOption).build()
                ).credential
            }

            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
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
        } catch (e: GetCredentialCancellationException) {
            Log.i("Auth", "Account picker cancelled by user")
        } catch (e: Exception) {
            Log.e("Auth", "Official Google account picker failed", e)
            onError(buildFriendlyAuthError(context, e))
        }
    }
}

@Composable
fun GoogleSignInButton(
    language: AppLanguage,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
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
                onAuthError("خدمات Google Play / Credential Manager غير متاحة على هذا الجهاز.")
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
                onAuthError = { msg ->
                    isLoading = false
                    onAuthError(msg)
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
