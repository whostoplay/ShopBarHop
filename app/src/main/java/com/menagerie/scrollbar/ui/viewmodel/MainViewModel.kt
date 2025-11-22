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
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.graphics.Rect
import android.graphics.YuvImage
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.camera.core.ImageProxy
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

    private val _isBarcodeFound = MutableStateFlow(false)
    val isBarcodeFound: StateFlow<Boolean> = _isBarcodeFound.asStateFlow()

    private val barcodeScanner = BarcodeScanner()

    fun onBarcodeSelected(content: String?) {
        _selectedBarcodeContent.value = content
    }

    fun onScanFinished() {
        _isBarcodeFound.value = false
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
                _isBarcodeFound.value = false // Reset for manual selection
                Log.d("MainViewModel", "Starting image decoding...")
                val source = context.contentResolver.openInputStream(uri)?.readBytes()
                val bitmap = source?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
                bitmap?.let { processBitmap(it) }
            } catch (e: Exception) {
                Log.e("MainViewModel", "Error during image processing pipeline.", e)
            }
        }
    }

    fun onBitmapSelected(bitmap: Bitmap) {
        viewModelScope.launch {
            try {
                _isBarcodeFound.value = false // Reset for manual selection
                processBitmap(bitmap)
            } catch (e: Exception) {
                Log.e("MainViewModel", "Error during image processing pipeline.", e)
            }
        }
    }

    @androidx.annotation.OptIn(androidx.camera.core.ExperimentalGetImage::class)
    fun processCameraFrame(imageProxy: ImageProxy) {
        if (_isBarcodeFound.value) {
            imageProxy.close()
            return
        }

        imageProxy.image?.toBitmap()?.let {
            viewModelScope.launch {
                processBitmap(it)
                imageProxy.close()
            }
        } ?: imageProxy.close()
    }


    private fun resizeBitmap(bitmap: Bitmap, maxHeight: Int = 240): Bitmap {
        if (bitmap.height <= maxHeight) return bitmap
        val ratio = bitmap.height.toFloat() / bitmap.width.toFloat()
        val newWidth = (maxHeight / ratio).toInt()
        return Bitmap.createScaledBitmap(bitmap, newWidth, maxHeight, true)
    }

    private suspend fun processBitmap(bitmap: Bitmap) {
        if (_isBarcodeFound.value) return // Don't process if a barcode has already been found
        Log.d("MainViewModel", "Image decoded successfully. Bitmap dimensions: ${bitmap.width}x${bitmap.height}")

        Log.d("MainViewModel", "Calling barcodeScanner.processImage()...")
        val scanResult = barcodeScanner.processImage(bitmap)
        Log.d("MainViewModel", "barcodeScanner.processImage() returned.")

        if (scanResult != null && scanResult.barcode.rawValue != null) {
            if (_isBarcodeFound.value) return // Already found
            _isBarcodeFound.value = true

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
            val rawBarcodeValue = barcode.rawValue.orEmpty()

            val numberTextBlock = allText.textBlocks
                .filter { it.boundingBox != null && it.boundingBox?.top!! > barcodeBox.bottom }
                .find { block -> block.text.replace(Regex("[^0-9]"), "").contains(rawBarcodeValue) }

            val combinedBox = Rect(barcodeBox)
            numberTextBlock?.boundingBox?.let(combinedBox::union)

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

private fun android.media.Image.toBitmap(): Bitmap {
    val yBuffer = planes[0].buffer // Y
    val uBuffer = planes[1].buffer // U
    val vBuffer = planes[2].buffer // V

    val ySize = yBuffer.remaining()
    val uSize = uBuffer.remaining()
    val vSize = vBuffer.remaining()

    val nv21 = ByteArray(ySize + uSize + vSize)

    yBuffer.get(nv21, 0, ySize)
    vBuffer.get(nv21, ySize, vSize)
    uBuffer.get(nv21, ySize + vSize, uSize)

    val yuvImage = YuvImage(nv21, ImageFormat.NV21, this.width, this.height, null)
    val out = ByteArrayOutputStream()
    yuvImage.compressToJpeg(Rect(0, 0, yuvImage.width, yuvImage.height), 100, out)
    val imageBytes = out.toByteArray()
    return BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)
}
