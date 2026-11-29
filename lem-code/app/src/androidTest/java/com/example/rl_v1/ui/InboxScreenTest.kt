package com.example.rl_v1.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.rl_v1.model.Notification
import com.example.rl_v1.ui.theme.screens.inbox.InboxScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class InboxScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val selected = Notification(
        "n1", "test-user", "owner", "SELECTED", "Hinton Pines · Choose your dates before 2027-05-01"
    )
    private val someoneElses = Notification("n2", "other-user", "owner", "NOT SELECTED", "Lake View · Not for you")

    @Test fun showsOnlyMySavedNotices() {
        val notices = FakeNotificationRepository(listOf(selected, someoneElses))
        composeRule.setContent { InboxScreen(fakeViewModel(notifications = notices), onMessage = {}) }

        composeRule.waitUntil(5000) {
            composeRule.onAllNodesWithText("SELECTED").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Hinton Pines · Choose your dates before 2027-05-01").assertIsDisplayed()
        composeRule.onNodeWithText("NOT SELECTED").assertDoesNotExist()
    }

    @Test fun dismissHidesTheNoticeButKeepsItSaved() {
        val notices = FakeNotificationRepository(listOf(selected))
        composeRule.setContent { InboxScreen(fakeViewModel(notifications = notices), onMessage = {}) }

        composeRule.waitUntil(5000) {
            composeRule.onAllNodesWithText("Dismiss").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Dismiss").performClick()

        composeRule.waitUntil(5000) {
            composeRule.onAllNodesWithText("SELECTED").fetchSemanticsNodes().isEmpty()
        }
        // still in the log, just marked dismissed
        assertTrue(notices.notifications.value.single().dismissed)
    }

    @Test fun bookingSavesAReservedNotice() {
        val notices = FakeNotificationRepository()
        val vm = fakeViewModel(notifications = notices)

        composeRule.runOnIdle { vm.book(hintonPines, "2027-05-07", "2027-05-09", 2) }
        composeRule.waitUntil(5000) { notices.notifications.value.isNotEmpty() }

        val notice = notices.notifications.value.single()
        assertEquals("RESERVED", notice.type)
        assertEquals("test-user", notice.userId)
        assertTrue(notice.message.startsWith("Hinton Pines · "))
    }

    @Test fun emptyInboxSaysSo() {
        composeRule.setContent { InboxScreen(fakeViewModel(), onMessage = {}) }

        composeRule.onNodeWithText("No notifications yet", substring = true).assertIsDisplayed()
    }
}
