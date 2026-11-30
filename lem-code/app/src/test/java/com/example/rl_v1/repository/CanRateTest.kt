package com.example.rl_v1.repository

import com.example.rl_v1.model.Reservation
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CanRateTest {

    private val today = "2026-11-30"

    private val stayed = Reservation(
        id = "r1", campsiteId = "camp1", ownerId = "owner", entrantId = "camper",
        checkInDate = "2026-11-20", checkOutDate = "2026-11-22", numberOfGuests = 2, totalPrice = 100.0
    )

    @Test fun noReservationsCannotRate() {
        assertFalse(canRate("camp1", "camper", emptyList(), today))
    }

    @Test fun pastStayCanRate() {
        assertTrue(canRate("camp1", "camper", listOf(stayed), today))
    }

    @Test fun checkInTodayCanRate() {
        val checkInToday = stayed.copy(checkInDate = today, checkOutDate = "2026-12-02")
        assertTrue(canRate("camp1", "camper", listOf(checkInToday), today))
    }

    @Test fun futureStayCannotRate() {
        val future = stayed.copy(checkInDate = "2026-12-10", checkOutDate = "2026-12-12")
        assertFalse(canRate("camp1", "camper", listOf(future), today))
    }

    @Test fun cancelledStayCannotRate() {
        assertFalse(canRate("camp1", "camper", listOf(stayed.copy(status = "cancelled")), today))
    }

    @Test fun rejectedStayCannotRate() {
        assertFalse(canRate("camp1", "camper", listOf(stayed.copy(status = "rejected")), today))
    }

    @Test fun stayAtAnotherCampsiteCannotRate() {
        assertFalse(canRate("camp2", "camper", listOf(stayed), today))
    }

    @Test fun someoneElsesStayCannotRate() {
        assertFalse(canRate("camp1", "otherCamper", listOf(stayed), today))
    }

    @Test fun oneGoodStayAmongOthersCanRate() {
        val cancelled = stayed.copy(id = "r2", status = "cancelled")
        val future = stayed.copy(id = "r3", checkInDate = "2027-01-05", checkOutDate = "2027-01-07")
        assertTrue(canRate("camp1", "camper", listOf(cancelled, future, stayed), today))
    }
}
