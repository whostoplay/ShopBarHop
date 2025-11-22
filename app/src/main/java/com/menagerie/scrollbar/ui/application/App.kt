//STYLE : NO LLM
//STYLE : NO EXTERNAL STORAGE/COLLECTION
//STYLE : COMPLETE USER CONTROL OF DATA. Scrape everything, let users delete anything.
//STYLE : MODEL-VIEW-VIEWMODEL
//STYLE : KEEP APP.KT CLEAN

package com.menagerie.scrollbar.ui.application

import android.widget.Toast
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.menagerie.scrollbar.ui.navigation.NavGraph
import com.menagerie.scrollbar.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App(
    modifier: Modifier = Modifier,
    viewModel: MainViewModel = viewModel()
) {
    val barcodes by viewModel.barcodes.collectAsState(initial = emptyList())
    val selectedBarcodeContent by viewModel.selectedBarcodeContent.collectAsState()
    val context = LocalContext.current

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = "Shop//Bar//Hop") },
                actions = {
                    val selectedBarcode = barcodes.find { it.content == selectedBarcodeContent }
                    if (selectedBarcode != null) {
                        IconButton(onClick = {
                            viewModel.deleteBarcode(selectedBarcode)
                            Toast.makeText(context, "Barcode deleted", Toast.LENGTH_SHORT).show()
                        }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete barcode")
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        NavGraph(
            modifier = Modifier.padding(paddingValues),
            viewModel = viewModel
        )
    }
}