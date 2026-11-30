package com.example.rl_v1.model

/**
 * Represent an image uploaded to Firebase Storage.
 * @param fullPath The full path to the image in Firebase Storage.
 * @param fileName The name of the image file.
 * @param folder The folder in which the image is stored.
 * @param downloadUrl The download URL for the image.
 * @param campsiteId The ID of the campsite associated with the image, if any.
 * @param userId The ID of the user associated with the image, if any.
 */
data class ModeratedImageItem(
    val fullPath: String,
    val fileName: String,
    val folder: AdminImageFolder,
    val downloadUrl: String,
    val campsiteId: String? = null,
    val userId: String? = null
)

enum class AdminImageFolder(val folderName: String, val label: String) {
    CAMPSITE_IMAGES("campsite_images", "Campsite Images"),
    PROFILE_PICTURES("profile_pictures", "Profile Pictures")
}