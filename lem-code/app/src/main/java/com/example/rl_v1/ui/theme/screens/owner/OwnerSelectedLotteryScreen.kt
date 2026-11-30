package com.example.rl_v1.ui.theme.screens.owner

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.items
import com.example.rl_v1.model.Reservation
import com.example.rl_v1.repository.isPast
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rl_v1.model.Campsite
import com.example.rl_v1.model.Lottery
import com.example.rl_v1.ui.theme.components.LargeButtonPrimary
import com.example.rl_v1.ui.theme.components.PrimaryClickableText
import com.example.rl_v1.ui.theme.components.PrimaryTextBox
import com.example.rl_v1.ui.theme.components.ScreenHeader
import com.example.rl_v1.ui.theme.components.SmallButtonPrimary
import com.example.rl_v1.ui.theme.theme.DarkGreen
import com.example.rl_v1.ui.theme.viewmodel.CampsiteViewModel

/**
 *  Based on Fig. 14 on the Figma: a screen for an Owner to view the details of a selected lottery,
 *  and buttons to edit or view the entrants of said lottery
 */

@Composable
fun OwnerSelectedLotteryScreen(
    vm: CampsiteViewModel,
    lottery: Lottery,
    onBack: () -> Unit,
    onUpdate: (lotteryId: String) -> Unit,
    onViewWaitlist: (lotteryId: String) -> Unit,
    onSend: () -> Unit,
    onMessage: (reservationId: String) -> Unit,     //open a reservation's messages (US 02.06.01)
    onViewSent: () -> Unit,                         //list of notifications you sent (US 02.10.02)
    ){

    BackHandler(onBack=onBack)

    val campsites by vm.allCampsites.collectAsStateWithLifecycle()      //all owners, since a lottery can be shared (US 02.04.02)
    val reservations by vm.ownerReservations.collectAsStateWithLifecycle()  //only reservations on your own campsites
    var showMessages by remember { mutableStateOf(false) }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier.fillMaxSize().background(Color.White).padding(top = 16.dp)
    ) {
        item{
            val correspondingCampsites = campsites.filter { it.id in lottery.campsiteIds }
            ScreenHeader(correspondingCampsites.joinToString { it.name })
        }

        item{
            val correspondingCampsites = campsites.filter { it.id in lottery.campsiteIds }
            PrimaryTextBox(
                label = "Campsites in this lottery",
                value = correspondingCampsites.joinToString { it.name }
            )
        }

        item{
            PrimaryTextBox(
                label = "Registration Window",
                value = "${lottery.registrationPeriod.startDate}-${lottery.registrationPeriod.endDate} • Automatic draw at close"
            )
        }

        item{
            PrimaryTextBox(
                label = "Booking Window",
                value = "${lottery.bookingPeriod.startDate}-${lottery.bookingPeriod.endDate} • Choose available stay dates"
            )
        }

        item{
            PrimaryTextBox(
                label = "Draw Settings",
                value = "${lottery.maxWinners} Winners • Waitlist limit: ${lottery.capacity} • Status: ${lottery.status}"
            )
        }

        item{
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SmallButtonPrimary(text = "Edit settings", onClick = { onUpdate(lottery.id) } )
                SmallButtonPrimary(
                    text = "View entrants",
                    onClick = { onViewWaitlist(lottery.id) })
            }
        }

        item{
            LargeButtonPrimary(text = "Send waitlist announcement", onClick = onSend)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)){
                PrimaryClickableText(text = "Sent notices", textColor = DarkGreen, onClick = onViewSent)    //US 02.10.02
                PrimaryClickableText(text = "Reservation messages", textColor = DarkGreen, onClick = {
                    showMessages = !showMessages        //shows or hides this lottery's reservations (US 02.06.01)
                })
            }
        }

        // Reservations made through this lottery; tapping one opens its messages (US 02.06.01)
        if (showMessages) {
            val stays = lotteryReservations(lottery, reservations, LocalDate.now())
            if (stays.isEmpty()) {
                item { Text("No upcoming reservations from this lottery yet.") }
            }
            items(stays, key = { it.id }) { reservation ->
                val campsiteName = campsites.firstOrNull { it.id == reservation.campsiteId }?.name ?: "Campsite"
                PrimaryTextBox(
                    label = "MESSAGE THE GUEST • ${campsiteName.uppercase()}",
                    value = "${reservation.checkInDate} to ${reservation.checkOutDate} • ${reservation.numberOfGuests} guests",
                    modifier = Modifier.clickable { onMessage(reservation.id) }
                )
            }
        }
    }





}

/**
 * Upcoming reservations made through [lottery]: on one of its campsites, checking in during its
 * booking period, and not past, cancelled or rejected on [today]. Reservations don't save which
 * lottery they came from, so this matches them by campsite and dates instead.
 */
fun lotteryReservations(lottery: Lottery, reservations: List<Reservation>, today: LocalDate): List<Reservation> {
    if (lottery.bookingPeriod.startDate.isBlank() || lottery.bookingPeriod.endDate.isBlank()) {
        return emptyList()
    }
    // lottery dates look like "05/07/2027" but reservation dates look like "2027-05-07",
    // so turn the lottery dates into the reservation style before comparing
    val formatter = DateTimeFormatter.ofPattern("MM/dd/yyyy")
    val bookingStart = LocalDate.parse(lottery.bookingPeriod.startDate, formatter).toString()
    val bookingEnd = LocalDate.parse(lottery.bookingPeriod.endDate, formatter).toString()

    val result = mutableListOf<Reservation>()
    for (reservation in reservations) {
        val inLottery = reservation.campsiteId in lottery.campsiteIds &&
                reservation.checkInDate >= bookingStart &&
                reservation.checkInDate <= bookingEnd
        if (inLottery && !isPast(reservation, today.toString())) {
            result.add(reservation)
        }
    }
    return result.sortedBy { it.checkInDate }
}
