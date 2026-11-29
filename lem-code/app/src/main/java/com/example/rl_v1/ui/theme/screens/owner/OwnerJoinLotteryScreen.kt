package com.example.rl_v1.ui.theme.screens.owner

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rl_v1.model.Lottery
import com.example.rl_v1.ui.theme.components.AppChecklistBox
import com.example.rl_v1.ui.theme.components.LargeButtonPrimary
import com.example.rl_v1.ui.theme.components.PrimaryTextBox
import com.example.rl_v1.ui.theme.components.ScreenHeader
import com.example.rl_v1.ui.theme.theme.DarkGreen
import com.example.rl_v1.ui.theme.viewmodel.CampsiteViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Lets an owner add their campsites to another owner's lottery, so they share
 * its registration and booking periods (US 02.04.02).
 */
@Composable
fun OwnerJoinLotteryScreen(
    vm: CampsiteViewModel,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val lotteries by vm.lotteriesToJoin.collectAsStateWithLifecycle()
    val allCampsites by vm.allCampsites.collectAsStateWithLifecycle()
    val myCampsites by vm.ownerCampsites.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()

    var chosenLotteryId by remember { mutableStateOf("") }
    var selectedCampsites by remember { mutableStateOf(setOf<String>()) }

    LaunchedEffect(Unit) { vm.clearMessage() }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier.fillMaxSize().background(Color.White).padding(top = 16.dp)
    ) {
        item { ScreenHeader("Join a Shared Lottery") }

        item {
            Text(
                "Tap another owner's lottery, then pick which of your campsites to add. " +
                        "Your campsites will use that lottery's registration and booking periods.",
                fontSize = 12.sp
            )
        }

        message?.let { text -> item { Text(text) } }

        if (lotteries.isEmpty()) {
            item { Text("There are no open lotteries from other owners right now.") }
        }

        items(lotteries, key = { it.id }) { lottery ->
            val names = allCampsites.filter { it.id in lottery.campsiteIds }.joinToString { it.name }
            var label = names.uppercase()
            if (lottery.id == chosenLotteryId) {
                label = "SELECTED • $label"
            }
            PrimaryTextBox(
                label = label,
                value = "Registration ${lottery.registrationPeriod.startDate} to ${lottery.registrationPeriod.endDate}\n" +
                        "Booking ${lottery.bookingPeriod.startDate} to ${lottery.bookingPeriod.endDate}",
                modifier = Modifier.clickable { chosenLotteryId = lottery.id }
            )
        }

        if (chosenLotteryId != "") {
            if (myCampsites.isEmpty()) {
                item { Text("You haven't published any campsites yet.") }
            } else {
                item {
                    AppChecklistBox(
                        label = "Your campsites",
                        items = myCampsites.map { it.name },
                        selectedItems = selectedCampsites,
                        onSelectionChange = { selectedCampsites = it }
                    )
                }
                item {
                    LargeButtonPrimary("Add my campsites", onClick = {
                        val ids = myCampsites.filter { it.name in selectedCampsites }.map { it.id }
                        vm.callAddCampsitesToLottery(chosenLotteryId, ids)
                        chosenLotteryId = ""
                        selectedCampsites = setOf()
                    })
                }
            }
        }

        item { Text("Once added, the lottery shows up under your Lotteries tab.", color = DarkGreen, fontSize = 12.sp) }
    }
}

/**
 * Open lotteries that other owners made, which [userId] isn't part of yet
 * and whose registration period hasn't ended before [today].
 */
fun lotteriesToJoin(lotteries: List<Lottery>, userId: String, today: LocalDate): List<Lottery> {
    val formatter = DateTimeFormatter.ofPattern("MM/dd/yyyy")   // lottery dates look like "05/07/2027"
    val result = mutableListOf<Lottery>()
    for (lottery in lotteries) {
        val isMine = lottery.ownerId == userId || userId in lottery.ownerIds
        val registrationEnd = LocalDate.parse(lottery.registrationPeriod.endDate, formatter)
        if (lottery.status == "OPEN" && !isMine && registrationEnd >= today) {
            result.add(lottery)
        }
    }
    return result
}
