package com.example.rl_v1.repository

import com.example.rl_v1.model.Rating
import com.example.rl_v1.model.Reservation
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * The campsite's new average after a rating of [stars].
 * [oldStars] is the person's earlier rating, or null if this is their first one.
 */
fun newAverage(oldAverage: Double, oldCount: Int, oldStars: Int?, stars: Int): Double {
    var total = oldAverage * oldCount
    var count = oldCount
    if (oldStars == null) {
        count = count + 1           // a new rating adds one more
    } else {
        total = total - oldStars    // a changed rating takes the old stars out first
    }
    total = total + stars
    return total / count
}

/**
 * The campsite's average after a rating of [stars] is removed. 0 if it was the last rating.
 */
fun averageWithout(oldAverage: Double, oldCount: Int, stars: Int): Double {
    if (oldCount <= 1) {
        return 0.0
    }
    val total = oldAverage * oldCount - stars
    return total / (oldCount - 1)
}

/**
 * Checks a review before posting it. Returns the error message to show, or null if it can be posted.
 */
fun reviewError(stars: Int, review: String): String? {
    if (stars < 1 || stars > 5) {
        return "Pick from 1 to 5 stars first"
    }
    if (review.isBlank()) {
        return "Write a review first"
    }
    if (review.length > 500) {
        return "Reviews can be at most 500 characters"
    }
    return null
}

/**
 * True if [userId] has stayed at [campsiteId]: they have a reservation there that wasn't
 * cancelled or rejected, and its check-in date is today or earlier.
 * Dates are ISO ("2026-11-29"), so comparing them as text puts them in date order.
 */
fun canRate(campsiteId: String, userId: String, reservations: List<Reservation>, today: String): Boolean {
    for (reservation in reservations) {
        if (reservation.campsiteId == campsiteId
            && reservation.entrantId == userId
            && reservation.status == "confirmed"
            && reservation.checkInDate <= today
        ) {
            return true
        }
    }
    return false
}

/** Saves ratings in the Firestore "ratings" collection and keeps each campsite's average up to date. */
class FirestoreRatingRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) : RatingRepository {

    override suspend fun rateCampsite(campsiteId: String, userId: String, stars: Int, review: String?): Result<Unit> = try {
        if (stars < 1 || stars > 5) {
            throw IllegalArgumentException("Pick from 1 to 5 stars")     // caught below and returned as a failure
        }
        if (review != null) {
            val problem = reviewError(stars, review)
            if (problem != null) {
                throw IllegalArgumentException(problem)
            }
        }

        val ratingId = campsiteId + "_" + userId
        val ratingRef = firestore.collection("ratings").document(ratingId)
        val campsiteRef = firestore.collection("campsites").document(campsiteId)

        // A transaction, so the rating and the campsite's average are saved together
        firestore.runTransaction { transaction ->
            val campsite = transaction.get(campsiteRef)
            val oldRating = transaction.get(ratingRef)

            val oldAverage = campsite.getDouble("rating") ?: 0.0
            val oldCount = (campsite.getLong("ratingCount") ?: 0).toInt()
            var oldStars: Int? = null
            var oldReview = ""
            if (oldRating.exists()) {
                oldStars = (oldRating.getLong("stars") ?: 0).toInt()
                oldReview = oldRating.getString("review") ?: ""
            }

            // only tapping stars (no review given) keeps the review they wrote before
            var text = oldReview
            if (review != null) {
                text = review.trim()
            }

            var newCount = oldCount
            if (oldStars == null) {
                newCount = oldCount + 1
            }

            val rating = Rating(ratingId, campsiteId, userId, stars, System.currentTimeMillis(), text)
            transaction.set(ratingRef, rating)
            transaction.update(campsiteRef, mapOf(
                "rating" to newAverage(oldAverage, oldCount, oldStars, stars),
                "ratingCount" to newCount
            ))
            null
        }.await()
        Result.success(Unit)
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        Result.failure(error)
    }

    override fun observeRatings(campsiteId: String): Flow<List<Rating>> = callbackFlow {
        // sorted here rather than in the query, so Firestore needs no composite index
        val listener = firestore.collection("ratings")
            .whereEqualTo("campsiteId", campsiteId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                } else if (snapshot != null) {
                    val list = snapshot.documents
                        .mapNotNull { it.toObject(Rating::class.java) }
                        .sortedByDescending { it.createdAt }
                    trySend(list)
                }
            }
        awaitClose { listener.remove() }
    }

    override fun observeAllRatings(): Flow<List<Rating>> = callbackFlow {
        // same as observeRatings, but with no filter, so the admin sees every rating
        val listener = firestore.collection("ratings")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                } else if (snapshot != null) {
                    val list = snapshot.documents
                        .mapNotNull { it.toObject(Rating::class.java) }
                        .sortedByDescending { it.createdAt }
                    trySend(list)
                }
            }
        awaitClose { listener.remove() }
    }

    override suspend fun removeRating(rating: Rating): Result<Unit> = try {
        val ratingRef = firestore.collection("ratings").document(rating.id)
        val campsiteRef = firestore.collection("campsites").document(rating.campsiteId)

        // A transaction, so the rating is deleted and the campsite's average fixed together
        firestore.runTransaction { transaction ->
            val campsite = transaction.get(campsiteRef)
            val oldRating = transaction.get(ratingRef)

            if (oldRating.exists()) {
                val stars = (oldRating.getLong("stars") ?: 0).toInt()
                transaction.delete(ratingRef)

                // the campsite might be gone; then there's no average to fix
                if (campsite.exists()) {
                    val oldAverage = campsite.getDouble("rating") ?: 0.0
                    val oldCount = (campsite.getLong("ratingCount") ?: 0).toInt()
                    var newCount = oldCount - 1
                    if (newCount < 0) {
                        newCount = 0
                    }
                    transaction.update(campsiteRef, mapOf(
                        "rating" to averageWithout(oldAverage, oldCount, stars),
                        "ratingCount" to newCount
                    ))
                }
            }
            null
        }.await()
        Result.success(Unit)
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        Result.failure(error)
    }
}
