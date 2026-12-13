package com.example.data

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.model.AdNetwork
import com.example.model.AdSlotConfig
import com.example.model.defaultAdSlots
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

@Keep
@IgnoreExtraProperties
data class DashboardSettingsDto(
  @DocumentId val docId: String = "",
  val userId: String = "",
  val intervalSeconds: Int = 15,
  val autoRefreshEnabled: Boolean = true,
  val adSensePublisherId: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AdSlotDto(
  @DocumentId val docId: String = "",
  val userId: String = "",
  val slotNumber: Int = 1,
  val network: String = AdNetwork.ADMOB.name,
  val dimensionsLabel: String = "",
  val adId: String = "",
  val tagOrUrl: String = "",
  val diagnosticEnabled: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class CloudDashboardSettings(
  val intervalSeconds: Int,
  val autoRefreshEnabled: Boolean,
  val adSensePublisherId: String,
)

data class CloudAdSlot(
  val id: Int,
  val network: AdNetwork,
  val dimensionsLabel: String?,
  val adId: String,
  val tagOrUrl: String,
  val useDiagnosticContainer: Boolean,
)

class FirestoreAdRepository(
  private val context: Context,
  private val userId: String,
) {
  private val db: FirebaseFirestore =
    FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))

  private val userDocPath: String = "users/$userId"
  private val settingsDocPath: String = "users/$userId/settings/dashboard"
  private val slotsCollectionPath: String = "users/$userId/slots"

  private fun requireUserId(): String {
    val activeUid = FirebaseAuth.getInstance().currentUser?.uid
    if (activeUid.isNullOrBlank() || activeUid != userId) {
      throw IllegalStateException("Sesi pengguna tidak aktif.")
    }
    return activeUid
  }

  private fun userDocRef(uid: String = userId) = db.collection("users").document(uid)

  private fun settingsDocRef(uid: String = userId) =
    db.collection("users").document(uid).collection("settings").document("dashboard")

  private fun slotsCollectionRef(uid: String = userId) =
    db.collection("users").document(uid).collection("slots")

  suspend fun ensureInitialized(
    displayName: String,
    email: String,
    seedSettings: SavedDashboardSettings,
  ): Result<Unit> {
    return try {
      val uid = requireUserId()
      val safeName = displayName.trim().take(100)
      val safeEmail = email.trim().take(200)

      val profileSnapshot = userDocRef(uid).get().await()
      if (!profileSnapshot.exists()) {
        val profileCreate =
          mapOf(
            "uid" to uid,
            "displayName" to safeName,
            "email" to safeEmail,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        userDocRef(uid).set(profileCreate).await()
      } else {
        val profileUpdate =
          mapOf(
            "displayName" to safeName,
            "email" to safeEmail,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        userDocRef(uid).update(profileUpdate).await()
      }

      val settingsSnapshot = settingsDocRef(uid).get().await()
      if (!settingsSnapshot.exists()) {
        val settingsCreate =
          mapOf(
            "userId" to uid,
            "intervalSeconds" to seedSettings.intervalSeconds.coerceIn(5, 3600),
            "autoRefreshEnabled" to seedSettings.autoRefreshEnabled,
            "adSensePublisherId" to seedSettings.adSensePublisherId.trim().take(128),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        settingsDocRef(uid).set(settingsCreate).await()
      }

      val existingSlots = slotsCollectionRef(uid).get().await()
      val existingIds = existingSlots.documents.map { it.id }.toSet()
      val defaults = defaultAdSlots().associateBy { it.id }
      val missingIds = (1..8).filter { it.toString() !in existingIds }

      if (missingIds.isNotEmpty()) {
        val batch = db.batch()
        missingIds.forEach { slotId ->
          val fallback = defaults.getValue(slotId)
          val override = seedSettings.slotTags[slotId]
          val network = override?.network ?: fallback.network
          val dims = (override?.dimensionsLabel ?: fallback.dimensionsLabel).orEmpty().trim().take(64)
          val adId = (override?.adId ?: fallback.adId).trim().take(256)
          val tagOrUrl = (override?.tagOrUrl ?: fallback.tagOrUrl).trim().take(4096)
          val diagnostic = override?.useDiagnosticContainer ?: fallback.useDiagnosticContainer

          val slotCreate =
            mapOf(
              "userId" to uid,
              "slotNumber" to slotId,
              "network" to network.name,
              "dimensionsLabel" to dims,
              "adId" to adId,
              "tagOrUrl" to tagOrUrl,
              "diagnosticEnabled" to diagnostic,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          batch.set(slotsCollectionRef(uid).document(slotId.toString()), slotCreate)
        }
        batch.commit().await()
      }

      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, userDocPath)
      Result.failure(e)
    }
  }

  fun observeDashboardSettings(): Flow<Result<CloudDashboardSettings?>> {
    return settingsDocRef(userId)
      .snapshots()
      .map { snapshot ->
        if (!snapshot.exists()) {
          Result.success(null)
        } else {
          val dto =
            snapshot.toObject(
              DashboardSettingsDto::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
          if (dto != null) {
            Result.success(
              CloudDashboardSettings(
                intervalSeconds = dto.intervalSeconds.coerceIn(5, 3600),
                autoRefreshEnabled = dto.autoRefreshEnabled,
                adSensePublisherId = dto.adSensePublisherId,
              )
            )
          } else {
            Result.success(null)
          }
        }
      }
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (error is CancellationException && firestoreError == null) throw error
        handleFirestoreError(error, OperationType.GET, settingsDocPath)
        emit(Result.failure(firestoreError ?: error))
      }
  }

  fun observeAdSlots(): Flow<Result<List<CloudAdSlot>>> {
    return slotsCollectionRef(userId)
      .snapshots()
      .map { querySnapshot ->
        val parsed =
          querySnapshot.documents.mapNotNull { doc ->
            val dto =
              doc.toObject(
                AdSlotDto::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
              ) ?: return@mapNotNull null
            val slotId = dto.slotNumber.takeIf { it in 1..8 } ?: doc.id.toIntOrNull()
            if (slotId == null || slotId !in 1..8) return@mapNotNull null
            val network =
              AdNetwork.entries.firstOrNull { it.name == dto.network } ?: AdNetwork.ADMOB
            CloudAdSlot(
              id = slotId,
              network = network,
              dimensionsLabel = dto.dimensionsLabel.takeIf { it.isNotBlank() },
              adId = dto.adId,
              tagOrUrl = dto.tagOrUrl,
              useDiagnosticContainer = dto.diagnosticEnabled,
            )
          }
        Result.success(parsed.sortedBy { it.id })
      }
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (error is CancellationException && firestoreError == null) throw error
        handleFirestoreError(error, OperationType.LIST, slotsCollectionPath)
        emit(Result.failure(firestoreError ?: error))
      }
  }

  suspend fun saveSettings(
    intervalSeconds: Int,
    autoRefreshEnabled: Boolean,
    adSensePublisherId: String,
    slots: List<AdSlotConfig>,
  ): Result<Unit> {
    return try {
      val uid = requireUserId()
      val safeInterval = intervalSeconds.coerceIn(5, 3600)
      val safePubId = adSensePublisherId.trim().take(128)

      val settingsSnap = settingsDocRef(uid).get().await()
      if (settingsSnap.exists()) {
        settingsDocRef(uid)
          .update(
            mapOf(
              "intervalSeconds" to safeInterval,
              "autoRefreshEnabled" to autoRefreshEnabled,
              "adSensePublisherId" to safePubId,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      } else {
        settingsDocRef(uid)
          .set(
            mapOf(
              "userId" to uid,
              "intervalSeconds" to safeInterval,
              "autoRefreshEnabled" to autoRefreshEnabled,
              "adSensePublisherId" to safePubId,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }

      val existingSlots = slotsCollectionRef(uid).get().await().documents.map { it.id }.toSet()
      val batch = db.batch()
      slots.filter { it.id in 1..8 }.forEach { slot ->
        val docRef = slotsCollectionRef(uid).document(slot.id.toString())
        val safeDims = slot.dimensionsLabel.orEmpty().trim().take(64)
        val safeAdId = slot.adId.trim().take(256)
        val safeTag = slot.tagOrUrl.trim().take(4096)

        if (slot.id.toString() in existingSlots) {
          batch.update(
            docRef,
            mapOf(
              "network" to slot.network.name,
              "dimensionsLabel" to safeDims,
              "adId" to safeAdId,
              "tagOrUrl" to safeTag,
              "diagnosticEnabled" to slot.useDiagnosticContainer,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        } else {
          batch.set(
            docRef,
            mapOf(
              "userId" to uid,
              "slotNumber" to slot.id,
              "network" to slot.network.name,
              "dimensionsLabel" to safeDims,
              "adId" to safeAdId,
              "tagOrUrl" to safeTag,
              "diagnosticEnabled" to slot.useDiagnosticContainer,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        }
      }
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, settingsDocPath)
      Result.failure(e)
    }
  }

  suspend fun saveManualAdIds(
    publisherId: String,
    slots: List<AdSlotConfig>,
  ): Result<Unit> {
    return try {
      val uid = requireUserId()
      val safePubId = publisherId.trim().take(128)

      val settingsSnap = settingsDocRef(uid).get().await()
      if (settingsSnap.exists()) {
        settingsDocRef(uid)
          .update(
            mapOf(
              "adSensePublisherId" to safePubId,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      } else {
        settingsDocRef(uid)
          .set(
            mapOf(
              "userId" to uid,
              "intervalSeconds" to 15,
              "autoRefreshEnabled" to true,
              "adSensePublisherId" to safePubId,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }

      val existingSlots = slotsCollectionRef(uid).get().await().documents.map { it.id }.toSet()
      val batch = db.batch()
      slots.filter { it.id in 1..8 }.forEach { slot ->
        val docRef = slotsCollectionRef(uid).document(slot.id.toString())
        val safeAdId = slot.adId.trim().take(256)
        if (slot.id.toString() in existingSlots) {
          batch.update(
            docRef,
            mapOf(
              "adId" to safeAdId,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        } else {
          batch.set(
            docRef,
            mapOf(
              "userId" to uid,
              "slotNumber" to slot.id,
              "network" to slot.network.name,
              "dimensionsLabel" to slot.dimensionsLabel.orEmpty().trim().take(64),
              "adId" to safeAdId,
              "tagOrUrl" to slot.tagOrUrl.trim().take(4096),
              "diagnosticEnabled" to slot.useDiagnosticContainer,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        }
      }
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, slotsCollectionPath)
      Result.failure(e)
    }
  }

  suspend fun saveSlotConfiguration(slot: AdSlotConfig): Result<Unit> {
    val slotPath = "$slotsCollectionPath/${slot.id}"
    return try {
      val uid = requireUserId()
      require(slot.id in 1..8) { "Nomor slot harus antara 1 dan 8." }
      val docRef = slotsCollectionRef(uid).document(slot.id.toString())
      val existing = docRef.get().await()
      val safeDims = slot.dimensionsLabel.orEmpty().trim().take(64)
      val safeAdId = slot.adId.trim().take(256)
      val safeTag = slot.tagOrUrl.trim().take(4096)

      if (existing.exists()) {
        docRef
          .update(
            mapOf(
              "network" to slot.network.name,
              "dimensionsLabel" to safeDims,
              "adId" to safeAdId,
              "tagOrUrl" to safeTag,
              "diagnosticEnabled" to slot.useDiagnosticContainer,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      } else {
        docRef
          .set(
            mapOf(
              "userId" to uid,
              "slotNumber" to slot.id,
              "network" to slot.network.name,
              "dimensionsLabel" to safeDims,
              "adId" to safeAdId,
              "tagOrUrl" to safeTag,
              "diagnosticEnabled" to slot.useDiagnosticContainer,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, slotPath)
      Result.failure(e)
    }
  }
}
