package com.example.rl_v1.ui.theme.screens.explore

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rl_v1.model.Campsite
import com.example.rl_v1.ui.theme.components.CampsiteImage
import com.example.rl_v1.ui.theme.components.LargeButtonPrimary
import com.example.rl_v1.ui.theme.components.PoliciesDialog
import com.example.rl_v1.ui.theme.components.PolicySection
import com.example.rl_v1.ui.theme.components.PrimaryClickableText
import com.example.rl_v1.ui.theme.components.dollarAmount
import com.example.rl_v1.ui.theme.theme.DarkGreen
import com.example.rl_v1.ui.theme.theme.Forest
import com.example.rl_v1.ui.theme.theme.GreyGreen
import com.example.rl_v1.ui.theme.theme.LightGreen
import com.example.rl_v1.ui.theme.theme.Rlv1Theme
import java.util.Locale

/** Link that opens the location in any maps app or browser. */
fun mapsUrl(latitude: Double, longitude: Double): String =
    "https://www.google.com/maps/search/?api=1&query=" +
            String.format(Locale.US, "%.6f,%.6f", latitude, longitude)

/** The text itself, or "N/A" when it is blank. */
fun naIfBlank(text: String): String = text.ifBlank { "N/A" }

/** e.g. "$65 CAD / night", or "$65.50 CAD / night" when there are cents. */
private fun cadPriceText(pricePerNight: Double): String =
    "${dollarAmount(pricePerNight)} CAD / night"

/**
 * Details of one campsite: hero image, name, location and rating, chips, description,
 * price, lottery info, links and the Join Waiting List button.
 *
 * @param campsite the campsite to show.
 * @param onBack leave the screen (back arrow and system back).
 * @param onJoin join this campsite's lottery waiting list.
 * @param lotteryOpen whether lottery registration is open; changes the info card title.
 * @param lotteryJoinBy last day to join the lottery (e.g. "Jun 12"), or null to leave it out.
 * @param joinEnabled whether the Join Waiting List button can be tapped.
 * @param onMapClick "Map" link; when null, opens the campsite's coordinates in a maps app.
 * @param onRulesClick "Rules & cancellation" link; when null, shows the rules in a dialog.
 * @param onReviewsClick "Reviews" link.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CampsiteDetailsScreen(
    campsite: Campsite,
    onBack: () -> Unit,
    onJoin: () -> Unit,
    modifier: Modifier = Modifier,
    lotteryOpen: Boolean = true,
    lotteryJoinBy: String? = null,
    joinEnabled: Boolean = true,
    onMapClick: (() -> Unit)? = null,
    onRulesClick: (() -> Unit)? = null,
    onReviewsClick: () -> Unit = {}
) {
    // The system back gesture returns to the list instead of closing the app.
    BackHandler(onBack = onBack)

    val uriHandler = LocalUriHandler.current
    var showRules by rememberSaveable { mutableStateOf(false) }

    val latitude = campsite.latitude
    val longitude = campsite.longitude
    val openMap: () -> Unit = onMapClick ?: {
        if (latitude != null && longitude != null) {
            try {
                uriHandler.openUri(mapsUrl(latitude, longitude))
            } catch (e: Exception) {
                // No app can open the link; nothing to do.
            }
        }
    }
    val openRules: () -> Unit = onRulesClick ?: { showRules = true }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp)
    ) {
        // Back arrow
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

        Spacer(Modifier.height(8.dp))

        CampsiteHeroImage(
            imageUrl = campsite.imageUrl,
            name = campsite.name
        )

        Spacer(Modifier.height(20.dp))

        Text(
            text = naIfBlank(campsite.name),
            fontSize = 28.sp,
            lineHeight = 34.sp,
            fontWeight = FontWeight.Bold,
            color = Forest
        )

        // Location, rating and review count.
        val metaParts = buildList {
            if (campsite.location.isNotBlank()) {
                add(campsite.location)
            }
            if (campsite.ratingCount > 0) {
                add("★ " + String.format(Locale.US, "%.1f", campsite.rating))
                add(
                    "${campsite.ratingCount} " +
                            if (campsite.ratingCount == 1) "review" else "reviews"
                )
            }
        }

        if (metaParts.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            FlowRow {
                metaParts.forEachIndexed { index, part ->
                    if (index > 0) MetaText(" • ")
                    MetaText(part)
                }
            }
        }

        // Guest count then campsite tags.
        val tags = campsite.geographicFeature
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()

        if (campsite.maxOccupancy > 0 || tags.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (campsite.maxOccupancy > 0) {
                    DetailChip(
                        text = "${campsite.maxOccupancy} guests",
                        filled = true
                    )
                }
                tags.forEach {
                    DetailChip(it, filled = false)
                }
            }
        }

        if (campsite.description.isNotBlank()) {
            Spacer(Modifier.height(16.dp))
            Text(
                text = campsite.description,
                style = MaterialTheme.typography.bodyLarge,
                color = GreyGreen
            )
        }

        Spacer(Modifier.height(20.dp))

        Text(
            text = cadPriceText(campsite.pricePerNight),
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = Forest
        )

        Spacer(Modifier.height(20.dp))

        LotteryInfoCard(
            open = lotteryOpen,
            joinBy = lotteryJoinBy
        )

        Spacer(Modifier.height(12.dp))

        FlowRow(verticalArrangement = Arrangement.Center) {
            // Map link remains disabled as in the incoming design.
            // DetailLink("Map", openMap)

            PrimaryClickableText(
                text = "Rules & Cancellation",
                onClick = openRules,
                textColor = DarkGreen,
                fontWeight = FontWeight.Bold
            )

            if (campsite.ratingCount > 0) {
                PrimaryClickableText(
                    text = "•",
                    onClick = {},
                    textColor = DarkGreen,
                    fontWeight = FontWeight.Bold
                )
                PrimaryClickableText(
                    text = "Reviews",
                    onClick = onReviewsClick,
                    textColor = DarkGreen,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        LargeButtonPrimary(
            text = "Join Waiting List",
            onClick = onJoin,
            enabled = joinEnabled
        )

        Spacer(Modifier.height(16.dp))
    }

    if (showRules) {
        PoliciesDialog(
            onDismiss = { showRules = false },
            sections = listOf(
                PolicySection(
                    "Rules",
                    listOf(naIfBlank(campsite.rules))
                ),
                PolicySection(
                    "Cancellation policy",
                    listOf(naIfBlank(campsite.cancellationPolicy))
                )
            )
        )
    }
}

/** Full-width rounded campsite photo, or a light green placeholder when there is none. */
@Composable
private fun CampsiteHeroImage(imageUrl: String?, name: String) {
    CampsiteImage(
        imageUrl = imageUrl,
        contentDescription = "Photo of ${name.ifBlank { "the campsite" }}",
        modifier = Modifier
            .fillMaxWidth()
            .height(215.dp)
            .clip(RoundedCornerShape(20.dp))
    )
}

/** Grey secondary text used in the location/rating line and between links. */
@Composable
private fun MetaText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        color = GreyGreen
    )
}

/** Pill chip: dark green with white text when filled, light green otherwise. */
@Composable
private fun DetailChip(text: String, filled: Boolean) {
    Text(
        text = text,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (filled) DarkGreen else LightGreen)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = if (filled) Color.White else DarkGreen
    )
}

/** Light green card explaining the lottery. */
@Composable
private fun LotteryInfoCard(open: Boolean, joinBy: String?) {
    val body = buildString {
        if (!joinBy.isNullOrBlank()) {
            append("Join by $joinBy. ")
        }
        append("Winners may book remaining dates, joining does not reserve a stay.")
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(LightGreen)
            .padding(16.dp)
    ) {
        Text(
            text = if (open) {
                "Lottery registration is open"
            } else {
                "Lottery registration is closed"
            },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Forest
        )

        Spacer(Modifier.height(4.dp))

        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = GreyGreen
        )
    }
}

/** Small bold dark green link. */
@Composable
private fun DetailLink(text: String, onClick: () -> Unit) {
    PrimaryClickableText(
        text = text,
        textColor = DarkGreen,
        onClick = onClick,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold
    )
}

@Preview(showBackground = true, name = "CampsiteDetailsScreen")
@Composable
private fun CampsiteDetailsScreenPreview() {
    Rlv1Theme(dynamicColor = false) {
        CampsiteDetailsScreen(
            campsite = Campsite(
                name = "Hinton Pines",
                location = "Hinton, AB",
                maxOccupancy = 4,
                pricePerNight = 65.0,
                rating = 4.9,
                ratingCount = 28,
                description = "Quiet forest sites a short walk from the river, with trails nearby.",
                geographicFeature = listOf("Forest", "Hiking")
            ),
            onBack = {},
            onJoin = {},
            lotteryJoinBy = "Jun 12"
        )
    }
}