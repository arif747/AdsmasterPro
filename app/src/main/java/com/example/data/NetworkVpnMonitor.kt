package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import com.example.model.LocationLookupState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class VpnNetworkSnapshot(
  val isVpnActive: Boolean,
  val isNetworkConnected: Boolean,
)

class NetworkVpnMonitor(context: Context) {

  private val connectivityManager =
    context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

  fun observeVpnAndNetwork(): Flow<VpnNetworkSnapshot> =
    callbackFlow {
      val cm = connectivityManager
      if (cm == null) {
        trySend(VpnNetworkSnapshot(isVpnActive = false, isNetworkConnected = false))
        awaitClose {}
        return@callbackFlow
      }

      val activeVpnNetworks = mutableSetOf<Network>()

      fun currentSnapshot(): VpnNetworkSnapshot {
        val activeNetwork = cm.activeNetwork
        val activeCaps = activeNetwork?.let { cm.getNetworkCapabilities(it) }
        val activeHasVpn = activeCaps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
        val hasInternet =
          activeCaps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true ||
            activeVpnNetworks.isNotEmpty()
        return VpnNetworkSnapshot(
          isVpnActive = activeHasVpn || activeVpnNetworks.isNotEmpty(),
          isNetworkConnected = hasInternet,
        )
      }

      val defaultCallback =
        object : ConnectivityManager.NetworkCallback() {
          override fun onAvailable(network: Network) {
            trySend(currentSnapshot())
          }

          override fun onCapabilitiesChanged(
            network: Network,
            networkCapabilities: NetworkCapabilities,
          ) {
            if (networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) {
              activeVpnNetworks.add(network)
            }
            trySend(currentSnapshot())
          }

          override fun onLost(network: Network) {
            activeVpnNetworks.remove(network)
            trySend(currentSnapshot())
          }
        }

      val vpnRequest =
        NetworkRequest.Builder()
          .addTransportType(NetworkCapabilities.TRANSPORT_VPN)
          .removeCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
          .build()

      val vpnCallback =
        object : ConnectivityManager.NetworkCallback() {
          override fun onAvailable(network: Network) {
            activeVpnNetworks.add(network)
            trySend(currentSnapshot())
          }

          override fun onCapabilitiesChanged(
            network: Network,
            networkCapabilities: NetworkCapabilities,
          ) {
            if (networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) {
              activeVpnNetworks.add(network)
            }
            trySend(currentSnapshot())
          }

          override fun onLost(network: Network) {
            activeVpnNetworks.remove(network)
            trySend(currentSnapshot())
          }
        }

      trySend(currentSnapshot())
      runCatching { cm.registerDefaultNetworkCallback(defaultCallback) }
      runCatching { cm.registerNetworkCallback(vpnRequest, vpnCallback) }

      awaitClose {
        runCatching { cm.unregisterNetworkCallback(defaultCallback) }
        runCatching { cm.unregisterNetworkCallback(vpnCallback) }
      }
    }.distinctUntilChanged()

  fun checkCurrentSnapshot(): VpnNetworkSnapshot {
    val cm = connectivityManager ?: return VpnNetworkSnapshot(false, false)
    val activeCaps = cm.activeNetwork?.let { cm.getNetworkCapabilities(it) }
    val hasVpn = activeCaps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
    val hasInternet =
      activeCaps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    return VpnNetworkSnapshot(isVpnActive = hasVpn, isNetworkConnected = hasInternet)
  }

  suspend fun fetchPublicNetworkLocation(): LocationLookupState =
    withContext(Dispatchers.IO) {
      val primary = runCatching { queryIpWhoIs() }.getOrNull()
      if (primary != null) return@withContext primary

      val fallback = runCatching { queryIpInfo() }.getOrNull()
      if (fallback != null) return@withContext fallback

      LocationLookupState.Error("Gagal mendeteksi lokasi jaringan. Periksa koneksi internet.")
    }

  private fun queryIpWhoIs(): LocationLookupState? {
    val body = httpGet("https://ipwho.is/") ?: return null
    val json = JSONObject(body)
    if (!json.optBoolean("success", true)) return null
    val ip = json.optString("ip").trim()
    if (ip.isEmpty()) return null
    val country = json.optString("country").trim()
    val countryCode = json.optString("country_code").trim()
    val city = json.optString("city").trim()
    val region = json.optString("region").trim()
    val isp = json.optJSONObject("connection")?.optString("isp").orEmpty().trim()
    return LocationLookupState.Loaded(
      ipAddress = ip,
      city = city,
      region = region,
      country = country,
      countryCode = countryCode,
      isp = isp,
    )
  }

  private fun queryIpInfo(): LocationLookupState? {
    val body = httpGet("https://ipinfo.io/json") ?: return null
    val json = JSONObject(body)
    val ip = json.optString("ip").trim()
    if (ip.isEmpty()) return null
    val countryCode = json.optString("country").trim()
    val city = json.optString("city").trim()
    val region = json.optString("region").trim()
    val org = json.optString("org").trim()
    return LocationLookupState.Loaded(
      ipAddress = ip,
      city = city,
      region = region,
      country = countryCode,
      countryCode = countryCode,
      isp = org,
    )
  }

  private fun httpGet(urlString: String): String? {
    val connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
      requestMethod = "GET"
      connectTimeout = 5_000
      readTimeout = 5_000
      setRequestProperty("Accept", "application/json")
    }
    return try {
      if (connection.responseCode in 200..299) {
        connection.inputStream.bufferedReader().use { it.readText() }
      } else {
        null
      }
    } finally {
      connection.disconnect()
    }
  }
}
