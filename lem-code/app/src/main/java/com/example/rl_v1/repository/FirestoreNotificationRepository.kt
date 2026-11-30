package com.example.rl_v1.repository

import com.example.rl_v1.model.Notification
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.time.Instant

/** The fields every saved notice has. The lottery draw uses this too, so notices always look the same. */
fun noticeData(userId: String, sentBy: String, type: String, message: String): Map<String, Any> = mapOf(
    "userId" to userId,
    "sentBy" to sentBy,
    "type" to type,
    "message" to message,
    "createdAt" to Instant.now().toString(),
    "dismissed" to false
)

/** Saves and observes in-app notices in the Firestore `notifications` collection. */
class FirestoreNotificationRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) : NotificationRepository {

    private val notifications = firestore.collection("notifications")

    override suspend fun send(userId: String, sentBy: String, type: String, message: String): Result<Unit> = try {
        notifications.add(noticeData(userId, sentBy, type, message)).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override fun viewNotifications(userId: String): Flow<List<Notification>> = callbackFlow {
        // Filtered and sorted here rather than in the query, so Firestore needs no composite index.
        val listener = notifications.whereEqualTo("userId", userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                } else if (snapshot != null) {
                    try {
                        val list = snapshot.documents
                            .mapNotNull { it.toObject(Notification::class.java)?.copy(id = it.id) }
                            .filter { !it.dismissed }
                            .sortedByDescending { it.createdAt }
                        trySend(list)
                    } catch (error: Exception) {
                        close(error)
                    }
                }
            }
        awaitClose { listener.remove() }
    }

    override fun viewSentNotifications(senderId: String): Flow<List<Notification>> = callbackFlow {
        // Same as viewNotifications, but looks up by sender, and keeps dismissed notices
        // because this is the sender's own log of what they sent.
        val listener = notifications.whereEqualTo("sentBy", senderId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                } else if (snapshot != null) {
                    try {
                        val list = snapshot.documents
                            .mapNotNull { it.toObject(Notification::class.java)?.copy(id = it.id) }
                            .sortedByDescending { it.createdAt }
                        trySend(list)
                    } catch (error: Exception) {
                        close(error)
                    }
                }
            }
        awaitClose { listener.remove() }
    }

    override fun viewAllNotifications(): Flow<List<Notification>> = callbackFlow {
        // Same as viewSentNotifications, but with no filter, so the admin sees every notice.
        val listener = notifications
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                } else if (snapshot != null) {
                    try {
                        val list = snapshot.documents
                            .mapNotNull { it.toObject(Notification::class.java)?.copy(id = it.id) }
                            .sortedByDescending { it.createdAt }
                        trySend(list)
                    } catch (error: Exception) {
                        close(error)
                    }
                }
            }
        awaitClose { listener.remove() }
    }

    override suspend fun dismiss(notificationId: String): Result<Unit> = try {
        notifications.document(notificationId).update("dismissed", true).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
