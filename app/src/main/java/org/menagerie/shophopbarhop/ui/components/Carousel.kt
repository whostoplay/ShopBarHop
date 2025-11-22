package org.menagerie.shophopbarhop.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import org.menagerie.shophopbarhop.model.ScannedBarcode

/**
 * A composable that displays a carousel of barcodes.
 *
 * This composable adapts to the screen orientation, displaying a vertical list in portrait mode and a
 * horizontal list in landscape mode.
 *
 * @param barcodes The list of barcodes to display.
 * @param onBarcodeClick A callback that is invoked when a barcode is clicked.
 */
@Composable
fun Carousel(barcodes: List<ScannedBarcode>, onBarcodeClick: (ScannedBarcode) -> Unit) {
    BoxWithConstraints {
        val isPortrait = maxWidth < maxHeight
        if (isPortrait) {
            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                items(barcodes) { barcode ->
                    BarcodeItem(
                        barcode = barcode,
                        onBarcodeClick = onBarcodeClick,
                        isPortrait = true
                    )
                }
            }
        } else { // Landscape
            LazyRow {
                items(barcodes) { barcode ->
                    BarcodeItem(
                        barcode = barcode,
                        onBarcodeClick = onBarcodeClick,
                        isPortrait = false
                    )
                }
            }
        }
    }
}

/**
 * A composable that displays a single barcode item.
 *
 * @param barcode The barcode to display.
 * @param onBarcodeClick A callback that is invoked when the barcode is clicked.
 * @param isPortrait Whether the device is in portrait orientation.
 */
@Composable
fun BarcodeItem(
    barcode: ScannedBarcode,
    onBarcodeClick: (ScannedBarcode) -> Unit,
    isPortrait: Boolean
) {
    val imageModifier = if (isPortrait) {
        Modifier
            .fillMaxWidth()
            .aspectRatio(2f)
    } else {
        Modifier
            .height(100.dp)
            .aspectRatio(2f)
    }

    Column(
        modifier = Modifier
            .padding(16.dp)
            .clickable { onBarcodeClick(barcode) },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val imageBitmap = remember(barcode.image) {
            BitmapFactory.decodeByteArray(barcode.image, 0, barcode.image.size).asImageBitmap()
        }
        Image(
            bitmap = imageBitmap,
            contentDescription = barcode.name ?: "Barcode",
            modifier = imageModifier,
            contentScale = ContentScale.Fit
        )
        Text(text = barcode.name ?: barcode.content)
    }
}
