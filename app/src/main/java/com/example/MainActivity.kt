package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AdMasterDashboardScreen
import com.example.ui.AdMasterViewModel
import com.example.ui.theme.AdMasterProTheme
import com.google.android.gms.ads.MobileAds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    val dashboardViewModel = ViewModelProvider(this)[AdMasterViewModel::class.java]
    lifecycleScope.launch(Dispatchers.IO) {
      runCatching {
        MobileAds.initialize(this@MainActivity) {
          dashboardViewModel.onMobileAdsInitialized()
        }
      }.onFailure {
        dashboardViewModel.onMobileAdsInitialized()
      }
    }
    enableEdgeToEdge()
    setContent {
      AdMasterProTheme {
        val viewModel: AdMasterViewModel = viewModel()
        AdMasterDashboardScreen(viewModel = viewModel)
      }
    }
  }
}
