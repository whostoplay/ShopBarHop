package org.menagerie.shophopbarhop.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import kotlinx.coroutines.launch
import org.menagerie.shophopbarhop.ui.components.BarcodeDetails
import org.menagerie.shophopbarhop.ui.components.Carousel
import org.menagerie.shophopbarhop.ui.navigation.Screen
import org.menagerie.shophopbarhop.ui.viewmodel.MainViewModel

/**
 * A composable that represents the home screen of the application.
 *
 * This screen displays a carousel of saved barcodes. When a barcode is selected, it shows the
 * details of that barcode. A floating action button provides options to add a new barcode by
 * importing an image or scanning with the camera.
 *
 * @param viewModel The view model for the home screen.
 * @param navController The navigation controller for handling navigation to other screens.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun HomeScreen(
    viewModel: MainViewModel = viewModel(),
    navController: NavController
) {
    val barcodes by viewModel.barcodes.collectAsState(initial = emptyList())
    val selectedBarcodeContent by viewModel.selectedBarcodeContent.collectAsState()
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var showBottomSheet by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState()
    val scope = rememberCoroutineScope()

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri -> viewModel.onImageSelected(uri, context) }
    )

    Box(modifier = Modifier.fillMaxSize()) {
        val selectedBarcode = barcodes.find { it.content == selectedBarcodeContent }

        if (selectedBarcode != null) {
            BackHandler {
                viewModel.onBarcodeSelected(null)
            }
            BarcodeDetails(
                barcode = selectedBarcode,
                onNameChange = { newName ->
                    viewModel.onBarcodeNameChanged(selectedBarcode, newName)
                    keyboardController?.hide()
                    Toast.makeText(context, "Name Saved!", Toast.LENGTH_SHORT).show()
                }
            )
        } else {
            Carousel(barcodes = barcodes, onBarcodeClick = { viewModel.onBarcodeSelected(it.content) })
        }

        if (selectedBarcodeContent == null) {
            FloatingActionButton(
                onClick = { showBottomSheet = true },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add a new shopper card")
            }
        }
    }

    if (showBottomSheet) {
        ModalBottomSheet(
            onDismissRequest = { showBottomSheet = false },
            sheetState = sheetState
        ) {
            Column {
                ListItem(
                    headlineContent = { Text("Import Barcode") },
                    leadingContent = {
                        Icon(
                            Icons.Default.PhotoLibrary,
                            contentDescription = "Import from gallery"
                        )
                    },
                    modifier = Modifier.clickable {
                        showBottomSheet = false
                        imagePickerLauncher.launch(arrayOf("image/*"))
                    }
                )
                ListItem(
                    headlineContent = { Text("Scan New Barcode") },
                    leadingContent = {
                        Icon(
                            Icons.Default.CameraAlt,
                            contentDescription = "Scan with camera"
                        )
                    },
                    modifier = Modifier.clickable {
                        scope.launch { sheetState.hide() }.invokeOnCompletion {
                            if (!sheetState.isVisible) {
                                showBottomSheet = false
                            }
                            navController.navigate(Screen.Camera.route)
                        }
                    }
                )
            }
        }
    }
}
