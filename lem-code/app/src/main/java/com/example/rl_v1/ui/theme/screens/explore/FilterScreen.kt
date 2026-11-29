/**
 * Contains Composable functions for selecting campsite filters.
 */
package com.example.rl_v1.ui.theme.screens.explore

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rl_v1.model.DateAvailability
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/**
 * Displays the filter screen and returns selections through confirmFilters.
 */
@Composable
fun MakeFilterScreen(
    initialDistance: Int = 10,
    initialDates: DateAvailability? = null,
    initialGuests: Int = 0,
    initialPreferences: List<String> = emptyList(),
    confirmFilters: (Int, DateAvailability, Int, ArrayList<String>, Boolean) -> Unit
) {
    val formatter = remember {
        DateTimeFormatter.ofPattern("MM/dd/yyyy", Locale.US)
    }

    var selectedDistance by remember(initialDistance) {
        mutableIntStateOf(initialDistance)
    }

    var selectedDates by remember(initialDates) {
        mutableStateOf(initialDates ?: DateAvailability())
    }

    var numGuests by remember(initialGuests) {
        mutableIntStateOf(initialGuests.coerceAtLeast(0))
    }

    val preferences = listOf("Forest", "Hiking", "Lake")

    val selectedPreferences = remember(initialPreferences) {
        mutableStateListOf(
            *preferences.map { it in initialPreferences }.toTypedArray()
        )
    }

    val daysBooked = remember(selectedDates) {
        try {
            val start = LocalDate.parse(selectedDates.startDate, formatter)
            val end = LocalDate.parse(selectedDates.endDate, formatter)

            if (end.isBefore(start)) {
                0L
            } else {
                ChronoUnit.DAYS.between(start, end) + 1
            }
        } catch (error: java.time.format.DateTimeParseException) {
            0L
        }
    }

    val selectedChoiceColor = Color(18, 92, 70)
    val choiceColor = Color(231, 238, 229)

    val activeFilterBooleans = remember {
        mutableStateListOf(false, false, false)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = "Filter Campsites",
            fontSize = 20.sp,
            color = Color.Black,
            fontWeight = FontWeight.Bold
        )

        MakeFilterSection(
            header = "Location",
            subheader = "Within $selectedDistance km of my device. Enable on the map.",
            buttonAction = {
                activeFilterBooleans[0] = !activeFilterBooleans[0]
            }
        )

        if (activeFilterBooleans[0]) {
            val distanceOptions = listOf(10, 50, 100)

            Row(modifier = Modifier.fillMaxWidth()) {
                for (distance in distanceOptions) {
                    val isSelected = selectedDistance == distance

                    Button(
                        onClick = {
                            selectedDistance = distance
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSelected) {
                                selectedChoiceColor
                            } else {
                                choiceColor
                            },
                            contentColor = if (isSelected) {
                                Color.White
                            } else {
                                selectedChoiceColor
                            }
                        ),
                        contentPadding = PaddingValues(horizontal = 6.dp),
                        modifier = Modifier.padding(horizontal = 4.dp)
                    ) {
                        Text("$distance km", fontSize = 12.sp)
                    }
                }
            }
        }

        MakeFilterSection(
            header = "Stay date(s)",
            subheader = when {
                daysBooked == 0L -> "Any dates"
                daysBooked == 1L -> "${selectedDates.startDate}\n1 day"
                else ->
                    "${selectedDates.startDate} - ${selectedDates.endDate}\n$daysBooked days"
            },
            buttonAction = {
                activeFilterBooleans[1] = !activeFilterBooleans[1]
            }
        )

        if (activeFilterBooleans[1]) {
            DateRangePickerModal(
                onDateRangeSelected = { valid, pair ->
                    val startMillis = pair.first
                    val endMillis = pair.second

                    if (valid && startMillis != null && endMillis != null) {
                        val start = Instant.ofEpochMilli(startMillis)
                            .atZone(ZoneOffset.UTC)
                            .toLocalDate()

                        val end = Instant.ofEpochMilli(endMillis)
                            .atZone(ZoneOffset.UTC)
                            .toLocalDate()

                        selectedDates = DateAvailability(
                            startDate = start.format(formatter),
                            endDate = end.format(formatter)
                        )
                    }
                },
                onDismiss = {
                    activeFilterBooleans[1] = false
                }
            )
        }

        MakeFilterSection(
            header = "Guests",
            subheader = if (numGuests == 0) {
                "Any number of guests"
            } else {
                "$numGuests"
            },
            buttonAction = {
                activeFilterBooleans[2] = !activeFilterBooleans[2]
            }
        )

        if (activeFilterBooleans[2]) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = {
                        numGuests = (numGuests - 1).coerceAtLeast(0)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = choiceColor,
                        contentColor = selectedChoiceColor
                    ),
                    contentPadding = PaddingValues(horizontal = 2.dp)
                ) {
                    Text("-")
                }

                Text(
                    "$numGuests",
                    modifier = Modifier.padding(horizontal = 8.dp),
                    textAlign = TextAlign.Center
                )

                Button(
                    onClick = {
                        numGuests += 1
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = choiceColor,
                        contentColor = selectedChoiceColor
                    ),
                    contentPadding = PaddingValues(horizontal = 2.dp)
                ) {
                    Text("+")
                }
            }
        }

        Column {
            Text(
                text = "Campsite Preferences",
                fontSize = 16.sp,
                color = Color.Black,
                fontWeight = FontWeight.Bold
            )

            Row(modifier = Modifier.fillMaxWidth()) {
                for (pref in preferences) {
                    Button(
                        onClick = {
                            val index = preferences.indexOf(pref)
                            selectedPreferences[index] = !selectedPreferences[index]
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (
                                selectedPreferences[preferences.indexOf(pref)]
                            ) {
                                selectedChoiceColor
                            } else {
                                choiceColor
                            },
                            contentColor = if (
                                selectedPreferences[preferences.indexOf(pref)]
                            ) {
                                Color.White
                            } else {
                                selectedChoiceColor
                            }
                        ),
                        contentPadding = PaddingValues(horizontal = 2.dp),
                        modifier = Modifier.padding(horizontal = 4.dp)
                    ) {
                        Text(pref, fontSize = 12.sp)
                    }
                }
            }

            // WOW Factor #2: match score based on preferences, if selected.
        }

        Column {
            Button(
                onClick = {
                    val chosenPreferences = arrayListOf<String>()

                    for (pref in preferences) {
                        if (selectedPreferences[preferences.indexOf(pref)]) {
                            chosenPreferences.add(pref)
                        }
                    }

                    confirmFilters(
                        selectedDistance,
                        selectedDates,
                        numGuests,
                        chosenPreferences,
                        false
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = selectedChoiceColor,
                    contentColor = Color.White
                )
            ) {
                Text("Show Campsites")
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                Button(
                    onClick = {
                        selectedDistance = 10
                        selectedDates = DateAvailability()
                        numGuests = 0

                        for (index in selectedPreferences.indices) {
                            selectedPreferences[index] = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = selectedChoiceColor,
                        contentColor = Color.White
                    )
                ) {
                    Text("Reset Filters")
                }
            }
        }
    }
}

/** Displays an expandable filter section. */
@Composable
private fun MakeFilterSection(
    header: String,
    subheader: String,
    buttonAction: () -> Unit
) {
    val boxColor = Color(231, 238, 229)
    val buttonHeaderTextColor = Color(24, 47, 39)
    val buttonSubheadTextColor = Color(128, 139, 129)

    Button(
        onClick = {
            buttonAction()
        },
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(
            containerColor = boxColor
        ),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.padding(top = 10.dp, bottom = 10.dp)
        ) {
            Text(
                text = header,
                color = buttonHeaderTextColor,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                fontFamily = FontFamily.SansSerif,
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = subheader,
                color = buttonSubheadTextColor,
                fontSize = 10.sp,
                fontFamily = FontFamily.SansSerif,
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * Calendar dialog based on Android Compose documentation.
 * https://developer.android.com/develop/ui/compose/components/datepickers#range
 */
@Composable
fun DateRangePickerModal(
    onDateRangeSelected: (Boolean, Pair<Long?, Long?>) -> Unit,
    onDismiss: () -> Unit
) {
    val today = LocalDate.now()
    val latestDate = today.plusYears(1)

    val dateRangePickerState = rememberDateRangePickerState(
        yearRange = today.year..latestDate.year
    )

    var warningMsg by remember {
        mutableStateOf("Select date range")
    }

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val startMillis =
                        dateRangePickerState.selectedStartDateMillis
                    val endMillis =
                        dateRangePickerState.selectedEndDateMillis

                    if (startMillis == null || endMillis == null) {
                        warningMsg = "Please select a start and end date."
                        return@TextButton
                    }

                    val start = Instant.ofEpochMilli(startMillis)
                        .atZone(ZoneOffset.UTC)
                        .toLocalDate()

                    val end = Instant.ofEpochMilli(endMillis)
                        .atZone(ZoneOffset.UTC)
                        .toLocalDate()

                    val currentDate = LocalDate.now()
                    val lastAllowedDate = currentDate.plusYears(1)

                    when {
                        start.isBefore(currentDate) -> {
                            warningMsg = "The start date cannot be in the past."
                        }

                        end.isBefore(start) -> {
                            warningMsg =
                                "The end date must not precede the start date."
                        }

                        end.isAfter(lastAllowedDate) -> {
                            warningMsg = "Choose dates within the next year."
                        }

                        else -> {
                            onDateRangeSelected(
                                true,
                                Pair(startMillis, endMillis)
                            )
                            onDismiss()
                        }
                    }
                }
            ) {
                Text("OK")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    ) {
        DateRangePicker(
            state = dateRangePickerState,
            title = {
                Text(warningMsg)
            },
            showModeToggle = false,
            modifier = Modifier
                .height(500.dp)
                .padding(16.dp)
        )
    }
}

@Preview
@Composable
fun MakeFilterScreenPreview() {
    MakeFilterScreen(
        confirmFilters = { _, _, _, _, _ -> Unit }
    )
}