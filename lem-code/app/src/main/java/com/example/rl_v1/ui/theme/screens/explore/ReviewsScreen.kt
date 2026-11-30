package com.example.rl_v1.ui.theme.screens.explore

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rl_v1.model.Rating
import com.example.rl_v1.ui.theme.components.PrimaryTextBox
import com.example.rl_v1.ui.theme.components.ScreenHeader
import com.example.rl_v1.ui.theme.viewmodel.CampsiteViewModel
import java.time.Instant

/** The written reviews for one campsite, newest first. */
@Composable
fun ReviewsScreen(
    vm: CampsiteViewModel,
    campsiteId: String,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    // remember so the reviews are only loaded once, while this screen is open
    val ratings by remember(campsiteId) {
        vm.ratingsFor(campsiteId)
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val reviews = writtenReviews(ratings)

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier.fillMaxSize().background(Color.White).padding(top = 16.dp)
    ) {
        item { ScreenHeader("Reviews") }

        if (reviews.isEmpty()) {
            item { Text("No written reviews yet.") }
        }

        items(reviews, key = { it.id }) { rating ->
            PrimaryTextBox(
                label = reviewLabel(rating),
                value = rating.review,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/** Only the ratings that have a written review; ratings with just stars are left out. */
fun writtenReviews(ratings: List<Rating>): List<Rating> {
    val result = mutableListOf<Rating>()
    for (rating in ratings) {
        if (rating.review.isNotBlank()) {
            result.add(rating)
        }
    }
    return result
}

/** The line above a review, like "★★★★☆ • 2026-11-29". */
fun reviewLabel(rating: Rating): String {
    var stars = ""
    for (star in 1..5) {
        if (star <= rating.stars) {
            stars = stars + "★"
        } else {
            stars = stars + "☆"
        }
    }
    // createdAt is in milliseconds; as text it looks like "2026-11-29T15:04:11Z", so the first 10 characters are the date
    val date = Instant.ofEpochMilli(rating.createdAt).toString().take(10)
    return "$stars • $date"
}
