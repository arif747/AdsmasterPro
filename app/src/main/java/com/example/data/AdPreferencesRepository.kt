package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AdNetwork
import com.example.model.AdSlotConfig
import com.example.model.DEFAULT_SLOT_COUNT
import com.example.model.MAX_SLOT_COUNT
import com.example.model.MIN_SLOT_COUNT
import com.example.model.defaultSlotForId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.adMasterDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "admaster_preferences")

private const val CURRENT_SCHEMA_VERSION = 6
private const val DEFAULT_ADSENSE_PUBLISHER_ID = "ca-pub-7539473819472472"

data class SavedDashboardSettings(
  val intervalSeconds: Int,
  val autoRefreshEnabled: Boolean,
  val adSensePublisherId: String,
  val slotCount: Int,
  val slotTags: Map<Int, SavedSlotOverride>,
  val needsSchemaMigration: Boolean = false,
)

data class SavedSlotOverride(
  val network: AdNetwork,
  val dimensionsLabel: String?,
  val adId: String,
  val tagOrUrl: String,
  val useDiagnosticContainer: Boolean,
)

class AdPreferencesRepository(private val context: Context) {

  private object Keys {
    val SCHEMA_VERSION = intPreferencesKey("schema_version")
    val INTERVAL_SECONDS = intPreferencesKey("interval_seconds")
    val AUTO_REFRESH_ENABLED = booleanPreferencesKey("auto_refresh_enabled")
    val ADSENSE_PUBLISHER_ID = stringPreferencesKey("adsense_publisher_id")
    val SLOT_COUNT = intPreferencesKey("slot_count")

    fun slotNetwork(id: Int) = stringPreferencesKey("slot_${id}_network")

    fun slotDimensions(id: Int) = stringPreferencesKey("slot_${id}_dimensions")

    fun slotAdId(id: Int) = stringPreferencesKey("slot_${id}_ad_id")

    fun slotTag(id: Int) = stringPreferencesKey("slot_${id}_tag")

    fun slotDiagnostic(id: Int) = booleanPreferencesKey("slot_${id}_diagnostic")
  }

  val settingsFlow: Flow<SavedDashboardSettings> =
    context.adMasterDataStore.data.map { prefs ->
      val schemaVersion = prefs[Keys.SCHEMA_VERSION] ?: 1
      val needsMigration = schemaVersion < CURRENT_SCHEMA_VERSION
      val interval = (prefs[Keys.INTERVAL_SECONDS] ?: 15).coerceIn(5, 3600)
      val autoRefresh = prefs[Keys.AUTO_REFRESH_ENABLED] ?: true
      val publisherId =
        prefs[Keys.ADSENSE_PUBLISHER_ID]?.takeIf { it.isNotBlank() } ?: DEFAULT_ADSENSE_PUBLISHER_ID
      val storedSlotCount = prefs[Keys.SLOT_COUNT] ?: DEFAULT_SLOT_COUNT
      val effectiveSlotCount =
        if (schemaVersion < 6 && storedSlotCount < DEFAULT_SLOT_COUNT) {
          DEFAULT_SLOT_COUNT
        } else {
          storedSlotCount.coerceIn(MIN_SLOT_COUNT, MAX_SLOT_COUNT)
        }

      val overrides =
        (1..effectiveSlotCount).associateWith { id ->
          val fallback = defaultSlotForId(id)
          if (needsMigration) {
            val networkName = prefs[Keys.slotNetwork(id)]
            val resetAdMobFromOldSchema = schemaVersion < 4 && (id == 5 || id == 6)
            val network =
              if (resetAdMobFromOldSchema) fallback.network
              else AdNetwork.entries.firstOrNull { it.name == networkName } ?: fallback.network
            val storedAdId = prefs[Keys.slotAdId(id)].orEmpty()
            val migratedAdId =
              if (resetAdMobFromOldSchema) fallback.adId
              else storedAdId.ifBlank { fallback.adId }
            val dims =
              prefs[Keys.slotDimensions(id)]?.takeIf { it.isNotBlank() } ?: fallback.dimensionsLabel
            val tag = prefs[Keys.slotTag(id)].orEmpty()
            val diag = prefs[Keys.slotDiagnostic(id)] ?: fallback.useDiagnosticContainer
            SavedSlotOverride(
              network = network,
              dimensionsLabel = dims,
              adId = migratedAdId,
              tagOrUrl = tag,
              useDiagnosticContainer = diag,
            )
          } else {
            val networkName = prefs[Keys.slotNetwork(id)]
            val network =
              AdNetwork.entries.firstOrNull { it.name == networkName } ?: fallback.network
            val dims = prefs[Keys.slotDimensions(id)] ?: fallback.dimensionsLabel
            val adId = prefs[Keys.slotAdId(id)] ?: fallback.adId
            val tag = prefs[Keys.slotTag(id)] ?: fallback.tagOrUrl
            val diag = prefs[Keys.slotDiagnostic(id)] ?: fallback.useDiagnosticContainer
            SavedSlotOverride(
              network = network,
              dimensionsLabel = dims?.takeIf { it.isNotBlank() },
              adId = adId,
              tagOrUrl = tag,
              useDiagnosticContainer = diag,
            )
          }
        }

      SavedDashboardSettings(
        intervalSeconds = interval,
        autoRefreshEnabled = autoRefresh,
        adSensePublisherId = publisherId,
        slotCount = effectiveSlotCount,
        slotTags = overrides,
        needsSchemaMigration = needsMigration,
      )
    }

  suspend fun saveSettings(
    intervalSeconds: Int,
    autoRefreshEnabled: Boolean,
    adSensePublisherId: String,
    slots: List<AdSlotConfig>,
  ) {
    val safeInterval = intervalSeconds.coerceIn(5, 3600)
    val safeCount = slots.size.coerceIn(MIN_SLOT_COUNT, MAX_SLOT_COUNT)
    context.adMasterDataStore.edit { prefs ->
      prefs[Keys.SCHEMA_VERSION] = CURRENT_SCHEMA_VERSION
      prefs[Keys.INTERVAL_SECONDS] = safeInterval
      prefs[Keys.AUTO_REFRESH_ENABLED] = autoRefreshEnabled
      prefs[Keys.ADSENSE_PUBLISHER_ID] = adSensePublisherId.trim()
      prefs[Keys.SLOT_COUNT] = safeCount
      slots.forEach { slot ->
        prefs[Keys.slotNetwork(slot.id)] = slot.network.name
        prefs[Keys.slotDimensions(slot.id)] = slot.dimensionsLabel.orEmpty()
        prefs[Keys.slotAdId(slot.id)] = slot.adId.trim()
        prefs[Keys.slotTag(slot.id)] = slot.tagOrUrl
        prefs[Keys.slotDiagnostic(slot.id)] = slot.useDiagnosticContainer
      }
    }
  }
}
