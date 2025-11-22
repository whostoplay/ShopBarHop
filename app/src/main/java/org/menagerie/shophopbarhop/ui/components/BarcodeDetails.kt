package org.menagerie.shophopbarhop.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import org.menagerie.shophopbarhop.model.ScannedBarcode

/**
 * A composable that displays the details of a scanned barcode.
 *
 * This composable shows the barcode image, its content, and an editable field for its name.
 * The barcode image is displayed with a fixed aspect ratio to prevent distortion.
 *
 * @param barcode The [ScannedBarcode] to display.
 * @param onNameChange A callback that is invoked when the user saves a new name for the barcode.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarcodeDetails(
    barcode: ScannedBarcode,
    onNameChange: (String) -> Unit
) {
    var name by remember(barcode.content) { mutableStateOf(barcode.name ?: "") }

    Column(
        modifier = Modifier.padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val imageBitmap = remember(barcode.image) {
            BitmapFactory.decodeByteArray(barcode.image, 0, barcode.image.size).asImageBitmap()
        }
        Image(
            bitmap = imageBitmap,
            contentDescription = name,
            // Enforce a 2:1 aspect ratio
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f), 
            // Ensure the barcode fits without distortion
            contentScale = ContentScale.Fit
        )
        Spacer(modifier = Modifier.height(16.dp))
        TextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Card Name") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = barcode.content)
        Spacer(modifier = Modifier.height(8.dp))
        Button(onClick = { onNameChange(name) }) {
            Text("Save Name")
        }

    }
}
