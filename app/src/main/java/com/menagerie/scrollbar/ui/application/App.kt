package com.menagerie.scrollbar.ui.application

import android.graphics.ImageDecoder
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.menagerie.scrollbar.model.ShopperCard
import com.menagerie.scrollbar.ui.components.Carousel
import com.menagerie.scrollbar.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App(
    modifier: Modifier = Modifier,
    viewModel: MainViewModel = viewModel()
) {
    var cards by remember { mutableStateOf<List<ShopperCard>>(emptyList()) }
    val context = LocalContext.current

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            val source = ImageDecoder.createSource(context.contentResolver, it)
            val bitmap = ImageDecoder.decodeBitmap(source)
            cards = cards + ShopperCard("New Card", bitmap)
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = "Shopper Cards") }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { imagePickerLauncher.launch("image/*") }) {
                Icon(Icons.Default.Add, contentDescription = "Add a new shopper card")
            }
        }
    ) { paddingValues ->
        Box(modifier = Modifier.padding(paddingValues)) {
            Carousel(cards = cards)

            //TODO : Sort Codes somehow (see below)

            //TODO : NON LLM Based Text Reader for Label and ext info in screenshot (fill in stuff like where the card is from and the member number/name if its listed)

            //TODO : NON LLM Based Image Reader (Scrape the barcode portion out somehow)

            //TODO : Display Label, Barcode below, as spinning Carousal Widget

            //TODO : Long Press a specific barcode image in widget to open the full image / or open modified Composable view of image with ext info and label/barcode more organised than screenshot (standardise the views of the different shopper cards)
        }
    }
}