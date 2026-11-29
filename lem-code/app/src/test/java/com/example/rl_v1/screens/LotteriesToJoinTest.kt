package com.example.rl_v1.screens

import com.example.rl_v1.model.DateAvailability
import com.example.rl_v1.model.Lottery
import com.example.rl_v1.ui.theme.screens.owner.lotteriesToJoin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class LotteriesToJoinTest {

    private val today = LocalDate.of(2027, 5, 8)
    private val me = "me"

    private val open = Lottery(id = "open", ownerId = "other", ownerIds = listOf("other"), registrationPeriod = DateAvailability("05/01/2027", "05/20/2027"))
    private val endsToday = Lottery(id = "endsToday", ownerId = "other", ownerIds = listOf("other"), registrationPeriod = DateAvailability("05/01/2027", "05/08/2027"))
    private val ended = Lottery(id = "ended", ownerId = "other", ownerIds = listOf("other"), registrationPeriod = DateAvailability("04/01/2027", "05/07/2027"))
    private val full = Lottery(id = "full", ownerId = "other", ownerIds = listOf("other"), registrationPeriod = DateAvailability("05/01/2027", "05/20/2027"), status = "FULL")
    private val mine = Lottery(id = "mine", ownerId = me, ownerIds = listOf(me), registrationPeriod = DateAvailability("05/01/2027", "05/20/2027"))
    private val alreadyJoined = Lottery(id = "alreadyJoined", ownerId = "other", ownerIds = listOf("other", me), registrationPeriod = DateAvailability("05/01/2027", "05/20/2027"))
    private val oldMine = Lottery(id = "oldMine", ownerId = me, registrationPeriod = DateAvailability("05/01/2027", "05/20/2027"))

    @Test fun noLotteriesGivesEmptyList() {
        assertTrue(lotteriesToJoin(emptyList(), me, today).isEmpty())
    }

    @Test fun otherOwnersOpenLotteryIsIncluded() {
        assertEquals(listOf(open), lotteriesToJoin(listOf(open), me, today))
    }

    @Test fun registrationEndingTodayIsIncluded() {
        assertEquals(listOf(endsToday), lotteriesToJoin(listOf(endsToday), me, today))
    }

    @Test fun registrationEndedIsNotIncluded() {
        assertTrue(lotteriesToJoin(listOf(ended), me, today).isEmpty())
    }

    @Test fun lotteryThatIsNotOpenIsNotIncluded() {
        assertTrue(lotteriesToJoin(listOf(full), me, today).isEmpty())
    }

    @Test fun myOwnLotteryIsNotIncluded() {
        assertTrue(lotteriesToJoin(listOf(mine), me, today).isEmpty())
    }

    @Test fun lotteryIAlreadyJoinedIsNotIncluded() {
        assertTrue(lotteriesToJoin(listOf(alreadyJoined), me, today).isEmpty())
    }

    @Test fun myOldLotteryWithoutOwnerIdsIsNotIncluded() {
        assertTrue(lotteriesToJoin(listOf(oldMine), me, today).isEmpty())
    }

    @Test fun mixedListKeepsOnlyJoinable() {
        val all = listOf(open, endsToday, ended, full, mine, alreadyJoined, oldMine)
        assertEquals(listOf(open, endsToday), lotteriesToJoin(all, me, today))
    }
}
