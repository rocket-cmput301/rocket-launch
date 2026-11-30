package com.example.rl_v1.screens

import com.example.rl_v1.model.Notification
import com.example.rl_v1.ui.theme.screens.admin.logLabel
import org.junit.Assert.assertEquals
import org.junit.Test

class LogLabelTest {

    @Test fun labelShowsTypeDateSenderAndRecipient() {
        val notice = Notification(id = "1", userId = "camper", sentBy = "owner", type = "REJECTED", message = "Hinton Pines", createdAt = "2026-11-29T15:04:11Z")
        assertEquals("REJECTED • 2026-11-29 • from owner to camper", logLabel(notice))
    }

    @Test fun onlyTheDatePartOfCreatedAtIsShown() {
        val notice = Notification(id = "1", userId = "camper", sentBy = "owner", type = "SELECTED", message = "You won", createdAt = "2025-01-05T08:00:00.123Z")
        assertEquals("SELECTED • 2025-01-05 • from owner to camper", logLabel(notice))
    }

    @Test fun typeWithASpaceIsShownAsIs() {
        val notice = Notification(id = "1", userId = "camper", sentBy = "owner", type = "NOT SELECTED", message = "Sorry", createdAt = "2026-03-10T12:00:00Z")
        assertEquals("NOT SELECTED • 2026-03-10 • from owner to camper", logLabel(notice))
    }

    @Test fun noticeToYourselfShowsTheSameIdTwice() {
        val notice = Notification(id = "1", userId = "camper", sentBy = "camper", type = "RESERVED", message = "Booked", createdAt = "2026-06-01T09:30:00Z")
        assertEquals("RESERVED • 2026-06-01 • from camper to camper", logLabel(notice))
    }

    @Test fun shortCreatedAtDoesNotCrash() {
        val notice = Notification(id = "1", userId = "camper", sentBy = "owner", type = "ANNOUNCEMENT", message = "Hi", createdAt = "2026")
        assertEquals("ANNOUNCEMENT • 2026 • from owner to camper", logLabel(notice))
    }

    @Test fun dismissedNoticeGetsTheSameLabel() {
        val notice = Notification(id = "1", userId = "camper", sentBy = "owner", type = "CANCELLED", message = "Gone", createdAt = "2026-07-04T00:00:00Z", dismissed = true)
        assertEquals("CANCELLED • 2026-07-04 • from owner to camper", logLabel(notice))
    }
}
