package com.example.rl_v1.model

/**
 * One entrant's star rating for one campsite.
 *
 * @property id "<campsiteId>_<userId>", so each person has at most one rating per campsite.
 * @property campsiteId Id of the rated campsite.
 * @property userId Id of the entrant who rated it.
 * @property stars From 1 to 5.
 * @property createdAt When it was last rated, in milliseconds.
 * @property review The written review; "" if they only gave stars.
 */
data class Rating(
    val id: String = "",
    val campsiteId: String = "",
    val userId: String = "",
    val stars: Int = 0,
    val createdAt: Long = 0,
    val review: String = ""
)
