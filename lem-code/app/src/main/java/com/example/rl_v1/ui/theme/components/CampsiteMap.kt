package com.example.rl_v1.ui.theme.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rl_v1.model.Campsite
import com.example.rl_v1.model.NearbySearchArea
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.CameraPositionState
import com.google.maps.android.compose.Circle
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerComposable
import com.google.maps.android.compose.rememberUpdatedMarkerState
import java.util.Locale

/**
 * Shows campsite prices, the last retrieved device location,
 * and the active nearby-search radius.
 */
@Composable
fun CampsiteMap(
    campsites: List<Campsite>,
    onCampsiteClick: (String) -> Unit,
    cameraPositionState: CameraPositionState,
    modifier: Modifier = Modifier,
    selectedCampsiteId: String? = null,
    onMapClick: () -> Unit = {},
    bottomPadding: Dp = 180.dp,
    deviceLocation: Pair<Double, Double>? = null,
    nearbyArea: NearbySearchArea? = null
) {
    val callbackHandler = remember {
        Handler(Looper.getMainLooper())
    }

    val currentOnCampsiteClick by rememberUpdatedState(onCampsiteClick)
    val currentOnMapClick by rememberUpdatedState(onMapClick)

    val density = LocalDensity.current

    val dotSizePx = with(density) {
        24.dp.roundToPx().coerceAtLeast(1)
    }

    val circleStrokePx = with(density) {
        2.dp.toPx()
    }

    DisposableEffect(callbackHandler) {
        onDispose {
            callbackHandler.removeCallbacksAndMessages(null)
        }
    }

    GoogleMap(
        modifier = modifier.fillMaxSize(),
        cameraPositionState = cameraPositionState,
        contentPadding = PaddingValues(
            top = 200.dp,
            bottom = bottomPadding
        ),
        uiSettings = MapUiSettings(
            zoomControlsEnabled = false,
            mapToolbarEnabled = false
        ),
        onMapClick = {
            callbackHandler.post {
                currentOnMapClick()
            }
        }
    ) {
        // Draw the actual radius used by the nearby filter.
        nearbyArea?.let { area ->
            if (
                validMapCoordinates(area.latitude, area.longitude) &&
                area.radiusKm.isFinite() &&
                area.radiusKm > 0.0
            ) {
                Circle(
                    center = LatLng(
                        area.latitude,
                        area.longitude
                    ),
                    radius = area.radiusKm * 1000.0,
                    fillColor = Color(0x224285F4),
                    strokeColor = Color(0xAA4285F4),
                    strokeWidth = circleStrokePx,
                    clickable = false,
                    zIndex = 0f
                )
            }
        }

        campsites.forEach { campsite ->
            val latitude = campsite.latitude
            val longitude = campsite.longitude

            if (
                latitude != null &&
                longitude != null &&
                validMapCoordinates(latitude, longitude)
            ) {
                key(campsite.id) {
                    val markerState = rememberUpdatedMarkerState(
                        position = LatLng(latitude, longitude)
                    )

                    val selected = selectedCampsiteId == campsite.id

                    val priceLabel = remember(campsite.pricePerNight) {
                        mapPriceLabel(campsite.pricePerNight)
                    }

                    MarkerComposable(
                        priceLabel,
                        selected,
                        density.density,
                        density.fontScale,
                        state = markerState,
                        title = campsite.name,
                        snippet = "$priceLabel / night",
                        anchor = Offset(0.5f, 0.5f),
                        zIndex = if (selected) 1f else 0f,
                        onClick = {
                            val campsiteId = campsite.id

                            // Preserve the deferred callback that avoids
                            // changing the screen inside a Maps callback.
                            callbackHandler.post {
                                currentOnCampsiteClick(campsiteId)
                            }

                            // Show our preview card instead of an info window.
                            true
                        }
                    ) {
                        CampsitePriceBubble(
                            price = priceLabel,
                            selected = selected
                        )
                    }
                }
            }
        }

        // Fixed-size dot for the last successful Locate me result.
        deviceLocation?.let { location ->
            if (validMapCoordinates(location.first, location.second)) {
                val locationState = rememberUpdatedMarkerState(
                    position = LatLng(
                        location.first,
                        location.second
                    )
                )

                // Create the icon after Maps initialization.
                val dotIcon = remember(dotSizePx) {
                    val bitmap = Bitmap.createBitmap(
                        dotSizePx,
                        dotSizePx,
                        Bitmap.Config.ARGB_8888
                    )

                    val canvas = Canvas(bitmap)
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
                    val center = dotSizePx / 2f

                    // Soft outer halo.
                    paint.color = android.graphics.Color.argb(
                        55, 66, 133, 244
                    )
                    canvas.drawCircle(
                        center,
                        center,
                        dotSizePx * 0.48f,
                        paint
                    )

                    // White border.
                    paint.color = android.graphics.Color.WHITE
                    canvas.drawCircle(
                        center,
                        center,
                        dotSizePx * 0.36f,
                        paint
                    )

                    // Blue centre.
                    paint.color = android.graphics.Color.rgb(
                        40, 115, 190
                    )
                    canvas.drawCircle(
                        center,
                        center,
                        dotSizePx * 0.25f,
                        paint
                    )

                    BitmapDescriptorFactory.fromBitmap(bitmap)
                }

                Marker(
                    state = locationState,
                    icon = dotIcon,
                    anchor = Offset(0.5f, 0.5f),
                    title = "Your last located position",
                    zIndex = 2f,
                    onClick = { true }
                )
            }
        }
    }
}

/** Rounded price marker matching the map design. */
@Composable
private fun CampsitePriceBubble(
    price: String,
    selected: Boolean
) {
    val shape = RoundedCornerShape(50)
    val backgroundColor = if (selected) {
        Color(0xFF185C46)
    } else {
        Color.White
    }

    val textColor = if (selected) {
        Color.White
    } else {
        Color(0xFF203A32)
    }

    Box(
        modifier = Modifier
            .defaultMinSize(
                minWidth = 64.dp,
                minHeight = 44.dp
            )
            .background(backgroundColor, shape)
            .border(
                width = 1.dp,
                color = if (selected) {
                    Color(0xFF185C46)
                } else {
                    Color(0xFFE2E8E3)
                },
                shape = shape
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = price,
            color = textColor,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
        )
    }
}

/** Show whole-dollar prices compactly while preserving non-zero cents. */
private fun mapPriceLabel(price: Double): String {
    if (!price.isFinite() || price < 0.0) {
        return "N/A"
    }

    val formatted = String.format(Locale.CANADA, "%.2f", price)
    return "$" + formatted.removeSuffix(".00")
}

private fun validMapCoordinates(
    latitude: Double,
    longitude: Double
): Boolean {
    return latitude.isFinite() &&
            longitude.isFinite() &&
            latitude in -90.0..90.0 &&
            longitude in -180.0..180.0
}