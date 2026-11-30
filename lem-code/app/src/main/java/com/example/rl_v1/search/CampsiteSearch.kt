package com.example.rl_v1.search

import com.example.rl_v1.model.Campsite
import com.example.rl_v1.model.Filters
import java.time.LocalDate
import java.time.format.DateTimeFormatter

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
 *  Returns the campsites that have not been filtered out by a User's selected filters.
 *  No filters selected returns the list unchanged
 *
 *  note: distance and date functionality not implemented yet
 */
fun List<Campsite>.filterBy(filter: Filters): List<Campsite>{
    val filteredList = mutableListOf<Campsite>()
    for (site in this){     //probably not the most efficient for many sites
        var notEnoughOccupancy = false
        var matchingPreferences = true
        var matchingDates = true

        //if distance >=  deviceLocation - site.location -> then add (distance > filter.distanceFilter)

        val dates = filter.dates
        if (dates != null && dates.startDate.isNotBlank() && dates.endDate.isNotBlank()){
            val availability = site.availability
            if (availability != null && availability.startDate.isNotBlank() && availability.endDate.isNotBlank()){  //empty availability check
                val formatter = DateTimeFormatter.ofPattern("MM/dd/yyyy")
                val availableStart = LocalDate.parse(site.availability.startDate, formatter)
                val availableEnd = LocalDate.parse(site.availability.endDate, formatter)
                val requestedStart = LocalDate.parse(filter.dates.startDate, formatter)
                val requestedEnd = LocalDate.parse(filter.dates.endDate, formatter)
                matchingDates = (availableStart <= requestedStart) && (availableEnd >= requestedEnd)
            }
        }

        val numGuests = filter.numGuests
        if (numGuests != null && numGuests != 0){     //default value
            notEnoughOccupancy = site.maxOccupancy < numGuests
        }

        val preferences = filter.preferences
        if (!preferences.isNullOrEmpty()){     //default value
            matchingPreferences = site.geographicFeature.any { preferences.contains(it) }
        }

        if (notEnoughOccupancy || !matchingPreferences || !matchingDates) {   //don't add site
            continue
        } else {
            filteredList.add(site)
        }
    }
    return filteredList
}