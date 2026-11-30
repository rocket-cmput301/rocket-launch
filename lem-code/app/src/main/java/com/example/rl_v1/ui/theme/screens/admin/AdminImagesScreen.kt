package com.example.rl_v1.ui.theme.screens.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.rememberAsyncImagePainter
import com.example.rl_v1.model.AdminImageFolder
import com.example.rl_v1.model.Campsite
import com.example.rl_v1.model.ModeratedImageItem
import com.example.rl_v1.model.UserProfile
import com.example.rl_v1.ui.theme.components.ScreenHeader
import com.example.rl_v1.ui.theme.theme.Cream
import com.example.rl_v1.ui.theme.theme.DarkGreen
import com.example.rl_v1.ui.theme.theme.Forest
import com.example.rl_v1.ui.theme.theme.GreyGreen
import java.util.Locale

private enum class ImageFolderFilter(val label: String) {
    ALL("All"),
    CAMPSITE_IMAGES("Campsite Images"),
    PROFILE_PICTURES("Profile Pictures")
}

/**
 * Screen for browsing and moderating uploaded images in Firebase Storage
 * and conditionally clearing matching Firestore image references.
 * @param images The list of images to display.
 * @param campsites The list of campsites to link to.
 * @param users The list of users to link to.
 * @param isLoading Whether images are currently being loaded.
 * @param errorMessage The error message to display if loading images fails.
 * @param onLoadImages Refreshes the image list.
 * @param onRemoveImage Deletes the image file from Firebase Storage and clears `imageUrl`
 * or `photoUrl` in Firestore ONLY if the current field value matches the removed image.
 * @param onBack Returns to the previous screen.
 * @param modifier Modifier for styling.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminImagesScreen(
    images: List<ModeratedImageItem>,
    campsites: List<Campsite> = emptyList(),
    users: List<UserProfile> = emptyList(),
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onLoadImages: () -> Unit,
    onRemoveImage: (
        item: ModeratedImageItem,
        onResult: (Result<Unit>) -> Unit
    ) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    // Only fetch on initial entry when no items are cached yet; manual Refresh calls onLoadImages() directly.
    LaunchedEffect(Unit) {
        if (images.isEmpty()) {
            onLoadImages()
        }
    }

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable { mutableStateOf(ImageFolderFilter.ALL) }
    var inspectedPath by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingRemoveItem by remember { mutableStateOf<ModeratedImageItem?>(null) }
    var isRemoving by remember { mutableStateOf(false) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var isErrorFeedback by remember { mutableStateOf(false) }

    val campsiteById = remember(campsites) { campsites.associateBy { it.id } }
    val userById = remember(users) { users.associateBy { it.userId } }

    val inspectedItem = remember(images, inspectedPath) {
        images.firstOrNull { it.fullPath == inspectedPath }
    }

    val filteredImages = remember(images, searchQuery, selectedFilter, campsiteById, userById) {
        val needle = searchQuery.trim().lowercase(Locale.US)
        images.filter { item ->
            val matchesFolder = when (selectedFilter) {
                ImageFolderFilter.ALL -> true
                ImageFolderFilter.CAMPSITE_IMAGES -> item.folder == AdminImageFolder.CAMPSITE_IMAGES
                ImageFolderFilter.PROFILE_PICTURES -> item.folder == AdminImageFolder.PROFILE_PICTURES
            }
            if (!matchesFolder) return@filter false

            if (needle.isEmpty()) return@filter true

            val linkedCampsiteName = item.campsiteId?.let { campsiteById[it]?.name }.orEmpty()
            val linkedUserName = item.userId?.let { userById[it]?.name }.orEmpty()

            item.fileName.lowercase(Locale.US).contains(needle) ||
                    item.fullPath.lowercase(Locale.US).contains(needle) ||
                    (item.campsiteId?.lowercase(Locale.US)?.contains(needle) == true) ||
                    (item.userId?.lowercase(Locale.US)?.contains(needle) == true) ||
                    linkedCampsiteName.lowercase(Locale.US).contains(needle) ||
                    linkedUserName.lowercase(Locale.US).contains(needle)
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
                ScreenHeader("Moderate Images")
            }

            IconButton(
                onClick = {
                    feedbackMessage = null
                    isErrorFeedback = false
                    onLoadImages()
                },
                enabled = !isLoading && !isRemoving
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Refresh images"
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search file name, path, campsite, or user") },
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
            ImageFolderFilter.entries.forEach { filter ->
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { selectedFilter = filter },
                    label = { Text(filter.label) }
                )
            }
        }

        if (!feedbackMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = feedbackMessage!!,
                style = MaterialTheme.typography.bodySmall,
                color = if (isErrorFeedback) MaterialTheme.colorScheme.error else Forest
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        when {
            isLoading && images.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Forest)
                }
            }

            errorMessage != null && images.isEmpty() -> {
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
                    OutlinedButton(onClick = onLoadImages) {
                        Text("Retry")
                    }
                }
            }

            filteredImages.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No images match the current filter.",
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
                    items(filteredImages, key = { it.fullPath }) { item ->
                        val linkedLabel = when (item.folder) {
                            AdminImageFolder.CAMPSITE_IMAGES -> {
                                item.campsiteId?.let { id ->
                                    val name = campsiteById[id]?.name?.takeIf { it.isNotBlank() }
                                    name?.let { "Campsite: $it ($id)" } ?: "Campsite ID: $id"
                                } ?: "Folder: campsite_images"
                            }
                            AdminImageFolder.PROFILE_PICTURES -> {
                                item.userId?.let { id ->
                                    val name = userById[id]?.name?.takeIf { it.isNotBlank() }
                                    name?.let { "User: $it ($id)" } ?: "User ID: $id"
                                } ?: "Folder: profile_pictures"
                            }
                        }

                        ModeratedImageCard(
                            item = item,
                            linkedLabel = linkedLabel,
                            onClick = {
                                feedbackMessage = null
                                isErrorFeedback = false
                                inspectedPath = item.fullPath
                            }
                        )
                    }
                }
            }
        }
    }

    if (inspectedItem != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val linkedCampsite = inspectedItem.campsiteId?.let { campsiteById[it] }
        val linkedUser = inspectedItem.userId?.let { userById[it] }

        ModalBottomSheet(
            onDismissRequest = {
                if (!isRemoving) {
                    inspectedPath = null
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
                        text = inspectedItem.fileName,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    FolderBadge(folder = inspectedItem.folder)
                }

                Image(
                    painter = rememberAsyncImagePainter(model = inspectedItem.downloadUrl),
                    contentDescription = inspectedItem.fileName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Cream)
                )

                HorizontalDivider()

                ImageDetailRow(label = "Storage Path", value = inspectedItem.fullPath)
                when (inspectedItem.folder) {
                    AdminImageFolder.CAMPSITE_IMAGES -> {
                        ImageDetailRow(
                            label = "Campsite ID",
                            value = inspectedItem.campsiteId ?: "Root / Unassigned"
                        )
                        if (linkedCampsite != null) {
                            ImageDetailRow(
                                label = "Campsite",
                                value = "${linkedCampsite.name} (${linkedCampsite.location})"
                            )
                        }
                    }
                    AdminImageFolder.PROFILE_PICTURES -> {
                        ImageDetailRow(
                            label = "User ID",
                            value = inspectedItem.userId ?: "Unassigned"
                        )
                        if (linkedUser != null) {
                            ImageDetailRow(
                                label = "User",
                                value = linkedUser.name.ifBlank { linkedUser.userId }
                            )
                        }
                    }
                }

                Button(
                    enabled = !isRemoving,
                    onClick = { pendingRemoveItem = inspectedItem },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                ) {
                    Text("Remove Image")
                }

                OutlinedButton(
                    enabled = !isRemoving,
                    onClick = { inspectedPath = null },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                ) {
                    Text("Close")
                }
            }
        }
    }

    val target = pendingRemoveItem
    if (target != null) {
        AlertDialog(
            onDismissRequest = { if (!isRemoving) pendingRemoveItem = null },
            title = { Text("Remove Image?") },
            text = {
                Text(
                    "Delete \"${target.fileName}\" from storage? " +
                            "Any active campsite or profile image pointer matching this file will also be cleared."
                )
            },
            confirmButton = {
                Button(
                    enabled = !isRemoving,
                    onClick = {
                        isRemoving = true
                        feedbackMessage = null
                        isErrorFeedback = false
                        onRemoveImage(target) { result ->
                            isRemoving = false
                            pendingRemoveItem = null
                            result.fold(
                                onSuccess = {
                                    inspectedPath = null
                                    isErrorFeedback = false
                                    feedbackMessage = "Removed \"${target.fileName}\"."
                                },
                                onFailure = { error ->
                                    isErrorFeedback = true
                                    feedbackMessage =
                                        error.localizedMessage ?: "Failed to remove image."
                                }
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = Color.White
                    )
                ) {
                    if (isRemoving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                    } else {
                        Text("Remove")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isRemoving,
                    onClick = { pendingRemoveItem = null }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ModeratedImageCard(
    item: ModeratedImageItem,
    linkedLabel: String,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Cream),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = rememberAsyncImagePainter(model = item.downloadUrl),
                contentDescription = item.fileName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(68.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.LightGray.copy(alpha = 0.3f))
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.fileName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    FolderBadge(folder = item.folder)
                }

                Text(
                    text = linkedLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.DarkGray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = item.fullPath,
                    style = MaterialTheme.typography.labelSmall,
                    color = GreyGreen,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ImageDetailRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = GreyGreen
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.Black
        )
    }
}

@Composable
private fun FolderBadge(folder: AdminImageFolder) {
    val (bgColor, textColor) = when (folder) {
        AdminImageFolder.CAMPSITE_IMAGES -> DarkGreen.copy(alpha = 0.14f) to DarkGreen
        AdminImageFolder.PROFILE_PICTURES -> Forest.copy(alpha = 0.14f) to Forest
    }

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bgColor
    ) {
        Text(
            text = folder.label,
            color = textColor,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}