package com.example.rl_v1.model

/**
 * A saved in-app notice. Notices are never deleted, so they also serve as the notification log;
 * dismissing one only hides it from the recipient's Inbox.
 *
 * @property id Firestore document id, assigned when the notice is saved.
 * @property userId Id of the user who receives the notice.
 * @property sentBy Id of the user whose action caused it (the owner for draws and rejections, the entrant for bookings and cancellations).
 * @property type What happened: "SELECTED", "NOT SELECTED", "RESERVED", "CANCELLED", "REJECTED", or "ANNOUNCEMENT" (an owner's message to their waitlist, US 02.10.01). Shown as the card label.
 * @property message Details for the recipient, such as the campsite and confirmation number.
 * @property createdAt When it was sent, as an ISO instant such as "2026-11-29T15:04:11Z".
 * @property dismissed True once the recipient dismisses it from their Inbox.
 */
data class Notification(
    val id: String = "",
    val userId: String = "",
    val sentBy: String = "",
    val type: String = "",
    val message: String = "",
    val createdAt: String = "",
    val dismissed: Boolean = false
)
