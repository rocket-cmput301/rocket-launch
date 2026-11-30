package com.example.rl_v1.model

import com.example.rl_v1.storage.CampsiteImagePaths
import com.example.rl_v1.storage.ProfilePicturePaths

/**
 * Represent an image uploaded to Firebase Storage.
 * @param fullPath The full path to the image in Firebase Storage.
 * @param fileName The name of the image file.
 * @param folder The folder in which the image is stored.
 * @param downloadUrl The download URL for the image.
 * @param campsiteId The ID of the campsite whose imageUrl is this image, if any. Found by matching
 * download URLs, since ImageUploader names campsite folders after the uploader, not the campsite.
 * @param userId The ID of the user associated with the image, if any.
 * @param uploaderUid For campsite images, the Firebase Auth uid of whoever uploaded it
 * (ImageUploader saves them in `campsite_images/{uid}/`), if any.
 */
data class ModeratedImageItem(
    val fullPath: String,
    val fileName: String,
    val folder: AdminImageFolder,
    val downloadUrl: String,
    val campsiteId: String? = null,
    val userId: String? = null,
    val uploaderUid: String? = null
)

/** The two Storage folders the admin can browse. The names come from ImageUploader.kt, so they always match where images are uploaded. */
enum class AdminImageFolder(val folderName: String, val label: String) {
    CAMPSITE_IMAGES(CampsiteImagePaths.CAMPSITE_IMAGES_DIR, "Campsite Images"),
    PROFILE_PICTURES(ProfilePicturePaths.PROFILE_PICTURES_DIR, "Profile Pictures")
}