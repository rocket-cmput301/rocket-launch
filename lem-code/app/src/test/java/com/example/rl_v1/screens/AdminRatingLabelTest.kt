package com.example.rl_v1.screens

import com.example.rl_v1.model.Campsite
import com.example.rl_v1.model.Rating
import com.example.rl_v1.ui.theme.screens.admin.adminRatingLabel
import org.junit.Assert.assertEquals
import org.junit.Test

class AdminRatingLabelTest {

    private val hinton = Campsite(id = "camp1", name = "Hinton Pines")
    private val lake = Campsite(id = "camp2", name = "Lake View")

    // 1764374400000 milliseconds is 2025-11-29 at midnight (UTC)
    private val rating = Rating(id = "camp1_camper", campsiteId = "camp1", userId = "camper", stars = 2, createdAt = 1764374400000, review = "Rude owner")

    @Test fun labelShowsStarsDateCampsiteAndUser() {
        assertEquals("★★☆☆☆ • 2025-11-29 • Hinton Pines • by camper", adminRatingLabel(rating, listOf(hinton, lake)))
    }

    @Test fun findsTheRightCampsiteInTheList() {
        val lakeRating = rating.copy(id = "camp2_camper", campsiteId = "camp2")
        assertEquals("★★☆☆☆ • 2025-11-29 • Lake View • by camper", adminRatingLabel(lakeRating, listOf(hinton, lake)))
    }

    @Test fun missingCampsiteSaysUnknown() {
        assertEquals("★★☆☆☆ • 2025-11-29 • Unknown campsite • by camper", adminRatingLabel(rating, listOf(lake)))
    }

    @Test fun noCampsitesSaysUnknown() {
        assertEquals("★★☆☆☆ • 2025-11-29 • Unknown campsite • by camper", adminRatingLabel(rating, emptyList()))
    }

    @Test fun starsOnlyRatingGetsTheSameLabel() {
        val starsOnly = rating.copy(stars = 5, review = "")
        assertEquals("★★★★★ • 2025-11-29 • Hinton Pines • by camper", adminRatingLabel(starsOnly, listOf(hinton)))
    }
}
