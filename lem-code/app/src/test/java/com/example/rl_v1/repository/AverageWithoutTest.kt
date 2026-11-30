package com.example.rl_v1.repository

import org.junit.Assert.assertEquals
import org.junit.Test

class AverageWithoutTest {

    @Test fun removingTheOnlyRatingGivesZero() {
        assertEquals(0.0, averageWithout(4.0, 1, 4), 0.0001)
    }

    @Test fun noRatingsGivesZero() {
        assertEquals(0.0, averageWithout(0.0, 0, 3), 0.0001)
    }

    @Test fun removingOneOfTwo() {
        // ratings 2 and 4 (average 3); removing the 2 leaves 4
        assertEquals(4.0, averageWithout(3.0, 2, 2), 0.0001)
    }

    @Test fun removingALowRatingRaisesTheAverage() {
        // ratings 5, 5, 5 and 1 (average 4); removing the 1 leaves 5
        assertEquals(5.0, averageWithout(4.0, 4, 1), 0.0001)
    }

    @Test fun removingAHighRatingLowersTheAverage() {
        // ratings 1, 2 and 5 (total 8); removing the 5 leaves 1 and 2, average 1.5
        assertEquals(1.5, averageWithout(8.0 / 3, 3, 5), 0.0001)
    }

    @Test fun removingAnAverageRatingKeepsTheAverage() {
        assertEquals(3.0, averageWithout(3.0, 5, 3), 0.0001)
    }

    @Test fun addingThenRemovingGivesTheOldAverage() {
        val added = newAverage(3.5, 4, null, 1)
        assertEquals(3.5, averageWithout(added, 5, 1), 0.0001)
    }
}
