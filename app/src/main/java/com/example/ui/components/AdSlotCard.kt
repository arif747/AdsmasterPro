package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.CookieManager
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdsClick
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.ui.platform.LocalContext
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
import com.example.ui.theme.HilltopAdsBadge
import com.example.ui.theme.HilltopAdsBorder
import com.example.ui.theme.HilltopAdsHeader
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

private const val AD_BASE_URL = "https://admasterpro.app/"

@Composable
fun AdSlotCard(
  slot: AdSlotConfig,
  adSensePublisherId: String,
  isMobileAdsInitialized: Boolean,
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
      AdNetwork.HILLTOPADS ->
        SlotVisualStyle(HilltopAdsHeader, HilltopAdsBorder, HilltopAdsBadge, Icons.Filled.Public)
    }

  val cardHeight =
    if (slot.network == AdNetwork.ADMOB && slot.dimensionsLabel.equals("300x250", ignoreCase = true)) {
      360.dp
    } else if (slot.network == AdNetwork.ADMOB) {
      215.dp
    } else {
      235.dp
    }

  Surface(
    modifier = modifier.fillMaxWidth().height(cardHeight).testTag("ad_slot_card_${slot.id}"),
    shape = RoundedCornerShape(14.dp),
    color = SlotBodySurface,
    border = BorderStroke(1.dp, borderColor),
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      // Slot Header (tap title area to configure, tap refresh icon to reload)
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .defaultMinSize(minHeight = 44.dp)
            .background(headerBg)
            .clickable { onEditSlot(slot.id) }
            .padding(start = 10.dp, end = 6.dp, top = 4.dp, bottom = 4.dp)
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
                AdNetwork.HILLTOPADS -> HilltopAdsBadge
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

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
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

          Box(
            modifier =
              Modifier.size(36.dp)
                .clip(CircleShape)
                .clickable { onReloadSlot(slot.id) }
                .testTag("reload_slot_${slot.id}_button"),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.Refresh,
              contentDescription = "Muat ulang Slot ${slot.id}",
              tint = TextSecondary,
              modifier = Modifier.size(15.dp),
            )
          }
        }
      }

      // Slot Body (Native AdMob AdView OR WebView + Status Overlays)
      Box(
        modifier = Modifier.fillMaxSize().background(SlotBodySurface),
      ) {
        if (slot.network == AdNetwork.ADMOB) {
          if (slot.adId.isNotBlank()) {
            AdMobSlotView(
              slot = slot,
              isMobileAdsInitialized = isMobileAdsInitialized,
              onLoadFinished = onLoadFinished,
              onLoadFailed = onLoadFailed,
              modifier = Modifier.fillMaxSize().padding(top = 28.dp, bottom = 26.dp),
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
            modifier = Modifier.align(Alignment.TopStart).padding(horizontal = 8.dp, vertical = 5.dp),
            shape = RoundedCornerShape(6.dp),
            color = PillButtonSurface.copy(alpha = 0.9f),
          ) {
            Text(
              text = "ID: ${slot.adId.take(18)}",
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
            modifier = Modifier.align(Alignment.TopEnd).padding(horizontal = 8.dp, vertical = 5.dp),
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
              modifier =
                Modifier.fillMaxSize()
                  .clickable { onReloadSlot(slot.id) }
                  .padding(12.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center,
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
                  fontSize = 11.sp,
                  color = GizokraijawErrorText,
                  fontWeight = FontWeight.Medium,
                  textAlign = TextAlign.Center,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Spacer(modifier = Modifier.height(4.dp))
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
                slot.network == AdNetwork.HILLTOPADS ||
                slot.network == AdNetwork.ADMOB
            ) {
              Row(
                modifier =
                  Modifier.align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(InputSurface.copy(alpha = 0.7f))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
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
                "Tap header untuk isi ID/Tag"
              }
            Text(
              text = hintText,
              style = MaterialTheme.typography.bodySmall,
              fontSize = 10.sp,
              color = TextMuted.copy(alpha = 0.75f),
              textAlign = TextAlign.Center,
              modifier =
                Modifier.align(Alignment.Center)
                  .clickable { onEditSlot(slot.id) }
                  .padding(horizontal = 10.dp, vertical = 8.dp),
            )
          }
        }
      }
    }
  }
}

private data class AdMobLoadTag(
  val unitId: String,
  val reloadTrigger: Long,
  val isSdkInitialized: Boolean,
)

@Composable
private fun AdMobSlotView(
  slot: AdSlotConfig,
  isMobileAdsInitialized: Boolean,
  onLoadFinished: (Int) -> Unit,
  onLoadFailed: (Int, String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val currentSlotId by rememberUpdatedState(slot.id)
  val currentOnFinished by rememberUpdatedState(onLoadFinished)
  val currentOnFailed by rememberUpdatedState(onLoadFailed)

  BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
    val availableWidthDp = maxWidth.value.toInt()
    val unitId = slot.adId.trim()

    if (availableWidthDp >= 120 && unitId.isNotEmpty()) {
      val adSize =
        when {
          slot.dimensionsLabel.equals("300x250", ignoreCase = true) && availableWidthDp >= 300 ->
            AdSize.MEDIUM_RECTANGLE
          slot.dimensionsLabel.equals("320x50", ignoreCase = true) && availableWidthDp >= 320 ->
            AdSize.BANNER
          else ->
            AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, availableWidthDp)
        }

      val sizeKey = "${adSize.width}x${adSize.height}"
      key(unitId, sizeKey) {
        AndroidView(
          modifier = Modifier.fillMaxWidth(),
          factory = { viewContext ->
            AdView(viewContext).apply {
              setAdSize(adSize)
              adUnitId = unitId
              adListener =
                object : AdListener() {
                  override fun onAdLoaded() {
                    currentOnFinished(currentSlotId)
                  }

                  override fun onAdFailedToLoad(error: LoadAdError) {
                    currentOnFailed(currentSlotId, formatAdMobError(error))
                  }
                }
            }
          },
          update = { adView ->
            if (!isMobileAdsInitialized) return@AndroidView
            val nextTag = AdMobLoadTag(unitId, slot.reloadTrigger, true)
            if (adView.tag != nextTag) {
              adView.tag = nextTag
              adView.loadAd(AdRequest.Builder().build())
            }
          },
          onRelease = { adView -> adView.destroy() },
        )
      }
    }
  }
}

private fun formatAdMobError(error: LoadAdError): String {
  return when (error.code) {
    AdRequest.ERROR_CODE_INTERNAL_ERROR -> "AdMob Internal Error (0)"
    AdRequest.ERROR_CODE_INVALID_REQUEST -> "ID/Request Tidak Valid (1)"
    AdRequest.ERROR_CODE_NETWORK_ERROR -> "Koneksi Jaringan Gagal (2)"
    AdRequest.ERROR_CODE_NO_FILL -> "Iklan Belum Tersedia / No Fill (3)"
    AdRequest.ERROR_CODE_APP_ID_MISSING -> "App ID AdMob Belum Terpasang (8)"
    else -> "AdMob Error (${error.code})"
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
        val webViewInstance = this
        setBackgroundColor(android.graphics.Color.TRANSPARENT)
        CookieManager.getInstance().apply {
          setAcceptCookie(true)
          setAcceptThirdPartyCookies(webViewInstance, true)
        }
        settings.apply {
          javaScriptEnabled = true
          domStorageEnabled = true
          databaseEnabled = true
          javaScriptCanOpenWindowsAutomatically = true
          mediaPlaybackRequiresUserGesture = false
          loadWithOverviewMode = true
          useWideViewPort = true
          mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
          cacheMode = WebSettings.LOAD_DEFAULT
          userAgentString = userAgentString.replace("; wv)", ")").replace("Version/4.0 ", "")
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
                min-height: 100%;
                background: #16172C;
                color: #F3F5FF;
                text-align: center;
                font-family: sans-serif;
              }
              .ad-wrapper {
                width: 100%;
                min-height: 100%;
                display: block;
                text-align: center;
                padding-top: 26px;
                box-sizing: border-box;
              }
            </style>
          </head>
          <body>
            <div class="ad-wrapper">
              $effectiveSource
            </div>
          </body>
        </html>
        """.trimIndent()
      webView.loadDataWithBaseURL(AD_BASE_URL, html, "text/html", "UTF-8", null)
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
    webView.loadDataWithBaseURL(AD_BASE_URL, diagnosticHtml, "text/html", "UTF-8", null)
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
        if (publisherId.isNotBlank()) publisherId else "ca-pub-7539473819472472"
      """
      <script async src="https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js?client=$clientAttr" crossorigin="anonymous"></script>
      <ins class="adsbygoogle"
           style="display:block;width:100%;height:160px;"
           data-ad-client="$clientAttr"
           data-ad-slot="$adId"
           data-ad-format="auto"
           data-adtest="on"
           data-full-width-responsive="true"></ins>
      <script>(adsbygoogle = window.adsbygoogle || []).push({});</script>
      <div style="margin-top:6px;font-size:11px;color:#9EA2C0;">AdSense Test Slot: $adId</div>
      """.trimIndent()
    }
    AdNetwork.HIGHPERF -> {
      val dims = slot.dimensionsLabel?.split("x", ignoreCase = true)
      val width = dims?.getOrNull(0)?.trim()?.toIntOrNull() ?: 300
      val height = dims?.getOrNull(1)?.trim()?.toIntOrNull() ?: 250
      """
      <div style="position:relative;width:100%;min-height:140px;display:flex;flex-direction:column;align-items:center;justify-content:center;color:#9EA2C0;font-size:11px;">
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
        <div style="margin-top:4px;opacity:0.8;">HighPerf ${width}x${height} • $adId</div>
      </div>
      """.trimIndent()
    }
    AdNetwork.GIZOKRAIJAW -> {
      """
      <script>(function(s){s.dataset.zone='$adId';s.src='https://gizokraijaw.net/vignette.min.js';})([document.documentElement, document.body].filter(Boolean).pop().appendChild(document.createElement('script')))</script>
      <div id="gizokraijaw-slot-${slot.id}" data-zone-id="$adId" style="padding:12px;text-align:center;color:#9EA2C0;font-size:11px;">
        Gizokraijaw Test Zone: $adId
      </div>
      """.trimIndent()
    }
    AdNetwork.HILLTOPADS -> {
      val dimsLabel = slot.dimensionsLabel?.takeIf { it.isNotBlank() } ?: "Banner"
      """
      <div id="hilltopads-slot-${slot.id}" data-zone-id="$adId" style="position:relative;width:100%;min-height:140px;display:flex;flex-direction:column;align-items:center;justify-content:center;color:#FFD180;font-size:11px;padding:12px;box-sizing:border-box;">
        <div style="font-weight:700;margin-bottom:4px;letter-spacing:0.4px;">HilltopAds • $dimsLabel</div>
        <div style="color:#E0E3F5;font-family:monospace;font-size:10px;margin-bottom:6px;">Zone: $adId</div>
        <div style="color:#9EA2C0;font-size:10px;max-width:220px;line-height:1.35;">
          Tap header slot untuk menempel script &lt;script&gt; atau Direct Link resmi dari dashboard HilltopAds.
        </div>
      </div>
      """.trimIndent()
    }
    AdNetwork.ADMOB -> ""
  }
}
