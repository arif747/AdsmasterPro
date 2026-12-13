package com.example.ui.auth

import android.content.Context
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.ui.theme.BgGradientBottom
import com.example.ui.theme.BgGradientMid
import com.example.ui.theme.BgGradientTop
import com.example.ui.theme.CyanBrand
import com.example.ui.theme.GizokraijawBorder
import com.example.ui.theme.GizokraijawErrorText
import com.example.ui.theme.GizokraijawHeader
import com.example.ui.theme.InputSurface
import com.example.ui.theme.MintGreen
import com.example.ui.theme.PanelBorder
import com.example.ui.theme.PanelSurface
import com.example.ui.theme.PillButtonBorder
import com.example.ui.theme.PillButtonSurface
import com.example.ui.theme.SaveGradientEnd
import com.example.ui.theme.SaveGradientStart
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SubPanelSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val AUTH_TAG = "AuthComponents"

class AuthViewModel : ViewModel() {
  private val auth: FirebaseAuth = Firebase.auth

  val currentUser: StateFlow<FirebaseUser?> =
    callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth -> trySend(firebaseAuth.currentUser) }
        auth.addAuthStateListener(listener)
        trySend(auth.currentUser)
        awaitClose { auth.removeAuthStateListener(listener) }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = auth.currentUser,
      )

  private val _isCheckingSession = MutableStateFlow(auth.currentUser == null)
  val isCheckingSession: StateFlow<Boolean> = _isCheckingSession.asStateFlow()

  private val _isGuestMode = MutableStateFlow(false)
  val isGuestMode: StateFlow<Boolean> = _isGuestMode.asStateFlow()

  private var autoSignInAttempted = false

  fun enterGuestMode() {
    _isGuestMode.value = true
  }

  fun exitGuestMode() {
    _isGuestMode.value = false
  }

  fun attemptAutoSignInOnce(context: Context) {
    if (autoSignInAttempted || auth.currentUser != null) {
      _isCheckingSession.value = false
      return
    }
    autoSignInAttempted = true
    viewModelScope.launch {
      try {
        attemptAutoSignIn(context, auth)
      } finally {
        _isCheckingSession.value = false
      }
    }
  }

  fun signOut(
    context: Context,
    beforeSignOut: suspend () -> Unit,
  ) {
    viewModelScope.launch {
      withContext(NonCancellable) {
        _isGuestMode.value = false
        runCatching { beforeSignOut() }
        auth.signOut()
        runCatching {
          CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        }
      }
    }
  }
}

suspend fun attemptAutoSignIn(context: Context, auth: FirebaseAuth) {
  if (auth.currentUser != null) return
  try {
    val credentialManager = CredentialManager.create(context)
    val googleIdOption =
      GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(context.getString(R.string.default_web_client_id))
        .setAutoSelectEnabled(true)
        .build()

    val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
    val result = credentialManager.getCredential(request = request, context = context)
    val credential = result.credential
    if (credential is CustomCredential &&
      credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
    ) {
      val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
      val firebaseCredential =
        GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
      auth.signInWithCredential(firebaseCredential).await()
    }
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    Log.d(AUTH_TAG, "Silent Google Sign-In unavailable: ${e.message}")
  }
}

suspend fun performGoogleSignIn(context: Context, auth: FirebaseAuth): Result<FirebaseUser> {
  return try {
    val credentialManager = CredentialManager.create(context)
    val signInWithGoogleOption =
      GetSignInWithGoogleOption.Builder(context.getString(R.string.default_web_client_id)).build()
    val request = GetCredentialRequest.Builder().addCredentialOption(signInWithGoogleOption).build()
    val result = credentialManager.getCredential(request = request, context = context)
    val credential = result.credential
    if (credential is CustomCredential &&
      credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
    ) {
      val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
      val firebaseCredential =
        GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
      val authResult = auth.signInWithCredential(firebaseCredential).await()
      val user = authResult.user ?: return Result.failure(IllegalStateException("Akun Google tidak ditemukan."))
      Result.success(user)
    } else {
      Result.failure(IllegalStateException("Tipe kredensial Google tidak dikenali."))
    }
  } catch (e: CancellationException) {
    throw e
  } catch (_: GetCredentialCancellationException) {
    Result.failure(SignInCancelledException())
  } catch (_: NoCredentialException) {
    Result.failure(
      IllegalStateException("Tidak ada akun Google tersedia di perangkat. Tambahkan akun Google terlebih dahulu.")
    )
  } catch (e: GetCredentialException) {
    Log.e(AUTH_TAG, "Credential Manager sign-in error", e)
    Result.failure(
      IllegalStateException(
        e.localizedMessage ?: "Gagal membuka dialog Google Sign-In. Periksa koneksi dan akun Google Anda."
      )
    )
  } catch (e: Exception) {
    Log.e(AUTH_TAG, "Firebase Google Sign-In error", e)
    Result.failure(
      IllegalStateException(e.localizedMessage ?: "Gagal masuk ke Firebase dengan Google.")
    )
  }
}

class SignInCancelledException : Exception()

@Composable
fun AuthScreen(
  isCheckingSession: Boolean,
  onSignedIn: (FirebaseUser) -> Unit,
  onContinueWithoutLogin: () -> Unit,
) {
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()
  var isSigningIn by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  val backgroundBrush =
    Brush.verticalGradient(colors = listOf(BgGradientTop, BgGradientMid, BgGradientBottom))

  Scaffold(
    modifier = Modifier.fillMaxSize().background(backgroundBrush),
    containerColor = Color.Transparent,
    contentWindowInsets = WindowInsets.safeDrawing,
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().background(backgroundBrush).padding(innerPadding).padding(20.dp),
      contentAlignment = Alignment.Center,
    ) {
      Surface(
        modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp),
        shape = RoundedCornerShape(20.dp),
        color = PanelSurface.copy(alpha = 0.95f),
        border = BorderStroke(1.dp, PanelBorder),
      ) {
        Column(
          modifier = Modifier.padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.RocketLaunch,
              contentDescription = null,
              tint = SkyBlue,
              modifier = Modifier.size(32.dp),
            )
            Text(
              text = stringResource(R.string.app_name),
              style =
                MaterialTheme.typography.headlineMedium.merge(
                  TextStyle(brush = Brush.horizontalGradient(listOf(CyanBrand, SkyBlue)))
                ),
            )
          }

          Text(
            text = stringResource(R.string.sign_in_title),
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
          )

          Text(
            text = stringResource(R.string.sign_in_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            textAlign = TextAlign.Center,
          )

          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = SubPanelSurface,
            border = BorderStroke(1.dp, PanelBorder.copy(alpha = 0.7f)),
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              AuthFeatureRow(
                icon = Icons.Filled.CloudDone,
                tint = MintGreen,
                text = "Sinkronisasi konfigurasi 8 slot iklan & timer otomatis ke Cloud Firestore",
              )
              AuthFeatureRow(
                icon = Icons.Filled.Sync,
                tint = CyanBrand,
                text = "ID AdMob, AdSense, Gizokraijaw, dan HighPerf tersimpan per akun",
              )
              AuthFeatureRow(
                icon = Icons.Filled.Security,
                tint = SkyBlue,
                text = "Akses terisolasi aman dengan Google Sign-In & Firebase Auth",
              )
            }
          }

          if (errorMessage != null) {
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(12.dp),
              color = GizokraijawHeader,
              border = BorderStroke(1.dp, GizokraijawBorder),
            ) {
              Text(
                text = errorMessage.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = GizokraijawErrorText,
                modifier = Modifier.padding(12.dp),
              )
            }
          }

          if (isCheckingSession) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.padding(vertical = 8.dp),
            ) {
              CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = CyanBrand,
              )
              Text(
                text = stringResource(R.string.checking_session),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
              )
            }
          }

          Button(
            onClick = {
              if (!isSigningIn) {
                errorMessage = null
                isSigningIn = true
                coroutineScope.launch {
                  val res = performGoogleSignIn(context, Firebase.auth)
                  isSigningIn = false
                  res.onSuccess { user -> onSignedIn(user) }
                  res.onFailure { err ->
                    if (err !is SignInCancelledException) {
                      errorMessage = err.message ?: "Gagal masuk dengan Google."
                    }
                  }
                }
              }
            },
            enabled = !isSigningIn,
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("google_sign_in_button"),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
            contentPadding = PaddingValues(0.dp),
          ) {
            Box(
              modifier =
                Modifier.fillMaxSize()
                  .background(
                    Brush.horizontalGradient(listOf(SaveGradientStart, SaveGradientEnd)),
                    CircleShape,
                  ),
              contentAlignment = Alignment.Center,
            ) {
              if (isSigningIn) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = InputSurface,
                  )
                  Text(
                    text = stringResource(R.string.signing_in),
                    style = MaterialTheme.typography.labelLarge,
                    color = InputSurface,
                    fontWeight = FontWeight.Bold,
                  )
                }
              } else {
                Text(
                  text = stringResource(R.string.sign_in_with_google),
                  style = MaterialTheme.typography.labelLarge,
                  color = InputSurface,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }

          OutlinedButton(
            onClick = onContinueWithoutLogin,
            enabled = !isSigningIn,
            modifier =
              Modifier.fillMaxWidth()
                .height(48.dp)
                .testTag("continue_without_login_button"),
            shape = CircleShape,
            border = BorderStroke(1.dp, PillButtonBorder),
            colors =
              ButtonDefaults.outlinedButtonColors(
                containerColor = PillButtonSurface.copy(alpha = 0.7f),
                contentColor = TextPrimary,
              ),
          ) {
            Text(
              text = stringResource(R.string.continue_without_login),
              style = MaterialTheme.typography.labelLarge,
              color = TextPrimary,
              fontWeight = FontWeight.SemiBold,
            )
          }

          Text(
            text = stringResource(R.string.design_credit),
            style = MaterialTheme.typography.labelSmall,
            color = CyanBrand.copy(alpha = 0.85f),
          )
        }
      }
    }
  }
}

@Composable
private fun AuthFeatureRow(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  tint: Color,
  text: String,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = tint,
      modifier = Modifier.size(18.dp),
    )
    Spacer(modifier = Modifier.width(2.dp))
    Text(
      text = text,
      style = MaterialTheme.typography.bodySmall,
      color = TextSecondary,
    )
  }
}
