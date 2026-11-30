package com.example.rl_v1.model

/**
 * Campsite status for moderation (assuming campsite owner is active)
 * @property ACTIVE means campsite is visible to entrants
 * @property REMOVED means campsite is not visible to entrants
 * If an owner profile is deleted or removed, their campsites are hidden
 * but their statuses are preserved
 */
enum class CampsiteStatus {
    ACTIVE,
    REMOVED
}