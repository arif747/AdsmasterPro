package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SlotEditorSheet(
  slot: AdSlotConfig,
  onDismiss: () -> Unit,
  onSave: (AdNetwork, String, String, String, Boolean) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var selectedNetwork by remember(slot.id) { mutableStateOf(slot.network) }
  var dimensions by remember(slot.id) { mutableStateOf(slot.dimensionsLabel.orEmpty()) }
  var adId by remember(slot.id) { mutableStateOf(slot.adId) }
  var tagOrUrl by remember(slot.id) { mutableStateOf(slot.tagOrUrl) }
  var useDiagnostic by remember(slot.id) { mutableStateOf(slot.useDiagnosticContainer) }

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
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        text = "${stringResource(R.string.configure_slot)} #${slot.id}",
        style = MaterialTheme.typography.titleMedium,
        color = CyanBrand,
        fontWeight = FontWeight.Bold,
      )

      // Network Selector (FlowRow for 4 networks cleanly without truncation)
      Text(
        text = "Ad Network",
        style = MaterialTheme.typography.bodySmall,
        color = TextSecondary,
      )
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        AdNetwork.entries.forEach { network ->
          val isSelected = selectedNetwork == network
          val accent =
            when (network) {
              AdNetwork.GIZOKRAIJAW -> GizokraijawBadge
              AdNetwork.ADSENSE -> AdSenseBadge
              AdNetwork.ADMOB -> AdMobBadge
              AdNetwork.HIGHPERF -> HighPerfBadge
              AdNetwork.HILLTOPADS -> HilltopAdsBadge
            }
          Surface(
            modifier =
              Modifier.defaultMinSize(minHeight = 42.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable { selectedNetwork = network },
            shape = RoundedCornerShape(10.dp),
            color = if (isSelected) accent else SubPanelSurface,
            border = if (isSelected) null else BorderStroke(1.dp, PanelBorder),
          ) {
            Box(
              contentAlignment = Alignment.Center,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
              Text(
                text = network.displayName,
                style = MaterialTheme.typography.labelMedium,
                color = if (isSelected) Color.White else TextSecondary,
              )
            }
          }
        }
      }

      // Manual Ad ID Field
      OutlinedTextField(
        value = adId,
        onValueChange = { adId = it },
        label = {
          Text(
            when (selectedNetwork) {
              AdNetwork.ADMOB -> "AdMob Ad Unit ID"
              AdNetwork.HILLTOPADS -> "HilltopAds Zone ID / Direct Link"
              else -> "ID Iklan Manual (Zone / Slot / Key ID)"
            }
          )
        },
        placeholder = {
          Text(
            when (selectedNetwork) {
              AdNetwork.ADMOB -> "ca-app-pub-3940256099942544/6300978111"
              AdNetwork.HILLTOPADS -> "mis. hilltop_zone_16 atau URL direct link"
              else -> "mis. 1234567890 atau zone_id"
            }
          )
        },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
        modifier = Modifier.fillMaxWidth().testTag("slot_editor_ad_id_input"),
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedBorderColor = CyanBrand,
            unfocusedBorderColor = PanelBorder,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary,
            focusedContainerColor = InputSurface,
            unfocusedContainerColor = InputSurface,
          ),
      )

      if (selectedNetwork == AdNetwork.ADMOB) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            modifier =
              Modifier.clip(RoundedCornerShape(8.dp))
                .clickable { adId = "ca-app-pub-3940256099942544/6300978111" },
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
                .clickable { adId = "ca-app-pub-7539473819472472/2558427609" },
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

      // Dimensions Field
      OutlinedTextField(
        value = dimensions,
        onValueChange = { dimensions = it },
        label = { Text("Dimensi Badge (opsional, mis. 300x250)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedBorderColor = CyanBrand,
            unfocusedBorderColor = PanelBorder,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary,
            focusedContainerColor = InputSurface,
            unfocusedContainerColor = InputSurface,
          ),
      )

      if (selectedNetwork != AdNetwork.ADMOB) {
        // Tag or URL Field (for WebView-based networks)
        OutlinedTextField(
          value = tagOrUrl,
          onValueChange = { tagOrUrl = it },
          label = { Text("URL atau Script HTML/JS Ad Tag (opsional)") },
          placeholder = { Text("https://... atau <script>...</script>") },
          minLines = 3,
          maxLines = 7,
          textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
          modifier = Modifier.fillMaxWidth().testTag("slot_editor_tag_input"),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedBorderColor = CyanBrand,
              unfocusedBorderColor = PanelBorder,
              focusedTextColor = TextPrimary,
              unfocusedTextColor = TextPrimary,
              focusedContainerColor = InputSurface,
              unfocusedContainerColor = InputSurface,
            ),
        )

        // Diagnostic Container Toggle
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = SubPanelSurface,
          border = BorderStroke(1.dp, PanelBorder),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Container WebView Siap-Muat",
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
              )
              Text(
                text = "Aktifkan kontainer WebView lokal saat tag kosong",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
              )
            }
            Switch(
              checked = useDiagnostic,
              onCheckedChange = { useDiagnostic = it },
              colors =
                SwitchDefaults.colors(
                  checkedThumbColor = Color.White,
                  checkedTrackColor = EmeraldGreen,
                  uncheckedTrackColor = PillButtonSurface,
                ),
            )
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
          onClick = { onSave(selectedNetwork, dimensions, adId, tagOrUrl, useDiagnostic) },
          modifier =
            Modifier.weight(1f)
              .defaultMinSize(minHeight = 48.dp)
              .testTag("slot_editor_save_button"),
          colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
        ) {
          Text("Simpan & Muat", color = InputSurface, fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}
