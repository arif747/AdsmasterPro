package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdPreferencesRepository
import com.example.data.NetworkVpnMonitor
import com.example.model.AdNetwork
import com.example.model.AdSlotConfig
import com.example.model.DashboardUiState
import com.example.model.LocationLookupState
import com.example.model.MAX_SLOT_COUNT
import com.example.model.MIN_SLOT_COUNT
import com.example.model.SlotLoadState
import com.example.model.defaultSlotForId
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AdMasterViewModel(application: Application) : AndroidViewModel(application) {

  private val repository = AdPreferencesRepository(application.applicationContext)
  private val networkVpnMonitor = NetworkVpnMonitor(application.applicationContext)

  private val _uiState = MutableStateFlow(DashboardUiState())
  val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

  private var timerJob: Job? = null
  private var locationFetchJob: Job? = null
  private var elapsedMillis: Long = 0L

  init {
    viewModelScope.launch {
      networkVpnMonitor.observeVpnAndNetwork().collect { snapshot ->
        _uiState.update { current ->
          current.copy(
            vpnStatus =
              current.vpnStatus.copy(
                isVpnActive = snapshot.isVpnActive,
                isNetworkConnected = snapshot.isNetworkConnected,
              )
          )
        }
        refreshVpnAndLocation(debounceMs = 600L)
      }
    }
    viewModelScope.launch {
      val saved = repository.settingsFlow.first()
      _uiState.update { current ->
        val updatedSlots =
          (1..saved.slotCount).map { id ->
            val baseSlot = current.slots.firstOrNull { it.id == id } ?: defaultSlotForId(id)
            val override = saved.slotTags[id]
            if (override != null) {
              baseSlot.copy(
                network = override.network,
                dimensionsLabel = override.dimensionsLabel,
                adId = override.adId,
                tagOrUrl = override.tagOrUrl,
                useDiagnosticContainer = override.useDiagnosticContainer,
                loadState =
                  initialLoadStateFor(
                    adId = override.adId,
                    tagOrUrl = override.tagOrUrl,
                    useDiagnostic = override.useDiagnosticContainer,
                    network = override.network,
                  ),
              )
            } else {
              baseSlot
            }
          }
        current.copy(
          intervalInput = saved.intervalSeconds.toString(),
          activeIntervalSeconds = saved.intervalSeconds,
          autoRefreshEnabled = saved.autoRefreshEnabled,
          remainingSeconds = saved.intervalSeconds,
          adSensePublisherId = saved.adSensePublisherId,
          progressFraction = 0f,
          slots = updatedSlots,
          slotCountInput = updatedSlots.size.toString(),
        )
      }
      if (saved.needsSchemaMigration) {
        val current = _uiState.value
        repository.saveSettings(
          intervalSeconds = current.activeIntervalSeconds,
          autoRefreshEnabled = current.autoRefreshEnabled,
          adSensePublisherId = current.adSensePublisherId,
          slots = current.slots,
        )
      }
      if (_uiState.value.autoRefreshEnabled) {
        startAutoRefreshTimer()
      }
    }
  }

  fun onMobileAdsInitialized() {
    _uiState.update { it.copy(isMobileAdsInitialized = true) }
  }

  fun refreshVpnAndLocation(debounceMs: Long = 0L) {
    val initialSnapshot = networkVpnMonitor.checkCurrentSnapshot()
    _uiState.update { current ->
      current.copy(
        vpnStatus =
          current.vpnStatus.copy(
            isVpnActive = initialSnapshot.isVpnActive || current.vpnStatus.isVpnActive,
            isNetworkConnected = initialSnapshot.isNetworkConnected,
            locationState = LocationLookupState.Loading,
          )
      )
    }
    locationFetchJob?.cancel()
    locationFetchJob =
      viewModelScope.launch {
        if (debounceMs > 0L) {
          delay(debounceMs)
        }
        val latestSnapshot = networkVpnMonitor.checkCurrentSnapshot()
        val result =
          if (!latestSnapshot.isNetworkConnected) {
            LocationLookupState.Error("Tidak ada koneksi internet")
          } else {
            networkVpnMonitor.fetchPublicNetworkLocation()
          }
        _uiState.update { current ->
          current.copy(
            vpnStatus =
              current.vpnStatus.copy(
                isVpnActive = latestSnapshot.isVpnActive,
                isNetworkConnected = latestSnapshot.isNetworkConnected,
                locationState = result,
              )
          )
        }
      }
  }

  private fun initialLoadStateFor(
    adId: String,
    tagOrUrl: String,
    useDiagnostic: Boolean,
    network: AdNetwork,
  ): SlotLoadState {
    return when {
      network == AdNetwork.ADMOB ->
        if (adId.isNotBlank()) SlotLoadState.Loading else SlotLoadState.Idle
      adId.isNotBlank() || tagOrUrl.isNotBlank() || useDiagnostic -> SlotLoadState.Loading
      network == AdNetwork.GIZOKRAIJAW -> SlotLoadState.Failed("Failed to Load")
      else -> SlotLoadState.Idle
    }
  }

  private fun startAutoRefreshTimer() {
    timerJob?.cancel()
    timerJob =
      viewModelScope.launch {
        val tickMs = 200L
        while (true) {
          delay(tickMs)
          val state = _uiState.value
          if (!state.autoRefreshEnabled) continue

          val totalMs = (state.activeIntervalSeconds.coerceAtLeast(5)) * 1000L
          elapsedMillis += tickMs
          if (elapsedMillis >= totalMs) {
            elapsedMillis = 0L
            triggerForceRefreshAll()
          } else {
            val fraction = (elapsedMillis.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
            val remainingSec = (((totalMs - elapsedMillis) + 999L) / 1000L).toInt().coerceAtLeast(1)
            _uiState.update {
              it.copy(progressFraction = fraction, remainingSeconds = remainingSec)
            }
          }
        }
      }
  }

  fun onIntervalInputChanged(raw: String) {
    val digitsOnly = raw.filter { it.isDigit() }.take(4)
    _uiState.update { it.copy(intervalInput = digitsOnly) }
  }

  fun onPresetSelected(seconds: Int) {
    elapsedMillis = 0L
    _uiState.update {
      it.copy(
        intervalInput = seconds.toString(),
        activeIntervalSeconds = seconds,
        remainingSeconds = seconds,
        progressFraction = 0f,
      )
    }
  }

  fun onToggleAutoRefresh(enabled: Boolean) {
    _uiState.update { it.copy(autoRefreshEnabled = enabled) }
    if (enabled) {
      startAutoRefreshTimer()
    } else {
      timerJob?.cancel()
    }
  }

  fun onSlotCountInputChanged(raw: String) {
    val digitsOnly = raw.filter { it.isDigit() }.take(2)
    _uiState.update { it.copy(slotCountInput = digitsOnly) }
  }

  fun onApplySlotCount(targetCount: Int? = null) {
    val current = _uiState.value
    val rawCount = targetCount ?: current.slotCountInput.toIntOrNull() ?: current.slots.size
    val safeCount = rawCount.coerceIn(MIN_SLOT_COUNT, MAX_SLOT_COUNT)
    val resizedSlots = resizeSlotList(current.slots, safeCount)
    _uiState.update { state ->
      state.copy(
        slots = resizedSlots,
        slotCountInput = safeCount.toString(),
        statusMessage = "Jumlah slot diatur ke $safeCount slot",
      )
    }
    viewModelScope.launch {
      val state = _uiState.value
      repository.saveSettings(
        intervalSeconds = state.activeIntervalSeconds,
        autoRefreshEnabled = state.autoRefreshEnabled,
        adSensePublisherId = state.adSensePublisherId,
        slots = state.slots,
      )
    }
  }

  fun onIncrementSlotCount() {
    val next = (_uiState.value.slots.size + 1).coerceAtMost(MAX_SLOT_COUNT)
    onApplySlotCount(next)
  }

  fun onDecrementSlotCount() {
    val next = (_uiState.value.slots.size - 1).coerceAtLeast(MIN_SLOT_COUNT)
    onApplySlotCount(next)
  }

  private fun resizeSlotList(existing: List<AdSlotConfig>, targetCount: Int): List<AdSlotConfig> {
    val byId = existing.associateBy { it.id }
    return (1..targetCount).map { id ->
      byId[id] ?: defaultSlotForId(id)
    }
  }

  fun onSaveSettings() {
    val currentState = _uiState.value
    val parsedInterval = currentState.intervalInput.toIntOrNull()?.coerceIn(5, 3600) ?: 15
    val parsedSlotCount =
      currentState.slotCountInput.toIntOrNull()?.coerceIn(MIN_SLOT_COUNT, MAX_SLOT_COUNT)
        ?: currentState.slots.size
    val resizedSlots = resizeSlotList(currentState.slots, parsedSlotCount)
    elapsedMillis = 0L
    _uiState.update {
      it.copy(
        intervalInput = parsedInterval.toString(),
        activeIntervalSeconds = parsedInterval,
        remainingSeconds = parsedInterval,
        progressFraction = 0f,
        slots = resizedSlots,
        slotCountInput = parsedSlotCount.toString(),
      )
    }
    viewModelScope.launch {
      val state = _uiState.value
      repository.saveSettings(
        intervalSeconds = parsedInterval,
        autoRefreshEnabled = state.autoRefreshEnabled,
        adSensePublisherId = state.adSensePublisherId,
        slots = state.slots,
      )
      _uiState.update {
        it.copy(
          statusMessage =
            "Pengaturan disimpan (Interval ${parsedInterval}s, ${parsedSlotCount} slot)"
        )
      }
    }
  }

  fun onReloadNetwork(network: AdNetwork) {
    _uiState.update { state ->
      val hasMatches = state.slots.any { it.network == network }
      if (!hasMatches) {
        return@update state.copy(
          statusMessage = "Tidak ada slot ${network.displayName} aktif"
        )
      }
      val updated =
        state.slots.map { slot ->
          if (slot.network == network) {
            reloadedSlot(slot)
          } else {
            slot
          }
        }
      state.copy(
        slots = updated,
        totalRefreshes = state.totalRefreshes + 1,
        statusMessage = "Reloading ${network.displayName} slots...",
      )
    }
  }

  fun onReloadSlot(slotId: Int) {
    _uiState.update { state ->
      val updated =
        state.slots.map { slot ->
          if (slot.id == slotId) reloadedSlot(slot) else slot
        }
      state.copy(slots = updated, totalRefreshes = state.totalRefreshes + 1)
    }
  }

  fun triggerForceRefreshAll() {
    elapsedMillis = 0L
    _uiState.update { state ->
      val updated = state.slots.map { slot -> reloadedSlot(slot) }
      state.copy(
        slots = updated,
        remainingSeconds = state.activeIntervalSeconds,
        progressFraction = 0f,
        totalRefreshes = state.totalRefreshes + 1,
      )
    }
  }

  private fun reloadedSlot(slot: AdSlotConfig): AdSlotConfig {
    val hasSource =
      if (slot.network == AdNetwork.ADMOB) {
        slot.adId.isNotBlank()
      } else {
        slot.adId.isNotBlank() || slot.tagOrUrl.isNotBlank() || slot.useDiagnosticContainer
      }
    val nextState =
      when {
        hasSource -> SlotLoadState.Loading
        slot.network == AdNetwork.GIZOKRAIJAW -> SlotLoadState.Failed("Failed to Load")
        else -> SlotLoadState.Idle
      }
    return slot.copy(
      reloadTrigger = slot.reloadTrigger + 1L,
      loadState = nextState,
      reloadCount = slot.reloadCount + 1,
    )
  }

  fun onSlotLoadStarted(slotId: Int) {
    updateSlotLoadState(slotId, SlotLoadState.Loading)
  }

  fun onSlotLoadFinished(slotId: Int) {
    _uiState.update { state ->
      val updated =
        state.slots.map { slot ->
          if (slot.id == slotId) {
            if (slot.loadState is SlotLoadState.Failed) {
              slot
            } else {
              val detail =
                when (slot.network) {
                  AdNetwork.HIGHPERF ->
                    "HighPerf ${slot.dimensionsLabel ?: "300x250"} Loaded"
                  AdNetwork.ADMOB -> "AdMob Loaded"
                  AdNetwork.ADSENSE ->
                    if (slot.adId.isNotBlank()) "AdSense (${slot.adId}) Loaded" else "AdSense Loaded"
                  AdNetwork.GIZOKRAIJAW ->
                    if (slot.adId.isNotBlank()) "Gizokraijaw (${slot.adId}) Loaded"
                    else "Gizokraijaw Loaded"
                  AdNetwork.HILLTOPADS ->
                    if (slot.adId.isNotBlank()) "HilltopAds (${slot.adId}) Loaded"
                    else "HilltopAds Loaded"
                }
              slot.copy(loadState = SlotLoadState.Loaded(detail))
            }
          } else {
            slot
          }
        }
      state.copy(slots = updated)
    }
  }

  fun onSlotLoadFailed(slotId: Int, reason: String) {
    updateSlotLoadState(slotId, SlotLoadState.Failed(reason.ifBlank { "Failed to Load" }))
  }

  private fun updateSlotLoadState(slotId: Int, newState: SlotLoadState) {
    _uiState.update { state ->
      val currentSlot = state.slots.firstOrNull { it.id == slotId }
      if (currentSlot?.loadState == newState) return@update state
      state.copy(
        slots =
          state.slots.map { slot ->
            if (slot.id == slotId) slot.copy(loadState = newState) else slot
          }
      )
    }
  }

  fun openAdIdMenu() {
    _uiState.update { it.copy(isAdIdMenuOpen = true) }
  }

  fun dismissAdIdMenu() {
    _uiState.update { it.copy(isAdIdMenuOpen = false) }
  }

  fun saveManualAdIds(publisherId: String, slotAdIds: Map<Int, String>) {
    val cleanPubId = publisherId.trim()
    _uiState.update { state ->
      val updatedSlots =
        state.slots.map { slot ->
          val newAdId = slotAdIds[slot.id]?.trim() ?: slot.adId
          slot.copy(
            adId = newAdId,
            reloadTrigger = slot.reloadTrigger + 1L,
            loadState =
              initialLoadStateFor(
                adId = newAdId,
                tagOrUrl = slot.tagOrUrl,
                useDiagnostic = slot.useDiagnosticContainer,
                network = slot.network,
              ),
          )
        }
      state.copy(
        adSensePublisherId = cleanPubId,
        slots = updatedSlots,
        isAdIdMenuOpen = false,
        statusMessage = "ID Iklan disimpan & dimuat ulang",
      )
    }
    viewModelScope.launch {
      val state = _uiState.value
      repository.saveSettings(
        intervalSeconds = state.activeIntervalSeconds,
        autoRefreshEnabled = state.autoRefreshEnabled,
        adSensePublisherId = state.adSensePublisherId,
        slots = state.slots,
      )
    }
  }

  fun openSlotEditor(slotId: Int) {
    _uiState.update { it.copy(editingSlotId = slotId) }
  }

  fun dismissSlotEditor() {
    _uiState.update { it.copy(editingSlotId = null) }
  }

  fun saveSlotConfiguration(
    slotId: Int,
    network: AdNetwork,
    dimensionsLabel: String,
    adId: String,
    tagOrUrl: String,
    useDiagnosticContainer: Boolean,
  ) {
    _uiState.update { state ->
      val updatedSlots =
        state.slots.map { slot ->
          if (slot.id == slotId) {
            val trimmedAdId = adId.trim()
            val trimmedTag = tagOrUrl.trim()
            val trimmedDim = dimensionsLabel.trim().takeIf { it.isNotBlank() }
            slot.copy(
              network = network,
              dimensionsLabel = trimmedDim,
              adId = trimmedAdId,
              tagOrUrl = trimmedTag,
              useDiagnosticContainer = useDiagnosticContainer,
              reloadTrigger = slot.reloadTrigger + 1L,
              loadState =
                initialLoadStateFor(trimmedAdId, trimmedTag, useDiagnosticContainer, network),
            )
          } else {
            slot
          }
        }
      state.copy(
        slots = updatedSlots,
        editingSlotId = null,
        statusMessage = "Slot $slotId diperbarui",
      )
    }
    viewModelScope.launch {
      val state = _uiState.value
      repository.saveSettings(
        intervalSeconds = state.activeIntervalSeconds,
        autoRefreshEnabled = state.autoRefreshEnabled,
        adSensePublisherId = state.adSensePublisherId,
        slots = state.slots,
      )
    }
  }

  fun clearStatusMessage() {
    _uiState.update { it.copy(statusMessage = null) }
  }

  override fun onCleared() {
    timerJob?.cancel()
    locationFetchJob?.cancel()
    super.onCleared()
  }
}
