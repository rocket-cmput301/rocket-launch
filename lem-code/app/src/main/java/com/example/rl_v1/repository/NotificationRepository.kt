package com.example.rl_v1.repository

import com.example.rl_v1.model.Notification
import kotlinx.coroutines.flow.Flow

/** Saves, lists and dismisses in-app notices. */
interface NotificationRepository {

    /** Saves a notice of [type] for [userId], caused by [sentBy]. */
    suspend fun send(userId: String, sentBy: String, type: String, message: String): Result<Unit>

    /** [userId]'s notices that aren't dismissed, newest first, updated live. */
    fun viewNotifications(userId: String): Flow<List<Notification>>

    /** Every notice [senderId] has sent, dismissed ones included, newest first, updated live (US 02.10.02). */
    fun viewSentNotifications(senderId: String): Flow<List<Notification>>

    /** Every notice anyone has sent, dismissed ones included, newest first, updated live (admin log). */
    fun viewAllNotifications(): Flow<List<Notification>>

    /** Hides a notice from its recipient's Inbox. The notice itself is kept. */
    suspend fun dismiss(notificationId: String): Result<Unit>
}
