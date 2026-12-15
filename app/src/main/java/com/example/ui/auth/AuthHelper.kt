package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.Credential
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.security.MessageDigest

private const val EXPECTED_DEBUG_SHA1 = "DE:48:14:44:58:55:3E:03:B7:B1:13:DD:3A:74:50:2A:66:45:F5:35"

private tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
): Job? {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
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

@Composable
fun GoogleSignInButton(
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onBeforeLaunch: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }

    Button(
        onClick = {
            onBeforeLaunch()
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
                onAuthCancelled = { msg ->
                    isLoading = false
                    if (!msg.isNullOrBlank()) {
                        onAuthError(msg)
                    }
                }
            )
        },
        enabled = !isLoading,
        shape = RoundedCornerShape(24.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(58.dp)
            .testTag("google_sign_in_button")
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.5.dp
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.AccountCircle,
                contentDescription = null,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.sign_in_google_cta),
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: (String?) -> Unit = {}
) {
    val activity = context.findActivity() ?: run {
        onAuthError("Tidak dapat membuka layar masuk Google tanpa konteks aktivitas.")
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Konfigurasi masuk Google belum lengkap.")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder().addCredentialOption(signInOption).build()

    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            signInWithFirebaseGoogleCredential(cred, onAuthSuccess, onAuthError)
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            val detail = e.message.orEmpty()
            val isReauthOrSystemCancel = detail.contains("reauth", ignoreCase = true) ||
                detail.contains("[16]") ||
                detail.contains("16:")

            if (isReauthOrSystemCancel) {
                // Clear stale Credential Manager state and attempt a single-option Google ID sheet fallback
                try {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (clearEx: Exception) {
                    Log.w("Auth", "clearCredentialState before fallback failed: ${clearEx.message}")
                }

                val fallbackOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(clientId)
                    .setAutoSelectEnabled(false)
                    .build()
                val fallbackRequest = GetCredentialRequest.Builder()
                    .addCredentialOption(fallbackOption)
                    .build()

                try {
                    val fallbackCred = credentialManager.getCredential(activity, fallbackRequest).credential
                    signInWithFirebaseGoogleCredential(fallbackCred, onAuthSuccess, onAuthError)
                    return@launch
                } catch (fallbackCancel: GetCredentialCancellationException) {
                    Log.w("Auth", "Fallback Google Sign-In cancelled/dismissed: ${fallbackCancel.message}", fallbackCancel)
                    val fallbackDetail = fallbackCancel.message?.takeIf { it.isNotBlank() } ?: detail
                    onAuthCancelled(buildReauthDiagnosticMessage(context, fallbackDetail))
                    return@launch
                } catch (e2: CancellationException) {
                    throw e2
                } catch (fallbackEx: Exception) {
                    Log.w("Auth", "Fallback Google Sign-In failed: ${fallbackEx.message}", fallbackEx)
                    onAuthCancelled(buildReauthDiagnosticMessage(context, detail))
                    return@launch
                }
            }

            onAuthCancelled(
                if (detail.isNotBlank()) "Masuk Google dibatalkan ($detail)."
                else null
            )
        } catch (e: NoCredentialException) {
            Log.w("Auth", "No Google credentials available: ${e.message}", e)
            onAuthError(
                "Belum ada akun Google aktif di perangkat ini, atau fitur 'Sign in with Google' dimatikan di Setelan Google perangkat."
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialException) {
            Log.e("Auth", "Google Sign-In credential exception", e)
            val msg = e.message ?: e.localizedMessage ?: "Gagal masuk dengan Google."
            if (msg.contains("reauth", ignoreCase = true) || msg.contains("[16]")) {
                onAuthError(buildReauthDiagnosticMessage(context, msg))
            } else {
                onAuthError("Gagal masuk dengan Google: $msg")
            }
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "Gagal masuk dengan Google. Coba lagi ya!")
        }
    }
}

private suspend fun signInWithFirebaseGoogleCredential(
    cred: Credential,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit
) {
    if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
        Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
        onAuthSuccess()
    } else {
        onAuthError("Tipe kredensial tidak dikenali.")
    }
}

private fun buildReauthDiagnosticMessage(context: Context, rawDetail: String): String {
    val installedSha1 = getAppSigningSha1(context)
    return if (installedSha1 != null && !installedSha1.equals(EXPECTED_DEBUG_SHA1, ignoreCase = true)) {
        "Tanda tangan APK tidak cocok dengan Firebase ($rawDetail).\n" +
            "SHA-1 APK terpasang: $installedSha1\n" +
            "Gunakan Debug APK resmi dari GitHub Actions (bukan Release APK) dengan google-services.json & debug.keystore terbaru."
    } else {
        "Verifikasi akun Google di HP gagal ($rawDetail).\n" +
            "Coba: (1) Buka Setelan HP > Google / Akun & pastikan akun Google tidak meminta verifikasi ulang (atau pilih akun Google pribadi biasa, bukan akun anak/kerja dibatasi), " +
            "(2) Perbarui Google Play Services, lalu tekan Masuk dengan Google lagi."
    }
}

@Suppress("DEPRECATION")
private fun getAppSigningSha1(context: Context): String? {
    return try {
        val pm = context.packageManager
        val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            val signingInfo = info.signingInfo ?: return null
            if (signingInfo.hasMultipleSigners()) signingInfo.apkContentsSigners else signingInfo.signingCertificateHistory
        } else {
            val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
            info.signatures
        }
        val certBytes = signatures?.firstOrNull()?.toByteArray() ?: return null
        val digest = MessageDigest.getInstance("SHA-1").digest(certBytes)
        digest.joinToString(":") { "%02X".format(it) }
    } catch (_: Exception) {
        null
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
