package com.example.model

enum class AdNetwork(val badgeLabel: String, val displayName: String) {
  GIZOKRAIJAW("GIZOKRAIJAW", "Gizokraijaw"),
  ADSENSE("ADSENSE", "AdSense"),
  ADMOB("ADMOB", "AdMob"),
  HIGHPERF("HIGHPERF", "HighPerf"),
}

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

sealed interface CloudSyncStatus {
  data object Syncing : CloudSyncStatus

  data object Synced : CloudSyncStatus

  data object LocalOnly : CloudSyncStatus

  data class Error(val message: String) : CloudSyncStatus
}

data class DashboardUiState(
  val intervalInput: String = "15",
  val activeIntervalSeconds: Int = 15,
  val autoRefreshEnabled: Boolean = true,
  val remainingSeconds: Int = 15,
  val progressFraction: Float = 0f,
  val adSensePublisherId: String = "",
  val slots: List<AdSlotConfig> = defaultAdSlots(),
  val editingSlotId: Int? = null,
  val isAdIdMenuOpen: Boolean = false,
  val statusMessage: String? = null,
  val totalRefreshes: Int = 0,
  val userDisplayName: String = "",
  val userEmail: String = "",
  val isGuestMode: Boolean = false,
  val cloudSyncStatus: CloudSyncStatus = CloudSyncStatus.Syncing,
) {
  val progressPercent: Int
    get() = (progressFraction.coerceIn(0f, 1f) * 100f).toInt()
}

fun defaultAdSlots(): List<AdSlotConfig> =
  listOf(
    AdSlotConfig(
      id = 1,
      network = AdNetwork.GIZOKRAIJAW,
      loadState = SlotLoadState.Failed("Failed to Load"),
    ),
    AdSlotConfig(
      id = 2,
      network = AdNetwork.GIZOKRAIJAW,
      loadState = SlotLoadState.Failed("Failed to Load"),
    ),
    AdSlotConfig(id = 3, network = AdNetwork.ADSENSE, loadState = SlotLoadState.Idle),
    AdSlotConfig(id = 4, network = AdNetwork.ADSENSE, loadState = SlotLoadState.Idle),
    AdSlotConfig(
      id = 5,
      network = AdNetwork.ADMOB,
      dimensionsLabel = "Adaptive",
      adId = "ca-app-pub-7539473819472472/2558427609",
      useDiagnosticContainer = false,
      loadState = SlotLoadState.Loading,
    ),
    AdSlotConfig(
      id = 6,
      network = AdNetwork.ADMOB,
      dimensionsLabel = "Adaptive",
      adId = "ca-app-pub-7539473819472472/2558427609",
      useDiagnosticContainer = false,
      loadState = SlotLoadState.Loading,
    ),
    AdSlotConfig(
      id = 7,
      network = AdNetwork.HIGHPERF,
      dimensionsLabel = "300x250",
      useDiagnosticContainer = true,
      loadState = SlotLoadState.Loading,
    ),
    AdSlotConfig(
      id = 8,
      network = AdNetwork.HIGHPERF,
      dimensionsLabel = "300x250",
      useDiagnosticContainer = true,
      loadState = SlotLoadState.Loading,
    ),
  )
