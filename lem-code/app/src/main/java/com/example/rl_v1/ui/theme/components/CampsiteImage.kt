package com.example.rl_v1.ui.theme.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Landscape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import com.example.rl_v1.ui.theme.theme.DarkGreen
import com.example.rl_v1.ui.theme.theme.LightGreen

/**
 * A campsite photo loaded from [imageUrl], cropped to fill [modifier]'s size.
 * The caller sets the size and shape (e.g. with `Modifier.clip`).
 *
 * Shows [CampsiteImagePlaceholder] when there is no URL, while loading, and if loading fails.
 */
@Composable
fun CampsiteImage(
    imageUrl: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    placeholderIconSize: Dp = 48.dp
) {
    if (imageUrl.isNullOrBlank()) {
        CampsiteImagePlaceholder(modifier, placeholderIconSize)
    } else {
        SubcomposeAsyncImage(
            model = imageUrl,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier,
            loading = { CampsiteImagePlaceholder(Modifier.fillMaxSize(), placeholderIconSize) },
            error = { CampsiteImagePlaceholder(Modifier.fillMaxSize(), placeholderIconSize) }
        )
    }
}

/** Light green box with a landscape icon, shown when there is no campsite photo to display. */
@Composable
fun CampsiteImagePlaceholder(modifier: Modifier = Modifier, iconSize: Dp = 48.dp) {
    Box(
        modifier = modifier.background(LightGreen),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.Landscape,
            contentDescription = null,
            tint = DarkGreen,
            modifier = Modifier.size(iconSize)
        )
    }
}
