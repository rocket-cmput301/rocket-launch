package com.example.rl_v1.repository

import com.example.rl_v1.model.Rating
import kotlinx.coroutines.flow.Flow

/** Saves entrants' star ratings and reviews for campsites. */
interface RatingRepository {

    /**
     * Saves [userId]'s rating of [stars] (1 to 5) for [campsiteId], and updates the campsite's
     * average and count. Rating the same campsite again replaces the old rating.
     * [review] is the written review; null keeps the one they already wrote.
     */
    suspend fun rateCampsite(campsiteId: String, userId: String, stars: Int, review: String?): Result<Unit>

    /** Every rating for [campsiteId], newest first, updated live. */
    fun observeRatings(campsiteId: String): Flow<List<Rating>>

    /** Every rating for every campsite, newest first, updated live (admin). */
    fun observeAllRatings(): Flow<List<Rating>>

    /** Deletes [rating] and takes its stars out of the campsite's average and count (admin). */
    suspend fun removeRating(rating: Rating): Result<Unit>
}
