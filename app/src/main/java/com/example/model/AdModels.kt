package com.example.model

enum class AdNetwork(val badgeLabel: String, val displayName: String) {
  GIZOKRAIJAW("GIZOKRAIJAW", "Gizokraijaw"),
  ADSENSE("ADSENSE", "AdSense"),
  ADMOB("ADMOB", "AdMob"),
  HIGHPERF("HIGHPERF", "HighPerf"),
  HILLTOPADS("HILLTOPADS", "HilltopAds"),
}

const val MIN_SLOT_COUNT = 1
const val MAX_SLOT_COUNT = 50
const val DEFAULT_SLOT_COUNT = 17

sealed interface SlotLoadState {
  data object Idle : SlotLoadState

  data object Loading : SlotLoadState

  data class Loaded(val detail: String) : SlotLoadState

  data class Failed(val reason: String) : SlotLoadState
}

data class AdSlotConfig(
  val id: Int,
  val network: AdNetwork,
  val dimensionsLabel: String? = null,
  val adId: String = "",
  val tagOrUrl: String = "",
  val useDiagnosticContainer: Boolean = false,
  val reloadTrigger: Long = 1L,
  val loadState: SlotLoadState = SlotLoadState.Idle,
  val reloadCount: Int = 0,
)

sealed interface LocationLookupState {
  data object Loading : LocationLookupState

  data class Loaded(
    val ipAddress: String,
    val city: String,
    val region: String,
    val country: String,
    val countryCode: String,
    val isp: String,
  ) : LocationLookupState

  data class Error(val reason: String) : LocationLookupState
}

data class VpnStatusUiState(
  val isVpnActive: Boolean = false,
  val isNetworkConnected: Boolean = true,
  val locationState: LocationLookupState = LocationLookupState.Loading,
)

data class DashboardUiState(
  val intervalInput: String = "15",
  val activeIntervalSeconds: Int = 15,
  val autoRefreshEnabled: Boolean = true,
  val remainingSeconds: Int = 15,
  val progressFraction: Float = 0f,
  val adSensePublisherId: String = "ca-pub-7539473819472472",
  val slots: List<AdSlotConfig> = defaultAdSlots(),
  val editingSlotId: Int? = null,
  val isAdIdMenuOpen: Boolean = false,
  val statusMessage: String? = null,
  val totalRefreshes: Int = 0,
  val isMobileAdsInitialized: Boolean = false,
  val vpnStatus: VpnStatusUiState = VpnStatusUiState(),
  val slotCountInput: String = DEFAULT_SLOT_COUNT.toString(),
) {
  val progressPercent: Int
    get() = (progressFraction.coerceIn(0f, 1f) * 100f).toInt()
}

fun defaultAdSlots(): List<AdSlotConfig> =
  listOf(
    AdSlotConfig(
      id = 1,
      network = AdNetwork.GIZOKRAIJAW,
      dimensionsLabel = "Banner",
      adId = "8842101",
      loadState = SlotLoadState.Loading,
    ),
    AdSlotConfig(
      id = 2,
      network = AdNetwork.GIZOKRAIJAW,
      dimensionsLabel = "Banner",
      adId = "8842102",
      loadState = SlotLoadState.Loading,
    ),
    AdSlotConfig(
      id = 3,
      network = AdNetwork.ADSENSE,
      dimensionsLabel = "Auto",
      adId = "1234567893",
      loadState = SlotLoadState.Loading,
    ),
    AdSlotConfig(
      id = 4,
      network = AdNetwork.ADSENSE,
      dimensionsLabel = "Auto",
      adId = "1234567894",
      loadState = SlotLoadState.Loading,
    ),
    AdSlotConfig(
      id = 5,
      network = AdNetwork.ADMOB,
      dimensionsLabel = "Adaptive",
      adId = "ca-app-pub-3940256099942544/6300978111",
      useDiagnosticContainer = false,
      loadState = SlotLoadState.Loading,
    ),
    AdSlotConfig(
      id = 6,
      network = AdNetwork.ADMOB,
      dimensionsLabel = "Adaptive",
      adId = "ca-app-pub-3940256099942544/6300978111",
      useDiagnosticContainer = false,
      loadState = SlotLoadState.Loading,
    ),
    AdSlotConfig(
      id = 7,
      network = AdNetwork.HIGHPERF,
      dimensionsLabel = "300x250",
      adId = "testkey300x250slot007",
      useDiagnosticContainer = true,
      loadState = SlotLoadState.Loading,
    ),
    AdSlotConfig(
      id = 8,
      network = AdNetwork.HIGHPERF,
      dimensionsLabel = "300x250",
      adId = "testkey300x250slot008",
      useDiagnosticContainer = true,
      loadState = SlotLoadState.Loading,
    ),
    AdSlotConfig(
      id = 9,
      network = AdNetwork.GIZOKRAIJAW,
      dimensionsLabel = "Banner",
      adId = "8842109",
      loadState = SlotLoadState.Loading,
    ),
    AdSlotConfig(
      id = 10,
      network = AdNetwork.GIZOKRAIJAW,
      dimensionsLabel = "Banner",
      adId = "8842110",
      loadState = SlotLoadState.Loading,
    ),
    AdSlotConfig(
      id = 11,
      network = AdNetwork.ADSENSE,
      dimensionsLabel = "Auto",
      adId = "1234567811",
      loadState = SlotLoadState.Loading,
    ),
    AdSlotConfig(
      id = 12,
      network = AdNetwork.ADSENSE,
      dimensionsLabel = "Auto",
      adId = "1234567812",
      loadState = SlotLoadState.Loading,
    ),
    AdSlotConfig(
      id = 13,
      network = AdNetwork.ADMOB,
      dimensionsLabel = "Adaptive",
      adId = "ca-app-pub-3940256099942544/6300978111",
      useDiagnosticContainer = false,
      loadState = SlotLoadState.Loading,
    ),
    AdSlotConfig(
      id = 14,
      network = AdNetwork.ADMOB,
      dimensionsLabel = "Adaptive",
      adId = "ca-app-pub-3940256099942544/6300978111",
      useDiagnosticContainer = false,
      loadState = SlotLoadState.Loading,
    ),
    AdSlotConfig(
      id = 15,
      network = AdNetwork.HIGHPERF,
      dimensionsLabel = "300x250",
      adId = "testkey300x250slot015",
      useDiagnosticContainer = true,
      loadState = SlotLoadState.Loading,
    ),
    AdSlotConfig(
      id = 16,
      network = AdNetwork.HILLTOPADS,
      dimensionsLabel = "300x250",
      adId = "hilltop_zone_16",
      useDiagnosticContainer = true,
      loadState = SlotLoadState.Loading,
    ),
    AdSlotConfig(
      id = 17,
      network = AdNetwork.HILLTOPADS,
      dimensionsLabel = "Banner",
      adId = "hilltop_zone_17",
      useDiagnosticContainer = true,
      loadState = SlotLoadState.Loading,
    ),
  )

fun defaultSlotForId(id: Int): AdSlotConfig {
  defaultAdSlots().firstOrNull { it.id == id }?.let { return it }
  val suffix = id.toString().padStart(3, '0')
  return when ((id - 1) % AdNetwork.entries.size) {
    0 ->
      AdSlotConfig(
        id = id,
        network = AdNetwork.GIZOKRAIJAW,
        dimensionsLabel = "Banner",
        adId = "8842$id",
        loadState = SlotLoadState.Loading,
      )
    1 ->
      AdSlotConfig(
        id = id,
        network = AdNetwork.ADSENSE,
        dimensionsLabel = "Auto",
        adId = "1234567$suffix",
        loadState = SlotLoadState.Loading,
      )
    2 ->
      AdSlotConfig(
        id = id,
        network = AdNetwork.ADMOB,
        dimensionsLabel = "Adaptive",
        adId = "ca-app-pub-3940256099942544/6300978111",
        useDiagnosticContainer = false,
        loadState = SlotLoadState.Loading,
      )
    3 ->
      AdSlotConfig(
        id = id,
        network = AdNetwork.HIGHPERF,
        dimensionsLabel = "300x250",
        adId = "testkey300x250slot$suffix",
        useDiagnosticContainer = true,
        loadState = SlotLoadState.Loading,
      )
    else ->
      AdSlotConfig(
        id = id,
        network = AdNetwork.HILLTOPADS,
        dimensionsLabel = "300x250",
        adId = "hilltop_zone_$id",
        useDiagnosticContainer = true,
        loadState = SlotLoadState.Loading,
      )
  }
}
