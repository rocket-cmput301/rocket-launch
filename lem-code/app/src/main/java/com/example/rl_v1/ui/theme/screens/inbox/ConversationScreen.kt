package com.example.rl_v1.ui.theme.screens.inbox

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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rl_v1.model.Reservation
import com.example.rl_v1.ui.theme.components.AppInputTextField
import com.example.rl_v1.ui.theme.components.LargeButtonPrimary
import com.example.rl_v1.ui.theme.components.PrimaryTextBox
import com.example.rl_v1.ui.theme.components.ScreenHeader
import com.example.rl_v1.ui.theme.viewmodel.CampsiteViewModel

/**
 * Messages between a campsite owner and the entrant who reserved it (US 02.06.01).
 * Both of them open this same screen: the owner from Manage Campsites, the entrant from their Inbox.
 */
@Composable
fun ConversationScreen(
    vm: CampsiteViewModel,
    reservation: Reservation,
    campsiteName: String,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val messages by remember(reservation.id) {
        vm.messagesFor(reservation.id)
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val message by vm.message.collectAsStateWithLifecycle()

    var text by remember { mutableStateOf("") }

    LaunchedEffect(Unit) { vm.clearMessage() }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier.fillMaxSize().background(Color.White).padding(top = 16.dp)
    ) {
        item { ScreenHeader(campsiteName) }

        item { Text("Stay: ${reservation.checkInDate} to ${reservation.checkOutDate}") }

        if (messages.isEmpty()) {
            item { Text("No messages yet.") }
        }

        items(messages, key = { it.id }) { sent ->
            var label = "GUEST"
            if (sent.senderId == reservation.ownerId) {
                label = "OWNER"
            }
            PrimaryTextBox(value = sent.text, label = label, modifier = Modifier.fillMaxWidth())
        }

        message?.let { error -> item { Text(error, color = Color.Red) } }

        item {
            AppInputTextField(
                value = text,
                onValueChange = { text = it },
                label = "Message",
                singleLine = false
            )
        }

        item {
            LargeButtonPrimary("Send", onClick = {
                vm.sendMessage(reservation, text, onSent = { text = "" })
            })
        }
    }
}
