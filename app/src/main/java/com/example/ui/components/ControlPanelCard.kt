package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AdNetwork
import com.example.model.DashboardUiState
import com.example.model.MAX_SLOT_COUNT
import com.example.model.MIN_SLOT_COUNT
import com.example.ui.theme.AmberTimer
import com.example.ui.theme.CyanBrand
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.ForceGradientEnd
import com.example.ui.theme.ForceGradientStart
import com.example.ui.theme.InputSurface
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MintGreen
import com.example.ui.theme.PanelBorder
import com.example.ui.theme.PanelSurface
import com.example.ui.theme.PillButtonBorder
import com.example.ui.theme.PillButtonSurface
import com.example.ui.theme.SaveGradientEnd
import com.example.ui.theme.SaveGradientStart
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SubPanelSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ControlPanelCard(
  state: DashboardUiState,
  onIntervalChange: (String) -> Unit,
  onPresetClick: (Int) -> Unit,
  onToggleAutoRefresh: (Boolean) -> Unit,
  onSaveClick: () -> Unit,
  onReloadNetwork: (AdNetwork) -> Unit,
  onForceRefreshAll: () -> Unit,
  onOpenAdIdMenu: () -> Unit,
  onSlotCountInputChange: (String) -> Unit,
  onApplySlotCount: (Int?) -> Unit,
  onIncrementSlotCount: () -> Unit,
  onDecrementSlotCount: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = PanelSurface.copy(alpha = 0.92f),
    border = BorderStroke(1.dp, PanelBorder),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Header row
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.Settings,
            contentDescription = null,
            tint = TextSecondary,
            modifier = Modifier.size(20.dp),
          )
          Text(
            text = stringResource(R.string.panel_control_title),
            style = MaterialTheme.typography.titleMedium,
            color = MintGreen,
            fontWeight = FontWeight.Bold,
          )
        }

        Surface(
          modifier =
            Modifier.defaultMinSize(minHeight = 40.dp)
              .clip(CircleShape)
              .clickable(onClick = onOpenAdIdMenu)
              .testTag("open_ad_id_menu_button"),
          shape = CircleShape,
          color = PillButtonSurface,
          border = BorderStroke(1.dp, CyanBrand.copy(alpha = 0.55f)),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.Key,
              contentDescription = null,
              tint = CyanBrand,
              modifier = Modifier.size(15.dp),
            )
            Text(
              text = stringResource(R.string.manage_ad_ids),
              style = MaterialTheme.typography.labelMedium,
              color = TextPrimary,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }

      // 3 Sub-cards: responsive layout
      BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        if (maxWidth >= 520.dp) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            IntervalSubCard(
              intervalInput = state.intervalInput,
              onIntervalChange = onIntervalChange,
              modifier = Modifier.weight(1f),
            )
            PresetSubCard(
              activeIntervalSeconds = state.activeIntervalSeconds,
              onPresetClick = onPresetClick,
              modifier = Modifier.weight(1.25f),
            )
            AutoRefreshSubCard(
              enabled = state.autoRefreshEnabled,
              onToggle = onToggleAutoRefresh,
              modifier = Modifier.weight(0.95f),
            )
          }
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              IntervalSubCard(
                intervalInput = state.intervalInput,
                onIntervalChange = onIntervalChange,
                modifier = Modifier.weight(1f),
              )
              AutoRefreshSubCard(
                enabled = state.autoRefreshEnabled,
                onToggle = onToggleAutoRefresh,
                modifier = Modifier.weight(1f),
              )
            }
            PresetSubCard(
              activeIntervalSeconds = state.activeIntervalSeconds,
              onPresetClick = onPresetClick,
              modifier = Modifier.fillMaxWidth(),
            )
          }
        }
      }

      // Custom Slot Count sub-card
      SlotCountSubCard(
        currentSlotCount = state.slots.size,
        slotCountInput = state.slotCountInput,
        onInputChange = onSlotCountInputChange,
        onApplyClick = { onApplySlotCount(null) },
        onPresetClick = { count -> onApplySlotCount(count) },
        onIncrementClick = onIncrementSlotCount,
        onDecrementClick = onDecrementSlotCount,
      )

      // Action buttons flow row
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        GradientActionButton(
          label = stringResource(R.string.save_settings),
          icon = Icons.Filled.Save,
          gradient = Brush.horizontalGradient(listOf(SaveGradientStart, SaveGradientEnd)),
          contentColor = InputSurface,
          onClick = onSaveClick,
          testTag = "save_settings_button",
        )
        SlateActionButton(
          label = stringResource(R.string.reload_gizokraijaw),
          onClick = { onReloadNetwork(AdNetwork.GIZOKRAIJAW) },
          testTag = "reload_gizokraijaw_button",
        )
        SlateActionButton(
          label = stringResource(R.string.reload_adsense),
          onClick = { onReloadNetwork(AdNetwork.ADSENSE) },
          testTag = "reload_adsense_button",
        )
        SlateActionButton(
          label = stringResource(R.string.reload_admob),
          onClick = { onReloadNetwork(AdNetwork.ADMOB) },
          testTag = "reload_admob_button",
        )
        SlateActionButton(
          label = stringResource(R.string.reload_highperf),
          onClick = { onReloadNetwork(AdNetwork.HIGHPERF) },
          testTag = "reload_highperf_button",
        )
        SlateActionButton(
          label = stringResource(R.string.reload_hilltopads),
          onClick = { onReloadNetwork(AdNetwork.HILLTOPADS) },
          testTag = "reload_hilltopads_button",
        )
      }

      // Centered Force Refresh All button
      Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        GradientActionButton(
          label = stringResource(R.string.force_refresh_all),
          icon = Icons.Filled.Bolt,
          gradient = Brush.horizontalGradient(listOf(ForceGradientStart, ForceGradientEnd)),
          contentColor = Color.White,
          onClick = onForceRefreshAll,
          testTag = "force_refresh_all_button",
        )
      }

      // Status strip
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = SubPanelSurface.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, PanelBorder.copy(alpha = 0.6f)),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          StatusMetricItem(
            label = "Slot:",
            value = "${state.slots.size}",
            valueColor = SkyBlue,
          )
          StatusMetricItem(
            label = "Interval:",
            value = "${state.activeIntervalSeconds}s",
            valueColor = CyanBrand,
          )
          StatusMetricItem(
            label = "Status:",
            value =
              if (state.autoRefreshEnabled) stringResource(R.string.status_running)
              else stringResource(R.string.status_paused),
            valueColor = if (state.autoRefreshEnabled) MintGreen else AmberTimer,
          )
          StatusMetricItem(
            label = "Next:",
            value = if (state.autoRefreshEnabled) "${state.remainingSeconds}s" else "--",
            valueColor = AmberTimer,
          )
        }
      }
    }
  }
}

@Composable
private fun IntervalSubCard(
  intervalInput: String,
  onIntervalChange: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(12.dp),
    color = SubPanelSurface,
    border = BorderStroke(1.dp, PanelBorder.copy(alpha = 0.7f)),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = stringResource(R.string.interval_auto_refresh),
        style = MaterialTheme.typography.bodySmall,
        color = TextSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Box(
          modifier =
            Modifier.weight(1f)
              .defaultMinSize(minHeight = 40.dp)
              .clip(RoundedCornerShape(8.dp))
              .background(InputSurface)
              .border(1.dp, PanelBorder, RoundedCornerShape(8.dp))
              .padding(horizontal = 10.dp, vertical = 8.dp),
          contentAlignment = Alignment.Center,
        ) {
          BasicTextField(
            value = intervalInput,
            onValueChange = onIntervalChange,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            cursorBrush = SolidColor(CyanBrand),
            textStyle =
              MaterialTheme.typography.bodyMedium.copy(
                color = TextPrimary,
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
              ),
            modifier = Modifier.fillMaxWidth().testTag("interval_input_field"),
          )
        }
        Text(
          text = stringResource(R.string.unit_seconds),
          style = MaterialTheme.typography.bodySmall,
          color = TextMuted,
        )
      }
    }
  }
}

@Composable
private fun PresetSubCard(
  activeIntervalSeconds: Int,
  onPresetClick: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val presets = listOf(10 to "10s", 15 to "15s", 30 to "30s", 60 to "1m")
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(12.dp),
    color = SubPanelSurface,
    border = BorderStroke(1.dp, PanelBorder.copy(alpha = 0.7f)),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = stringResource(R.string.quick_preset),
        style = MaterialTheme.typography.bodySmall,
        color = TextSecondary,
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        presets.forEach { (seconds, label) ->
          val selected = activeIntervalSeconds == seconds
          Surface(
            modifier =
              Modifier.weight(1f)
                .defaultMinSize(minHeight = 38.dp)
                .clip(RoundedCornerShape(18.dp))
                .clickable { onPresetClick(seconds) }
                .testTag("preset_${label}_chip"),
            shape = RoundedCornerShape(18.dp),
            color = if (selected) EmeraldGreen else PillButtonSurface,
            border =
              if (selected) null else BorderStroke(1.dp, PillButtonBorder.copy(alpha = 0.7f)),
          ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
              Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) InputSurface else TextPrimary,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun AutoRefreshSubCard(
  enabled: Boolean,
  onToggle: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(12.dp),
    color = SubPanelSurface,
    border = BorderStroke(1.dp, PanelBorder.copy(alpha = 0.7f)),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.Sync,
          contentDescription = null,
          tint = CyanBrand,
          modifier = Modifier.size(14.dp),
        )
        Text(
          text = stringResource(R.string.auto_refresh_label),
          style = MaterialTheme.typography.bodySmall,
          color = TextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Switch(
          checked = enabled,
          onCheckedChange = onToggle,
          modifier = Modifier.testTag("auto_refresh_switch"),
          colors =
            SwitchDefaults.colors(
              checkedThumbColor = Color.White,
              checkedTrackColor = EmeraldGreen,
              uncheckedThumbColor = TextSecondary,
              uncheckedTrackColor = PillButtonSurface,
              uncheckedBorderColor = PillButtonBorder,
            ),
        )
        Text(
          text = if (enabled) "ON" else "OFF",
          style = MaterialTheme.typography.titleSmall,
          color = if (enabled) MintGreen else TextMuted,
          fontWeight = FontWeight.Bold,
        )
      }
    }
  }
}

@Composable
private fun GradientActionButton(
  label: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  gradient: Brush,
  contentColor: Color,
  onClick: () -> Unit,
  testTag: String,
) {
  Button(
    onClick = onClick,
    modifier = Modifier.defaultMinSize(minHeight = 42.dp).testTag(testTag),
    shape = CircleShape,
    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
    contentPadding = PaddingValues(0.dp),
  ) {
    Row(
      modifier =
        Modifier.background(gradient, CircleShape)
          .padding(horizontal = 16.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = contentColor,
        modifier = Modifier.size(16.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        fontSize = 12.sp,
        color = contentColor,
        fontWeight = FontWeight.Bold,
      )
    }
  }
}

@Composable
private fun SlateActionButton(
  label: String,
  onClick: () -> Unit,
  testTag: String,
) {
  Button(
    onClick = onClick,
    modifier = Modifier.defaultMinSize(minHeight = 42.dp).testTag(testTag),
    shape = CircleShape,
    colors =
      ButtonDefaults.buttonColors(
        containerColor = PillButtonSurface,
        contentColor = TextPrimary,
      ),
    border = BorderStroke(1.dp, PillButtonBorder),
    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
  ) {
    Icon(
      imageVector = Icons.Filled.Refresh,
      contentDescription = null,
      tint = SkyBlue,
      modifier = Modifier.size(15.dp),
    )
    Spacer(modifier = Modifier.width(6.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      fontSize = 12.sp,
      color = TextPrimary,
      fontWeight = FontWeight.SemiBold,
    )
  }
}

@Composable
private fun StatusMetricItem(
  label: String,
  value: String,
  valueColor: Color,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Text(text = label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
    Text(
      text = value,
      style = MaterialTheme.typography.bodySmall,
      color = valueColor,
      fontFamily = JetBrainsMono,
      fontWeight = FontWeight.Bold,
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SlotCountSubCard(
  currentSlotCount: Int,
  slotCountInput: String,
  onInputChange: (String) -> Unit,
  onApplyClick: () -> Unit,
  onPresetClick: (Int) -> Unit,
  onIncrementClick: () -> Unit,
  onDecrementClick: () -> Unit,
) {
  val presets = listOf(10, 17, 20, 30)
  Surface(
    modifier = Modifier.fillMaxWidth().testTag("slot_count_sub_card"),
    shape = RoundedCornerShape(12.dp),
    color = SubPanelSurface,
    border = BorderStroke(1.dp, PanelBorder.copy(alpha = 0.7f)),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.GridView,
            contentDescription = null,
            tint = AmberTimer,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = stringResource(R.string.slot_count_label),
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            fontWeight = FontWeight.SemiBold,
          )
        }
        Text(
          text = "$MIN_SLOT_COUNT–$MAX_SLOT_COUNT slot",
          style = MaterialTheme.typography.labelSmall,
          color = TextMuted,
          fontFamily = JetBrainsMono,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        // Decrement button (48.dp touch target)
        Surface(
          shape = CircleShape,
          color = PillButtonSurface,
          border = BorderStroke(1.dp, PillButtonBorder),
        ) {
          IconButton(
            onClick = onDecrementClick,
            enabled = currentSlotCount > MIN_SLOT_COUNT,
            modifier = Modifier.size(48.dp).testTag("decrement_slot_count_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Remove,
              contentDescription = stringResource(R.string.remove_slot_desc),
              tint = if (currentSlotCount > MIN_SLOT_COUNT) TextPrimary else TextMuted,
              modifier = Modifier.size(18.dp),
            )
          }
        }

        // Editable numeric slot count input
        Box(
          modifier =
            Modifier.weight(1f)
              .defaultMinSize(minHeight = 48.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(InputSurface)
              .border(1.dp, PanelBorder, RoundedCornerShape(10.dp))
              .padding(horizontal = 10.dp, vertical = 8.dp),
          contentAlignment = Alignment.Center,
        ) {
          BasicTextField(
            value = slotCountInput,
            onValueChange = onInputChange,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            cursorBrush = SolidColor(AmberTimer),
            textStyle =
              MaterialTheme.typography.titleSmall.copy(
                color = TextPrimary,
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
              ),
            modifier = Modifier.fillMaxWidth().testTag("slot_count_input_field"),
          )
        }

        // Increment button (48.dp touch target)
        Surface(
          shape = CircleShape,
          color = PillButtonSurface,
          border = BorderStroke(1.dp, PillButtonBorder),
        ) {
          IconButton(
            onClick = onIncrementClick,
            enabled = currentSlotCount < MAX_SLOT_COUNT,
            modifier = Modifier.size(48.dp).testTag("increment_slot_count_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Add,
              contentDescription = stringResource(R.string.add_slot_desc),
              tint = if (currentSlotCount < MAX_SLOT_COUNT) CyanBrand else TextMuted,
              modifier = Modifier.size(18.dp),
            )
          }
        }

        // Apply button
        Button(
          onClick = onApplyClick,
          modifier =
            Modifier.defaultMinSize(minHeight = 48.dp).testTag("apply_slot_count_button"),
          shape = CircleShape,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = EmeraldGreen,
              contentColor = InputSurface,
            ),
          contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        ) {
          Text(
            text = stringResource(R.string.apply_slot_count),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
          )
        }
      }

      // Quick slot count preset chips
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        presets.forEach { count ->
          val selected = currentSlotCount == count
          Surface(
            modifier =
              Modifier.defaultMinSize(minWidth = 60.dp, minHeight = 48.dp)
                .clip(RoundedCornerShape(24.dp))
                .clickable { onPresetClick(count) }
                .testTag("slot_preset_${count}_chip"),
            shape = RoundedCornerShape(24.dp),
            color = if (selected) AmberTimer else PillButtonSurface,
            border =
              if (selected) null else BorderStroke(1.dp, PillButtonBorder.copy(alpha = 0.7f)),
          ) {
            Box(
              contentAlignment = Alignment.Center,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            ) {
              Text(
                text = "$count slot",
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) InputSurface else TextPrimary,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }
    }
  }
}
