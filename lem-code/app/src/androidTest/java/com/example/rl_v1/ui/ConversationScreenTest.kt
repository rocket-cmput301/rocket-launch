package com.example.rl_v1.ui

import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import com.example.rl_v1.model.Message
import com.example.rl_v1.ui.theme.screens.inbox.ConversationScreen
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ConversationScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    // the current user ("test-user") is the entrant; "owner-1" is the other person
    private val reservation = testReservation.copy(ownerId = "owner-1")

    @Test fun newestIsAtTheBottomAndMineIsOnTheRight() {
        val messages = FakeMessageRepository()
        messages.messages.value = listOf(
            Message(id = "m1", reservationId = "res1", senderId = "owner-1", text = "Welcome!", sentAt = 1),
            Message(id = "m2", reservationId = "res1", senderId = "test-user", text = "Thanks, see you soon", sentAt = 2)
        )
        composeRule.setContent {
            ConversationScreen(fakeViewModel(messages = messages), reservation, "Hinton Pines", onBack = {})
        }
        composeRule.waitUntil(5000) {
            composeRule.onAllNodesWithText("Thanks, see you soon").fetchSemanticsNodes().isNotEmpty()
        }

        val theirs = composeRule.onNodeWithText("Welcome!").getBoundsInRoot()
        val mine = composeRule.onNodeWithText("Thanks, see you soon").getBoundsInRoot()
        assertTrue("newer message should be lower", mine.top > theirs.top)
        assertTrue("my message should be on the right", mine.right > theirs.right)
        assertTrue("their message should be on the left", theirs.left < mine.left)
    }
}
