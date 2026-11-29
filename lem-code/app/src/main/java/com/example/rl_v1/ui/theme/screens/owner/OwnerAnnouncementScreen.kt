package com.example.rl_v1.ui.theme.screens.owner

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rl_v1.model.Lottery
import com.example.rl_v1.model.WaitlistEntry
import com.example.rl_v1.ui.theme.components.AppInputTextField
import com.example.rl_v1.ui.theme.components.LargeButtonPrimary
import com.example.rl_v1.ui.theme.components.ScreenHeader
import com.example.rl_v1.ui.theme.viewmodel.CampsiteViewModel

/**
 * Lets an owner send a notice to everyone still waiting in one of their lotteries (US 02.10.01).
 * Each entrant gets it as an "ANNOUNCEMENT" card in their Inbox.
 */
@Composable
fun OwnerAnnouncementScreen(
    vm: CampsiteViewModel,
    lottery: Lottery,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val entries by remember(lottery.id) {
        vm.callViewOwnerWaitlistEntries(lotteryID = lottery.id)
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val campsites by vm.allCampsites.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()

    var text by remember { mutableStateOf("") }

    LaunchedEffect(Unit) { vm.clearMessage() }

    val recipients = waitingEntrants(entries)
    val names = campsites.filter { it.id in lottery.campsiteIds }.joinToString { it.name }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier.fillMaxSize().background(Color.White).padding(top = 16.dp)
    ) {
        item { ScreenHeader("Waitlist Announcement") }

        item { Text(names) }

        item {
            Text(
                "${recipients.size} entrants on the waitlist will see this in their Inbox.",
                fontSize = 12.sp
            )
        }

        message?.let { feedback -> item { Text(feedback) } }

        item {
            AppInputTextField(
                value = text,
                onValueChange = { text = it },
                label = "Announcement",
                singleLine = false
            )
        }

        item {
            LargeButtonPrimary("Send announcement", onClick = {
                // the campsite names go first so entrants know which lottery it's about
                vm.sendAnnouncement(recipients, "$names · ${text.trim()}", onSent = { text = "" })
            })
        }
    }
}

/** The entrants still waiting in a lottery, each listed once. Winners and losers are left out. */
fun waitingEntrants(entries: List<WaitlistEntry>): List<String> {
    val result = mutableListOf<String>()
    for (entry in entries) {
        if (entry.status == "WAITING" && entry.entrantId !in result) {
            result.add(entry.entrantId)
        }
    }
    return result
}

/**
 * Checks whether [message] can be sent to [entrantIds].
 * Returns the error message to show, or null if it can be sent.
 */
fun announcementError(message: String, entrantIds: List<String>): String? {
    // the message starts with the campsite names and " · ", so look at what comes after
    val text = message.substringAfter(" · ", message)
    if (text.isBlank()) {
        return "Write an announcement first"
    }
    if (message.length > 500) {
        return "Announcements can be at most 500 characters"
    }
    if (entrantIds.isEmpty()) {
        return "Nobody is on this waitlist yet"
    }
    return null
}
