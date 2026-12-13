package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdPreferencesRepository
import com.example.data.FirestoreAdRepository
import com.example.data.unwrapFirestoreErrorMessage
import com.example.model.AdNetwork
import com.example.model.AdSlotConfig
import com.example.model.CloudSyncStatus
import com.example.model.DashboardUiState
import com.example.model.SlotLoadState
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AdMasterViewModel(
  private val userId: String?,
  private val userDisplayName: String,
  private val userEmail: String,
  private val firestoreRepository: FirestoreAdRepository?,
  private val localRepository: AdPreferencesRepository,
) : ViewModel() {

  private val _uiState =
    MutableStateFlow(
      DashboardUiState(
        userDisplayName = userDisplayName,
        userEmail = userEmail,
        isGuestMode = firestoreRepository == null,
        cloudSyncStatus =
          if (firestoreRepository == null) CloudSyncStatus.LocalOnly
          else CloudSyncStatus.Syncing,
      )
    )
  val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

  private var timerJob: Job? = null
  private var settingsListenerJob: Job? = null
  private var slotsListenerJob: Job? = null
  private var elapsedMillis: Long = 0L

  init {
    viewModelScope.launch {
      val saved = localRepository.settingsFlow.first()
      _uiState.update { current ->
        val updatedSlots =
          current.slots.map { slot ->
            val override = saved.slotTags[slot.id]
            if (override != null) {
              slot.copy(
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
              slot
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
        )
      }
      if (saved.needsSchemaMigration) {
        val current = _uiState.value
        localRepository.saveSettings(
          intervalSeconds = current.activeIntervalSeconds,
          autoRefreshEnabled = current.autoRefreshEnabled,
          adSensePublisherId = current.adSensePublisherId,
          slots = current.slots,
        )
      }
      if (_uiState.value.autoRefreshEnabled) {
        startAutoRefreshTimer()
      }

      if (firestoreRepository != null && userId != null) {
        val initResult =
          firestoreRepository.ensureInitialized(
            displayName = userDisplayName,
            email = userEmail,
            seedSettings = saved,
          )
        initResult.onFailure { error ->
          val msg = unwrapFirestoreErrorMessage(error, "Gagal menyambungkan Cloud Firestore.")
          _uiState.update {
            it.copy(cloudSyncStatus = CloudSyncStatus.Error(msg))
          }
        }

        startFirestoreListeners()
      }
    }
  }

  private fun startFirestoreListeners() {
    val repo = firestoreRepository ?: return
    settingsListenerJob?.cancel()
    settingsListenerJob =
      viewModelScope.launch {
        repo.observeDashboardSettings().collect { result ->
          result
            .onSuccess { cloudSettings ->
              if (cloudSettings != null) {
                _uiState.update { current ->
                  val intervalChanged =
                    current.activeIntervalSeconds != cloudSettings.intervalSeconds
                  val autoRefreshChanged =
                    current.autoRefreshEnabled != cloudSettings.autoRefreshEnabled
                  current.copy(
                    intervalInput =
                      if (intervalChanged) cloudSettings.intervalSeconds.toString()
                      else current.intervalInput,
                    activeIntervalSeconds = cloudSettings.intervalSeconds,
                    autoRefreshEnabled = cloudSettings.autoRefreshEnabled,
                    remainingSeconds =
                      if (intervalChanged) cloudSettings.intervalSeconds
                      else current.remainingSeconds,
                    progressFraction = if (intervalChanged) 0f else current.progressFraction,
                    adSensePublisherId = cloudSettings.adSensePublisherId,
                    cloudSyncStatus = CloudSyncStatus.Synced,
                  ).also {
                    if (intervalChanged) elapsedMillis = 0L
                    if (autoRefreshChanged) {
                      if (cloudSettings.autoRefreshEnabled) startAutoRefreshTimer()
                      else timerJob?.cancel()
                    }
                  }
                }
                cacheCurrentStateLocally()
              } else {
                _uiState.update { it.copy(cloudSyncStatus = CloudSyncStatus.Synced) }
              }
            }
            .onFailure { error ->
              val msg = unwrapFirestoreErrorMessage(error, "Gagal menyinkronkan pengaturan cloud.")
              _uiState.update {
                it.copy(
                  cloudSyncStatus = CloudSyncStatus.Error(msg),
                  statusMessage = msg,
                )
              }
            }
        }
      }

    slotsListenerJob?.cancel()
    slotsListenerJob =
      viewModelScope.launch {
        repo.observeAdSlots().collect { result ->
          result
            .onSuccess { cloudSlots ->
              if (cloudSlots.isNotEmpty()) {
                val cloudById = cloudSlots.associateBy { it.id }
                _uiState.update { current ->
                  val mergedSlots =
                    current.slots.map { existing ->
                      val remote = cloudById[existing.id] ?: return@map existing
                      val configChanged =
                        existing.network != remote.network ||
                          existing.dimensionsLabel != remote.dimensionsLabel ||
                          existing.adId != remote.adId ||
                          existing.tagOrUrl != remote.tagOrUrl ||
                          existing.useDiagnosticContainer != remote.useDiagnosticContainer
                      if (configChanged) {
                        existing.copy(
                          network = remote.network,
                          dimensionsLabel = remote.dimensionsLabel,
                          adId = remote.adId,
                          tagOrUrl = remote.tagOrUrl,
                          useDiagnosticContainer = remote.useDiagnosticContainer,
                          reloadTrigger = existing.reloadTrigger + 1L,
                          loadState =
                            initialLoadStateFor(
                              adId = remote.adId,
                              tagOrUrl = remote.tagOrUrl,
                              useDiagnostic = remote.useDiagnosticContainer,
                              network = remote.network,
                            ),
                        )
                      } else {
                        existing
                      }
                    }
                  current.copy(
                    slots = mergedSlots,
                    cloudSyncStatus = CloudSyncStatus.Synced,
                  )
                }
                cacheCurrentStateLocally()
              }
            }
            .onFailure { error ->
              val msg = unwrapFirestoreErrorMessage(error, "Gagal menyinkronkan slot iklan cloud.")
              _uiState.update {
                it.copy(
                  cloudSyncStatus = CloudSyncStatus.Error(msg),
                  statusMessage = msg,
                )
              }
            }
        }
      }
  }

  private fun cacheCurrentStateLocally() {
    val state = _uiState.value
    viewModelScope.launch {
      localRepository.saveSettings(
        intervalSeconds = state.activeIntervalSeconds,
        autoRefreshEnabled = state.autoRefreshEnabled,
        adSensePublisherId = state.adSensePublisherId,
        slots = state.slots,
      )
    }
  }

  suspend fun prepareForSignOut() {
    withContext(NonCancellable) {
      timerJob?.cancel()
      settingsListenerJob?.cancel()
      slotsListenerJob?.cancel()
      settingsListenerJob?.join()
      slotsListenerJob?.join()
    }
  }

  override fun onCleared() {
    timerJob?.cancel()
    settingsListenerJob?.cancel()
    slotsListenerJob?.cancel()
    super.onCleared()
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

  fun onSaveSettings() {
    val parsed = _uiState.value.intervalInput.toIntOrNull()?.coerceIn(5, 3600) ?: 15
    elapsedMillis = 0L
    _uiState.update {
      it.copy(
        intervalInput = parsed.toString(),
        activeIntervalSeconds = parsed,
        remainingSeconds = parsed,
        progressFraction = 0f,
        cloudSyncStatus =
          if (firestoreRepository == null) CloudSyncStatus.LocalOnly
          else CloudSyncStatus.Syncing,
      )
    }
    viewModelScope.launch {
      val state = _uiState.value
      localRepository.saveSettings(
        intervalSeconds = parsed,
        autoRefreshEnabled = state.autoRefreshEnabled,
        adSensePublisherId = state.adSensePublisherId,
        slots = state.slots,
      )
      val repo = firestoreRepository
      if (repo == null) {
        _uiState.update {
          it.copy(
            cloudSyncStatus = CloudSyncStatus.LocalOnly,
            statusMessage = "Pengaturan disimpan secara lokal (Interval ${parsed}s)",
          )
        }
        return@launch
      }
      val cloudResult =
        repo.saveSettings(
          intervalSeconds = parsed,
          autoRefreshEnabled = state.autoRefreshEnabled,
          adSensePublisherId = state.adSensePublisherId,
          slots = state.slots,
        )
      cloudResult
        .onSuccess {
          _uiState.update {
            it.copy(
              cloudSyncStatus = CloudSyncStatus.Synced,
              statusMessage = "Pengaturan disimpan & disinkronkan (Interval ${parsed}s)",
            )
          }
        }
        .onFailure { error ->
          val msg = unwrapFirestoreErrorMessage(error, "Gagal menyimpan ke cloud.")
          _uiState.update {
            it.copy(
              cloudSyncStatus = CloudSyncStatus.Error(msg),
              statusMessage = "Disimpan lokal; cloud gagal: $msg",
            )
          }
        }
    }
  }

  fun onReloadNetwork(network: AdNetwork) {
    _uiState.update { state ->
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
    val cleanPubId = publisherId.trim().take(128)
    _uiState.update { state ->
      val updatedSlots =
        state.slots.map { slot ->
          val newAdId = (slotAdIds[slot.id]?.trim() ?: slot.adId).take(256)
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
        cloudSyncStatus =
          if (firestoreRepository == null) CloudSyncStatus.LocalOnly
          else CloudSyncStatus.Syncing,
        statusMessage =
          if (firestoreRepository == null) "ID Iklan disimpan secara lokal & dimuat ulang"
          else "Menyimpan ID Iklan & menyinkronkan ke cloud...",
      )
    }
    viewModelScope.launch {
      val state = _uiState.value
      localRepository.saveSettings(
        intervalSeconds = state.activeIntervalSeconds,
        autoRefreshEnabled = state.autoRefreshEnabled,
        adSensePublisherId = state.adSensePublisherId,
        slots = state.slots,
      )
      val repo = firestoreRepository ?: return@launch
      val cloudResult =
        repo.saveManualAdIds(
          publisherId = state.adSensePublisherId,
          slots = state.slots,
        )
      cloudResult
        .onSuccess {
          _uiState.update {
            it.copy(
              cloudSyncStatus = CloudSyncStatus.Synced,
              statusMessage = "ID Iklan disimpan & disinkronkan ke cloud",
            )
          }
        }
        .onFailure { error ->
          val msg = unwrapFirestoreErrorMessage(error, "Gagal menyinkronkan ID iklan ke cloud.")
          _uiState.update {
            it.copy(
              cloudSyncStatus = CloudSyncStatus.Error(msg),
              statusMessage = msg,
            )
          }
        }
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
            val trimmedAdId = adId.trim().take(256)
            val trimmedTag = tagOrUrl.trim().take(4096)
            val trimmedDim = dimensionsLabel.trim().take(64).takeIf { it.isNotBlank() }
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
        cloudSyncStatus =
          if (firestoreRepository == null) CloudSyncStatus.LocalOnly
          else CloudSyncStatus.Syncing,
        statusMessage = "Slot $slotId diperbarui",
      )
    }
    viewModelScope.launch {
      val state = _uiState.value
      localRepository.saveSettings(
        intervalSeconds = state.activeIntervalSeconds,
        autoRefreshEnabled = state.autoRefreshEnabled,
        adSensePublisherId = state.adSensePublisherId,
        slots = state.slots,
      )
      val repo = firestoreRepository ?: return@launch
      val updatedSlot = state.slots.firstOrNull { it.id == slotId }
      if (updatedSlot != null) {
        repo.saveSlotConfiguration(updatedSlot)
          .onSuccess {
            _uiState.update { it.copy(cloudSyncStatus = CloudSyncStatus.Synced) }
          }
          .onFailure { error ->
            val msg = unwrapFirestoreErrorMessage(error, "Gagal menyimpan slot $slotId ke cloud.")
            _uiState.update {
              it.copy(
                cloudSyncStatus = CloudSyncStatus.Error(msg),
                statusMessage = msg,
              )
            }
          }
      }
    }
  }

  fun clearStatusMessage() {
    _uiState.update { it.copy(statusMessage = null) }
  }
}
