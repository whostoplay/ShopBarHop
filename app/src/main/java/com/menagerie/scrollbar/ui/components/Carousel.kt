package com.menagerie.scrollbar.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import com.menagerie.scrollbar.model.ScannedBarcode

@Composable
fun Carousel(barcodes: List<ScannedBarcode>, onBarcodeClick: (ScannedBarcode) -> Unit) {
    LazyRow {
        items(barcodes) { barcode ->
            BarcodeItem(barcode = barcode, onBarcodeClick = onBarcodeClick)
        }
    }
}

@Composable
fun BarcodeItem(barcode: ScannedBarcode, onBarcodeClick: (ScannedBarcode) -> Unit) {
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
            modifier = Modifier
                .height(100.dp)
                .aspectRatio(2f), // Enforce a 2:1 aspect ratio
            contentScale = ContentScale.Fit // Ensure the barcode fits without distortion
        )
        Text(text = barcode.name ?: barcode.content)
    }
}
