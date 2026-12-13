package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AdPreferencesRepository
import com.example.data.FirestoreAdRepository
import com.example.ui.AdMasterDashboardScreen
import com.example.ui.AdMasterViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.AuthViewModel
import com.example.ui.theme.AdMasterProTheme
import com.google.android.gms.ads.MobileAds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    lifecycleScope.launch(Dispatchers.IO) {
      runCatching { MobileAds.initialize(this@MainActivity) {} }
    }
    enableEdgeToEdge()
    setContent {
      AdMasterProTheme {
        AppContent()
      }
    }
  }
}

@Composable
private fun AppContent(authViewModel: AuthViewModel = viewModel()) {
  val context = LocalContext.current
  val currentUser by authViewModel.currentUser.collectAsStateWithLifecycle()
  val isCheckingSession by authViewModel.isCheckingSession.collectAsStateWithLifecycle()
  val isGuestMode by authViewModel.isGuestMode.collectAsStateWithLifecycle()

  LaunchedEffect(Unit) {
    authViewModel.attemptAutoSignInOnce(context)
  }

  val activeUser = currentUser
  val appContext = remember(context) { context.applicationContext }

  when {
    activeUser != null -> {
      val uid = activeUser.uid
      val displayName = activeUser.displayName.orEmpty()
      val email = activeUser.email.orEmpty()

      key(uid) {
        val dashboardViewModel: AdMasterViewModel =
          viewModel(
            key = uid,
            factory =
              viewModelFactory {
                initializer {
                  AdMasterViewModel(
                    userId = uid,
                    userDisplayName = displayName,
                    userEmail = email,
                    firestoreRepository = FirestoreAdRepository(appContext, uid),
                    localRepository = AdPreferencesRepository(appContext),
                  )
                }
              },
          )
        AdMasterDashboardScreen(
          viewModel = dashboardViewModel,
          onSignOutClick = {
            authViewModel.signOut(
              context = appContext,
              beforeSignOut = { dashboardViewModel.prepareForSignOut() },
            )
          },
        )
      }
    }

    isGuestMode -> {
      key("local_guest") {
        val dashboardViewModel: AdMasterViewModel =
          viewModel(
            key = "local_guest",
            factory =
              viewModelFactory {
                initializer {
                  AdMasterViewModel(
                    userId = null,
                    userDisplayName = "",
                    userEmail = "",
                    firestoreRepository = null,
                    localRepository = AdPreferencesRepository(appContext),
                  )
                }
              },
          )
        AdMasterDashboardScreen(
          viewModel = dashboardViewModel,
          onSignOutClick = { authViewModel.exitGuestMode() },
        )
      }
    }

    else -> {
      AuthScreen(
        isCheckingSession = isCheckingSession,
        onSignedIn = { /* AuthStateListener emits updated FirebaseUser */ },
        onContinueWithoutLogin = { authViewModel.enterGuestMode() },
      )
    }
  }
}
