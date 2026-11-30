package com.example.rl_v1.repository

import com.example.rl_v1.model.ModeratedImageItem

/**
 * Abstraction for browsing and moderating uploaded images in Firebase Storage
 * and conditionally clearing matching Firestore image references.
 */
interface ImageRepository {

    /**
     * Fetches uploaded image metadata and download URLs across `campsite_images`
     * and `profile_pictures` on demand.
     */
    suspend fun loadAllImages(): Result<List<ModeratedImageItem>>

    /**
     * Deletes [item] from Firebase Storage and clears `imageUrl` or `photoUrl`
     * in Firestore only if the current stored value matches [item].
     */
    suspend fun removeImage(item: ModeratedImageItem): Result<Unit>
}