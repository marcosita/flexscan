package br.com.isol.flexscan.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import kotlin.coroutines.resume

data class RoutePoint(
    val latitude: Double,
    val longitude: Double,
    val speedKmh: Float = 0f,
    val timestampMs: Long = System.currentTimeMillis()
) {
    companion object {
        fun listToJson(points: List<RoutePoint>): String {
            val arr = JSONArray()
            points.forEach { pt ->
                arr.put(
                    JSONObject().apply {
                        put("lat", pt.latitude)
                        put("lon", pt.longitude)
                        put("spd", pt.speedKmh.toDouble())
                        put("ts", pt.timestampMs)
                    }
                )
            }
            return arr.toString()
        }

        fun listFromJson(raw: String): List<RoutePoint> {
            if (raw.isBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                val list = ArrayList<RoutePoint>(arr.length())
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    list.add(
                        RoutePoint(
                            latitude = obj.getDouble("lat"),
                            longitude = obj.getDouble("lon"),
                            speedKmh = obj.optDouble("spd", 0.0).toFloat(),
                            timestampMs = obj.optLong("ts", 0L)
                        )
                    )
                }
                list
            }.getOrDefault(emptyList())
        }
    }
}

/**
 * Rastreador GPS assíncrono e desacoplado do loop OBD2.
 * Usa LocationListener em intervalos de 4s / 15m para não interferir na latência do painel.
 */
class GpsRouteTracker(private val context: Context) {

    private val locationManager: LocationManager? =
        context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager

    private val _isTracking = MutableStateFlow(false)
    val isTracking: StateFlow<Boolean> = _isTracking.asStateFlow()

    private val _currentLocation = MutableStateFlow<RoutePoint?>(null)
    val currentLocation: StateFlow<RoutePoint?> = _currentLocation.asStateFlow()

    private val _routePoints = MutableStateFlow<List<RoutePoint>>(emptyList())
    val routePoints: StateFlow<List<RoutePoint>> = _routePoints.asStateFlow()

    private var activeListener: LocationListener? = null

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    fun startTracking(resetRoute: Boolean = true) {
        val lm = locationManager ?: return
        if (!hasLocationPermission()) return
        if (_isTracking.value && activeListener != null) return

        if (resetRoute) {
            _routePoints.value = emptyList()
        }

        // Seed inicial com última posição conhecida
        getBestLastKnownLocation()?.let { loc ->
            val pt = RoutePoint(
                latitude = loc.latitude,
                longitude = loc.longitude,
                speedKmh = loc.speed * 3.6f,
                timestampMs = System.currentTimeMillis()
            )
            _currentLocation.value = pt
            if (_routePoints.value.isEmpty()) {
                _routePoints.value = listOf(pt)
            }
        }

        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                val pt = RoutePoint(
                    latitude = location.latitude,
                    longitude = location.longitude,
                    speedKmh = location.speed * 3.6f,
                    timestampMs = System.currentTimeMillis()
                )
                _currentLocation.value = pt
                val current = _routePoints.value
                val last = current.lastOrNull()
                if (last == null || distanceMeters(last.latitude, last.longitude, pt.latitude, pt.longitude) >= 12f) {
                    _routePoints.value = current + pt
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}
        }

        activeListener = listener
        _isTracking.value = true

        runCatching {
            if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                lm.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    4000L,
                    15f,
                    listener,
                    Looper.getMainLooper()
                )
            }
            if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                lm.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER,
                    6000L,
                    25f,
                    listener,
                    Looper.getMainLooper()
                )
            }
        }
    }

    fun stopTracking(): List<RoutePoint> {
        val captured = _routePoints.value
        activeListener?.let { listener ->
            runCatching { locationManager?.removeUpdates(listener) }
        }
        activeListener = null
        _isTracking.value = false
        return captured
    }

    fun clearRoute() {
        _routePoints.value = emptyList()
    }

    @SuppressLint("MissingPermission")
    fun getBestLastKnownLocation(): Location? {
        val lm = locationManager ?: return null
        if (!hasLocationPermission()) return null
        val gps = runCatching { lm.getLastKnownLocation(LocationManager.GPS_PROVIDER) }.getOrNull()
        val net = runCatching { lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) }.getOrNull()
        return when {
            gps != null && net != null -> if (gps.time >= net.time) gps else net
            gps != null -> gps
            else -> net
        }
    }

    suspend fun geocodeAddress(query: String): Pair<Double, Double>? = withContext(Dispatchers.IO) {
        if (!Geocoder.isPresent() || query.isBlank()) return@withContext null
        val geocoder = Geocoder(context, Locale("pt", "BR"))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { cont ->
                runCatching {
                    geocoder.getFromLocationName(query, 1) { results ->
                        val first = results.firstOrNull()
                        if (cont.isActive) {
                            cont.resume(first?.let { it.latitude to it.longitude })
                        }
                    }
                }.onFailure {
                    if (cont.isActive) cont.resume(null)
                }
            }
        } else {
            runCatching {
                @Suppress("DEPRECATION")
                val results = geocoder.getFromLocationName(query, 1)
                results?.firstOrNull()?.let { it.latitude to it.longitude }
            }.getOrNull()
        }
    }

    suspend fun reverseGeocode(lat: Double, lon: Double): String? = withContext(Dispatchers.IO) {
        if (!Geocoder.isPresent()) return@withContext null
        val geocoder = Geocoder(context, Locale("pt", "BR"))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { cont ->
                runCatching {
                    geocoder.getFromLocation(lat, lon, 1) { results ->
                        val addr = results.firstOrNull()?.getAddressLine(0)
                        if (cont.isActive) cont.resume(addr)
                    }
                }.onFailure {
                    if (cont.isActive) cont.resume(null)
                }
            }
        } else {
            runCatching {
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()?.getAddressLine(0)
            }.getOrNull()
        }
    }

    companion object {
        fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Float {
            val out = FloatArray(1)
            Location.distanceBetween(lat1, lon1, lat2, lon2, out)
            return out[0]
        }
    }
}

