package com.example.rl_v1.repository

import com.example.rl_v1.model.DateAvailability
import com.example.rl_v1.model.Lottery
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class LotteriesToDrawTest {

    private val today = LocalDate.of(2027, 5, 8)

    private val endedYesterday = Lottery(id = "endedYesterday", registrationPeriod = DateAvailability("05/01/2027", "05/07/2027"))
    private val endedLastMonth = Lottery(id = "endedLastMonth", registrationPeriod = DateAvailability("04/01/2027", "04/10/2027"))
    private val endsToday = Lottery(id = "endsToday", registrationPeriod = DateAvailability("05/01/2027", "05/08/2027"))
    private val endsLater = Lottery(id = "endsLater", registrationPeriod = DateAvailability("05/01/2027", "05/20/2027"))
    private val alreadyDrawn = Lottery(id = "alreadyDrawn", registrationPeriod = DateAvailability("05/01/2027", "05/07/2027"), drawn = true)
    private val noEndDate = Lottery(id = "noEndDate", registrationPeriod = DateAvailability("", ""))

    @Test fun noLotteriesGivesEmptyList() {
        assertTrue(lotteriesToDraw(emptyList(), today).isEmpty())
    }

    @Test fun registrationEndedYesterdayIsDrawn() {
        assertEquals(listOf(endedYesterday), lotteriesToDraw(listOf(endedYesterday), today))
    }

    @Test fun registrationEndedLongAgoIsDrawn() {
        assertEquals(listOf(endedLastMonth), lotteriesToDraw(listOf(endedLastMonth), today))
    }

    @Test fun registrationEndingTodayIsNotDrawnYet() {
        assertTrue(lotteriesToDraw(listOf(endsToday), today).isEmpty())
    }

    @Test fun registrationStillOpenIsNotDrawn() {
        assertTrue(lotteriesToDraw(listOf(endsLater), today).isEmpty())
    }

    @Test fun alreadyDrawnIsNotDrawnAgain() {
        assertTrue(lotteriesToDraw(listOf(alreadyDrawn), today).isEmpty())
    }

    @Test fun missingEndDateIsSkipped() {
        assertTrue(lotteriesToDraw(listOf(noEndDate), today).isEmpty())
    }

    @Test fun mixedListKeepsOnlyReadyLotteries() {
        val all = listOf(endedYesterday, endsToday, endsLater, alreadyDrawn, noEndDate, endedLastMonth)
        assertEquals(listOf(endedYesterday, endedLastMonth), lotteriesToDraw(all, today))
    }
}
