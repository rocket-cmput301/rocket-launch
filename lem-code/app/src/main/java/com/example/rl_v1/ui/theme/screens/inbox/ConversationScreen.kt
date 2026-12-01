package com.example.rl_v1.ui.theme.screens.inbox

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rl_v1.model.Message
import com.example.rl_v1.model.Reservation
import com.example.rl_v1.ui.theme.components.AppInputTextField
import com.example.rl_v1.ui.theme.components.ScreenHeader
import com.example.rl_v1.ui.theme.components.SmallButtonPrimary
import com.example.rl_v1.ui.theme.theme.DarkGreen
import com.example.rl_v1.ui.theme.theme.Forest
import com.example.rl_v1.ui.theme.theme.LightGreen
import com.example.rl_v1.ui.theme.viewmodel.CampsiteViewModel

/**
 * Messages between a campsite owner and the entrant who reserved it (US 02.06.01).
 * Both of them open this same screen: the owner from Manage Campsites, the entrant from their Inbox.
 * Laid out like a chat app: oldest at the top, newest at the bottom next to the message box,
 * your messages on the right and the other person's on the left.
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
    val listState = rememberLazyListState()

    LaunchedEffect(Unit) { vm.clearMessage() }

    // reverseLayout starts at the bottom, so jumping to index 0 shows the newest message
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(0)
    }

    Column(
        modifier = Modifier.fillMaxSize().background(Color.White).imePadding().padding(16.dp)
    ) {
        ScreenHeader(campsiteName)
        Text("Stay: ${reservation.checkInDate} to ${reservation.checkOutDate}")

        LazyColumn(
            state = listState,
            reverseLayout = true,
            // Bottom keeps a short conversation sitting just above the message box
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.Bottom),
            contentPadding = PaddingValues(vertical = 12.dp),
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            // messages come oldest first; reversed so the newest sits at the bottom
            items(messages.asReversed(), key = { it.id }) { sent ->
                MessageBubble(sent, mine = sent.senderId == vm.userId)
            }
            if (messages.isEmpty()) {
                item { Text("No messages yet.") }
            }
        }

        message?.let { error -> Text(error, color = Color.Red) }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) {
                AppInputTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = "Message",
                    singleLine = false
                )
            }
            SmallButtonPrimary(text = "Send", dark = true, onClick = {
                vm.sendMessage(reservation, text, onSent = { text = "" })
            })
        }
    }
}

/** One chat bubble: green on the right for your messages, light on the left for theirs. */
@Composable
private fun MessageBubble(sent: Message, mine: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start
    ) {
        Text(
            text = sent.text,
            color = if (mine) Color.White else Forest,
            modifier = Modifier
                .widthIn(max = 280.dp)
                .background(if (mine) DarkGreen else LightGreen, RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp)
        )
    }
}
