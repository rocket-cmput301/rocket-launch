package com.example.rl_v1.ui.theme.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.rl_v1.ui.theme.components.CampsiteImage
import com.example.rl_v1.ui.theme.components.PrimaryClickableText
import com.example.rl_v1.ui.theme.theme.DarkGreen

/**
 * Campsite photo section shared by the register and edit forms: a full-width rounded frame
 * showing [imageUrl] (a download URL or a picked local content Uri, or the placeholder when null),
 * an "Upload Image" link that opens the system photo picker, and a "Remove Image" link while
 * there is an image. Stateless: the caller keeps [imageUrl].
 *
 * @param onImagePicked called with the picked local image's Uri.
 * @param onImageRemoved called when "Remove Image" is tapped.
 */
@Composable
fun CampsiteImageField(
    imageUrl: String?,
    onImagePicked: (Uri) -> Unit,
    onImageRemoved: () -> Unit,
    modifier: Modifier = Modifier
) {
    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) onImagePicked(uri)
    }

    Column(modifier) {
        CampsiteImage(
            imageUrl = imageUrl,
            contentDescription = "Campsite photo",
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .clip(RoundedCornerShape(20.dp))
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PrimaryClickableText(
                text = "Upload Image",
                textColor = DarkGreen,
                onClick = {
                    imagePicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                }
            )
            if (!imageUrl.isNullOrBlank()) {
                PrimaryClickableText(
                    text = "Remove Image",
                    textColor = DarkGreen,
                    onClick = onImageRemoved
                )
            }
        }
    }
}
