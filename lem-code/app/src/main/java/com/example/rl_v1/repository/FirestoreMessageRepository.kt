package com.example.rl_v1.repository

import com.example.rl_v1.model.Message
import com.example.rl_v1.model.Reservation
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Checks whether [senderId] can send [text] about [reservation].
 * Returns the error message to show, or null if the message can be sent.
 */
fun messageError(reservation: Reservation, senderId: String, text: String): String? {
    if (senderId != reservation.ownerId && senderId != reservation.entrantId) {
        return "You can only message about your own reservations"
    }
    if (text.isBlank()) {
        return "Write a message first"
    }
    if (text.length > 1000) {
        return "Messages can be at most 1000 characters"
    }
    return null
}

/** Saves and observes messages in the Firestore "messages" collection. */
class FirestoreMessageRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) : MessageRepository {

    private val messages = firestore.collection("messages")

    override suspend fun sendMessage(reservation: Reservation, senderId: String, text: String): Result<Message> = try {
        val problem = messageError(reservation, senderId, text)
        if (problem != null) {
            throw IllegalArgumentException(problem)     // caught below and returned as a failure
        }

        val document = messages.document()
        val message = Message(
            id = document.id,
            reservationId = reservation.id,
            senderId = senderId,
            participantIds = listOf(reservation.ownerId, reservation.entrantId),
            text = text.trim(),
            sentAt = System.currentTimeMillis()
        )
        document.set(message).await()
        Result.success(message)
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        Result.failure(error)
    }

    override fun observeMessages(reservationId: String, userId: String): Flow<List<Message>> = callbackFlow {
        // Firestore only lets you read messages you're part of, so the query has to ask for that too
        val query = messages
            .whereEqualTo("reservationId", reservationId)
            .whereArrayContains("participantIds", userId)

        val listener = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
            } else if (snapshot != null) {
                val list = snapshot.documents
                    .mapNotNull { document ->
                        document.toObject(Message::class.java)?.copy(id = document.id)
                    }
                    .sortedBy { it.sentAt }
                trySend(list)
            }
        }
        awaitClose { listener.remove() }
    }

    override fun observeAllMessages(): Flow<List<Message>> = callbackFlow {
        // no filter, so the admin sees every message
        val listener = messages.addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
            } else if (snapshot != null) {
                val list = snapshot.documents
                    .mapNotNull { document ->
                        document.toObject(Message::class.java)?.copy(id = document.id)
                    }
                    .sortedByDescending { it.sentAt }
                trySend(list)
            }
        }
        awaitClose { listener.remove() }
    }
}
