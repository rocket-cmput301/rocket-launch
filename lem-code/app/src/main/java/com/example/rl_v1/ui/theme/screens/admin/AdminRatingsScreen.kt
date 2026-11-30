package com.example.rl_v1.ui.theme.screens.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rl_v1.model.Campsite
import com.example.rl_v1.model.Rating
import com.example.rl_v1.ui.theme.components.PrimaryTextBox
import com.example.rl_v1.ui.theme.components.ScreenHeader
import com.example.rl_v1.ui.theme.components.SmallButtonPrimary
import com.example.rl_v1.ui.theme.screens.explore.reviewLabel
import com.example.rl_v1.ui.theme.viewmodel.CampsiteViewModel

/**
 * Every rating and review in the app, newest first. The admin can remove ones that break
 * app policy; removing one also takes its stars out of the campsite's average.
 */
@Composable
fun AdminRatingsScreen(
    vm: CampsiteViewModel,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    // remember so the ratings are only loaded once, while this screen is open
    val ratings by remember {
        vm.allRatings()
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val campsites by vm.allCampsites.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()

    // the rating the admin tapped Remove on, waiting for them to confirm
    var toRemove by remember { mutableStateOf<Rating?>(null) }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier.fillMaxSize().background(Color.White).padding(top = 16.dp)
    ) {
        item { ScreenHeader("Ratings & Reviews") }

        if (message != null) {
            item { Text(message ?: "") }
        }

        if (ratings.isEmpty()) {
            item { Text("No ratings yet.") }
        }

        items(ratings, key = { it.id }) { rating ->
            var text = rating.review
            if (text.isBlank()) {
                text = "(stars only, no written review)"
            }
            PrimaryTextBox(
                label = adminRatingLabel(rating, campsites),
                value = text,
                modifier = Modifier.fillMaxWidth()
            )
            SmallButtonPrimary(
                text = "Remove",
                onClick = { toRemove = rating },
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }

    val rating = toRemove
    if (rating != null) {
        AlertDialog(
            onDismissRequest = { toRemove = null },
            title = { Text("Remove rating?") },
            text = { Text("This deletes the rating and its review, and takes its stars out of the campsite's average. It can't be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.removeRating(rating)
                    toRemove = null
                }) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { toRemove = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

/** The line above each rating, like "★★☆☆☆ • 2026-11-29 • Hinton Pines • by camper1". */
fun adminRatingLabel(rating: Rating, campsites: List<Campsite>): String {
    var campsiteName = "Unknown campsite"
    for (campsite in campsites) {
        if (campsite.id == rating.campsiteId) {
            campsiteName = campsite.name
        }
    }
    return reviewLabel(rating) + " • " + campsiteName + " • by " + rating.userId
}
