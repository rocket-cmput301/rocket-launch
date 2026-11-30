package com.example.rl_v1.ui.theme.screens.explore

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.SubcomposeAsyncImage
import com.example.rl_v1.model.Campsite
import com.example.rl_v1.ui.theme.components.CampsiteCard
import com.example.rl_v1.ui.theme.components.Header1
import com.example.rl_v1.ui.theme.components.LargeButtonPrimary
import com.example.rl_v1.ui.theme.components.ScreenHeader
import com.example.rl_v1.ui.theme.theme.Cream
import com.example.rl_v1.ui.theme.theme.Forest
import com.example.rl_v1.ui.theme.viewmodel.CampsiteViewModel

/**
 * Lists campsites matching the current search and filters.
 * Photos and result cards open the same campsite details screen.
 */
@Composable
fun CampsiteSelectScreen(
    vm: CampsiteViewModel,
    onBack: () -> Unit,
    onCampsiteClick: (String) -> Unit
) {
    val campsites by vm.filteredCampsites.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val query by vm.searchQuery.collectAsStateWithLifecycle()
    val filters by vm.filters.collectAsStateWithLifecycle()

    val dates = filters.dates
    val guests = filters.numGuests ?: 0
    val preferences = filters.preferences.orEmpty()

    val searchSummary = buildList {
        if (query.isNotBlank()) {
            add(query.trim())
        }

        if (
            dates != null &&
            dates.startDate.isNotBlank() &&
            dates.endDate.isNotBlank()
        ) {
            add("${dates.startDate} – ${dates.endDate}")
        }

        if (guests > 0) {
            add("$guests ${if (guests == 1) "guest" else "guests"}")
        }
    }.joinToString(" · ").ifBlank {
        "Browse available campsite listings"
    }

    // Keep the existing result order and only feature listings with photos.
    val photoCampsites = campsites
        .filter { !it.imageUrl.isNullOrBlank() }
        .take(6)

    Box(
        Modifier
            .fillMaxSize()
            .background(Cream)
    ) {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Forest
                        )
                    }
                }
            }

            item {
                ScreenHeader("Select a Campsite")
            }

            message?.let { text ->
                item {
                    Text(text, color = Color.Red)
                }
            }

            item {
                Text(
                    text = "${campsites.size} campsites",
                    fontWeight = FontWeight.SemiBold
                )
            }

            item {
                Text(
                    text = searchSummary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF53675F)
                )
            }

            if (preferences.isNotEmpty()) {
                item {
                    Text(
                        text = "Preferences: ${preferences.joinToString(", ")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF53675F)
                    )
                }
            }

            if (campsites.isEmpty()) {
                item {
                    Text(
                        text = "No campsites match your search. " +
                                "Try changing your filters or clearing the map area.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                if (photoCampsites.isNotEmpty()) {
                    item {
                        Header1("Featured campsites")
                    }

                    item {
                        Text(
                            text = "Explore photos from your current results",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF53675F)
                        )
                    }

                    item {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            items(
                                items = photoCampsites,
                                key = { it.id }
                            ) { campsite ->
                                FeaturedCampsitePhoto(
                                    campsite = campsite,
                                    onClick = {
                                        onCampsiteClick(campsite.id)
                                    }
                                )
                            }
                        }
                    }
                }

                item {
                    Header1("Matching campsites · ${campsites.size}")
                }

                items(
                    items = campsites,
                    key = { it.id }
                ) { campsite ->
                    CampsiteCard(
                        campsite,
                        Modifier.fillMaxWidth(),
                        onClick = {
                            onCampsiteClick(campsite.id)
                        }
                    )
                }
            }

            item {
                LargeButtonPrimary(
                    text = "Back to map",
                    onClick = onBack
                )
            }
        }
    }
}

/** A photo and name that open the campsite's details. */
@Composable
private fun FeaturedCampsitePhoto(
    campsite: Campsite,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(240.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SubcomposeAsyncImage(
            model = campsite.imageUrl,
            contentDescription = "Photo of ${campsite.name}",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFFE5EDE3)),
            loading = {
                FeaturedPhotoMessage("Loading photo...")
            },
            error = {
                FeaturedPhotoMessage("Photo unavailable")
            }
        )

        Text(
            text = campsite.name,
            modifier = Modifier.padding(horizontal = 4.dp),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF185C46),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Text(
            text = campsite.location,
            modifier = Modifier.padding(horizontal = 4.dp),
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFF53675F),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun FeaturedPhotoMessage(message: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            modifier = Modifier.padding(12.dp),
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFF53675F)
        )
    }
}