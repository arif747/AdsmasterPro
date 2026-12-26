package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AdNetwork
import com.example.model.AdSlotConfig
import com.example.ui.theme.AdMobBadge
import com.example.ui.theme.AdSenseBadge
import com.example.ui.theme.CyanBrand
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.GizokraijawBadge
import com.example.ui.theme.HighPerfBadge
import com.example.ui.theme.HilltopAdsBadge
import com.example.ui.theme.InputSurface
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PanelBorder
import com.example.ui.theme.PanelSurface
import com.example.ui.theme.PillButtonBorder
import com.example.ui.theme.PillButtonSurface
import com.example.ui.theme.SubPanelSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private const val ADMOB_TEST_BANNER_UNIT_ID = "ca-app-pub-3940256099942544/6300978111"
private const val ADMOB_LIVE_BANNER_UNIT_ID = "ca-app-pub-7539473819472472/2558427609"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdIdMenuSheet(
  currentPublisherId: String,
  slots: List<AdSlotConfig>,
  onDismiss: () -> Unit,
  onSaveAll: (publisherId: String, slotAdIds: Map<Int, String>) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var publisherId by remember(currentPublisherId) { mutableStateOf(currentPublisherId) }
  val slotInputs =
    remember(slots) {
      mutableStateMapOf<Int, String>().apply {
        slots.forEach { slot -> put(slot.id, slot.adId) }
      }
    }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = PanelSurface,
    contentColor = TextPrimary,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp)
          .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Outlined.Key,
          contentDescription = null,
          tint = CyanBrand,
          modifier = Modifier.size(22.dp),
        )
        Text(
          text = stringResource(R.string.manual_ad_id_menu_title),
          style = MaterialTheme.typography.titleMedium,
          color = CyanBrand,
          fontWeight = FontWeight.Bold,
        )
      }

      Text(
        text = "${stringResource(R.string.manual_ad_id_menu_subtitle)} (Total: ${slots.size} slot)",
        style = MaterialTheme.typography.bodySmall,
        color = TextSecondary,
      )

      // AdSense Publisher ID
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = SubPanelSurface,
        border = BorderStroke(1.dp, AdSenseBadge.copy(alpha = 0.5f)),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = "AdSense Publisher ID (Global)",
            style = MaterialTheme.typography.labelMedium,
            color = TextPrimary,
          )
          OutlinedTextField(
            value = publisherId,
            onValueChange = { publisherId = it },
            placeholder = { Text("ca-pub-xxxxxxxxxxxxxxxx", color = TextMuted) },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
            trailingIcon = {
              if (publisherId.isNotEmpty()) {
                IconButton(onClick = { publisherId = "" }) {
                  Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Hapus Publisher ID",
                    tint = TextSecondary,
                  )
                }
              }
            },
            modifier = Modifier.fillMaxWidth().testTag("adsense_publisher_id_input"),
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AdSenseBadge,
                unfocusedBorderColor = PanelBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                focusedContainerColor = InputSurface,
                unfocusedContainerColor = InputSurface,
              ),
          )
        }
      }

      // Per-Slot Manual Ad IDs (Slot 1..N)
      slots.forEach { slot ->
        val badgeColor =
          when (slot.network) {
            AdNetwork.GIZOKRAIJAW -> GizokraijawBadge
            AdNetwork.ADSENSE -> AdSenseBadge
            AdNetwork.ADMOB -> AdMobBadge
            AdNetwork.HIGHPERF -> HighPerfBadge
            AdNetwork.HILLTOPADS -> HilltopAdsBadge
          }
        val placeholderText =
          when (slot.network) {
            AdNetwork.GIZOKRAIJAW -> "Zone ID / URL Gizokraijaw (mis. 884210)"
            AdNetwork.ADSENSE -> "AdSense Slot ID (mis. 1234567890)"
            AdNetwork.ADMOB -> "AdMob Unit ID (ca-app-pub-xxx/yyy)"
            AdNetwork.HIGHPERF -> "HighPerf Key / ID (mis. a1b2c3d4...)"
            AdNetwork.HILLTOPADS -> "Zone ID / Script / Direct Link HilltopAds"
          }
        val currentValue = slotInputs[slot.id].orEmpty()

        Surface(
          shape = RoundedCornerShape(12.dp),
          color = SubPanelSurface,
          border = BorderStroke(1.dp, PanelBorder),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = "Slot ${slot.id}",
                  style = MaterialTheme.typography.titleSmall,
                  color = TextPrimary,
                  fontWeight = FontWeight.Bold,
                )
                slot.dimensionsLabel?.let { dim ->
                  Text(
                    text = dim,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    fontFamily = JetBrainsMono,
                  )
                }
              }

              Surface(shape = RoundedCornerShape(999.dp), color = badgeColor) {
                Text(
                  text = slot.network.badgeLabel,
                  style = MaterialTheme.typography.labelSmall,
                  fontSize = 9.sp,
                  color = Color.White,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
              }
            }

            OutlinedTextField(
              value = currentValue,
              onValueChange = { slotInputs[slot.id] = it },
              placeholder = { Text(placeholderText, color = TextMuted, fontSize = 12.sp) },
              singleLine = true,
              textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
              trailingIcon = {
                if (currentValue.isNotEmpty()) {
                  IconButton(onClick = { slotInputs[slot.id] = "" }) {
                    Icon(
                      imageVector = Icons.Filled.Close,
                      contentDescription = "Hapus ID Slot ${slot.id}",
                      tint = TextSecondary,
                    )
                  }
                }
              },
              modifier = Modifier.fillMaxWidth().testTag("manual_ad_id_slot_${slot.id}_input"),
              colors =
                OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = badgeColor,
                  unfocusedBorderColor = PanelBorder,
                  focusedTextColor = TextPrimary,
                  unfocusedTextColor = TextPrimary,
                  focusedContainerColor = InputSurface,
                  unfocusedContainerColor = InputSurface,
                ),
            )

            if (slot.network == AdNetwork.ADMOB) {
              Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Surface(
                  modifier =
                    Modifier.clip(RoundedCornerShape(8.dp))
                      .clickable { slotInputs[slot.id] = ADMOB_TEST_BANNER_UNIT_ID },
                  shape = RoundedCornerShape(8.dp),
                  color = PillButtonSurface,
                  border = BorderStroke(1.dp, AdMobBadge.copy(alpha = 0.6f)),
                ) {
                  Text(
                    text = "Test ID Google",
                    style = MaterialTheme.typography.labelSmall,
                    color = AdMobBadge,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                  )
                }
                Surface(
                  modifier =
                    Modifier.clip(RoundedCornerShape(8.dp))
                      .clickable { slotInputs[slot.id] = ADMOB_LIVE_BANNER_UNIT_ID },
                  shape = RoundedCornerShape(8.dp),
                  color = PillButtonSurface,
                  border = BorderStroke(1.dp, CyanBrand.copy(alpha = 0.6f)),
                ) {
                  Text(
                    text = "Live ID Anda",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanBrand,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                  )
                }
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(4.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = onDismiss,
          modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
          border = BorderStroke(1.dp, PillButtonBorder),
        ) {
          Text("Batal", color = TextSecondary)
        }
        Button(
          onClick = { onSaveAll(publisherId, slotInputs.toMap()) },
          modifier =
            Modifier.weight(1.2f)
              .defaultMinSize(minHeight = 48.dp)
              .testTag("save_all_ad_ids_button"),
          colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
        ) {
          Text(
            text = stringResource(R.string.save_all_ad_ids),
            color = InputSurface,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}
