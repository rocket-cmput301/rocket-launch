package com.example.rl_v1.repository

import com.example.rl_v1.model.Message
import com.example.rl_v1.model.Reservation
import kotlinx.coroutines.flow.Flow

/** Reads and writes messages between an owner and the entrant who reserved their campsite. */
interface MessageRepository {

    /** Sends [text] from [senderId] about [reservation]. Fails if the text is empty or the sender isn't part of the reservation. */
    suspend fun sendMessage(reservation: Reservation, senderId: String, text: String): Result<Message>

    /** The messages about [reservationId] that [userId] can read, oldest first, updated live. */
    fun observeMessages(reservationId: String, userId: String): Flow<List<Message>>

    /** Every message in the app, newest first, updated live (admin log). */
    fun observeAllMessages(): Flow<List<Message>>
}
