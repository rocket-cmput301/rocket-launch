package com.example.rl_v1.ui.theme.screens.explore

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.rl_v1.model.Campsite
import com.example.rl_v1.ui.theme.components.LargeButtonPrimary
import com.example.rl_v1.ui.theme.components.priceText
import com.example.rl_v1.ui.theme.components.ratingText
import java.util.Locale

/** Link that opens the location in any maps app or browser. */
fun mapsUrl(latitude: Double, longitude: Double): String =
    "https://www.google.com/maps/search/?api=1&query=" +
            String.format(Locale.US, "%.6f,%.6f", latitude, longitude)

/** The text itself, or "N/A" when it is blank. */
fun naIfBlank(text: String): String = text.ifBlank { "N/A" }

/** Every detail we store about one campsite; missing ones show "N/A". */
@Composable
fun CampsiteDetailsScreen(
    campsite: Campsite,
    onBack: () -> Unit,
    onBook: (() -> Unit)? = null,
    onJoin: () -> Unit
) {
    BackHandler(onBack = onBack)

    val uriHandler = LocalUriHandler.current
    val latitude = campsite.latitude
    val longitude = campsite.longitude

    val availability = campsite.availability
    val availabilityText = when {
        availability == null -> "N/A"
        availability.startDate.isBlank() -> "N/A"
        availability.endDate.isBlank() -> availability.startDate
        else -> "${availability.startDate} - ${availability.endDate}"
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TextButton(onClick = onBack) {
            Text("Back")
        }

        Text(
            naIfBlank(campsite.name),
            style = MaterialTheme.typography.headlineSmall
        )

        CampsitePhoto(
            imageUrl = campsite.imageUrl,
            campsiteName = campsite.name
        )

        DetailSection("Location", naIfBlank(campsite.location))
        DetailSection("Availability", availabilityText)

        DetailSection(
            "Rating",
            if (campsite.ratingCount <= 0) "N/A"
            else ratingText(campsite.rating, campsite.ratingCount)
        )

        DetailSection(
            "Maximum occupancy",
            if (campsite.maxOccupancy <= 0) "N/A"
            else "${campsite.maxOccupancy} guests"
        )

        DetailSection("Price", priceText(campsite.pricePerNight))
        DetailSection("About", naIfBlank(campsite.description))

        DetailSection(
            "Amenities",
            if (campsite.amenities.isEmpty()) "N/A"
            else campsite.amenities.joinToString("\n") { "• $it" }
        )

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                "Map location",
                style = MaterialTheme.typography.titleMedium
            )

            if (latitude != null && longitude != null) {
                Text(
                    String.format(
                        Locale.US,
                        "%.5f, %.5f",
                        latitude,
                        longitude
                    )
                )

                OutlinedButton(
                    onClick = {
                        try {
                            uriHandler.openUri(mapsUrl(latitude, longitude))
                        } catch (e: Exception) {
                            // No app can open the link.
                        }
                    }
                ) {
                    Text("View on map")
                }
            } else {
                Text("N/A")
            }
        }

        var tags = ""
        for (tag in campsite.geographicFeature) {
            tags += "${tag}, "
        }
        DetailSection("Tags", naIfBlank(tags))

        DetailSection("Rules", naIfBlank(campsite.rules))
        DetailSection(
            "Cancellation policy",
            naIfBlank(campsite.cancellationPolicy)
        )

        LargeButtonPrimary(
            text = "Join Waitlist",
            onClick = onJoin,
            enabled = true
        )

        if (onBook != null) {
            LargeButtonPrimary(
                "Choose dates",
                onClick = onBook
            )
        }
    }
}

/** A titled block of text. */
@Composable
private fun DetailSection(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(body)
    }
}

/** Campsite photo with loading, missing-image, and error states. */
@Composable
private fun CampsitePhoto(
    imageUrl: String?,
    campsiteName: String
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xFFE5EDE3)),
        contentAlignment = Alignment.Center
    ) {
        if (imageUrl.isNullOrBlank()) {
            PhotoMessage("No campsite photo yet")
        } else {
            SubcomposeAsyncImage(
                model = imageUrl,
                contentDescription = "Photo of $campsiteName",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = {
                    PhotoMessage("Loading photo…")
                },
                error = {
                    PhotoMessage("Photo unavailable")
                }
            )
        }
    }
}

@Composable
private fun PhotoMessage(message: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            modifier = Modifier.padding(16.dp),
            color = Color(0xFF53675F)
        )
    }
}