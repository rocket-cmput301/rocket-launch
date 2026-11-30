package com.example.rl_v1.repository

import org.junit.Assert.assertEquals
import org.junit.Test

class NewAverageTest {

    @Test fun firstRatingIsTheAverage() {
        assertEquals(4.0, newAverage(0.0, 0, null, 4), 0.0001)
    }

    @Test fun secondRatingIsAveragedIn() {
        // 4 and 2 average to 3
        assertEquals(3.0, newAverage(4.0, 1, null, 2), 0.0001)
    }

    @Test fun newRatingWithManyRatings() {
        // three ratings averaging 4 (total 12), plus a 5, is 17 / 4
        assertEquals(4.25, newAverage(4.0, 3, null, 5), 0.0001)
    }

    @Test fun changedRatingReplacesTheOldStars() {
        // ratings 2 and 4 (average 3); the 2 becomes a 5, so 5 and 4 average 4.5
        assertEquals(4.5, newAverage(3.0, 2, 2, 5), 0.0001)
    }

    @Test fun changingTheOnlyRating() {
        assertEquals(1.0, newAverage(5.0, 1, 5, 1), 0.0001)
    }

    @Test fun ratingTheSameAgainKeepsTheAverage() {
        assertEquals(3.5, newAverage(3.5, 2, 4, 4), 0.0001)
    }

    @Test fun allFivesStayFive() {
        assertEquals(5.0, newAverage(5.0, 10, null, 5), 0.0001)
    }
}
