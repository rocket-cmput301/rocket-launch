package com.example.rl_v1.ui.theme.screens

import com.example.rl_v1.model.Campsite
import com.example.rl_v1.model.DateAvailability
import java.time.LocalDate
import java.time.format.DateTimeParseException

/** The text typed into the edit form. */
data class CampsiteForm(
    val name: String,
    val location: String,
    val maxOccupancy: String,
    val pricePerNight: String,
    val description: String,
    val amenities: String, // comma separated
    val latitude: String,
    val longitude: String,
    val rules: String,
    val cancellationPolicy: String,
    val availableFrom: String = "",
    val availableTo: String = ""
) {
    /** Returns [original] with the form's values applied, or why they're invalid. */
    fun applyTo(original: Campsite): Result<Campsite> {
        if (name.isBlank()) return Result.failure(IllegalArgumentException("Enter a campsite name"))
        if (location.isBlank()) return Result.failure(IllegalArgumentException("Enter a location"))
        val occupancy = maxOccupancy.trim().toIntOrNull()
            ?: return Result.failure(
                IllegalArgumentException("Maximum occupancy must be a whole number")
            )
        val price = pricePerNight.trim().toDoubleOrNull()
            ?: return Result.failure(IllegalArgumentException("Price must be a number"))
        val lat = optionalNumber(latitude, "Latitude").getOrElse { return Result.failure(it) }
        val lng = optionalNumber(longitude, "Longitude").getOrElse { return Result.failure(it) }
        if (!isBlankOrIsoDate(availableFrom)) {
            return Result.failure(IllegalArgumentException("Available from must look like 2027-05-01"))
        }
        if (!isBlankOrIsoDate(availableTo)) {
            return Result.failure(IllegalArgumentException("Available to must look like 2027-09-30"))
        }
        // Leave a campsite that never had availability without one when both dates stay blank.
        val availability =
            if (availableFrom.isBlank() && availableTo.isBlank() && original.availability == null) null
            else DateAvailability(startDate = availableFrom.trim(), endDate = availableTo.trim())

        return Result.success(
            original.copy(
                name = name.trim(),
                location = location.trim(),
                maxOccupancy = occupancy,
                pricePerNight = price,
                description = description.trim(),
                amenities = amenities.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                latitude = lat,
                longitude = lng,
                rules = rules.trim(),
                cancellationPolicy = cancellationPolicy.trim(),
                availability = availability
            )
        )
    }

    companion object {
        /** Fills the form with the current values of [c]. */
        fun from(c: Campsite) = CampsiteForm(
            name = c.name,
            location = c.location,
            maxOccupancy = c.maxOccupancy.toString(),
            pricePerNight = c.pricePerNight.toString(),
            description = c.description,
            amenities = c.amenities.joinToString(", "),
            latitude = c.latitude?.toString() ?: "",
            longitude = c.longitude?.toString() ?: "",
            rules = c.rules,
            cancellationPolicy = c.cancellationPolicy,
            availableFrom = c.availability?.startDate ?: "",
            availableTo = c.availability?.endDate ?: ""
        )
    }
}

private fun optionalNumber(text: String, label: String): Result<Double?> {
    if (text.isBlank()) return Result.success(null)
    val value = text.trim().toDoubleOrNull()
        ?: return Result.failure(IllegalArgumentException("$label must be a number"))
    return Result.success(value)
}

/** True when [text] is empty or a date such as "2027-05-01". */
internal fun isBlankOrIsoDate(text: String): Boolean {
    if (text.isBlank()) return true
    return try {
        LocalDate.parse(text.trim())
        true
    } catch (e: DateTimeParseException) {
        false
    }
}
