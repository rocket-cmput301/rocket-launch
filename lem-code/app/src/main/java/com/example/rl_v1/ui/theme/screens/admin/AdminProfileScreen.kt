package com.example.rl_v1.ui.theme.screens.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.LaunchedEffect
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
import com.example.rl_v1.model.UserProfile
import com.example.rl_v1.model.UserRole
import com.example.rl_v1.model.UserStatus
import com.example.rl_v1.ui.theme.components.ScreenHeader
import com.example.rl_v1.ui.theme.theme.Cream
import com.example.rl_v1.ui.theme.theme.DarkGreen
import com.example.rl_v1.ui.theme.theme.Forest
import com.example.rl_v1.ui.theme.theme.GreyGreen

private enum class RoleFilter(val label: String) {
    ALL("All Roles"),
    OWNER("Owners"),
    ENTRANT("Entrants"),
    ADMIN("Admins")
}

/**
 * Admin profile directory and moderation screen (`US 03.02.01`, `US 03.05.01`, `US 03.07.01`, `US 03.11.01`).
 * Fetches user profiles on entry/refresh and performs all search and status/role filtering in memory
 * to avoid extra Firestore reads.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminProfilesScreen(
    users: List<UserProfile>,
    allCampsites: List<Campsite>,
    currentUserId: String?,
    isLoading: Boolean,
    errorMessage: String?,
    onLoadUsers: () -> Unit,
    onToggleRemoved: (targetUserId: String, removed: Boolean, onResult: (Result<Unit>) -> Unit) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(Unit) {
        if (users.isEmpty()) {
            onLoadUsers()
        }
    }

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedStatus by rememberSaveable { mutableStateOf<UserStatus?>(null) }
    var selectedRole by rememberSaveable { mutableStateOf(RoleFilter.ALL) }

    var inspectedUserId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingConfirmUser by remember { mutableStateOf<UserProfile?>(null) }
    var isUpdatingStatus by remember { mutableStateOf(false) }
    var actionErrorMessage by remember { mutableStateOf<String?>(null) }

    val inspectedUser = remember(users, inspectedUserId) {
        users.firstOrNull { it.userId == inspectedUserId }
    }

    val filteredUsers = remember(users, searchQuery, selectedStatus, selectedRole) {
        val query = searchQuery.trim().lowercase()
        users.filter { profile ->
            val matchesStatus = selectedStatus == null || profile.status == selectedStatus
            val matchesRole = when (selectedRole) {
                RoleFilter.ALL -> true
                RoleFilter.OWNER -> profile.hasRole(UserRole.OWNER)
                RoleFilter.ENTRANT -> profile.hasRole(UserRole.ENTRANT)
                RoleFilter.ADMIN -> profile.hasRole(UserRole.ADMIN)
            }
            val matchesQuery = query.isEmpty() ||
                    profile.name.lowercase().contains(query) ||
                    profile.email.lowercase().contains(query) ||
                    profile.userId.lowercase().contains(query)

            matchesStatus && matchesRole && matchesQuery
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
                ScreenHeader("Manage Profiles")
            }

            IconButton(
                onClick = {
                    actionErrorMessage = null
                    onLoadUsers()
                },
                enabled = !isLoading && !isUpdatingStatus
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Refresh profiles"
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search name, email, or user ID") },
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

        // Status filter chips (in-memory)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            FilterChip(
                selected = selectedStatus == null,
                onClick = { selectedStatus = null },
                label = { Text("All (${users.size})") }
            )
            UserStatus.entries.forEach { status ->
                val count = users.count { it.status == status }
                FilterChip(
                    selected = selectedStatus == status,
                    onClick = {
                        selectedStatus = if (selectedStatus == status) null else status
                    },
                    label = { Text("${status.name} ($count)") }
                )
            }
        }

        // Role filter chips (in-memory)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            RoleFilter.entries.forEach { roleFilter ->
                FilterChip(
                    selected = selectedRole == roleFilter,
                    onClick = { selectedRole = roleFilter },
                    label = { Text(roleFilter.label) }
                )
            }
        }

        if (actionErrorMessage != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = actionErrorMessage!!,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        when {
            isLoading && users.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Forest)
                }
            }

            errorMessage != null && users.isEmpty() -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
                ) {
                    Text(
                        text = errorMessage,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedButton(onClick = onLoadUsers) {
                        Text("Retry")
                    }
                }
            }

            filteredUsers.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No matching profiles found.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = GreyGreen
                    )
                }
            }

            else -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredUsers, key = { it.userId }) { profile ->
                        ProfileDirectoryCard(
                            profile = profile,
                            isCurrentAdmin = profile.userId == currentUserId,
                            onClick = {
                                actionErrorMessage = null
                                inspectedUserId = profile.userId
                            }
                        )
                    }
                }
            }
        }
    }

    // Profile inspection bottom sheet
    if (inspectedUser != null) {
        val ownerCampsites = remember(allCampsites, inspectedUser.userId) {
            allCampsites.filter { it.ownerId == inspectedUser.userId }
        }
        val isSelf = inspectedUser.userId == currentUserId
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

        ModalBottomSheet(
            onDismissRequest = {
                if (!isUpdatingStatus) {
                    inspectedUserId = null
                }
            },
            sheetState = sheetState,
            containerColor = Color.White
        ) {
            ProfileInspectionSheetContent(
                profile = inspectedUser,
                ownerCampsites = ownerCampsites,
                isSelf = isSelf,
                isUpdating = isUpdatingStatus,
                onActionClick = { pendingConfirmUser = inspectedUser },
                onClose = { inspectedUserId = null }
            )
        }
    }

    // Confirmation dialog for Remove / Restore toggle
    val targetForDialog = pendingConfirmUser
    if (targetForDialog != null) {
        val isCurrentlyRemoved = targetForDialog.status == UserStatus.REMOVED
        val willRemove = !isCurrentlyRemoved
        val title = if (willRemove) "Remove Profile?" else "Restore Profile?"
        val body = if (willRemove) {
            "Remove ${targetForDialog.name.ifBlank { targetForDialog.userId }}? " +
                    "They will lose app access and any campsites they own will be hidden until restored."
        } else {
            "Restore ${targetForDialog.name.ifBlank { targetForDialog.userId }} back to ACTIVE status?"
        }

        AlertDialog(
            onDismissRequest = {
                if (!isUpdatingStatus) pendingConfirmUser = null
            },
            title = { Text(title) },
            text = { Text(body) },
            confirmButton = {
                Button(
                    onClick = {
                        isUpdatingStatus = true
                        actionErrorMessage = null
                        onToggleRemoved(targetForDialog.userId, willRemove) { result ->
                            isUpdatingStatus = false
                            pendingConfirmUser = null
                            result.onFailure { throwable ->
                                actionErrorMessage =
                                    throwable.localizedMessage ?: "Failed to update profile status."
                            }
                        }
                    },
                    enabled = !isUpdatingStatus,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (willRemove) MaterialTheme.colorScheme.error else DarkGreen
                    )
                ) {
                    if (isUpdatingStatus) {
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
                    onClick = { pendingConfirmUser = null },
                    enabled = !isUpdatingStatus
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ProfileDirectoryCard(
    profile: UserProfile,
    isCurrentAdmin: Boolean,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Cream),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = buildString {
                        append(profile.name.ifBlank { "Unnamed User" })
                        if (isCurrentAdmin) append(" (You)")
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.Black
                )
                StatusBadge(status = profile.status)
            }

            if (profile.email.isNotBlank()) {
                Text(
                    text = profile.email,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.DarkGray
                )
            }

            Text(
                text = "Roles: ${profile.role.joinToString(", ") { it.name }}",
                style = MaterialTheme.typography.bodySmall,
                color = GreyGreen
            )

            Text(
                text = "ID: ${profile.userId}",
                style = MaterialTheme.typography.labelSmall,
                color = GreyGreen
            )
        }
    }
}

@Composable
private fun ProfileInspectionSheetContent(
    profile: UserProfile,
    ownerCampsites: List<Campsite>,
    isSelf: Boolean,
    isUpdating: Boolean,
    onActionClick: () -> Unit,
    onClose: () -> Unit
) {
    val isRemoved = profile.status == UserStatus.REMOVED

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = profile.name.ifBlank { "Unnamed User" },
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            StatusBadge(status = profile.status)
        }

        HorizontalDivider()

        DetailRow(label = "User ID", value = profile.userId)
        DetailRow(label = "Email", value = profile.email.ifBlank { "Not provided" })
        DetailRow(label = "Phone", value = profile.phone.ifBlank { "Not provided" })
        DetailRow(
            label = "Roles",
            value = profile.role.joinToString(", ") { it.name }
        )

        if (profile.hasRole(UserRole.OWNER) || ownerCampsites.isNotEmpty()) {
            HorizontalDivider()
            Text(
                text = "Owned Campsites (${ownerCampsites.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            if (ownerCampsites.isEmpty()) {
                Text(
                    text = "No registered campsites.",
                    style = MaterialTheme.typography.bodySmall,
                    color = GreyGreen
                )
            } else {
                ownerCampsites.forEach { campsite ->
                    Text(
                        text = "• ${campsite.name} (${campsite.location})",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        if (isSelf) {
            Text(
                text = "You cannot remove your own active admin profile.",
                style = MaterialTheme.typography.bodySmall,
                color = GreyGreen
            )
        } else {
            Button(
                onClick = onActionClick,
                enabled = !isUpdating,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isRemoved) DarkGreen else MaterialTheme.colorScheme.error
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (isRemoved) "Restore Profile" else "Remove Profile")
            }
        }

        OutlinedButton(
            onClick = onClose,
            enabled = !isUpdating,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Close")
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = GreyGreen
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun StatusBadge(status: UserStatus) {
    val (bgColor, textColor) = when (status) {
        UserStatus.ACTIVE -> DarkGreen.copy(alpha = 0.14f) to DarkGreen
        UserStatus.DELETED -> Color.Gray.copy(alpha = 0.16f) to Color.DarkGray
        UserStatus.REMOVED -> Color(0xFFB00020).copy(alpha = 0.14f) to Color(0xFFB00020)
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