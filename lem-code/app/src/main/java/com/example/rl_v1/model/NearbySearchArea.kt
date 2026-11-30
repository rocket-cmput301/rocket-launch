package com.example.rl_v1.model

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** A distance search centred on a device-location fix. */
data class NearbySearchArea(
    val latitude: Double,
    val longitude: Double,
    val radiusKm: Double = 50.0
) {
    fun contains(campsite: Campsite): Boolean {
        val lat = campsite.latitude ?: return false
        val lng = campsite.longitude ?: return false

        if (!lat.isFinite() || !lng.isFinite()) return false
        if (lat !in -90.0..90.0 || lng !in -180.0..180.0) return false

        val latitudeDifference = Math.toRadians(lat - latitude)
        val longitudeDifference = Math.toRadians(lng - longitude)

        val a = (
                sin(latitudeDifference / 2) * sin(latitudeDifference / 2) +
                        cos(Math.toRadians(latitude)) *
                        cos(Math.toRadians(lat)) *
                        sin(longitudeDifference / 2) *
                        sin(longitudeDifference / 2)
                ).coerceIn(0.0, 1.0)

        val distanceKm = 6371.0 * 2 * atan2(sqrt(a), sqrt(1 - a))

        return distanceKm <= radiusKm
    }
}