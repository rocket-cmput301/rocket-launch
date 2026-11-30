package com.example.rl_v1.ui.theme.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rl_v1.model.Campsite
import com.example.rl_v1.ui.theme.theme.DarkGreen
import com.example.rl_v1.ui.theme.theme.Forest
import com.example.rl_v1.ui.theme.theme.Rlv1Theme
import java.util.Locale

/** e.g. "$65.00 / night". */
fun priceText(pricePerNight: Double): String =
    "\$" + String.format(Locale.US, "%.2f", pricePerNight) + " / night"

/** e.g. "$65", or "$65.50" when there are cents. */
fun dollarAmount(price: Double): String =
    "\$" + (
        if (price % 1.0 == 0.0) String.format(Locale.US, "%.0f", price)
        else String.format(Locale.US, "%.2f", price)
    )

/**
 * One campsite as a white rounded card: photo thumbnail on the left, then the name and
 * "$65 per night". The caller sets the width through [modifier] and spaces the cards.
 * [onClick] makes the whole card tappable, and [trailing] adds an optional action
 * (such as a Book button) at the end of the row.
 */
@Composable
fun CampsiteCard(
    campsite: Campsite,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val shape = RoundedCornerShape(24.dp)
    val cardModifier = modifier
        .clip(shape)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)

    Surface(
        modifier = cardModifier,
        shape = shape,
        color = Color.White
    ) {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CampsiteImage(
                imageUrl = campsite.imageUrl,
                contentDescription = null, // the name is read out right next to it
                modifier = Modifier
                    .size(width = 84.dp, height = 80.dp)
                    .clip(RoundedCornerShape(16.dp)),
                placeholderIconSize = 32.dp
            )
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = campsite.name,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Forest,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${dollarAmount(campsite.pricePerNight)} per night",
                    fontSize = 16.sp,
                    color = DarkGreen
                )
            }
            CampsiteStatusBadge(campsite.status)
            trailing?.invoke()
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF7F6F1, name = "CampsiteCard")
@Composable
private fun CampsiteCardPreview() {
    Rlv1Theme(dynamicColor = false) {
        Column(
            Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CampsiteCard(
                Campsite(name = "Pine & Sky Camp", pricePerNight = 65.0),
                Modifier.fillMaxWidth(),
                onClick = {}
            )
            CampsiteCard(
                Campsite(name = "A very long campsite name that will not fit", pricePerNight = 42.5),
                Modifier.fillMaxWidth(),
                onClick = {}
            )
        }
    }
}




//OLD CampsiteCard ================================================================
//@Composable
//fun CampsiteCard(
//    campsite: Campsite,
//    modifier: Modifier = Modifier,
//    onClick: (() -> Unit)? = null,
//    trailing: (@Composable () -> Unit)? = null
//) {
//    val cardModifier =
//        if (onClick != null) modifier.clickable(onClick = onClick) else modifier
//
//    OutlinedCard(modifier = cardModifier) {
//        Row(
//            Modifier.padding(16.dp),
//            verticalAlignment = Alignment.CenterVertically
//        ) {
//            Column(
//                Modifier.weight(1f),
//                verticalArrangement = Arrangement.spacedBy(4.dp)
//            ) {
//                CampsiteSummary(campsite)
//                Text(
//                    priceText(campsite.pricePerNight),
//                    style = MaterialTheme.typography.labelLarge
//                )
//            }
//            trailing?.invoke()
//        }
//    }
//}