package com.example.ui.data

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.ui.util.VetLinkLanguagePrefs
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

@SuppressLint("DiscouragedApi")
private fun resolveDefaultWebClientId(context: Context): String? {
    val candidateResIds = listOf(
        runCatching {
            context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        }.getOrDefault(0),
        runCatching {
            val appCtx = context.applicationContext
            appCtx.resources.getIdentifier("default_web_client_id", "string", appCtx.packageName)
        }.getOrDefault(0),
        runCatching {
            context.resources.getIdentifier("default_web_client_id", "string", "com.example")
        }.getOrDefault(0),
        runCatching {
            Class.forName("com.example.R\$string").getField("default_web_client_id").getInt(null)
        }.getOrDefault(0),
    ).filter { it != 0 }.distinct()

    for (resId in candidateResIds) {
        val value = runCatching { context.getString(resId).trim() }.getOrNull()
        if (!value.isNullOrEmpty()) return value
        val appValue = runCatching { context.applicationContext.getString(resId).trim() }.getOrNull()
        if (!appValue.isNullOrEmpty()) return appValue
    }
    return null
}

/**
 * Silent Google auto sign-in using GetGoogleIdOption in its own GetCredentialRequest.
 */
fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope,
) {
    val auth = runCatching { Firebase.auth }.getOrNull() ?: run {
        onUnauthenticated()
        return
    }
    if (auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = resolveDefaultWebClientId(context) ?: run {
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
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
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

/**
 * Interactive Google Sign-In using GetSignInWithGoogleOption exclusively (one option per request).
 */
fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {},
) {
    val isEnglish = VetLinkLanguagePrefs.load(context).isEnglish
    val activity = context.findActivity() ?: run {
        onAuthError(
            if (isEnglish) "Unable to launch Google Sign-In without an active window."
            else "تعذر تشغيل تسجيل الدخول بحساب Google بدون نافذة نشطة.",
        )
        return
    }
    val clientId = resolveDefaultWebClientId(context) ?: run {
        onAuthError(
            if (isEnglish) "default_web_client_id is missing inside this installed APK (${context.packageName}). Make sure app/google-services.json or GOOGLE_SERVICES_JSON is set in GitHub, re-run Build VetLink APK, and install the newly built APK."
            else "معرّف default_web_client_id غير موجود داخل ملف APK المثبّت حاليًا (${context.packageName}). تأكد من إضافة الملف في المسار app/google-services.json (أو سر GOOGLE_SERVICES_JSON) داخل GitHub، ثم أعد تشغيل Build VetLink APK وحمّل وثبّت النسخة الجديدة.",
        )
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError(
                    if (isEnglish) "Unexpected credential type returned."
                    else "نوع بيانات الاعتماد المستلم غير متوقع.",
                )
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(
                e.localizedMessage ?: if (isEnglish) {
                    "Could not sign in with Google."
                } else {
                    "تعذر تسجيل الدخول بحساب Google."
                },
            )
        }
    }
}

fun signOutGoogle(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {},
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                runCatching { Firebase.auth.signOut() }
                onSignOutComplete()
            }
        }
    }
}
