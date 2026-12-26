package com.example.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.AdNetwork
import com.example.model.AdSlotConfig
import com.example.ui.components.AdIdMenuSheet
import com.example.ui.components.AdSlotCard
import com.example.ui.components.ControlPanelCard
import com.example.ui.components.SlotEditorSheet
import com.example.ui.components.VpnLocationCard
import kotlinx.coroutines.launch
import com.example.ui.theme.BgGradientBottom
import com.example.ui.theme.BgGradientMid
import com.example.ui.theme.BgGradientTop
import com.example.ui.theme.CyanBrand
import com.example.ui.theme.CyanBright
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PanelSurface
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun AdMasterDashboardScreen(viewModel: AdMasterViewModel) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()
  val vpnSettingsUnavailableText = stringResource(R.string.vpn_settings_unavailable)

  LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
    viewModel.refreshVpnAndLocation(debounceMs = 300L)
  }

  LaunchedEffect(uiState.statusMessage) {
    val msg = uiState.statusMessage
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearStatusMessage()
    }
  }

  val backgroundBrush =
    Brush.verticalGradient(colors = listOf(BgGradientTop, BgGradientMid, BgGradientBottom))

  Scaffold(
    modifier = Modifier.fillMaxSize().background(backgroundBrush),
    containerColor = Color.Transparent,
    contentWindowInsets = WindowInsets.safeDrawing,
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
  ) { innerPadding ->
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(backgroundBrush)
          .padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      BoxWithConstraints(
        modifier = Modifier.fillMaxWidth().widthIn(max = 1080.dp),
      ) {
        val columnCount = if (maxWidth >= 840.dp) 4 else 2
        val rows = remember(uiState.slots, columnCount) { buildSlotRows(uiState.slots, columnCount) }

        LazyColumn(
          modifier = Modifier.fillMaxWidth(),
          contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          // Brand Header
          item(key = "brand_header") {
            Column(
              modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.RocketLaunch,
                  contentDescription = null,
                  tint = SkyBlue,
                  modifier = Modifier.size(28.dp),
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
                text = "${uiState.slots.size}-Slot Multi-Network Advertising Platform",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center,
              )
              Text(
                text = stringResource(R.string.design_credit),
                style = MaterialTheme.typography.labelSmall,
                color = CyanBrand.copy(alpha = 0.9f),
                textAlign = TextAlign.Center,
              )
            }
          }

          // Status VPN & Lokasi Jaringan
          item(key = "vpn_location_card") {
            VpnLocationCard(
              vpnStatus = uiState.vpnStatus,
              onOpenVpnSettings = {
                try {
                  context.startActivity(Intent(Settings.ACTION_VPN_SETTINGS))
                } catch (_: ActivityNotFoundException) {
                  try {
                    context.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS))
                  } catch (_: ActivityNotFoundException) {
                    coroutineScope.launch {
                      snackbarHostState.showSnackbar(vpnSettingsUnavailableText)
                    }
                  }
                }
              },
              onRefreshLocation = { viewModel.refreshVpnAndLocation() },
            )
          }

          // Panel Kontrol
          item(key = "control_panel") {
            ControlPanelCard(
              state = uiState,
              onIntervalChange = viewModel::onIntervalInputChanged,
              onPresetClick = viewModel::onPresetSelected,
              onToggleAutoRefresh = viewModel::onToggleAutoRefresh,
              onSaveClick = viewModel::onSaveSettings,
              onReloadNetwork = viewModel::onReloadNetwork,
              onForceRefreshAll = viewModel::triggerForceRefreshAll,
              onOpenAdIdMenu = viewModel::openAdIdMenu,
              onSlotCountInputChange = viewModel::onSlotCountInputChanged,
              onApplySlotCount = viewModel::onApplySlotCount,
              onIncrementSlotCount = viewModel::onIncrementSlotCount,
              onDecrementSlotCount = viewModel::onDecrementSlotCount,
            )
          }

          // Progress Auto Refresh Section
          item(key = "progress_bar") {
            Column(
              modifier = Modifier.fillMaxWidth(),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = stringResource(R.string.progress_auto_refresh),
                  style = MaterialTheme.typography.bodyMedium,
                  color = TextSecondary,
                )
                Text(
                  text = "${uiState.progressPercent}%",
                  style = MaterialTheme.typography.bodyMedium,
                  fontFamily = JetBrainsMono,
                  color = TextPrimary,
                  fontWeight = FontWeight.Bold,
                )
              }
              GradientLinearProgress(progress = uiState.progressFraction)
            }
          }

          // Dynamic Multi-Network Slot Grid: AdMob spans 2 columns so banner width is >= 320dp
          items(
            items = rows,
            key = { rowItems -> "row_" + rowItems.joinToString("_") { it.slot.id.toString() } },
          ) { rowItems ->
            val usedColumns = rowItems.sumOf { it.span }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              rowItems.forEach { item ->
                AdSlotCard(
                  slot = item.slot,
                  adSensePublisherId = uiState.adSensePublisherId,
                  isMobileAdsInitialized = uiState.isMobileAdsInitialized,
                  onReloadSlot = viewModel::onReloadSlot,
                  onEditSlot = viewModel::openSlotEditor,
                  onLoadStarted = viewModel::onSlotLoadStarted,
                  onLoadFinished = viewModel::onSlotLoadFinished,
                  onLoadFailed = viewModel::onSlotLoadFailed,
                  modifier = Modifier.weight(item.span.toFloat()),
                )
              }
              repeat(columnCount - usedColumns) {
                Spacer(modifier = Modifier.weight(1f))
              }
            }
          }

          // Footer
          item(key = "footer") {
            Text(
              text = "${stringResource(R.string.app_name)} • ${stringResource(R.string.design_credit)}",
              style = MaterialTheme.typography.bodySmall,
              color = TextSecondary.copy(alpha = 0.7f),
              textAlign = TextAlign.Center,
              modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 12.dp),
            )
          }
        }
      }
    }

    // Manual Ad ID Menu Sheet
    if (uiState.isAdIdMenuOpen) {
      AdIdMenuSheet(
        currentPublisherId = uiState.adSensePublisherId,
        slots = uiState.slots,
        onDismiss = viewModel::dismissAdIdMenu,
        onSaveAll = viewModel::saveManualAdIds,
      )
    }

    // Slot Editor Modal Sheet
    val editingSlot = uiState.slots.firstOrNull { it.id == uiState.editingSlotId }
    if (editingSlot != null) {
      SlotEditorSheet(
        slot = editingSlot,
        onDismiss = viewModel::dismissSlotEditor,
        onSave = { network, dims, adId, tag, diagnostic ->
          viewModel.saveSlotConfiguration(
            slotId = editingSlot.id,
            network = network,
            dimensionsLabel = dims,
            adId = adId,
            tagOrUrl = tag,
            useDiagnosticContainer = diagnostic,
          )
        },
      )
    }
  }
}

private data class GridSlotItem(
  val slot: AdSlotConfig,
  val span: Int,
)

private fun buildSlotRows(slots: List<AdSlotConfig>, columnCount: Int): List<List<GridSlotItem>> {
  val rows = mutableListOf<List<GridSlotItem>>()
  var currentRow = mutableListOf<GridSlotItem>()
  var currentSpan = 0

  slots.forEach { slot ->
    val desiredSpan = if (slot.network == AdNetwork.ADMOB) 2.coerceAtMost(columnCount) else 1
    if (currentSpan + desiredSpan > columnCount && currentRow.isNotEmpty()) {
      rows.add(currentRow)
      currentRow = mutableListOf()
      currentSpan = 0
    }
    currentRow.add(GridSlotItem(slot = slot, span = desiredSpan))
    currentSpan += desiredSpan
    if (currentSpan >= columnCount) {
      rows.add(currentRow)
      currentRow = mutableListOf()
      currentSpan = 0
    }
  }
  if (currentRow.isNotEmpty()) {
    rows.add(currentRow)
  }
  return rows
}

@Composable
private fun GradientLinearProgress(progress: Float) {
  val clamped = progress.coerceIn(0f, 1f)
  Box(
    modifier =
      Modifier.fillMaxWidth()
        .height(8.dp)
        .clip(RoundedCornerShape(999.dp))
        .background(PanelSurface),
  ) {
    if (clamped > 0f) {
      Box(
        modifier =
          Modifier.fillMaxWidth(clamped)
            .height(8.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(Brush.horizontalGradient(listOf(CyanBright, EmeraldGreen))),
      )
    }
  }
}
