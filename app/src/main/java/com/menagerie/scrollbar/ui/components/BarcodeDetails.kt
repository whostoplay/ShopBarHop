package com.menagerie.scrollbar.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.menagerie.scrollbar.model.ScannedBarcode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarcodeDetails(barcode: ScannedBarcode, onNameChange: (String) -> Unit) {
    Column(
        modifier = Modifier.padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            bitmap = barcode.image.asImageBitmap(),
            contentDescription = barcode.name ?: "Barcode",
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f), // Enforce a 2:1 aspect ratio
            contentScale = ContentScale.Fit // Ensure the barcode fits without distortion
        )
        Spacer(modifier = Modifier.height(16.dp))
        TextField(
            value = barcode.name ?: "",
            onValueChange = onNameChange,
            label = { Text("Card Name") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = barcode.content)
    }
}
