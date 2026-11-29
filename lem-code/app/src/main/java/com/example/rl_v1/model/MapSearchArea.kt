package com.example.rl_v1.model

/** Geographic boundaries selected by "Search this area". */
data class MapSearchArea(
    val south: Double,
    val north: Double,
    val west: Double,
    val east: Double
) {
    fun contains(campsite: Campsite): Boolean {
        val latitude = campsite.latitude ?: return false
        val longitude = campsite.longitude ?: return false

        if (!latitude.isFinite() || !longitude.isFinite()) return false
        if (latitude !in -90.0..90.0) return false
        if (longitude !in -180.0..180.0) return false
        if (latitude !in south..north) return false

        // Also supports a map area crossing the international date line.
        return if (west <= east) {
            longitude in west..east
        } else {
            longitude >= west || longitude <= east
        }
    }
}