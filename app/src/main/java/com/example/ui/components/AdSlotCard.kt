package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdsClick
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.model.AdNetwork
import com.example.model.AdSlotConfig
import com.example.model.SlotLoadState
import com.example.ui.theme.AdMobBadge
import com.example.ui.theme.AdMobBorder
import com.example.ui.theme.AdMobHeader
import com.example.ui.theme.AdSenseBadge
import com.example.ui.theme.AdSenseBorder
import com.example.ui.theme.AdSenseHeader
import com.example.ui.theme.AmberTimer
import com.example.ui.theme.CyanBrand
import com.example.ui.theme.GizokraijawBadge
import com.example.ui.theme.GizokraijawBorder
import com.example.ui.theme.GizokraijawErrorText
import com.example.ui.theme.GizokraijawHeader
import com.example.ui.theme.HighPerfBadge
import com.example.ui.theme.HighPerfBorder
import com.example.ui.theme.HighPerfHeader
import com.example.ui.theme.InputSurface
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MintGreen
import com.example.ui.theme.PillButtonSurface
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SlotBodySurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError

@Composable
fun AdSlotCard(
  slot: AdSlotConfig,
  adSensePublisherId: String,
  onReloadSlot: (Int) -> Unit,
  onEditSlot: (Int) -> Unit,
  onLoadStarted: (Int) -> Unit,
  onLoadFinished: (Int) -> Unit,
  onLoadFailed: (Int, String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val (headerBg, borderColor, badgeColor, headerIcon) =
    when (slot.network) {
      AdNetwork.GIZOKRAIJAW ->
        SlotVisualStyle(GizokraijawHeader, GizokraijawBorder, GizokraijawBadge, Icons.Filled.Campaign)
      AdNetwork.ADSENSE ->
        SlotVisualStyle(AdSenseHeader, AdSenseBorder, AdSenseBadge, Icons.Filled.Search)
      AdNetwork.ADMOB ->
        SlotVisualStyle(AdMobHeader, AdMobBorder, AdMobBadge, Icons.Filled.AdsClick)
      AdNetwork.HIGHPERF ->
        SlotVisualStyle(HighPerfHeader, HighPerfBorder, HighPerfBadge, Icons.Filled.Bolt)
    }

  Surface(
    modifier = modifier.fillMaxWidth().height(235.dp).testTag("ad_slot_card_${slot.id}"),
    shape = RoundedCornerShape(14.dp),
    color = SlotBodySurface,
    border = BorderStroke(1.dp, borderColor),
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      // Slot Header (tap header to configure tag/URL/ID/network)
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .defaultMinSize(minHeight = 44.dp)
            .background(headerBg)
            .clickable { onEditSlot(slot.id) }
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("edit_slot_${slot.id}_button"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            imageVector = headerIcon,
            contentDescription = "Configure Slot ${slot.id}",
            tint =
              when (slot.network) {
                AdNetwork.GIZOKRAIJAW -> GizokraijawBadge
                AdNetwork.ADSENSE -> SkyBlue
                AdNetwork.ADMOB -> MintGreen
                AdNetwork.HIGHPERF -> AmberTimer
              },
            modifier = Modifier.size(14.dp),
          )
          Text(
            text = "Slot ${slot.id}",
            style = MaterialTheme.typography.titleSmall,
            fontSize = 12.sp,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Surface(
          shape = RoundedCornerShape(999.dp),
          color = badgeColor,
        ) {
          Text(
            text = slot.network.badgeLabel,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 9.sp,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          )
        }
      }

      // Slot Body (Native AdMob AdView OR WebView + Status Overlays)
      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(SlotBodySurface)
            .clickable { onReloadSlot(slot.id) },
      ) {
        if (slot.network == AdNetwork.ADMOB) {
          if (slot.adId.isNotBlank()) {
            AdMobSlotView(
              slot = slot,
              onLoadStarted = onLoadStarted,
              onLoadFinished = onLoadFinished,
              onLoadFailed = onLoadFailed,
              modifier = Modifier.fillMaxSize().padding(top = 26.dp, bottom = 24.dp),
            )
          }
        } else if (
          slot.adId.isNotBlank() || slot.tagOrUrl.isNotBlank() || slot.useDiagnosticContainer
        ) {
          AdSlotWebView(
            slot = slot,
            adSensePublisherId = adSensePublisherId,
            onLoadStarted = onLoadStarted,
            onLoadFinished = onLoadFinished,
            onLoadFailed = onLoadFailed,
            modifier = Modifier.fillMaxSize(),
          )
        }

        // Manual Ad ID badge (top-left)
        if (slot.adId.isNotBlank()) {
          Surface(
            modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
            shape = RoundedCornerShape(6.dp),
            color = PillButtonSurface.copy(alpha = 0.9f),
          ) {
            Text(
              text = "ID: ${slot.adId.take(16)}",
              style = MaterialTheme.typography.labelSmall,
              fontSize = 9.sp,
              color = CyanBrand,
              fontFamily = JetBrainsMono,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
          }
        }

        // Dimensions pill (top-right, e.g., 300x250 or Adaptive)
        slot.dimensionsLabel?.let { dim ->
          Surface(
            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
            shape = RoundedCornerShape(6.dp),
            color = PillButtonSurface.copy(alpha = 0.9f),
          ) {
            Text(
              text = dim,
              style = MaterialTheme.typography.labelSmall,
              fontSize = 9.sp,
              color = TextSecondary,
              fontFamily = JetBrainsMono,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
          }
        }

        // State Overlays
        when (val loadState = slot.loadState) {
          is SlotLoadState.Loading -> {
            CircularProgressIndicator(
              modifier = Modifier.align(Alignment.Center).size(24.dp),
              color = CyanBrand,
              strokeWidth = 2.5.dp,
            )
          }
          is SlotLoadState.Failed -> {
            Column(
              modifier = Modifier.align(Alignment.Center).padding(12.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.Close,
                  contentDescription = null,
                  tint = GizokraijawBadge,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = loadState.reason.ifBlank { stringResource(R.string.failed_to_load) },
                  style = MaterialTheme.typography.bodyMedium,
                  fontSize = 12.sp,
                  color = GizokraijawErrorText,
                  fontWeight = FontWeight.Medium,
                  textAlign = TextAlign.Center,
                )
              }
              Text(
                text = stringResource(R.string.click_reload),
                style = MaterialTheme.typography.bodySmall,
                fontSize = 11.sp,
                color = GizokraijawErrorText.copy(alpha = 0.85f),
              )
            }
          }
          is SlotLoadState.Loaded -> {
            if (
              slot.useDiagnosticContainer ||
                slot.network == AdNetwork.HIGHPERF ||
                slot.network == AdNetwork.ADMOB
            ) {
              Row(
                modifier =
                  Modifier.align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(InputSurface.copy(alpha = 0.55f))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = Icons.Filled.Check,
                  contentDescription = null,
                  tint = MintGreen,
                  modifier = Modifier.size(13.dp),
                )
                Spacer(modifier = Modifier.size(4.dp))
                Text(
                  text = loadState.detail,
                  style = MaterialTheme.typography.bodySmall,
                  fontSize = 10.sp,
                  color = MintGreen,
                  fontWeight = FontWeight.Medium,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
          is SlotLoadState.Idle -> {
            val hintText =
              if (slot.network == AdNetwork.ADMOB) {
                "Tap header / Isi ID Iklan\nuntuk Unit ID AdMob"
              } else {
                "Tap header to set tag"
              }
            Text(
              text = hintText,
              style = MaterialTheme.typography.bodySmall,
              fontSize = 10.sp,
              color = TextMuted.copy(alpha = 0.65f),
              textAlign = TextAlign.Center,
              modifier = Modifier.align(Alignment.Center).padding(horizontal = 10.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun AdMobSlotView(
  slot: AdSlotConfig,
  onLoadStarted: (Int) -> Unit,
  onLoadFinished: (Int) -> Unit,
  onLoadFailed: (Int, String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val currentSlotId by rememberUpdatedState(slot.id)
  val currentOnStarted by rememberUpdatedState(onLoadStarted)
  val currentOnFinished by rememberUpdatedState(onLoadFinished)
  val currentOnFailed by rememberUpdatedState(onLoadFailed)

  BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
    val availableWidthDp = maxWidth.value.toInt().coerceAtLeast(120)
    val unitId = slot.adId.trim()

    key(unitId, availableWidthDp) {
      AndroidView(
        modifier = Modifier.fillMaxWidth(),
        factory = { context ->
          AdView(context).apply {
            setAdSize(AdSize.getInlineAdaptiveBannerAdSize(availableWidthDp, 140))
            adUnitId = unitId
            adListener =
              object : AdListener() {
                override fun onAdLoaded() {
                  currentOnFinished(currentSlotId)
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                  currentOnFailed(currentSlotId, "AdMob Error ${error.code}")
                }
              }
          }
        },
        update = { adView ->
          if (adView.tag != slot.reloadTrigger) {
            adView.tag = slot.reloadTrigger
            currentOnStarted(currentSlotId)
            adView.loadAd(AdRequest.Builder().build())
          }
        },
        onRelease = { adView -> adView.destroy() },
      )
    }
  }
}

private data class SlotVisualStyle(
  val headerBg: Color,
  val borderColor: Color,
  val badgeColor: Color,
  val icon: androidx.compose.ui.graphics.vector.ImageVector,
)

private data class WebLoadKey(
  val adId: String,
  val adSensePublisherId: String,
  val tagOrUrl: String,
  val useDiagnostic: Boolean,
  val reloadTrigger: Long,
)

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun AdSlotWebView(
  slot: AdSlotConfig,
  adSensePublisherId: String,
  onLoadStarted: (Int) -> Unit,
  onLoadFinished: (Int) -> Unit,
  onLoadFailed: (Int, String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val currentSlotId by rememberUpdatedState(slot.id)
  val currentOnStarted by rememberUpdatedState(onLoadStarted)
  val currentOnFinished by rememberUpdatedState(onLoadFinished)
  val currentOnFailed by rememberUpdatedState(onLoadFailed)

  AndroidView(
    modifier = modifier.clip(RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp)),
    factory = { context ->
      WebView(context).apply {
        setBackgroundColor(android.graphics.Color.TRANSPARENT)
        settings.apply {
          javaScriptEnabled = true
          domStorageEnabled = true
          loadWithOverviewMode = true
          useWideViewPort = true
          mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
          cacheMode = WebSettings.LOAD_NO_CACHE
        }
        webViewClient =
          object : WebViewClient() {
            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
              currentOnStarted(currentSlotId)
            }

            override fun onPageFinished(view: WebView?, url: String?) {
              currentOnFinished(currentSlotId)
            }

            override fun onReceivedError(
              view: WebView?,
              request: WebResourceRequest?,
              error: WebResourceError?,
            ) {
              if (request?.isForMainFrame == true) {
                currentOnFailed(currentSlotId, "Failed to Load")
              }
            }

            override fun onReceivedHttpError(
              view: WebView?,
              request: WebResourceRequest?,
              errorResponse: WebResourceResponse?,
            ) {
              if (request?.isForMainFrame == true && (errorResponse?.statusCode ?: 200) >= 400) {
                currentOnFailed(currentSlotId, "HTTP ${errorResponse?.statusCode}")
              }
            }
          }
      }
    },
    update = { webView ->
      val key =
        WebLoadKey(
          adId = slot.adId,
          adSensePublisherId = adSensePublisherId,
          tagOrUrl = slot.tagOrUrl,
          useDiagnostic = slot.useDiagnosticContainer,
          reloadTrigger = slot.reloadTrigger,
        )
      if (webView.tag != key) {
        webView.tag = key
        loadSlotIntoWebView(webView, slot, adSensePublisherId)
      }
    },
    onRelease = { webView ->
      webView.stopLoading()
      webView.destroy()
    },
  )
}

private fun loadSlotIntoWebView(
  webView: WebView,
  slot: AdSlotConfig,
  adSensePublisherId: String,
) {
  val rawTag = slot.tagOrUrl.trim()
  val manualId = slot.adId.trim()

  val effectiveSource =
    when {
      rawTag.isNotEmpty() -> rawTag
      manualId.isNotEmpty() -> buildTagFromAdId(slot, manualId, adSensePublisherId.trim())
      else -> ""
    }

  if (effectiveSource.isNotEmpty()) {
    val isUrl =
      effectiveSource.startsWith("http://", ignoreCase = true) ||
        effectiveSource.startsWith("https://", ignoreCase = true)
    if (isUrl && !effectiveSource.contains("<")) {
      webView.loadUrl(effectiveSource)
    } else {
      val html =
        """
        <!DOCTYPE html>
        <html>
          <head>
            <meta name="viewport" content="width=device-width, initial-scale=1.0" />
            <style>
              html, body {
                margin: 0;
                padding: 0;
                width: 100%;
                height: 100%;
                background: #16172C;
                color: #F3F5FF;
                display: flex;
                align-items: center;
                justify-content: center;
                overflow: hidden;
                font-family: sans-serif;
              }
            </style>
          </head>
          <body>
            $effectiveSource
          </body>
        </html>
        """.trimIndent()
      webView.loadDataWithBaseURL("https://localhost/", html, "text/html", "UTF-8", null)
    }
  } else if (slot.useDiagnosticContainer) {
    val diagnosticHtml =
      """
      <!DOCTYPE html>
      <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1.0" />
          <style>
            html, body {
              margin: 0;
              padding: 0;
              width: 100%;
              height: 100%;
              background: transparent;
            }
          </style>
        </head>
        <body></body>
      </html>
      """.trimIndent()
    webView.loadDataWithBaseURL("https://localhost/", diagnosticHtml, "text/html", "UTF-8", null)
  }
}

private fun buildTagFromAdId(
  slot: AdSlotConfig,
  adId: String,
  publisherId: String,
): String {
  if (
    adId.startsWith("http://", ignoreCase = true) ||
      adId.startsWith("https://", ignoreCase = true) ||
      adId.contains("<")
  ) {
    return adId
  }
  return when (slot.network) {
    AdNetwork.ADSENSE -> {
      val clientAttr =
        if (publisherId.isNotBlank()) publisherId else "ca-pub-0000000000000000"
      """
      <script async src="https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js?client=$clientAttr" crossorigin="anonymous"></script>
      <ins class="adsbygoogle"
           style="display:block;width:100%;height:100%;"
           data-ad-client="$clientAttr"
           data-ad-slot="$adId"
           data-ad-format="auto"
           data-full-width-responsive="true"></ins>
      <script>(adsbygoogle = window.adsbygoogle || []).push({});</script>
      """.trimIndent()
    }
    AdNetwork.HIGHPERF -> {
      val dims = slot.dimensionsLabel?.split("x", ignoreCase = true)
      val width = dims?.getOrNull(0)?.trim()?.toIntOrNull() ?: 300
      val height = dims?.getOrNull(1)?.trim()?.toIntOrNull() ?: 250
      """
      <script type="text/javascript">
        atOptions = {
          'key' : '$adId',
          'format' : 'iframe',
          'height' : $height,
          'width' : $width,
          'params' : {}
        };
      </script>
      <script type="text/javascript" src="https://www.highperformanceformat.com/$adId/invoke.js"></script>
      """.trimIndent()
    }
    AdNetwork.GIZOKRAIJAW -> {
      """
      <div id="gizokraijaw-slot-${slot.id}" data-zone-id="$adId" style="text-align:center;color:#9EA2C0;font-size:12px;">
        Gizokraijaw Zone: $adId
      </div>
      """.trimIndent()
    }
    AdNetwork.ADMOB -> ""
  }
}
