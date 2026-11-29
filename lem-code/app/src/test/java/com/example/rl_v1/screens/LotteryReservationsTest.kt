package com.example.rl_v1.screens

import com.example.rl_v1.model.DateAvailability
import com.example.rl_v1.model.Lottery
import com.example.rl_v1.model.Reservation
import com.example.rl_v1.ui.theme.screens.owner.lotteryReservations
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class LotteryReservationsTest {

    private val today = LocalDate.of(2027, 5, 8)

    // booking period is May 10 to May 20, for campsites "a" and "b"
    private val lottery = Lottery(id = "lot", campsiteIds = listOf("a", "b"), bookingPeriod = DateAvailability("05/10/2027", "05/20/2027"))

    private val onA = Reservation(id = "onA", campsiteId = "a", checkInDate = "2027-05-12", checkOutDate = "2027-05-14")
    private val onB = Reservation(id = "onB", campsiteId = "b", checkInDate = "2027-05-11", checkOutDate = "2027-05-13")
    private val firstDay = Reservation(id = "firstDay", campsiteId = "a", checkInDate = "2027-05-10", checkOutDate = "2027-05-11")
    private val lastDay = Reservation(id = "lastDay", campsiteId = "a", checkInDate = "2027-05-20", checkOutDate = "2027-05-21")
    private val otherCampsite = Reservation(id = "otherCampsite", campsiteId = "c", checkInDate = "2027-05-12", checkOutDate = "2027-05-14")
    private val beforeBooking = Reservation(id = "beforeBooking", campsiteId = "a", checkInDate = "2027-05-09", checkOutDate = "2027-05-10")
    private val afterBooking = Reservation(id = "afterBooking", campsiteId = "a", checkInDate = "2027-05-21", checkOutDate = "2027-05-22")
    private val cancelled = onA.copy(id = "cancelled", status = "cancelled")
    private val rejected = onA.copy(id = "rejected", status = "rejected")

    @Test fun noReservationsGivesEmptyList() {
        assertTrue(lotteryReservations(lottery, emptyList(), today).isEmpty())
    }

    @Test fun reservationOnLotteryCampsiteIsIncluded() {
        assertEquals(listOf(onA), lotteryReservations(lottery, listOf(onA), today))
    }

    @Test fun firstAndLastBookingDaysAreIncluded() {
        assertEquals(listOf(firstDay, lastDay), lotteryReservations(lottery, listOf(firstDay, lastDay), today))
    }

    @Test fun otherCampsiteIsNotIncluded() {
        assertTrue(lotteryReservations(lottery, listOf(otherCampsite), today).isEmpty())
    }

    @Test fun checkInOutsideBookingPeriodIsNotIncluded() {
        assertTrue(lotteryReservations(lottery, listOf(beforeBooking, afterBooking), today).isEmpty())
    }

    @Test fun cancelledAndRejectedAreNotIncluded() {
        assertTrue(lotteryReservations(lottery, listOf(cancelled, rejected), today).isEmpty())
    }

    @Test fun pastStayIsNotIncluded() {
        val later = LocalDate.of(2027, 5, 15)     // onA checked out on May 14
        assertTrue(lotteryReservations(lottery, listOf(onA), later).isEmpty())
    }

    @Test fun lotteryWithoutBookingPeriodGivesEmptyList() {
        val noDates = lottery.copy(bookingPeriod = DateAvailability("", ""))
        assertTrue(lotteryReservations(noDates, listOf(onA), today).isEmpty())
    }

    @Test fun earliestCheckInComesFirst() {
        assertEquals(listOf(onB, onA), lotteryReservations(lottery, listOf(onA, onB), today))
    }

    @Test fun mixedListKeepsOnlyThisLotterysUpcomingStays() {
        val all = listOf(onA, otherCampsite, cancelled, onB, beforeBooking, rejected, afterBooking)
        assertEquals(listOf(onB, onA), lotteryReservations(lottery, all, today))
    }
}
