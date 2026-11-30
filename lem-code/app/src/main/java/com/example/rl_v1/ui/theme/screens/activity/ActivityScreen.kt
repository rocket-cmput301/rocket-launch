package com.example.rl_v1.ui.theme.screens.activity

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rl_v1.model.ReservationHistory
import com.example.rl_v1.ui.theme.components.LargeButtonPrimary
import com.example.rl_v1.ui.theme.components.PrimaryClickableText
import com.example.rl_v1.ui.theme.components.PrimaryTextBox
import com.example.rl_v1.ui.theme.components.ScreenHeader
import com.example.rl_v1.ui.theme.components.SecondaryTextBox
import com.example.rl_v1.ui.theme.components.SmallButtonPrimary
import com.example.rl_v1.ui.theme.theme.DarkGreen
import com.example.rl_v1.ui.theme.viewmodel.CampsiteViewModel
import java.time.LocalDate
import java.util.Locale

/** Activity tab: the user's reservations and lottery status. */
@Composable
fun ActivityScreen(
    vm: CampsiteViewModel,
    initiallyShowReservations: Boolean = false,
    onBook: (String) -> Unit = {},
    onOpenReservation: (String) -> Unit = {}
) {
    var showReservations by rememberSaveable(initiallyShowReservations) {
        mutableStateOf(initiallyShowReservations)
    }

    var reservationTab by rememberSaveable {
        mutableStateOf("Active")
    }

    val reservations by vm.entrantReservations.collectAsStateWithLifecycle()
    val campsites by vm.allCampsites.collectAsStateWithLifecycle()
    val joinedLotteries by vm.userJoinedLotteries.collectAsStateWithLifecycle()
    val selectedLotteries by vm.userWonLotteries.collectAsStateWithLifecycle()
    val notSelectedLotteries by vm.userLostLotteries.collectAsStateWithLifecycle()
    val today = LocalDate.now()

    val visibleReservations = when (reservationTab) {
        "Active" -> ReservationHistory.active(reservations, today)
        "Past" -> ReservationHistory.past(reservations, today)
        else -> reservations
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(top = 16.dp)
    ) {
        item {
            ScreenHeader(
                if (showReservations) "Your Reservations" else "Lottery Status"
            )
        }

        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SmallButtonPrimary(
                    text = "Lotteries",
                    onClick = { showReservations = false },
                    dark = !showReservations
                )
                SmallButtonPrimary(
                    text = "Reservations",
                    onClick = { showReservations = true },
                    dark = showReservations
                )
            }
        }

        if (showReservations) {
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SmallButtonPrimary(
                        text = "Active",
                        onClick = { reservationTab = "Active" },
                        dark = reservationTab == "Active"
                    )
                    SmallButtonPrimary(
                        text = "Past",
                        onClick = { reservationTab = "Past" },
                        dark = reservationTab == "Past"
                    )
                    SmallButtonPrimary(
                        text = "All",
                        onClick = { reservationTab = "All" },
                        dark = reservationTab == "All"
                    )
                }
            }

            if (visibleReservations.isEmpty()) {
                item {
                    val emptyMessage = when (reservationTab) {
                        "Active" -> "You have no active reservations."
                        "Past" -> "You have no past reservations."
                        else -> "You have no reservations yet."
                    }
                    Text(emptyMessage)
                }
            }

            items(
                items = visibleReservations,
                key = { it.id }
            ) { reservation ->
                val name = campsites.firstOrNull {
                    it.id == reservation.campsiteId
                }?.name ?: "Campsite"

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PrimaryTextBox(
                        value = "${reservation.checkInDate} to " +
                                "${reservation.checkOutDate} • " +
                                "${reservation.numberOfGuests} guests • $" +
                                String.format(
                                    Locale.US,
                                    "%.2f",
                                    reservation.totalPrice
                                ),
                        label = "${reservation.status.uppercase()} • ${name.uppercase()}"
                    )

                    SmallButtonPrimary(
                        text = "Open reservation",
                        onClick = {
                            onOpenReservation(reservation.id)
                        }
                    )
                }
            }
        } else {
            if (selectedLotteries.isEmpty()) {
                item {
                    Text("You have not been selected in any Lotteries.")
                }
            } else {
                items(
                    items = selectedLotteries,
                    key = { "selected-${it.id}" }
                ) { lottery ->
                    var confirmDecline by remember {
                        mutableStateOf(false)
                    }

                    val correspondingCampsites = campsites.filter {
                        it.id in lottery.campsiteIds
                    }

                    PrimaryTextBox(
                        value = "You can book now. Choose remaining dates before " +
                                "${lottery.bookingPeriod.endDate}.",
                        label = "SELECTED • ${correspondingCampsites.joinToString { it.name }}",
                        Modifier
                            .fillMaxSize()
                            .padding(bottom = 8.dp)
                    )

                    LargeButtonPrimary(
                        "Choose campsite & dates",
                        onClick = {
                            onBook(lottery.id)
                        }
                    )

                    if (confirmDecline) {
                        PrimaryClickableText(
                            text = "Cancel Decline",
                            textColor = DarkGreen,
                            onClick = {
                                confirmDecline = false
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = 8.dp)
                        )

                        PrimaryClickableText(
                            text = "Confirm Decline",
                            textColor = DarkGreen,
                            onClick = {
                                lottery.campsiteIds.firstOrNull()?.let { campsiteId ->
                                    vm.callDeclineOp(campID = campsiteId)
                                }
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = 8.dp)
                        )
                    } else {
                        PrimaryClickableText(
                            text = "Decline Opportunity",
                            textColor = DarkGreen,
                            onClick = {
                                confirmDecline = true
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = 8.dp)
                        )
                    }
                }
            }

            if (joinedLotteries.isEmpty()) {
                item {
                    Text("You are not in any Lottery Waitlists.")
                }
            } else {
                items(
                    items = joinedLotteries,
                    key = { "joined-${it.id}" }
                ) { lottery ->
                    var confirmPrompt by remember {
                        mutableStateOf(false)
                    }

                    val correspondingCampsites = campsites.filter {
                        it.id in lottery.campsiteIds
                    }

                    PrimaryTextBox(
                        value = "Draw after ${lottery.registrationPeriod.endDate}",
                        label = "JOINED • ${correspondingCampsites.joinToString { it.name }}"
                    )

                    if (confirmPrompt) {
                        PrimaryClickableText(
                            text = "Cancel Leave",
                            textColor = DarkGreen,
                            onClick = {
                                confirmPrompt = false
                            },
                            modifier = Modifier.fillMaxSize()
                        )

                        PrimaryClickableText(
                            text = "Confirm Leave",
                            textColor = DarkGreen,
                            onClick = {
                                lottery.campsiteIds.firstOrNull()?.let { campsiteId ->
                                    //vm.callLeaveLottery(campsiteId)
                                    vm.callLeaveLottery(lottery.id)
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        PrimaryClickableText(
                            text = "Leave waiting list",
                            textColor = DarkGreen,
                            onClick = {
                                confirmPrompt = true
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    /* commented just in case
                    // Existing development control.
                    SmallButtonPrimary(
                        text = "Dev Test Lottery Selection",
                        onClick = {
                            lottery.campsiteIds.firstOrNull()?.let { campsiteId ->
                                vm.callWinnerSelection(campsiteId)
                            }
                        }
                    )*/
                    SmallButtonPrimary(text = "Dev Test Lottery Selection", onClick = {
                        vm.callWinnerSelection(lottery.id)
                    })     //TEST BUTTON JUST TO WIN A LOTTERY; may use during DEMO
                }
            }

            if (notSelectedLotteries.isEmpty()) {
                item {
                    Text("You have not lost any lotteries.")
                }
            } else {
                items(
                    items = notSelectedLotteries,
                    key = { "not-selected-${it.id}" }
                ) { lottery ->
                    val correspondingCampsites = campsites.filter {
                        it.id in lottery.campsiteIds
                    }

                    SecondaryTextBox(
                        value = "You were not selected in this draw. Explore other campsites",
                        label = "NOT SELECTED • ${correspondingCampsites.joinToString { it.name }}"
                    )
                }
            }

            item {
                // Existing development control.
                SmallButtonPrimary(
                    text = "Dev Test Lottery Reset",
                    onClick = {
                        vm.resetEntries()
                    }
                )
            }
        }
    }
}