package com.example.rl_v1.ui.theme.screens.inbox

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.clickable
import com.example.rl_v1.repository.isPast
import com.example.rl_v1.ui.theme.components.Header1
import com.example.rl_v1.ui.theme.components.PrimaryClickableText
import com.example.rl_v1.ui.theme.components.PrimaryTextBox
import java.time.LocalDate
import com.example.rl_v1.model.Notification
import com.example.rl_v1.ui.theme.components.ScreenHeader
import com.example.rl_v1.ui.theme.theme.DarkGreen
import com.example.rl_v1.ui.theme.viewmodel.CampsiteViewModel

/**
 * Inbox tab: the entrant's saved lottery and reservation notices, newest first, each with a Dismiss link.
 * Upcoming stays can also be tapped to message the campsite owner (US 02.06.01).
 * If the user turned notifications off in Accessibility Settings, notices are hidden (they're still saved).
 */
@Composable
fun InboxScreen(
    vm: CampsiteViewModel,
    onMessage: (reservationId: String) -> Unit,
    notificationsEnabled: Boolean = true
) {
    val saved by vm.notifications.collectAsStateWithLifecycle()
    val notices = noticesToShow(saved, notificationsEnabled)
    val reservations by vm.entrantReservations.collectAsStateWithLifecycle()
    val campsites by vm.allCampsites.collectAsStateWithLifecycle()

    // stays that are still coming up or happening now; past and cancelled ones can't be messaged
    val today = LocalDate.now().toString()
    val upcoming = reservations.filter { !isPast(it, today) }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier.fillMaxSize().background(Color.White).padding(top = 16.dp)
    ) {
        item { ScreenHeader("Inbox") }
        if (!notificationsEnabled) {
            item { Text("Notifications are off. Turn them on in Profile → Accessibility Settings.") }
        } else if (notices.isEmpty()) {
            item { Text("No notifications yet. Lottery results and reservation confirmations show up here.") }
        }
        items(notices, key = { it.id }) { notice ->
            Column {
                PrimaryTextBox(value = notice.message, label = notice.type, Modifier.fillMaxWidth())
                PrimaryClickableText(text = "Dismiss", textColor = DarkGreen, onClick = { vm.dismiss(notice.id) })
            }
        }

        if (upcoming.isNotEmpty()) {
            item { Header1("Messages") }
        }
        items(upcoming, key = { "message_" + it.id }) { reservation ->      // "message_" so it can't match a notice's key
            val campsiteName = campsites.firstOrNull { it.id == reservation.campsiteId }?.name ?: "Campsite"
            PrimaryTextBox(
                value = "$campsiteName · ${reservation.checkInDate} to ${reservation.checkOutDate}",
                label = "MESSAGE THE OWNER",
                modifier = Modifier.fillMaxWidth().clickable { onMessage(reservation.id) }
            )
        }
    }
}

/** The notices to show in the Inbox: all of them, or none if the user turned notifications off. */
fun noticesToShow(notices: List<Notification>, notificationsEnabled: Boolean): List<Notification> {
    if (!notificationsEnabled) {
        return emptyList()
    }
    return notices
}
