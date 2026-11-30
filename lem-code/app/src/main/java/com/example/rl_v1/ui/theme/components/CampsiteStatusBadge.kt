package com.example.rl_v1.ui.theme.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.rl_v1.model.CampsiteStatus
import com.example.rl_v1.ui.theme.theme.DarkGreen

/**
 * Campsite status badge (displays ACTIVE or REMOVED)
 * @param status The campsite status.
 */
@Composable
fun CampsiteStatusBadge(status: CampsiteStatus) {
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