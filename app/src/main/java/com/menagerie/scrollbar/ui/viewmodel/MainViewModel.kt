package com.menagerie.scrollbar.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.menagerie.scrollbar.model.ShopperCard
import com.menagerie.scrollbar.util.BarcodeScanner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MainViewModel : ViewModel() {

    private val _cards = MutableStateFlow<List<ShopperCard>>(emptyList())
    val cards = _cards.asStateFlow()

    private val barcodeScanner = BarcodeScanner()

    fun onImageSelected(uri: Uri?, context: Context) {
        if (uri == null) {
            Log.d("MainViewModel", "Image selection cancelled or URI is null.")
            return
        }
        Log.d("MainViewModel", "Image selected with URI: $uri")

        viewModelScope.launch {
            try {
                Log.d("MainViewModel", "Starting image decoding...")
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                val bitmap = ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
                Log.d("MainViewModel", "Image decoded successfully. Bitmap dimensions: ${bitmap.width}x${bitmap.height}")

                Log.d("MainViewModel", "Calling barcodeScanner.scanBarcode()...")
                val barcodeBitmap = barcodeScanner.scanBarcode(bitmap)
                Log.d("MainViewModel", "barcodeScanner.scanBarcode() returned.")

                val finalBitmap = barcodeBitmap ?: bitmap
                _cards.value = _cards.value + ShopperCard("New Card", finalBitmap)
                Log.d("MainViewModel", "Shopper card added to UI.")

            } catch (e: Exception) {
                Log.e("MainViewModel", "Error during image processing pipeline.", e)
            }
        }
    }
}