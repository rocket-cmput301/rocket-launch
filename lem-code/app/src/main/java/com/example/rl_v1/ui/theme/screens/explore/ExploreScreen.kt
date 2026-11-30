package com.example.rl_v1.ui.theme.screens.explore

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.SubcomposeAsyncImage
import com.example.rl_v1.model.Campsite
import com.example.rl_v1.model.MapSearchArea
import com.example.rl_v1.ui.theme.components.AppInputTextField
import com.example.rl_v1.ui.theme.components.CampsiteMap
import com.example.rl_v1.ui.theme.components.LocateMeButton
import com.example.rl_v1.ui.theme.components.SmallButtonPrimary
import com.example.rl_v1.ui.theme.components.SwipeUpPanel
import com.example.rl_v1.ui.theme.viewmodel.CampsiteViewModel
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.rememberCameraPositionState
import java.util.Locale

/** Explore tab: map, search controls and campsite preview. */
@Composable
fun ExploreScreen(
    vm: CampsiteViewModel,
    onSwipeUp: () -> Unit,
    onOpenFilters: () -> Unit,
    onCampsiteClick: (String) -> Unit,
    onScanQr: () -> Unit = {}
) {
    val context = LocalContext.current
    val density = LocalDensity.current

    val campsites by vm.filteredCampsites.collectAsStateWithLifecycle()
    val query by vm.searchQuery.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val searchArea by vm.searchArea.collectAsStateWithLifecycle()
    val nearbyArea by vm.nearbyArea.collectAsStateWithLifecycle()
    val filters by vm.filters.collectAsStateWithLifecycle()
    val deviceLocation by vm.deviceLocation.collectAsStateWithLifecycle()

    var selectedCampsiteId by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    var bottomPanelHeight by remember {
        mutableStateOf(180.dp)
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(
            LatLng(53.5, -115.0),
            5.5f
        )
    }

    val mappedCampsites = campsites.filter { campsite ->
        val lat = campsite.latitude
        val lng = campsite.longitude

        lat != null &&
                lng != null &&
                lat.isFinite() &&
                lng.isFinite() &&
                lat in -90.0..90.0 &&
                lng in -180.0..180.0
    }

    val selectedCampsite = mappedCampsites.firstOrNull {
        it.id == selectedCampsiteId
    }

    // Close the preview if filtering removes its campsite.
    LaunchedEffect(selectedCampsiteId, selectedCampsite) {
        if (selectedCampsiteId != null && selectedCampsite == null) {
            selectedCampsiteId = null
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        CampsiteMap(
            campsites = campsites,
            onCampsiteClick = { id ->
                selectedCampsiteId = id
            },
            cameraPositionState = cameraPositionState,
            modifier = Modifier.fillMaxSize(),
            selectedCampsiteId = selectedCampsiteId,
            onMapClick = {
                selectedCampsiteId = null
            },
            bottomPadding = bottomPanelHeight + 8.dp,
            deviceLocation = deviceLocation,
            nearbyArea = nearbyArea
        )

        // Top search bar and filter controls.
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            message?.let {
                Text(it, color = Color.Red)
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppInputTextField(
                    modifier = Modifier.weight(1f),
                    value = query,
                    onValueChange = vm::setSearchQuery,
                    label = "Where to?",
                    placeholder = "Name or Location"
                )

                SmallButtonPrimary(
                    "Filters",
                    onClick = onOpenFilters
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SmallButtonPrimary(
                    text = "Search this area",
                    onClick = {
                        if (!cameraPositionState.isMoving) {
                            cameraPositionState.projection
                                ?.visibleRegion
                                ?.latLngBounds
                                ?.let { bounds ->
                                    vm.searchThisArea(
                                        MapSearchArea(
                                            south = bounds.southwest.latitude,
                                            north = bounds.northeast.latitude,
                                            west = bounds.southwest.longitude,
                                            east = bounds.northeast.longitude
                                        )
                                    )
                                }
                        }
                    },
                    dark = true
                )

                if (searchArea != null) {
                    SmallButtonPrimary(
                        text = "Clear area",
                        onClick = vm::clearSearchArea
                    )
                }
            }

            Box(Modifier.fillMaxWidth()) {
                SmallButtonPrimary(
                    "Scan QR",
                    onClick = onScanQr,
                    modifier = Modifier.align(Alignment.CenterEnd)
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .onSizeChanged { size ->
                    bottomPanelHeight = with(density) {
                        size.height.toDp()
                    }
                },
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SmallButtonPrimary(
                    text = if (nearbyArea != null) {
                        "Clear ${filters.distanceFilter} km"
                    } else {
                        "Within ${filters.distanceFilter} km"
                    },
                    dark = nearbyArea != null,
                    onClick = {
                        if (!vm.toggleNearbySearch()) {
                            Toast.makeText(
                                context,
                                "Tap Locate me first, then enable nearby search.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                )

                LocateMeButton(
                    onLocationFound = { position ->
                        selectedCampsiteId = null

                        vm.updateDeviceLocation(
                            latitude = position.latitude,
                            longitude = position.longitude
                        )

                        vm.clearSearchArea()

                        cameraPositionState.move(
                            CameraUpdateFactory.newLatLngZoom(
                                position,
                                12f
                            )
                        )
                    }
                )
            }

            if (selectedCampsite != null) {
                CampsitePreviewCard(
                    campsite = selectedCampsite,
                    onClose = {
                        selectedCampsiteId = null
                    },
                    onViewDetails = {
                        onCampsiteClick(selectedCampsite.id)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            bottom = 16.dp
                        )
                )
            } else {
                SwipeUpPanel(
                    title = "${campsites.size} campsites",
                    subtitle = "${mappedCampsites.size} of " +
                            "${campsites.size} campsites have coordinates",
                    onSwipeUp = onSwipeUp
                )
            }
        }
    }
}

@Composable
private fun CampsitePreviewCard(
    campsite: Campsite,
    onClose: () -> Unit,
    onViewDetails: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFFF8F7F2),
        shadowElevation = 6.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFE5EDE3))
                ) {
                    if (campsite.imageUrl.isNullOrBlank()) {
                        PreviewPhotoMessage("No photo")
                    } else {
                        SubcomposeAsyncImage(
                            model = campsite.imageUrl,
                            contentDescription = "Photo of ${campsite.name}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                            loading = {
                                PreviewPhotoMessage("Loading...")
                            },
                            error = {
                                PreviewPhotoMessage("No photo")
                            }
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = campsite.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF185C46),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = campsite.location,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF53675F),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = "$" + String.format(
                            Locale.CANADA,
                            "%.2f",
                            campsite.pricePerNight
                        ) + " / night",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF185C46)
                    )

                    Text(
                        text = "Up to ${campsite.maxOccupancy} guests",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF53675F)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onClose) {
                    Text(
                        text = "Close",
                        color = Color(0xFF185C46)
                    )
                }

                SmallButtonPrimary(
                    text = "View details",
                    onClick = onViewDetails,
                    dark = true
                )
            }
        }
    }
}

@Composable
private fun PreviewPhotoMessage(message: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            modifier = Modifier.padding(8.dp),
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFF53675F)
        )
    }
}