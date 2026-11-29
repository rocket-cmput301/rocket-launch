//package com.example.rl_v1.ui.theme.screens.admin
//
//import androidx.activity.compose.BackHandler
//import androidx.compose.foundation.background
//import androidx.compose.foundation.clickable
//import androidx.compose.foundation.layout.Arrangement
//import androidx.compose.foundation.layout.Column
//import androidx.compose.foundation.layout.PaddingValues
//import androidx.compose.foundation.layout.Row
//import androidx.compose.foundation.layout.fillMaxSize
//import androidx.compose.foundation.layout.fillMaxWidth
//import androidx.compose.foundation.layout.padding
//import androidx.compose.foundation.lazy.LazyColumn
//import androidx.compose.foundation.lazy.LazyRow
//import androidx.compose.foundation.lazy.items
//import androidx.compose.material3.AlertDialog
//import androidx.compose.material3.Button
//import androidx.compose.material3.ButtonDefaults
//import androidx.compose.material3.Card
//import androidx.compose.material3.ExperimentalMaterial3Api
//import androidx.compose.material3.FilterChip
//import androidx.compose.material3.MaterialTheme
//import androidx.compose.material3.ModalBottomSheet
//import androidx.compose.material3.OutlinedButton
//import androidx.compose.material3.OutlinedTextField
//import androidx.compose.material3.Text
//import androidx.compose.material3.TextButton
//import androidx.compose.material3.rememberModalBottomSheetState
//import androidx.compose.runtime.Composable
//import androidx.compose.runtime.getValue
//import androidx.compose.runtime.mutableStateOf
//import androidx.compose.runtime.remember
//import androidx.compose.runtime.setValue
//import androidx.compose.ui.Alignment
//import androidx.compose.ui.Modifier
//import androidx.compose.ui.graphics.Color
//import androidx.compose.ui.text.font.FontWeight
//import androidx.compose.ui.unit.dp
//import com.example.rl_v1.model.Campsite
//import com.example.rl_v1.model.CampsiteStatus
//import com.example.rl_v1.model.UserProfile
//import com.example.rl_v1.model.UserStatus
//import com.example.rl_v1.ui.theme.components.ScreenHeader
//import java.util.Locale
//
//private enum class CampsiteStatusFilter(val label: String) {
//    ALL("All"),
//    ACTIVE("Active"),
//    REMOVED("Removed")
//}
//
//@OptIn(ExperimentalMaterial3Api::class)
//@Composable
//fun AdminCampsitesScreen(
//    campsites: List<Campsite>,
//    users: List<UserProfile> = emptyList(),
//    statusMessage: String? = null,
//    onToggleRemoved: (
//        campsiteId: String,
//        removed: Boolean,
//        onResult: (Result<Unit>) -> Unit
//    ) -> Unit,
//    onBack: () -> Unit,
//    modifier: Modifier = Modifier
//) {
//    BackHandler(onBack = onBack)
//
//    var searchQuery by remember { mutableStateOf("") }
//    var selectedFilter by remember { mutableStateOf(CampsiteStatusFilter.ALL) }
//    var inspectedCampsiteId by remember { mutableStateOf<String?>(null) }
//    var pendingToggleCampsite by remember { mutableStateOf<Campsite?>(null) }
//    var isUpdating by remember { mutableStateOf(false) }
//    var localFeedback by remember { mutableStateOf<String?>(null) }
//
//    val ownerById = remember(users) { users.associateBy { it.userId } }
//    val inspectedCampsite = remember(campsites, inspectedCampsiteId) {
//        campsites.firstOrNull { it.id == inspectedCampsiteId }
//    }
//
//    val filteredCampsites = remember(campsites, searchQuery, selectedFilter) {
//        val needle = searchQuery.trim().lowercase(Locale.US)
//        campsites.filter { campsite ->
//            val matchesStatus = when (selectedFilter) {
//                CampsiteStatusFilter.ALL -> true
//                CampsiteStatusFilter.ACTIVE -> campsite.status == CampsiteStatus.ACTIVE
//                CampsiteStatusFilter.REMOVED -> campsite.status == CampsiteStatus.REMOVED
//            }
//            val matchesQuery = needle.isEmpty() ||
//                    campsite.name.lowercase(Locale.US).contains(needle) ||
//                    campsite.location.lowercase(Locale.US).contains(needle) ||
//                    campsite.id.lowercase(Locale.US).contains(needle) ||
//                    campsite.ownerId.lowercase(Locale.US).contains(needle)
//            matchesStatus && matchesQuery
//        }
//    }
//
//    LazyColumn(
//        verticalArrangement = Arrangement.spacedBy(12.dp),
//        contentPadding = PaddingValues(16.dp),
//        modifier = modifier
//            .fillMaxSize()
//            .background(Color.White)
//    ) {
//        item {
//            Row(
//                modifier = Modifier.fillMaxWidth(),
//                horizontalArrangement = Arrangement.SpaceBetween,
//                verticalAlignment = Alignment.CenterVertically
//            ) {
//                ScreenHeader("Moderate Campsites")
//                TextButton(onClick = onBack) {
//                    Text("Back")
//                }
//            }
//        }
//
//        val bannerText = localFeedback ?: statusMessage
//        if (!bannerText.isNullOrBlank()) {
//            item {
//                Text(
//                    text = bannerText,
//                    style = MaterialTheme.typography.bodyMedium,
//                    color = MaterialTheme.colorScheme.primary
//                )
//            }
//        }
//
//        item {
//            OutlinedTextField(
//                value = searchQuery,
//                onValueChange = { searchQuery = it },
//                label = { Text("Search name, location, or owner ID") },
//                singleLine = true,
//                modifier = Modifier.fillMaxWidth()
//            )
//        }
//
//        item {
//            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
//                items(CampsiteStatusFilter.entries) { filter ->
//                    FilterChip(
//                        selected = selectedFilter == filter,
//                        onClick = { selectedFilter = filter },
//                        label = { Text(filter.label) }
//                    )
//                }
//            }
//        }
//
//        if (filteredCampsites.isEmpty()) {
//            item {
//                Text(
//                    text = "No campsites match the current filter.",
//                    style = MaterialTheme.typography.bodyMedium
//                )
//            }
//        }
//
//        items(filteredCampsites, key = { it.id }) { campsite ->
//            val isRemoved = campsite.status == CampsiteStatus.REMOVED
//            val owner = ownerById[campsite.ownerId]
//
//            Card(
//                modifier = Modifier
//                    .fillMaxWidth()
//                    .clickable {
//                        localFeedback = null
//                        inspectedCampsiteId = campsite.id
//                    }
//            ) {
//                Column(
//                    modifier = Modifier.padding(14.dp),
//                    verticalArrangement = Arrangement.spacedBy(6.dp)
//                ) {
//                    Row(
//                        modifier = Modifier.fillMaxWidth(),
//                        horizontalArrangement = Arrangement.SpaceBetween,
//                        verticalAlignment = Alignment.CenterVertically
//                    ) {
//                        Text(
//                            text = campsite.name.ifBlank { "Untitled Campsite" },
//                            style = MaterialTheme.typography.titleMedium,
//                            fontWeight = FontWeight.SemiBold,
//                            modifier = Modifier.weight(1f)
//                        )
//                        Text(
//                            text = if (isRemoved) "REMOVED" else "ACTIVE",
//                            style = MaterialTheme.typography.labelMedium,
//                            fontWeight = FontWeight.Bold,
//                            color = if (isRemoved) {
//                                MaterialTheme.colorScheme.error
//                            } else {
//                                MaterialTheme.colorScheme.primary
//                            }
//                        )
//                    }
//
//                    Text(
//                        text = campsite.location,
//                        style = MaterialTheme.typography.bodyMedium
//                    )
//                    Text(
//                        text = "Max guests: ${campsite.maxOccupancy} • $" +
//                                String.format(Locale.US, "%.2f", campsite.pricePerNight) + "/night",
//                        style = MaterialTheme.typography.bodySmall
//                    )
//                    Text(
//                        text = "Owner ID: ${campsite.ownerId}",
//                        style = MaterialTheme.typography.bodySmall
//                    )
//                    if (owner != null && owner.status != UserStatus.ACTIVE) {
//                        Text(
//                            text = "Owner status: ${owner.status.name} (hidden from entrants)",
//                            style = MaterialTheme.typography.bodySmall,
//                            color = MaterialTheme.colorScheme.error
//                        )
//                    }
//                }
//            }
//        }
//    }
//
//    if (inspectedCampsite != null) {
//        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
//        val isRemoved = inspectedCampsite.status == CampsiteStatus.REMOVED
//        val owner = ownerById[inspectedCampsite.ownerId]
//
//        ModalBottomSheet(
//            onDismissRequest = { inspectedCampsiteId = null },
//            sheetState = sheetState
//        ) {
//            Column(
//                modifier = Modifier
//                    .fillMaxWidth()
//                    .padding(horizontal = 20.dp, vertical = 12.dp),
//                verticalArrangement = Arrangement.spacedBy(10.dp)
//            ) {
//                Text(
//                    text = inspectedCampsite.name.ifBlank { "Untitled Campsite" },
//                    style = MaterialTheme.typography.headlineSmall,
//                    fontWeight = FontWeight.Bold
//                )
//                Text("Status: ${inspectedCampsite.status.name}")
//                Text("Location: ${inspectedCampsite.location}")
//                Text("Max Occupancy: ${inspectedCampsite.maxOccupancy}")
//                Text(
//                    "Price / Night: $" +
//                            String.format(Locale.US, "%.2f", inspectedCampsite.pricePerNight)
//                )
//                Text("Campsite ID: ${inspectedCampsite.id}")
//                Text(
//                    "Owner: ${owner?.name?.ifBlank { null } ?: inspectedCampsite.ownerId} " +
//                            "(${owner?.status?.name ?: "Unknown status"})"
//                )
//                if (inspectedCampsite.description.isNotBlank()) {
//                    Text(
//                        text = inspectedCampsite.description,
//                        style = MaterialTheme.typography.bodyMedium
//                    )
//                }
//
//                Button(
//                    enabled = !isUpdating,
//                    onClick = { pendingToggleCampsite = inspectedCampsite },
//                    colors = if (isRemoved) {
//                        ButtonDefaults.buttonColors()
//                    } else {
//                        ButtonDefaults.buttonColors(
//                            containerColor = MaterialTheme.colorScheme.error,
//                            contentColor = MaterialTheme.colorScheme.onError
//                        )
//                    },
//                    modifier = Modifier
//                        .fillMaxWidth()
//                        .padding(top = 6.dp, bottom = 16.dp)
//                ) {
//                    Text(if (isRemoved) "Restore Campsite" else "Remove Campsite")
//                }
//            }
//        }
//    }
//
//    val target = pendingToggleCampsite
//    if (target != null) {
//        val willRemove = target.status != CampsiteStatus.REMOVED
//        AlertDialog(
//            onDismissRequest = { if (!isUpdating) pendingToggleCampsite = null },
//            title = {
//                Text(if (willRemove) "Remove Campsite?" else "Restore Campsite?")
//            },
//            text = {
//                Text(
//                    if (willRemove) {
//                        "\"${target.name}\" will be marked as REMOVED and hidden from entrant browsing. " +
//                                "Historical records are kept."
//                    } else {
//                        "\"${target.name}\" will be restored to ACTIVE status."
//                    }
//                )
//            },
//            confirmButton = {
//                Button(
//                    enabled = !isUpdating,
//                    onClick = {
//                        isUpdating = true
//                        onToggleRemoved(target.id, willRemove) { result ->
//                            isUpdating = false
//                            pendingToggleCampsite = null
//                            localFeedback = result.fold(
//                                onSuccess = {
//                                    if (willRemove) {
//                                        "Removed \"${target.name}\"."
//                                    } else {
//                                        "Restored \"${target.name}\"."
//                                    }
//                                },
//                                onFailure = { error ->
//                                    error.message ?: "Failed to update campsite status."
//                                }
//                            )
//                        }
//                    }
//                ) {
//                    Text(if (willRemove) "Remove" else "Restore")
//                }
//            },
//            dismissButton = {
//                OutlinedButton(
//                    enabled = !isUpdating,
//                    onClick = { pendingToggleCampsite = null }
//                ) {
//                    Text("Cancel")
//                }
//            }
//        )
//    }
//}

package com.example.rl_v1.ui.theme.screens.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.rl_v1.model.Campsite
import com.example.rl_v1.model.CampsiteStatus
import com.example.rl_v1.model.UserProfile
import com.example.rl_v1.model.UserStatus
import com.example.rl_v1.ui.theme.components.ScreenHeader
import com.example.rl_v1.ui.theme.theme.Cream
import com.example.rl_v1.ui.theme.theme.DarkGreen
import com.example.rl_v1.ui.theme.theme.Forest
import com.example.rl_v1.ui.theme.theme.GreyGreen
import java.util.Locale

/**
 * Campsite status filter options.
 * ALL: All campsites.
 * ACTIVE: Only active campsites (visible in Explore page)
 * REMOVED: Only removed campsites (hidden in Explore page)
 */
private enum class CampsiteStatusFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    REMOVED("Removed")
}

/**
 * Admin console screen for managing campsites.
 * @param campsites The list of campsites to display.
 * @param users The list of registered users and owners.
 * @param statusMessage An optional message to display in the status bar.
 * @param isRefreshing Whether the screen is currently refreshing.
 * @param onRefresh Callback for when the screen should refresh.
 * @param onToggleRemoved Callback for when the status of a campsite should be toggled.
 * @param onBack Callback for when the back button is pressed.
 * @param modifier Modifier for styling.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminCampsitesScreen(
    campsites: List<Campsite>,
    users: List<UserProfile> = emptyList(),
    statusMessage: String? = null,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    onToggleRemoved: (
        campsiteId: String,
        removed: Boolean,
        onResult: (Result<Unit>) -> Unit
    ) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable { mutableStateOf(CampsiteStatusFilter.ALL) }
    var inspectedCampsiteId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingToggleCampsite by remember { mutableStateOf<Campsite?>(null) }
    var isUpdating by remember { mutableStateOf(false) }
    var localFeedback by remember { mutableStateOf<String?>(null) }

    val ownerById = remember(users) { users.associateBy { it.userId } }
    val inspectedCampsite = remember(campsites, inspectedCampsiteId) {
        campsites.firstOrNull { it.id == inspectedCampsiteId }
    }

    val filteredCampsites = remember(campsites, searchQuery, selectedFilter) {
        val needle = searchQuery.trim().lowercase(Locale.US)
        campsites.filter { campsite ->
            val matchesStatus = when (selectedFilter) {
                CampsiteStatusFilter.ALL -> true
                CampsiteStatusFilter.ACTIVE -> campsite.status == CampsiteStatus.ACTIVE
                CampsiteStatusFilter.REMOVED -> campsite.status == CampsiteStatus.REMOVED
            }
            val matchesQuery = needle.isEmpty() ||
                    campsite.name.lowercase(Locale.US).contains(needle) ||
                    campsite.location.lowercase(Locale.US).contains(needle) ||
                    campsite.id.lowercase(Locale.US).contains(needle) ||
                    campsite.ownerId.lowercase(Locale.US).contains(needle)
            matchesStatus && matchesQuery
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back"
                    )
                }
                ScreenHeader("Moderate Campsites")
            }

            IconButton(
                onClick = {
                    localFeedback = null
                    onRefresh()
                },
                enabled = !isRefreshing && !isUpdating
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Refresh campsites"
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search name, location, or owner ID") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            CampsiteStatusFilter.entries.forEach { filter ->
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { selectedFilter = filter },
                    label = { Text(filter.label) }
                )
            }
        }

        val bannerText = localFeedback ?: statusMessage
        if (!bannerText.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = bannerText,
                style = MaterialTheme.typography.bodySmall,
                color = Forest
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (filteredCampsites.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "No campsites match the current filter.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = GreyGreen
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredCampsites, key = { it.id }) { campsite ->
                    val owner = ownerById[campsite.ownerId]

                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Cream),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                localFeedback = null
                                inspectedCampsiteId = campsite.id
                            }
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = campsite.name.ifBlank { "Untitled Campsite" },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.Black,
                                    modifier = Modifier.weight(1f)
                                )
                                CampsiteStatusBadge(status = campsite.status)
                            }

                            Text(
                                text = campsite.location,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.DarkGray
                            )
                            Text(
                                text = "Max guests: ${campsite.maxOccupancy} • $" +
                                        String.format(Locale.US, "%.2f", campsite.pricePerNight) + "/night",
                                style = MaterialTheme.typography.bodySmall,
                                color = GreyGreen
                            )
                            Text(
                                text = "Owner ID: ${campsite.ownerId}",
                                style = MaterialTheme.typography.labelSmall,
                                color = GreyGreen
                            )
                            if (owner != null && owner.status != UserStatus.ACTIVE) {
                                Text(
                                    text = "Owner status: ${owner.status.name} (hidden from entrants)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (inspectedCampsite != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val isRemoved = inspectedCampsite.status == CampsiteStatus.REMOVED
        val owner = ownerById[inspectedCampsite.ownerId]

        ModalBottomSheet(
            onDismissRequest = {
                if (!isUpdating) {
                    inspectedCampsiteId = null
                }
            },
            sheetState = sheetState,
            containerColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = inspectedCampsite.name.ifBlank { "Untitled Campsite" },
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    CampsiteStatusBadge(status = inspectedCampsite.status)
                }

                HorizontalDivider()

                Text("Location: ${inspectedCampsite.location}")
                Text("Max Occupancy: ${inspectedCampsite.maxOccupancy}")
                Text(
                    "Price / Night: $" +
                            String.format(Locale.US, "%.2f", inspectedCampsite.pricePerNight)
                )
                Text("Campsite ID: ${inspectedCampsite.id}")
                Text(
                    "Owner: ${owner?.name?.ifBlank { null } ?: inspectedCampsite.ownerId} " +
                            "(${owner?.status?.name ?: "Unknown status"})"
                )
                if (inspectedCampsite.description.isNotBlank()) {
                    Text(
                        text = inspectedCampsite.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.DarkGray
                    )
                }

                Button(
                    enabled = !isUpdating,
                    onClick = { pendingToggleCampsite = inspectedCampsite },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isRemoved) DarkGreen else MaterialTheme.colorScheme.error,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                ) {
                    Text(if (isRemoved) "Restore Campsite" else "Remove Campsite")
                }

                OutlinedButton(
                    enabled = !isUpdating,
                    onClick = { inspectedCampsiteId = null },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                ) {
                    Text("Close")
                }
            }
        }
    }

    val target = pendingToggleCampsite
    if (target != null) {
        val willRemove = target.status != CampsiteStatus.REMOVED
        AlertDialog(
            onDismissRequest = { if (!isUpdating) pendingToggleCampsite = null },
            title = {
                Text(if (willRemove) "Remove Campsite?" else "Restore Campsite?")
            },
            text = {
                Text(
                    if (willRemove) {
                        "\"${target.name}\" will be marked as REMOVED and hidden from entrant browsing. " +
                                "Historical records are kept."
                    } else {
                        "\"${target.name}\" will be restored to ACTIVE status."
                    }
                )
            },
            confirmButton = {
                Button(
                    enabled = !isUpdating,
                    onClick = {
                        isUpdating = true
                        onToggleRemoved(target.id, willRemove) { result ->
                            isUpdating = false
                            pendingToggleCampsite = null
                            localFeedback = result.fold(
                                onSuccess = {
                                    if (willRemove) {
                                        "Removed \"${target.name}\"."
                                    } else {
                                        "Restored \"${target.name}\"."
                                    }
                                },
                                onFailure = { error ->
                                    error.message ?: "Failed to update campsite status."
                                }
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (willRemove) MaterialTheme.colorScheme.error else DarkGreen,
                        contentColor = Color.White
                    )
                ) {
                    if (isUpdating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                    } else {
                        Text(if (willRemove) "Remove" else "Restore")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isUpdating,
                    onClick = { pendingToggleCampsite = null }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

/**
 * Campsite status badge (displays ACTIVE or REMOVED)
 */
@Composable
private fun CampsiteStatusBadge(status: CampsiteStatus) {
    val (bgColor, textColor) = when (status) {
        CampsiteStatus.ACTIVE -> DarkGreen.copy(alpha = 0.14f) to DarkGreen
        CampsiteStatus.REMOVED -> Color(0xFFB00020).copy(alpha = 0.14f) to Color(0xFFB00020)
    }

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bgColor
    ) {
        Text(
            text = status.name,
            color = textColor,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}