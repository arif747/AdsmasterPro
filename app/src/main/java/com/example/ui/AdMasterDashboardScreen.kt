package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.CloudSyncStatus
import com.example.ui.components.AdIdMenuSheet
import com.example.ui.components.AdSlotCard
import com.example.ui.components.ControlPanelCard
import com.example.ui.components.SlotEditorSheet
import com.example.ui.theme.BgGradientBottom
import com.example.ui.theme.BgGradientMid
import com.example.ui.theme.BgGradientTop
import com.example.ui.theme.CyanBrand
import com.example.ui.theme.CyanBright
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.GizokraijawBorder
import com.example.ui.theme.GizokraijawErrorText
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MintGreen
import com.example.ui.theme.PanelBorder
import com.example.ui.theme.PanelSurface
import com.example.ui.theme.PillButtonBorder
import com.example.ui.theme.PillButtonSurface
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun AdMasterDashboardScreen(
  viewModel: AdMasterViewModel,
  onSignOutClick: () -> Unit,
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }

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
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .widthIn(max = 1080.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        // Brand Header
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
            text = stringResource(R.string.app_subtitle),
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

        // Cloud Sync Account Bar
        CloudAccountSyncBar(
          displayName = uiState.userDisplayName,
          email = uiState.userEmail,
          isGuestMode = uiState.isGuestMode,
          syncStatus = uiState.cloudSyncStatus,
          onAuthActionClick = onSignOutClick,
        )

        // Panel Kontrol
        ControlPanelCard(
          state = uiState,
          onIntervalChange = viewModel::onIntervalInputChanged,
          onPresetClick = viewModel::onPresetSelected,
          onToggleAutoRefresh = viewModel::onToggleAutoRefresh,
          onSaveClick = viewModel::onSaveSettings,
          onReloadNetwork = viewModel::onReloadNetwork,
          onForceRefreshAll = viewModel::triggerForceRefreshAll,
          onOpenAdIdMenu = viewModel::openAdIdMenu,
        )

        // Progress Auto Refresh Section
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

        // 8-Slot Adaptive Grid (2 columns on phone, 4 columns on expanded tablet)
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
          val columnCount = if (maxWidth >= 840.dp) 4 else 2
          val rows = uiState.slots.chunked(columnCount)

          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            rows.forEach { rowSlots ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                rowSlots.forEach { slot ->
                  AdSlotCard(
                    slot = slot,
                    adSensePublisherId = uiState.adSensePublisherId,
                    onReloadSlot = viewModel::onReloadSlot,
                    onEditSlot = viewModel::openSlotEditor,
                    onLoadStarted = viewModel::onSlotLoadStarted,
                    onLoadFinished = viewModel::onSlotLoadFinished,
                    onLoadFailed = viewModel::onSlotLoadFailed,
                    modifier = Modifier.weight(1f),
                  )
                }
                repeat(columnCount - rowSlots.size) { Spacer(modifier = Modifier.weight(1f)) }
              }
            }
          }
        }

        Text(
          text = "${stringResource(R.string.app_name)} • ${stringResource(R.string.design_credit)}",
          style = MaterialTheme.typography.bodySmall,
          color = TextSecondary.copy(alpha = 0.7f),
          textAlign = TextAlign.Center,
          modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 12.dp),
        )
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

@Composable
private fun CloudAccountSyncBar(
  displayName: String,
  email: String,
  isGuestMode: Boolean,
  syncStatus: CloudSyncStatus,
  onAuthActionClick: () -> Unit,
) {
  val syncIcon =
    when (syncStatus) {
      CloudSyncStatus.Synced -> Icons.Filled.CloudDone
      CloudSyncStatus.Syncing -> Icons.Filled.Sync
      CloudSyncStatus.LocalOnly -> Icons.Filled.Smartphone
      is CloudSyncStatus.Error -> Icons.Filled.CloudOff
    }
  val syncColor =
    when (syncStatus) {
      CloudSyncStatus.Synced -> MintGreen
      CloudSyncStatus.Syncing -> CyanBrand
      CloudSyncStatus.LocalOnly -> CyanBrand
      is CloudSyncStatus.Error -> GizokraijawErrorText
    }
  val syncLabel =
    when (syncStatus) {
      CloudSyncStatus.Synced -> stringResource(R.string.cloud_sync_active)
      CloudSyncStatus.Syncing -> stringResource(R.string.cloud_sync_syncing)
      CloudSyncStatus.LocalOnly -> stringResource(R.string.local_mode_subtitle)
      is CloudSyncStatus.Error -> stringResource(R.string.cloud_sync_error)
    }
  val borderColor =
    if (syncStatus is CloudSyncStatus.Error) GizokraijawBorder else PanelBorder
  val primaryText =
    if (isGuestMode) stringResource(R.string.local_mode_title)
    else displayName.ifBlank { email.ifBlank { "Google Account" } }
  val secondaryText =
    if (!isGuestMode && email.isNotBlank()) "$syncLabel • $email" else syncLabel
  val actionLabel =
    if (isGuestMode) stringResource(R.string.sign_in_short)
    else stringResource(R.string.sign_out)
  val actionIcon =
    if (isGuestMode) Icons.AutoMirrored.Filled.Login
    else Icons.AutoMirrored.Filled.Logout
  val actionTag =
    if (isGuestMode) "sign_in_from_dashboard_button" else "sign_out_button"

  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    color = PanelSurface.copy(alpha = 0.88f),
    border = BorderStroke(1.dp, borderColor),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.weight(1f).padding(end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          imageVector = syncIcon,
          contentDescription = syncLabel,
          tint = syncColor,
          modifier = Modifier.size(20.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = primaryText,
            style = MaterialTheme.typography.labelLarge,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = secondaryText,
            style = MaterialTheme.typography.bodySmall,
            color = syncColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Surface(
        modifier =
          Modifier.defaultMinSize(minHeight = 48.dp)
            .clip(CircleShape)
            .clickable(onClick = onAuthActionClick)
            .testTag(actionTag),
        shape = CircleShape,
        color = PillButtonSurface,
        border = BorderStroke(1.dp, PillButtonBorder),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = actionIcon,
            contentDescription = actionLabel,
            tint = if (isGuestMode) CyanBrand else TextSecondary,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = actionLabel,
            style = MaterialTheme.typography.labelMedium,
            color = TextPrimary,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }
    }
  }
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
