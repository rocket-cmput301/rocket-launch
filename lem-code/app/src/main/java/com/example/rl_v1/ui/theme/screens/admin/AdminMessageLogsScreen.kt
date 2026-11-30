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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rl_v1.model.Message
import com.example.rl_v1.ui.theme.components.PrimaryTextBox
import com.example.rl_v1.ui.theme.components.ScreenHeader
import com.example.rl_v1.ui.theme.viewmodel.CampsiteViewModel
import java.time.Instant

/** The admin's log of every message campsite owners sent to entrants who reserved their campsite, newest first. */
@Composable
fun AdminMessageLogsScreen(
    vm: CampsiteViewModel,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    // remember so the log is only loaded once, while this screen is open
    val all by remember {
        vm.allMessages()
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val messages = ownerMessages(all)

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier.fillMaxSize().background(Color.White).padding(top = 16.dp)
    ) {
        item { ScreenHeader("Message Logs") }

        if (messages.isEmpty()) {
            item { Text("No owners have messaged entrants yet.") }
        }

        items(messages, key = { it.id }) { message ->
            PrimaryTextBox(
                label = messageLogLabel(message),
                value = message.text,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * Only the messages an owner sent to their entrant. Every message saves
 * participantIds as [ownerId, entrantId], so the owner is the first id.
 */
fun ownerMessages(messages: List<Message>): List<Message> {
    val result = mutableListOf<Message>()
    for (message in messages) {
        if (message.participantIds.size == 2 && message.senderId == message.participantIds[0]) {
            result.add(message)
        }
    }
    return result
}

/** The line above each message, like "2026-11-29 • from owner1 to camper2". */
fun messageLogLabel(message: Message): String {
    // sentAt is in milliseconds; as text it looks like "2026-11-29T15:04:11Z", so the first 10 characters are the date
    val date = Instant.ofEpochMilli(message.sentAt).toString().take(10)
    var entrantId = ""
    if (message.participantIds.size == 2) {
        entrantId = message.participantIds[1]
    }
    return date + " • from " + message.senderId + " to " + entrantId
}
