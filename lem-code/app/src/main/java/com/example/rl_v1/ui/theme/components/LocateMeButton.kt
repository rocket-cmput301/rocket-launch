package com.example.rl_v1.ui.theme.components

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.SystemClock
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.os.CancellationSignal
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/** Requests a location only when the user taps the button. */
@Composable
fun LocateMeButton(
    onLocationFound: (LatLng) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentOnLocationFound by rememberUpdatedState(onLocationFound)

    val locationClient = remember(context) {
        LocationServices.getFusedLocationProviderClient(
            context.applicationContext
        )
    }

    val locationManager = remember(context) {
        context.applicationContext.getSystemService(
            Context.LOCATION_SERVICE
        ) as LocationManager
    }

    var locating by remember { mutableStateOf(false) }

    fun showMessage(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
    }

    fun hasFinePermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasLocationPermission(): Boolean {
        val coarseGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        return hasFinePermission() || coarseGranted
    }

    @SuppressLint("MissingPermission")
    fun locate() {
        if (locating) return

        if (!hasLocationPermission()) {
            showMessage("Allow location access to use Locate me.")
            return
        }

        if (!LocationManagerCompat.isLocationEnabled(locationManager)) {
            showMessage("Device location is off. Enable it in Settings.")
            return
        }

        locating = true

        scope.launch {
            try {
                val cancellationSource = CancellationTokenSource()

                // First try Google Play services with high accuracy.
                var location: Location? = try {
                    withTimeoutOrNull(15_000L) {
                        locationClient.getCurrentLocation(
                            Priority.PRIORITY_HIGH_ACCURACY,
                            cancellationSource.token
                        ).await()
                    }
                } catch (error: CancellationException) {
                    throw error
                } catch (error: SecurityException) {
                    throw error
                } catch (error: Exception) {
                    Log.w(
                        "LocateMe",
                        "Google Play services location request failed",
                        error
                    )
                    null
                } finally {
                    cancellationSource.cancel()
                }

                location = location?.takeIf { it.isUsableLocation() }

                // Fall back to Android's GPS provider with precise permission.
                // With approximate permission, use the network provider.
                if (location == null) {
                    val provider = if (hasFinePermission()) {
                        LocationManager.GPS_PROVIDER
                    } else {
                        LocationManager.NETWORK_PROVIDER
                    }

                    if (locationManager.isProviderEnabled(provider)) {
                        // Accept only a recent cached fix, such as one just
                        // supplied with the emulator's "geo fix" command.
                        location = locationManager
                            .getLastKnownLocation(provider)
                            ?.takeIf {
                                it.isUsableLocation() && it.isRecentLocation()
                            }

                        if (location == null) {
                            location = withTimeoutOrNull(15_000L) {
                                requestProviderLocation(
                                    context = context,
                                    locationManager = locationManager,
                                    provider = provider
                                )
                            }?.takeIf { it.isUsableLocation() }
                        }
                    }
                }

                val result = location

                if (result == null) {
                    Log.w(
                        "LocateMe",
                        "No location fix received from fused or platform provider"
                    )

                    showMessage(
                        "Location is on, but no position was received. " +
                                "On the emulator, send a GPS location while " +
                                "the button says Locating."
                    )
                } else {
                    currentOnLocationFound(
                        LatLng(result.latitude, result.longitude)
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: SecurityException) {
                Log.w("LocateMe", "Location permission error", error)

                showMessage(
                    "Location permission changed. Check the app's " +
                            "location permission and try again."
                )
            } catch (error: Exception) {
                Log.e("LocateMe", "Location request failed", error)

                showMessage(
                    "Could not get your location. " +
                            "Check Logcat using the tag LocateMe."
                )
            } finally {
                locating = false
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted =
            permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                    permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true

        if (granted) {
            locate()
        } else {
            showMessage(
                "Location access was denied. You can still browse the map. " +
                        "Enable location permission in app settings to use Locate me."
            )
        }
    }

    SmallButtonPrimary(
        text = if (locating) "Locating…" else "Locate me",
        onClick = {
            if (!locating) {
                if (hasLocationPermission()) {
                    locate()
                } else {
                    permissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                }
            }
        }
    )
}

/** Requests one platform location and cancels it if the coroutine stops. */
@SuppressLint("MissingPermission")
private suspend fun requestProviderLocation(
    context: Context,
    locationManager: LocationManager,
    provider: String
): Location? = suspendCancellableCoroutine { continuation ->
    val cancellationSignal = CancellationSignal()

    continuation.invokeOnCancellation {
        cancellationSignal.cancel()
    }

    LocationManagerCompat.getCurrentLocation(
        locationManager,
        provider,
        cancellationSignal,
        ContextCompat.getMainExecutor(context)
    ) { location ->
        if (continuation.isActive) {
            continuation.resume(location)
        }
    }
}

private fun Location.isUsableLocation(): Boolean {
    return latitude.isFinite() &&
            longitude.isFinite() &&
            latitude in -90.0..90.0 &&
            longitude in -180.0..180.0
}

/** Avoid presenting an old cached position as the current location. */
private fun Location.isRecentLocation(): Boolean {
    val ageNanos = SystemClock.elapsedRealtimeNanos() - elapsedRealtimeNanos
    return ageNanos in 0L..120_000_000_000L
}