package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AdMasterDashboardScreen
import com.example.ui.AdMasterViewModel
import com.example.ui.theme.AdMasterProTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      AdMasterProTheme {
        val viewModel: AdMasterViewModel = viewModel()
        AdMasterDashboardScreen(viewModel = viewModel)
      }
    }
  }
}
