package com.example.rl_v1.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReviewErrorTest {

    @Test fun goodReviewHasNoError() {
        assertNull(reviewError(4, "Quiet and clean, great trails"))
    }

    @Test fun noStarsPickedIsAnError() {
        assertEquals("Pick from 1 to 5 stars first", reviewError(0, "Nice spot"))
    }

    @Test fun moreThanFiveStarsIsAnError() {
        assertEquals("Pick from 1 to 5 stars first", reviewError(6, "Nice spot"))
    }

    @Test fun emptyReviewIsAnError() {
        assertEquals("Write a review first", reviewError(3, ""))
    }

    @Test fun onlySpacesIsAnError() {
        assertEquals("Write a review first", reviewError(3, "    "))
    }

    @Test fun exactly500CharactersIsFine() {
        assertNull(reviewError(5, "a".repeat(500)))
    }

    @Test fun over500CharactersIsAnError() {
        assertEquals("Reviews can be at most 500 characters", reviewError(5, "a".repeat(501)))
    }

    @Test fun oneAndFiveStarsAreFine() {
        assertNull(reviewError(1, "Too buggy"))
        assertNull(reviewError(5, "Perfect"))
    }
}
