package com.example.rl_v1.search

import com.example.rl_v1.model.Campsite
import com.example.rl_v1.model.Filters
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle
import java.util.Locale

/**
 * Returns the campsites whose name or location contains any word of [query].
 * Campsites matching more words come first; ties keep their original order.
 * A blank query returns the list unchanged.
 */
fun List<Campsite>.search(query: String): List<Campsite> {
    val words = query.lowercase()
        .split(Regex("[^\\p{L}\\p{N}]+"))
        .filter { it.isNotEmpty() }
        .distinct()

    if (words.isEmpty()) return this

    return map { it to it.matchCount(words) }
        .filter { (_, count) -> count > 0 }
        .sortedByDescending { (_, count) -> count }
        .map { (campsite, _) -> campsite }
}

private fun Campsite.matchCount(words: List<String>): Int {
    val haystack = "$name $location".lowercase()
    return words.count { it in haystack }
}

/**
 * Returns campsites matching the selected dates, guest count, and preferences.
 * No filters selected returns the list unchanged.
 *
 * Geographic filtering is applied separately in CampsiteViewModel.
 */
fun List<Campsite>.filterBy(filter: Filters): List<Campsite> {
    val filteredList = mutableListOf<Campsite>()

    for (site in this) {
        var notEnoughOccupancy = false
        var matchingPreferences = true
        var matchingDates = true

        val dates = filter.dates
        val hasDateFilter = dates != null &&
                (dates.startDate.isNotBlank() || dates.endDate.isNotBlank())

        if (hasDateFilter) {
            val requestedStart = parseAvailabilityDate(dates?.startDate)
            val requestedEnd = parseAvailabilityDate(dates?.endDate)

            val availableStart =
                parseAvailabilityDate(site.availability?.startDate)
            val availableEnd =
                parseAvailabilityDate(site.availability?.endDate)

            matchingDates = if (
                requestedStart == null ||
                requestedEnd == null ||
                availableStart == null ||
                availableEnd == null
            ) {
                false
            } else {
                !requestedEnd.isBefore(requestedStart) &&
                        !availableEnd.isBefore(availableStart) &&
                        !requestedStart.isBefore(availableStart) &&
                        !requestedEnd.isAfter(availableEnd)
            }
        }

        val numGuests = filter.numGuests
        if (numGuests != null && numGuests != 0) {
            notEnoughOccupancy = site.maxOccupancy < numGuests
        }

        val preferences = filter.preferences
        if (!preferences.isNullOrEmpty()) {
            matchingPreferences = site.geographicFeature.any {
                preferences.contains(it)
            }
        }

        if (notEnoughOccupancy || !matchingPreferences || !matchingDates) {
            continue
        } else {
            filteredList.add(site)
        }
    }

    return filteredList
}

private val availabilityDateFormatter =
    DateTimeFormatter.ofPattern("MM/dd/uuuu", Locale.US)
        .withResolverStyle(ResolverStyle.STRICT)

/** Returns null for missing, malformed, or impossible dates. */
private fun parseAvailabilityDate(value: String?): LocalDate? {
    if (value.isNullOrBlank()) return null

    return try {
        LocalDate.parse(value.trim(), availabilityDateFormatter)
    } catch (error: DateTimeParseException) {
        null
    }
}