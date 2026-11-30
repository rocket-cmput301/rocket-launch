package com.example.rl_v1.screens

import com.example.rl_v1.model.WaitlistEntry
import com.example.rl_v1.ui.theme.screens.owner.announcementError
import com.example.rl_v1.ui.theme.screens.owner.waitingEntrants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AnnouncementTest {

    private val waitingA = WaitlistEntry(id = "1", lotteryId = "lot", entrantId = "a", status = "WAITING")
    private val waitingB = WaitlistEntry(id = "2", lotteryId = "lot", entrantId = "b", status = "WAITING")
    private val won = WaitlistEntry(id = "3", lotteryId = "lot", entrantId = "c", status = "WON")
    private val lost = WaitlistEntry(id = "4", lotteryId = "lot", entrantId = "d", status = "TERMINATED")
    private val waitingAAgain = WaitlistEntry(id = "5", lotteryId = "lot", entrantId = "a", status = "WAITING")

    // waitingEntrants

    @Test fun noEntriesGivesEmptyList() {
        assertTrue(waitingEntrants(emptyList()).isEmpty())
    }

    @Test fun waitingEntrantsAreIncluded() {
        assertEquals(listOf("a", "b"), waitingEntrants(listOf(waitingA, waitingB)))
    }

    @Test fun winnersAndLosersAreLeftOut() {
        assertTrue(waitingEntrants(listOf(won, lost)).isEmpty())
    }

    @Test fun sameEntrantIsOnlyListedOnce() {
        assertEquals(listOf("a"), waitingEntrants(listOf(waitingA, waitingAAgain)))
    }

    @Test fun mixedListKeepsOnlyWaiting() {
        assertEquals(listOf("a", "b"), waitingEntrants(listOf(won, waitingA, lost, waitingB, waitingAAgain)))
    }

    // announcementError

    @Test fun normalAnnouncementIsAllowed() {
        assertNull(announcementError("Hinton Pines · Gates open at 9am", listOf("a")))
    }

    @Test fun emptyTextIsRefused() {
        assertEquals("Write an announcement first", announcementError("Hinton Pines · ", listOf("a")))
    }

    @Test fun onlySpacesIsRefused() {
        assertEquals("Write an announcement first", announcementError("Hinton Pines ·    ", listOf("a")))
    }

    @Test fun exactly500CharactersIsAllowed() {
        val message = "Hinton Pines · " + "a".repeat(500 - 15)
        assertNull(announcementError(message, listOf("a")))
    }

    @Test fun over500CharactersIsRefused() {
        val message = "Hinton Pines · " + "a".repeat(500 - 14)
        assertEquals("Announcements can be at most 500 characters", announcementError(message, listOf("a")))
    }

    @Test fun emptyWaitlistIsRefused() {
        assertEquals("Nobody is on this waitlist yet", announcementError("Hinton Pines · Hello", emptyList()))
    }
}
