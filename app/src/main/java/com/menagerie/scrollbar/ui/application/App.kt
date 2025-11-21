package com.menagerie.scrollbar.ui.application

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.lifecycle.viewmodel.compose.viewModel
import com.menagerie.scrollbar.ui.components.BarcodeDetails
import com.menagerie.scrollbar.ui.components.Carousel
import com.menagerie.scrollbar.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun App(
    modifier: Modifier = Modifier,
    viewModel: MainViewModel = viewModel()
) {
    val barcodes by viewModel.barcodes.collectAsState(initial = emptyList())
    val context = LocalContext.current
    var selectedBarcodeContent by remember { mutableStateOf<String?>(null) }
    val keyboardController = LocalSoftwareKeyboardController.current

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        viewModel.onImageSelected(uri, context)
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = "Shopper Cards") },
                actions = {
                    val selectedBarcode = barcodes.find { it.content == selectedBarcodeContent }
                    if (selectedBarcode != null) {
                        IconButton(onClick = {
                            viewModel.deleteBarcode(selectedBarcode)
                            selectedBarcodeContent = null
                            Toast.makeText(context, "Barcode deleted", Toast.LENGTH_SHORT).show()
                        }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete barcode")
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            if (selectedBarcodeContent == null) {
                FloatingActionButton(onClick = { imagePickerLauncher.launch("image/*") }) {
                    Icon(Icons.Default.Add, contentDescription = "Add a new shopper card")
                }
            }
        }
    ) { paddingValues ->
        Box(modifier = Modifier.padding(paddingValues)) {
            val selectedBarcode = barcodes.find { it.content == selectedBarcodeContent }

            if (selectedBarcode != null) {
                BackHandler {
                    selectedBarcodeContent = null
                }
                BarcodeDetails(
                    barcode = selectedBarcode,
                    onNameChange = {
                        newName ->
                        viewModel.onBarcodeNameChanged(selectedBarcode, newName)
                        keyboardController?.hide()
                        Toast.makeText(context, "Name Saved!", Toast.LENGTH_SHORT).show()
                    }
                )
            } else {
                Carousel(barcodes = barcodes, onBarcodeClick = { selectedBarcodeContent = it.content })
            }
        }
    }
}
