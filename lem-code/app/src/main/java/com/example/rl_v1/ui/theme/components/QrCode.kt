package com.example.rl_v1.ui.theme.components

import com.example.rl_v1.model.Campsite
import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter

/**
 * Turns [text] into a black and white QR code picture, [size] pixels wide and tall.
 * ZXing gives back a grid of squares; each square that is "on" becomes a black pixel.
 */
fun qrCodeBitmap(text: String, size: Int = 512): Bitmap {
    val grid = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size)
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.RGB_565)
    for (x in 0 until size) {
        for (y in 0 until size) {
            if (grid.get(x, y)) {
                bitmap.setPixel(x, y, Color.BLACK)
            } else {
                bitmap.setPixel(x, y, Color.WHITE)
            }
        }
    }
    return bitmap
}

/**
 * The QR code for one campsite. It holds the campsite's id, which is already unique,
 * so the in-app scanner can open that campsite's details.
 */
@Composable
fun CampsiteQrCode(campsiteId: String, modifier: Modifier = Modifier) {
    // Only make the picture again if the campsite changes.
    val bitmap = remember(campsiteId) { qrCodeBitmap(campsiteId) }
    Image(
        bitmap = bitmap.asImageBitmap(),
        contentDescription = "QR code for this campsite",
        modifier = modifier.size(220.dp)
    )
}

/**
 * The campsite a scanned QR code points to, or null if it isn't one of ours.
 * Our QR codes hold just the campsite's id (see [CampsiteQrCode]).
 */
fun campsiteFromQr(scanned: String, campsites: List<Campsite>): Campsite? {
    val id = scanned.trim()
    for (campsite in campsites) {
        if (campsite.id.isNotEmpty() && campsite.id == id) {
            return campsite
        }
    }
    return null
}
