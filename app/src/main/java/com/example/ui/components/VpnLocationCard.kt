package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VpnLock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.LocationLookupState
import com.example.model.VpnStatusUiState
import com.example.ui.theme.AdMobBorder
import com.example.ui.theme.AdMobHeader
import com.example.ui.theme.AmberTimer
import com.example.ui.theme.CyanBrand
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.GizokraijawErrorText
import com.example.ui.theme.InputSurface
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MintGreen
import com.example.ui.theme.PanelBorder
import com.example.ui.theme.PanelSurface
import com.example.ui.theme.PillButtonBorder
import com.example.ui.theme.PillButtonSurface
import com.example.ui.theme.SubPanelSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun VpnLocationCard(
  vpnStatus: VpnStatusUiState,
  onOpenVpnSettings: () -> Unit,
  onRefreshLocation: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val isVpnActive = vpnStatus.isVpnActive
  val cardBorder = if (isVpnActive) AdMobBorder else PanelBorder
  val statusBg = if (isVpnActive) AdMobHeader else SubPanelSurface
  val statusTextColor = if (isVpnActive) MintGreen else AmberTimer

  Surface(
    modifier = modifier.fillMaxWidth().testTag("vpn_location_card"),
    shape = RoundedCornerShape(16.dp),
    color = PanelSurface.copy(alpha = 0.92f),
    border = BorderStroke(1.dp, cardBorder),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.weight(1f).padding(end = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = if (isVpnActive) Icons.Filled.VpnLock else Icons.Filled.Shield,
            contentDescription = stringResource(R.string.vpn_status_title),
            tint = if (isVpnActive) MintGreen else CyanBrand,
            modifier = Modifier.size(20.dp),
          )
          Text(
            text = stringResource(R.string.vpn_status_title),
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = statusBg,
            border = BorderStroke(1.dp, statusTextColor.copy(alpha = 0.55f)),
          ) {
            Text(
              text =
                if (isVpnActive) stringResource(R.string.vpn_active)
                else stringResource(R.string.vpn_inactive),
              style = MaterialTheme.typography.labelSmall,
              fontSize = 10.sp,
              color = statusTextColor,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          IconButton(
            onClick = onRefreshLocation,
            modifier = Modifier.size(48.dp).testTag("refresh_vpn_location_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Refresh,
              contentDescription = stringResource(R.string.refresh_location_desc),
              tint = CyanBrand,
              modifier = Modifier.size(20.dp),
            )
          }

          Button(
            onClick = onOpenVpnSettings,
            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("open_vpn_settings_button"),
            shape = CircleShape,
            colors =
              ButtonDefaults.buttonColors(
                containerColor = if (isVpnActive) EmeraldGreen else PillButtonSurface,
                contentColor = if (isVpnActive) InputSurface else TextPrimary,
              ),
            border = if (isVpnActive) null else BorderStroke(1.dp, PillButtonBorder),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Settings,
              contentDescription = null,
              tint = if (isVpnActive) InputSurface else CyanBrand,
              modifier = Modifier.size(15.dp),
            )
            Text(
              text = stringResource(R.string.vpn_settings_button),
              style = MaterialTheme.typography.labelMedium,
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              modifier = Modifier.padding(start = 5.dp),
            )
          }
        }
      }

      // Location & IP Box
      Surface(
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onRefreshLocation),
        shape = RoundedCornerShape(12.dp),
        color = SubPanelSurface,
        border = BorderStroke(1.dp, PanelBorder.copy(alpha = 0.7f)),
      ) {
        when (val loc = vpnStatus.locationState) {
          is LocationLookupState.Loading -> {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = CyanBrand,
              )
              Text(
                text = stringResource(R.string.location_detecting),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
              )
            }
          }

          is LocationLookupState.Loaded -> {
            val placeParts =
              listOf(loc.city, loc.region, loc.country).filter { it.isNotBlank() }.distinct()
            val locationTitle =
              if (placeParts.isNotEmpty()) {
                val base = placeParts.joinToString(", ")
                if (loc.countryCode.isNotBlank() && !base.contains(loc.countryCode, ignoreCase = true)) {
                  "$base (${loc.countryCode})"
                } else {
                  base
                }
              } else {
                loc.country.ifBlank { "Lokasi Jaringan Terdeteksi" }
              }

            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.LocationOn,
                contentDescription = "Lokasi",
                tint = if (isVpnActive) MintGreen else CyanBrand,
                modifier = Modifier.size(20.dp),
              )
              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
              ) {
                Text(
                  text = locationTitle,
                  style = MaterialTheme.typography.bodyMedium,
                  color = TextPrimary,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text(
                    text = "IP: ${loc.ipAddress}",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = JetBrainsMono,
                    color = CyanBrand,
                    maxLines = 1,
                  )
                  if (loc.isp.isNotBlank()) {
                    Text(
                      text = "• ${loc.isp}",
                      style = MaterialTheme.typography.bodySmall,
                      color = TextMuted,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
              }
            }
          }

          is LocationLookupState.Error -> {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.LocationOn,
                contentDescription = "Lokasi tidak tersedia",
                tint = GizokraijawErrorText,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = "${loc.reason} (Tap untuk muat ulang)",
                style = MaterialTheme.typography.bodySmall,
                color = GizokraijawErrorText,
              )
            }
          }
        }
      }
    }
  }
}
