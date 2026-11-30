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
import com.example.rl_v1.model.Notification
import com.example.rl_v1.ui.theme.components.PrimaryTextBox
import com.example.rl_v1.ui.theme.components.ScreenHeader
import com.example.rl_v1.ui.theme.viewmodel.CampsiteViewModel

/**
 * The admin's log of every notification in the app, newest first. Notices people dismissed
 * still show, since this is a log of everything that was sent.
 */
@Composable
fun AdminNotificationLogsScreen(
    vm: CampsiteViewModel,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    // remember so the log is only loaded once, while this screen is open
    val notices by remember {
        vm.allNotifications()
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier.fillMaxSize().background(Color.White).padding(top = 16.dp)
    ) {
        item { ScreenHeader("Notification Logs") }

        if (notices.isEmpty()) {
            item { Text("No notifications have been sent yet.") }
        }

        items(notices, key = { it.id }) { notice ->
            PrimaryTextBox(
                label = logLabel(notice),
                value = notice.message,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * The line above each notice, like "REJECTED • 2026-11-29 • from owner1 to camper2".
 * createdAt looks like "2026-11-29T15:04:11Z"; the first 10 characters are the date.
 */
fun logLabel(notice: Notification): String {
    return "${notice.type} • ${notice.createdAt.take(10)} • from ${notice.sentBy} to ${notice.userId}"
}
