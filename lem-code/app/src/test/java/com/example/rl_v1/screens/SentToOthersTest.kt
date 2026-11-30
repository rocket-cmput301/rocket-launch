package com.example.rl_v1.screens

import com.example.rl_v1.model.Notification
import com.example.rl_v1.ui.theme.screens.owner.sentToOthers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SentToOthersTest {

    private val announcement = Notification(id = "1", userId = "camper", sentBy = "owner", type = "ANNOUNCEMENT", message = "Gates open at 9am")
    private val rejected = Notification(id = "2", userId = "camper", sentBy = "owner", type = "REJECTED", message = "Hinton Pines")
    private val dismissed = Notification(id = "3", userId = "camper", sentBy = "owner", type = "SELECTED", message = "You won", dismissed = true)
    private val toMyself = Notification(id = "4", userId = "owner", sentBy = "owner", type = "RESERVED", message = "My own booking")

    @Test fun noNoticesGivesEmptyList() {
        assertTrue(sentToOthers(emptyList()).isEmpty())
    }

    @Test fun noticeToSomeoneElseIsIncluded() {
        assertEquals(listOf(announcement), sentToOthers(listOf(announcement)))
    }

    @Test fun noticeToMyselfIsLeftOut() {
        assertTrue(sentToOthers(listOf(toMyself)).isEmpty())
    }

    @Test fun dismissedNoticeIsStillIncluded() {
        assertEquals(listOf(dismissed), sentToOthers(listOf(dismissed)))
    }

    @Test fun orderIsKept() {
        assertEquals(listOf(rejected, announcement), sentToOthers(listOf(rejected, announcement)))
    }

    @Test fun mixedListKeepsOnlyNoticesToOthers() {
        assertEquals(listOf(announcement, rejected, dismissed), sentToOthers(listOf(announcement, toMyself, rejected, dismissed)))
    }
}
