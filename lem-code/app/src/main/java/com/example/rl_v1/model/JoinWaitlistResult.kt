package com.example.rl_v1.model

/**
 * Lottery status for moderation & restricting Users from joining, acts more as a display to carry the join status from FirestoreLotteryRepo -> CampsiteDetailsScreen
 *
 * Only used within FirestoreLotteryRepository, similar to that of Filters Data Class; mirrors Lottery 'status' attribute, but also factors technical issues: ALREADY_JOINED or NOT_FOUND
 *
 * @property SUCCESS The User has successfully joined the waitlist
 * @property ALREADY_JOINED The User is already in the Lottery Waitlist
 * @property FULL The Lottery Waitlist is full and cannot be joined
 * @property COMPLETED The Lottery winners have already been selected and is now in or complete the process of allowing winners to book/reserve
 * @property NOT_FOUND The Lottery doesn't exist (was deleted) or wasn't detected properly
 */

enum class JoinWaitlistResult {
    SUCCESS,
    ALREADY_JOINED,
    FULL,
    COMPLETED,
    NOT_FOUND
}