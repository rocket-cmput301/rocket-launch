package com.example.rl_v1.screens

import com.example.rl_v1.model.Rating
import com.example.rl_v1.ui.theme.screens.explore.reviewLabel
import com.example.rl_v1.ui.theme.screens.explore.writtenReviews
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReviewsTest {

    // 1764374400000 milliseconds is 2025-11-29 at midnight (UTC)
    private val written = Rating(id = "camp1_a", campsiteId = "camp1", userId = "a", stars = 4, createdAt = 1764374400000, review = "Great trails")
    private val starsOnly = Rating(id = "camp1_b", campsiteId = "camp1", userId = "b", stars = 2, createdAt = 1764374400000, review = "")
    private val spacesOnly = Rating(id = "camp1_c", campsiteId = "camp1", userId = "c", stars = 3, createdAt = 1764374400000, review = "   ")
    private val another = Rating(id = "camp1_d", campsiteId = "camp1", userId = "d", stars = 5, createdAt = 1764374400000, review = "Loved it")

    @Test fun noRatingsGivesNoReviews() {
        assertTrue(writtenReviews(emptyList()).isEmpty())
    }

    @Test fun writtenReviewIsKept() {
        assertEquals(listOf(written), writtenReviews(listOf(written)))
    }

    @Test fun starsOnlyRatingIsLeftOut() {
        assertTrue(writtenReviews(listOf(starsOnly)).isEmpty())
    }

    @Test fun reviewOfOnlySpacesIsLeftOut() {
        assertTrue(writtenReviews(listOf(spacesOnly)).isEmpty())
    }

    @Test fun mixedListKeepsWrittenReviewsInOrder() {
        assertEquals(listOf(another, written), writtenReviews(listOf(another, starsOnly, written, spacesOnly)))
    }

    @Test fun labelShowsStarsAndDate() {
        assertEquals("★★★★☆ • 2025-11-29", reviewLabel(written))
    }

    @Test fun labelForOneStar() {
        assertEquals("★☆☆☆☆ • 2025-11-29", reviewLabel(written.copy(stars = 1)))
    }

    @Test fun labelForFiveStars() {
        assertEquals("★★★★★ • 2025-11-29", reviewLabel(another))
    }
}
