package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.example.ui.components.HahoButton
import com.example.ui.components.HahoStickerBadge
import com.example.ui.theme.AquaSeafoam
import com.example.ui.theme.BlushPeach
import com.example.ui.theme.BunkyTangerine
import com.example.ui.theme.ChartreuseLime
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkNavy
import com.example.ui.theme.MarigoldAmber
import com.example.ui.theme.SurfaceWhite
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val AUTH_TAG = "Auth"

/**
 * Returns the default [FirebaseAuth] instance if Firebase is configured on this build, or null
 * when running offline/without google-services.json so the app can still open cleanly.
 */
internal fun safeFirebaseAuthOrNull(context: Context): FirebaseAuth? = try {
    val appContext = context.applicationContext
    if (FirebaseApp.getApps(appContext).isEmpty()) {
        FirebaseApp.initializeApp(appContext)
    }
    if (FirebaseApp.getApps(appContext).isNotEmpty()) {
        Firebase.auth
    } else {
        null
    }
} catch (e: Exception) {
    Log.w(AUTH_TAG, "FirebaseAuth unavailable: ${e.message}")
    null
}

/**
 * Reactive Kotlin Flow bridging FirebaseAuth.AuthStateListener.
 */
internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        trySend(firebaseAuth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun resolveDefaultWebClientId(context: Context): String? {
    val resId = context.resources.getIdentifier(
        "default_web_client_id",
        "string",
        context.packageName
    )
    if (resId == 0) return null
    return try {
        context.getString(resId).takeIf { it.isNotBlank() }
    } catch (_: Exception) {
        null
    }
}

/**
 * Silent auto sign-in on startup using GetGoogleIdOption (1 option per GetCredentialRequest).
 */
fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    val firebaseAuth = safeFirebaseAuthOrNull(context)
    if (firebaseAuth == null) {
        onUnauthenticated()
        return
    }
    if (firebaseAuth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val clientId = resolveDefaultWebClientId(context)
    if (clientId == null) {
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
            val activityContext = context.findActivity() ?: context
            val cred = credentialManager.getCredential(activityContext, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                firebaseAuth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

/**
 * Interactive Google Sign-In via Jetpack Credential Manager (GetSignInWithGoogleOption).
 */
fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val firebaseAuth = safeFirebaseAuthOrNull(context)
    val clientId = resolveDefaultWebClientId(context)
    if (firebaseAuth == null || clientId == null) {
        onAuthError("Layanan masuk Google belum siap di perangkat ini. Silakan coba beberapa saat lagi.")
        return
    }
    val activity = context.findActivity()
    if (activity == null) {
        onAuthError("Jendela masuk Google belum bisa dibuka sekarang. Silakan coba lagi.")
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
                firebaseAuth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Akun Google tidak dapat dikenali. Silakan coba masuk kembali.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(AUTH_TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: Exception) {
            Log.e(AUTH_TAG, "Google Sign-In failed", e)
            onAuthError("Belum berhasil masuk dengan Google. Periksa sambungan internet lalu coba lagi.")
        }
    }
}

/**
 * Safe sign-out clearing Credential Manager state inside NonCancellable before Firebase signOut.
 */
fun signOutGoogleAccount(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onBeforeSignOut: () -> Unit = {},
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            onBeforeSignOut()
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(AUTH_TAG, "Failed to clear credential state: ${e.message}")
            } finally {
                try {
                    Firebase.auth.signOut()
                } catch (e: Exception) {
                    Log.w(AUTH_TAG, "Firebase signOut skipped: ${e.message}")
                }
                onSignOutComplete()
            }
        }
    }
}

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onContinueWithoutLogin: () -> Unit,
    showBackToLocal: Boolean = false,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = showBackToLocal) {
        onContinueWithoutLogin()
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isCheckingSilent by remember { mutableStateOf(!showBackToLocal) }
    var isSigningIn by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(showBackToLocal) {
        if (showBackToLocal) {
            isCheckingSilent = false
            return@LaunchedEffect
        }
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isCheckingSilent = false
                onAuthSuccess()
            },
            onUnauthenticated = {
                isCheckingSilent = false
            },
            scope = scope
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(AquaSeafoam)
    ) {
        val isWide = maxWidth >= 600.dp

        // Full-bleed 100%-inanimate Prespa/Bunky sunlit aqua shoreline world
        Image(
            painter = painterResource(id = R.drawable.ill_login_world),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = if (isWide) 28.dp else 18.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top corner floating pills (Prespa + Bunky style)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HahoStickerBadge(
                        text = "Tanpa Internet",
                        fillColor = ChartreuseLime,
                        textColor = InkNavy
                    )
                    if (isWide) {
                        HahoStickerBadge(
                            text = "8 Pelajaran",
                            fillColor = MarigoldAmber,
                            textColor = InkNavy
                        )
                    }
                }
                HahoStickerBadge(
                    text = "Aman untuk Anak",
                    fillColor = SurfaceWhite,
                    textColor = InkNavy
                )
            }

            // Centered open-sky hero (Sour Gummy plain solid navy + Quicksand + Bunky pills)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 380.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Haho Learn",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = if (isWide) 52.sp else 42.sp,
                        lineHeight = if (isWide) 56.sp else 46.sp
                    ),
                    color = InkNavy,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Belajar seru setiap hari",
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = if (isWide) 19.sp else 17.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = InkNavy,
                    textAlign = TextAlign.Center
                )

                if (!errorMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(BlushPeach, RoundedCornerShape(HahoTokens.RadiusMedium))
                            .border(HahoTokens.OutlineStandard, InkNavy, RoundedCornerShape(HahoTokens.RadiusMedium))
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = InkNavy,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(if (isWide) 28.dp else 22.dp))

                if (isSigningIn || isCheckingSilent) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .background(BunkyTangerine, CircleShape)
                            .border(HahoTokens.OutlineStandard, InkNavy, CircleShape)
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                            .testTag("google_sign_in_button"),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = SurfaceWhite,
                            strokeWidth = 2.5.dp
                        )
                        Text(
                            text = if (isCheckingSilent) "  Memeriksa akun..." else "  Menghubungkan...",
                            style = MaterialTheme.typography.labelLarge,
                            color = SurfaceWhite
                        )
                    }
                } else {
                    HahoButton(
                        text = "Masuk dengan Google",
                        onClick = {
                            errorMessage = null
                            isSigningIn = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isSigningIn = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isSigningIn = false
                                    errorMessage = msg
                                },
                                scope = scope,
                                onAuthCancelled = {
                                    isSigningIn = false
                                }
                            )
                        },
                        fillColor = BunkyTangerine,
                        textColor = SurfaceWhite,
                        borderColor = InkNavy,
                        leadingIcon = Icons.Rounded.CloudDone,
                        shadowSize = HahoTokens.ShadowMedium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .testTag("google_sign_in_button")
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                HahoButton(
                    text = if (showBackToLocal) "Kembali ke Mode Tanpa Akun" else "Lanjut tanpa masuk",
                    onClick = onContinueWithoutLogin,
                    enabled = !isSigningIn,
                    fillColor = SurfaceWhite,
                    textColor = InkNavy,
                    borderColor = InkNavy,
                    shadowSize = HahoTokens.ShadowMedium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .testTag("continue_without_login_button")
                )

                // Keep generous bottom clear space so shoreline toys & boat shine cleanly
                Spacer(modifier = Modifier.height(if (isWide) 64.dp else 44.dp))
            }
        }
    }
}
