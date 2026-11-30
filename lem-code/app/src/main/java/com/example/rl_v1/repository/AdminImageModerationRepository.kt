package com.example.rl_v1.repository

import com.example.rl_v1.model.AdminImageFolder
import com.example.rl_v1.model.ModeratedImageItem
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageReference
import kotlinx.coroutines.tasks.await

/**
 * Repository for browsing and moderating uploaded images in Firebase Storage
 * and conditionally clearing matching Firestore image references.
 * @param storage The Firebase Storage instance.
 * @param firestore The Firebase Firestore instance.
 */
class AdminImageModerationRepository(
    private val storage: FirebaseStorage = FirebaseStorage.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) : ImageRepository {

    /**
     * Scans `campsite_images` and `profile_pictures` on demand and resolves each item's
     * download URL once so UI filtering/search can run purely in memory.
     */
    override suspend fun loadAllImages(): Result<List<ModeratedImageItem>> = runCatching {
        val items = mutableListOf<ModeratedImageItem>()

        // 1. campsite_images: supports both campsite_images/{campsiteId}/{imageName}
        // and root-level campsite_images/{imageName}.
        val campsiteRoot = storage.reference.child(AdminImageFolder.CAMPSITE_IMAGES.folderName)
        val campsiteListing = campsiteRoot.listAll().await()

        campsiteListing.items.forEach { fileRef ->
            items += fileRef.toModeratedItem(
                folder = AdminImageFolder.CAMPSITE_IMAGES,
                campsiteId = null,
                userId = null
            )
        }
        campsiteListing.prefixes.forEach { campsiteFolderRef ->
            val campsiteId = campsiteFolderRef.name.takeIf { it.isNotBlank() }
            val subListing = campsiteFolderRef.listAll().await()
            subListing.items.forEach { fileRef ->
                items += fileRef.toModeratedItem(
                    folder = AdminImageFolder.CAMPSITE_IMAGES,
                    campsiteId = campsiteId,
                    userId = null
                )
            }
        }

        // 2. profile_pictures: profile_pictures/{userId}/{imageName}
        val profileRoot = storage.reference.child(AdminImageFolder.PROFILE_PICTURES.folderName)
        val profileListing = profileRoot.listAll().await()

        profileListing.items.forEach { fileRef ->
            items += fileRef.toModeratedItem(
                folder = AdminImageFolder.PROFILE_PICTURES,
                campsiteId = null,
                userId = null
            )
        }
        profileListing.prefixes.forEach { userFolderRef ->
            val userId = userFolderRef.name.takeIf { it.isNotBlank() }
            val subListing = userFolderRef.listAll().await()
            subListing.items.forEach { fileRef ->
                items += fileRef.toModeratedItem(
                    folder = AdminImageFolder.PROFILE_PICTURES,
                    campsiteId = null,
                    userId = userId
                )
            }
        }

        items.sortedBy { it.fullPath }
    }

    /**
     * Deletes the image file from Firebase Storage and clears `imageUrl` or `photoUrl`
     * in Firestore ONLY if the current field value matches the removed image.
     */
    override suspend fun removeImage(item: ModeratedImageItem): Result<Unit> = runCatching {
        val targetRef = storage.reference.child(item.fullPath)
        targetRef.delete().await()

        when (item.folder) {
            AdminImageFolder.CAMPSITE_IMAGES -> {
                clearMatchingCampsiteImageUrl(item)
            }
            AdminImageFolder.PROFILE_PICTURES -> {
                clearMatchingProfilePhotoUrl(item)
            }
        }
    }

    private suspend fun clearMatchingCampsiteImageUrl(item: ModeratedImageItem) {
        val targetCampsiteId = item.campsiteId
        if (!targetCampsiteId.isNullOrBlank()) {
            val docRef = firestore.collection("campsites").document(targetCampsiteId)
            val snapshot = docRef.get().await()
            if (snapshot.exists()) {
                val currentUrl = snapshot.getString("imageUrl")
                if (currentUrl != null && currentUrl == item.downloadUrl) {
                    docRef.update("imageUrl", null).await()
                }
            }
            return
        }

        // Fallback for root-level campsite_images/{imageName} files:
        // only clear a campsite whose stored imageUrl matches this exact downloadUrl.
        val matchingDocs = firestore.collection("campsites")
            .whereEqualTo("imageUrl", item.downloadUrl)
            .get()
            .await()

        for (doc in matchingDocs.documents) {
            doc.reference.update("imageUrl", null).await()
        }
    }

    private suspend fun clearMatchingProfilePhotoUrl(item: ModeratedImageItem) {
        val targetUserId = item.userId
        if (!targetUserId.isNullOrBlank()) {
            val docRef = firestore.collection("users").document(targetUserId)
            val snapshot = docRef.get().await()
            if (snapshot.exists()) {
                val currentPhotoUrl = snapshot.getString("photoUrl")
                if (currentPhotoUrl != null && currentPhotoUrl == item.downloadUrl) {
                    docRef.update("photoUrl", null).await()
                }
            }
            return
        }

        val matchingUsers = firestore.collection("users")
            .whereEqualTo("photoUrl", item.downloadUrl)
            .get()
            .await()

        for (doc in matchingUsers.documents) {
            doc.reference.update("photoUrl", null).await()
        }
    }

    private suspend fun StorageReference.toModeratedItem(
        folder: AdminImageFolder,
        campsiteId: String?,
        userId: String?
    ): ModeratedImageItem {
        val url = downloadUrl.await().toString()
        return ModeratedImageItem(
            fullPath = path,
            fileName = name,
            folder = folder,
            downloadUrl = url,
            campsiteId = campsiteId,
            userId = userId
        )
    }
}