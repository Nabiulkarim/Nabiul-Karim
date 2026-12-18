package com.example.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

object LocationUtils {
  val FOREGROUND_LOCATION_PERMISSIONS =
    arrayOf(
      Manifest.permission.ACCESS_COARSE_LOCATION,
      Manifest.permission.ACCESS_FINE_LOCATION,
    )

  fun hasLocationPermission(context: Context): Boolean {
    val coarse =
      ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    val fine =
      ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    return coarse || fine
  }

  fun isLocationEnabled(context: Context): Boolean {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
    return LocationManagerCompat.isLocationEnabled(lm)
  }

  @SuppressLint("MissingPermission")
  suspend fun getCurrentLocationLabel(context: Context): String {
    if (!hasLocationPermission(context)) return ""
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return ""

    val location =
      withTimeoutOrNull(3500L) { fetchFreshLocation(context, lm) } ?: getBestLastKnownLocation(lm)
        ?: return ""

    val lat = location.latitude
    val lon = location.longitude
    val coords = String.format(Locale.US, "%.4f, %.4f", lat, lon)
    val place = reverseGeocodeShort(context, lat, lon)
    return if (!place.isNullOrBlank()) "$place ($coords)" else "GPS: $coords"
  }

  @SuppressLint("MissingPermission")
  private suspend fun fetchFreshLocation(context: Context, lm: LocationManager): Location? {
    val provider =
      when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
          lm.isProviderEnabled(LocationManager.FUSED_PROVIDER) -> LocationManager.FUSED_PROVIDER
        lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
        lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
        else -> return null
      }

    return suspendCancellableCoroutine { cont ->
      val signal = CancellationSignal()
      cont.invokeOnCancellation { signal.cancel() }
      try {
        LocationManagerCompat.getCurrentLocation(
          lm,
          provider,
          signal,
          ContextCompat.getMainExecutor(context),
        ) { loc ->
          if (cont.isActive) cont.resume(loc)
        }
      } catch (_: Exception) {
        if (cont.isActive) cont.resume(null)
      }
    }
  }

  @SuppressLint("MissingPermission")
  private fun getBestLastKnownLocation(lm: LocationManager): Location? {
    val providers =
      buildList {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) add(LocationManager.FUSED_PROVIDER)
        add(LocationManager.GPS_PROVIDER)
        add(LocationManager.NETWORK_PROVIDER)
        add(LocationManager.PASSIVE_PROVIDER)
      }
    var best: Location? = null
    for (provider in providers) {
      val loc = runCatching { lm.getLastKnownLocation(provider) }.getOrNull() ?: continue
      if (best == null || loc.time > best.time) {
        best = loc
      }
    }
    return best
  }

  private suspend fun reverseGeocodeShort(context: Context, lat: Double, lon: Double): String? {
    if (!Geocoder.isPresent()) return null
    return withContext(Dispatchers.IO) {
      runCatching {
          val geocoder = Geocoder(context, Locale.getDefault())
          val addr: Address? =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
              withTimeoutOrNull(1800L) {
                suspendCancellableCoroutine { cont ->
                  geocoder.getFromLocation(lat, lon, 1) { addresses ->
                    if (cont.isActive) cont.resume(addresses.firstOrNull())
                  }
                }
              }
            } else {
              @Suppress("DEPRECATION")
              geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()
            }
          addr?.let {
            listOfNotNull(it.subLocality, it.locality ?: it.subAdminArea)
              .distinct()
              .take(2)
              .joinToString(", ")
              .ifBlank { it.adminArea }
          }
        }
        .getOrNull()
    }
  }
}
