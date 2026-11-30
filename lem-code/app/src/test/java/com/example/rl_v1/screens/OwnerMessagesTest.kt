package com.example.rl_v1.screens

import com.example.rl_v1.model.Message
import com.example.rl_v1.ui.theme.screens.admin.messageLogLabel
import com.example.rl_v1.ui.theme.screens.admin.ownerMessages
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OwnerMessagesTest {

    // participantIds is always [ownerId, entrantId]
    // 1764374400000 milliseconds is 2025-11-29 at midnight (UTC)
    private val fromOwner = Message(id = "m1", reservationId = "r1", senderId = "owner", participantIds = listOf("owner", "camper"), text = "Gates open at 9", sentAt = 1764374400000)
    private val fromCamper = Message(id = "m2", reservationId = "r1", senderId = "camper", participantIds = listOf("owner", "camper"), text = "Thanks!", sentAt = 1764374400000)
    private val otherOwner = Message(id = "m3", reservationId = "r2", senderId = "owner2", participantIds = listOf("owner2", "camper2"), text = "Bring bug spray", sentAt = 1764374400000)
    private val broken = Message(id = "m4", reservationId = "r3", senderId = "owner", participantIds = emptyList(), text = "No participants", sentAt = 1764374400000)

    @Test fun noMessagesGivesEmptyList() {
        assertTrue(ownerMessages(emptyList()).isEmpty())
    }

    @Test fun messageFromOwnerIsKept() {
        assertEquals(listOf(fromOwner), ownerMessages(listOf(fromOwner)))
    }

    @Test fun replyFromEntrantIsLeftOut() {
        assertTrue(ownerMessages(listOf(fromCamper)).isEmpty())
    }

    @Test fun messageWithoutParticipantsIsLeftOut() {
        assertTrue(ownerMessages(listOf(broken)).isEmpty())
    }

    @Test fun mixedListKeepsOwnerMessagesInOrder() {
        assertEquals(listOf(otherOwner, fromOwner), ownerMessages(listOf(otherOwner, fromCamper, broken, fromOwner)))
    }

    @Test fun labelShowsDateSenderAndRecipient() {
        assertEquals("2025-11-29 • from owner to camper", messageLogLabel(fromOwner))
    }

    @Test fun labelForAnotherOwner() {
        assertEquals("2025-11-29 • from owner2 to camper2", messageLogLabel(otherOwner))
    }

    @Test fun labelWithoutParticipantsDoesNotCrash() {
        assertEquals("2025-11-29 • from owner to ", messageLogLabel(broken))
    }
}
