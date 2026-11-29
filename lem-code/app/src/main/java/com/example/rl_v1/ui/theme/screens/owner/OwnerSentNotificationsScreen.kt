package com.example.rl_v1.ui.theme.screens.owner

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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rl_v1.model.Notification
import com.example.rl_v1.ui.theme.components.PrimaryTextBox
import com.example.rl_v1.ui.theme.components.ScreenHeader
import com.example.rl_v1.ui.theme.viewmodel.CampsiteViewModel

/**
 * Every notification the owner has sent, newest first (US 02.10.02): lottery results,
 * rejected reservations and waitlist announcements. Notices entrants dismissed still show,
 * since this is the owner's log.
 */
@Composable
fun OwnerSentNotificationsScreen(
    vm: CampsiteViewModel,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val sent by vm.sentNotifications.collectAsStateWithLifecycle()
    val notices = sentToOthers(sent)

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier.fillMaxSize().background(Color.White).padding(top = 16.dp)
    ) {
        item { ScreenHeader("Sent Notifications") }

        if (notices.isEmpty()) {
            item { Text("You haven't sent any notifications yet.") }
        }

        items(notices, key = { it.id }) { notice ->
            // createdAt looks like "2026-11-29T15:04:11Z"; the first 10 characters are the date
            PrimaryTextBox(
                label = "${notice.type} • ${notice.createdAt.take(10)}",
                value = notice.message,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * Leaves out notices people sent to themselves. A booking or cancellation saves a notice from
 * the entrant to the entrant, which isn't something they sent to anyone else.
 */
fun sentToOthers(notices: List<Notification>): List<Notification> {
    val result = mutableListOf<Notification>()
    for (notice in notices) {
        if (notice.userId != notice.sentBy) {
            result.add(notice)
        }
    }
    return result
}
