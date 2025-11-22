//STYLE : NO LLM
//STYLE : NO EXTERNAL STORAGE/COLLECTION
//STYLE : COMPLETE USER CONTROL OF DATA. Scrape everything, let users delete anything.
//STYLE : MODEL-VIEW-VIEWMODEL
//STYLE : KEEP APP.KT CLEAN

package com.menagerie.scrollbar.ui.viewmodel

import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.Rect
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.menagerie.scrollbar.R
import com.menagerie.scrollbar.database.AppDatabase
import com.menagerie.scrollbar.model.ScannedBarcode
import com.menagerie.scrollbar.util.BarcodeScanner
import com.menagerie.scrollbar.widget.BarcodeWidgetProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.min

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val barcodeDao = AppDatabase.getDatabase(application).barcodeDao()
    val barcodes: Flow<List<ScannedBarcode>> = barcodeDao.getAllBarcodes()

    private val _selectedBarcodeContent = MutableStateFlow<String?>(null)
    val selectedBarcodeContent: StateFlow<String?> = _selectedBarcodeContent.asStateFlow()

    private val barcodeScanner = BarcodeScanner()

    fun onBarcodeSelected(content: String?) {
        _selectedBarcodeContent.value = content
    }

    @Suppress("DEPRECATION")
    private fun notifyWidgetDataChanged() {
        val appWidgetManager = AppWidgetManager.getInstance(getApplication())
        val componentName = ComponentName(getApplication(), BarcodeWidgetProvider::class.java)
        val appWidgetIds = appWidgetManager.getAppWidgetIds(componentName)
        appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetIds, R.id.barcode_widget_layout)
    }

    private fun countMeaningfulWords(text: String): Int {
        return text.split(Regex("\\s+")).count { it.count { char -> char.isLetter() } > 1 }
    }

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
                processBitmap(bitmap)
            } catch (e: Exception) {
                Log.e("MainViewModel", "Error during image processing pipeline.", e)
            }
        }
    }

    fun onBitmapSelected(bitmap: Bitmap, context: Context) {
        viewModelScope.launch {
            try {
                processBitmap(bitmap)
            } catch (e: Exception) {
                Log.e("MainViewModel", "Error during image processing pipeline.", e)
            }
        }
    }

    private fun resizeBitmap(bitmap: Bitmap, maxHeight: Int = 240): Bitmap {
        if (bitmap.height <= maxHeight) return bitmap
        val ratio = bitmap.height.toFloat() / bitmap.width.toFloat()
        val newWidth = (maxHeight / ratio).toInt()
        return Bitmap.createScaledBitmap(bitmap, newWidth, maxHeight, true)
    }

    private suspend fun processBitmap(bitmap: Bitmap) {
        Log.d("MainViewModel", "Image decoded successfully. Bitmap dimensions: ${bitmap.width}x${bitmap.height}")

        Log.d("MainViewModel", "Calling barcodeScanner.processImage()...")
        val scanResult = barcodeScanner.processImage(bitmap)
        Log.d("MainViewModel", "barcodeScanner.processImage() returned.")

        if (scanResult != null) {
            val barcode = scanResult.barcode
            val allText = scanResult.allText

            val sortedTextBlocks = allText.textBlocks.sortedBy { it.boundingBox?.top ?: Int.MAX_VALUE }
            var finalStoreName: String? = null

            if (sortedTextBlocks.isNotEmpty()) {
                val topGroup = mutableListOf<String>()
                val firstBlock = sortedTextBlocks.first()
                topGroup.add(firstBlock.text)

                var lastBlock = firstBlock
                for (i in 1 until sortedTextBlocks.size) {
                    val currentBlock = sortedTextBlocks[i]
                    val verticalDistance = currentBlock.boundingBox!!.top - lastBlock.boundingBox!!.bottom
                    if (verticalDistance < lastBlock.boundingBox!!.height()) {
                        topGroup.add(currentBlock.text)
                        lastBlock = currentBlock
                    } else {
                        break
                    }
                }
                val rawStoreName = topGroup.joinToString(" ")
                val sanitizedName = rawStoreName.replaceFirst(Regex("^[^a-zA-Z0-9]+"), "").trim()

                if (countMeaningfulWords(sanitizedName) >= 2) {
                    finalStoreName = sanitizedName
                }
            }

            val barcodeBox = barcode.boundingBox ?: return

            val textBelow = allText.textBlocks.filter { (it.boundingBox?.top ?: 0) > barcodeBox.bottom }
            val combinedBox = Rect(barcodeBox)
            textBelow.forEach { block ->
                block.boundingBox?.let { combinedBox.union(it) }
            }

            val horizontalPadding = (combinedBox.width() * 0.1f).toInt()
            val verticalPadding = (combinedBox.height() * 0.1f).toInt()

            val left = max(0, combinedBox.left - horizontalPadding)
            val top = max(0, combinedBox.top) // Remove top padding
            val right = min(bitmap.width, combinedBox.right + horizontalPadding)
            val bottom = min(bitmap.height, combinedBox.bottom + verticalPadding)

            val width = right - left
            val height = bottom - top

            if (width > 0 && height > 0) {
                val croppedBitmap = Bitmap.createBitmap(bitmap, left, top, width, height)
                val resizedBitmap = resizeBitmap(croppedBitmap)

                val outputStream = ByteArrayOutputStream()
                resizedBitmap.compress(Bitmap.CompressFormat.JPEG, 80, outputStream)
                val byteArray = outputStream.toByteArray()

                val newBarcode = ScannedBarcode(
                    content = barcode.rawValue ?: "",
                    image = byteArray,
                    name = finalStoreName
                )
                barcodeDao.insertBarcode(newBarcode)
                Log.d("MainViewModel", "Scanned barcode inserted. Name: $finalStoreName")
                notifyWidgetDataChanged()
            }

        } else {
            Log.d("MainViewModel", "No barcode found in image.")
        }
    }

    fun onBarcodeNameChanged(barcodeToUpdate: ScannedBarcode, newName: String) {
        viewModelScope.launch {
            val updatedBarcode = barcodeToUpdate.copy(name = newName)
            barcodeDao.updateBarcode(updatedBarcode)
            notifyWidgetDataChanged()
        }
    }

    fun deleteBarcode(barcode: ScannedBarcode) {
        viewModelScope.launch {
            barcodeDao.deleteBarcode(barcode)
            if (_selectedBarcodeContent.value == barcode.content) {
                _selectedBarcodeContent.value = null
            }
            notifyWidgetDataChanged()
        }
    }
}
