package com.example.rl_v1.screens

import com.example.rl_v1.model.Notification
import com.example.rl_v1.ui.theme.screens.inbox.noticesToShow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NoticesToShowTest {

    private val selected = Notification(id = "1", userId = "camper", sentBy = "owner", type = "SELECTED", message = "You won Hinton Pines")
    private val announcement = Notification(id = "2", userId = "camper", sentBy = "owner", type = "ANNOUNCEMENT", message = "Gates open at 9am")

    @Test fun onShowsAllNotices() {
        assertEquals(listOf(selected, announcement), noticesToShow(listOf(selected, announcement), true))
    }

    @Test fun offShowsNoNotices() {
        assertTrue(noticesToShow(listOf(selected, announcement), false).isEmpty())
    }

    @Test fun onWithNoNoticesIsEmpty() {
        assertTrue(noticesToShow(emptyList(), true).isEmpty())
    }

    @Test fun offWithNoNoticesIsEmpty() {
        assertTrue(noticesToShow(emptyList(), false).isEmpty())
    }

    @Test fun onKeepsTheOrder() {
        assertEquals(listOf(announcement, selected), noticesToShow(listOf(announcement, selected), true))
    }
}
