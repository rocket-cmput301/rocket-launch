package com.example.rl_v1.model

/**
 * One message between a campsite owner and the entrant who reserved their campsite (US 02.06.01).
 *
 * @property id Unique id, assigned when the message is sent.
 * @property reservationId Id of the reservation the conversation is about.
 * @property senderId Id of the user who wrote the message.
 * @property participantIds The reservation's owner and entrant; only they can read the message.
 * @property text What the message says.
 * @property sentAt When it was sent, in milliseconds, so messages can be put in order.
 */
data class Message(
    val id: String = "",
    val reservationId: String = "",
    val senderId: String = "",
    val participantIds: List<String> = emptyList(),
    val text: String = "",
    val sentAt: Long = 0
)
