package org.menagerie.shophopbarhop.ui.viewmodel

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
import androidx.camera.core.ImageProxy
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.menagerie.shophopbarhop.R
import org.menagerie.shophopbarhop.database.AppDatabase
import org.menagerie.shophopbarhop.model.ScannedBarcode
import org.menagerie.shophopbarhop.util.BarcodeScanner
import org.menagerie.shophopbarhop.widget.BarcodeWidgetProvider

/**
 * The main ViewModel for the application, responsible for managing the UI-related data and
 * handling user interactions.
 *
 * This class follows the MVVM architecture and provides data streams for the UI to observe. It
 * interfaces with the database and the [BarcodeScanner] to manage barcode data.
 *
 * @param application The application instance, used to get the application context.
 */
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val barcodeDao = AppDatabase.getDatabase(application).barcodeDao()
    /** A flow that emits the list of all scanned barcodes from the database. */
    val barcodes: Flow<List<ScannedBarcode>> = barcodeDao.getAllBarcodes()

    private val _selectedBarcodeContent = MutableStateFlow<String?>(null)
    /** A state flow that holds the content of the currently selected barcode, or null if none is selected. */
    val selectedBarcodeContent: StateFlow<String?> = _selectedBarcodeContent.asStateFlow()

    private val _isBarcodeFound = MutableStateFlow(false)
    /** A state flow that indicates whether a barcode has been successfully found during a scan. */
    val isBarcodeFound: StateFlow<Boolean> = _isBarcodeFound.asStateFlow()

    private val barcodeScanner = BarcodeScanner()

    /**
     * Sets the currently selected barcode.
     *
     * @param content The unique content string of the barcode to be selected, or null to clear the selection.
     */
    fun onBarcodeSelected(content: String?) {
        _selectedBarcodeContent.value = content
    }

    /**
     * Resets the barcode scanning state. This should be called when the scanning UI is dismissed.
     */
    fun onScanFinished() {
        _isBarcodeFound.value = false
    }

    /**
     * Notifies the app widget that its data has changed and needs to be refreshed.
     */
    @Suppress("DEPRECATION")
    private fun notifyWidgetDataChanged() {
        val appWidgetManager = AppWidgetManager.getInstance(getApplication())
        val componentName = ComponentName(getApplication(), BarcodeWidgetProvider::class.java)
        val appWidgetIds = appWidgetManager.getAppWidgetIds(componentName)
        appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetIds, R.id.barcode_widget_layout)
    }

    /**
     * Counts the number of "meaningful" words in a given string.
     * A word is considered meaningful if it contains more than three letters.
     *
     * @param text The input string.
     * @return The number of meaningful words.
     */
    private fun countMeaningfulWords(text: String): Int {
        return text.split(Regex("\\s+")).count { it.count { char -> char.isLetter() } > 3 }
    }

    /**
     * Handles the selection of an image from the device's storage.
     *
     * This function is called when the user selects an image from a file picker. It reads the
     * image from the given [Uri], decodes it into a [Bitmap], and then starts the
     * barcode processing pipeline.
     *
     * @param uri The [Uri] of the selected image. Can be null if the user cancelled the selection.
     * @param context The context used to resolve the content URI.
     */
    fun onImageSelected(uri: Uri?, context: Context) {
        if (uri == null) {
            return
        }
        viewModelScope.launch {
            try {
                _isBarcodeFound.value = false // Reset for manual selection
                val source = context.contentResolver.openInputStream(uri)?.readBytes()
                val bitmap = source?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
                bitmap?.let { processBitmap(it) }
            } catch (e: Exception) {
                // Handle exception, e.g., show a toast
            }
        }
    }

    /**
     * Handles the selection of a [Bitmap] directly.
     *
     * This is used when a bitmap is captured, for example from the camera.
     *
     * @param bitmap The [Bitmap] to process.
     */
    fun onBitmapSelected(bitmap: Bitmap) {
        viewModelScope.launch {
            try {
                _isBarcodeFound.value = false // Reset for manual selection
                processBitmap(bitmap)
            } catch (e: Exception) {
                // Handle exception
            }
        }
    }

    /**
     * Processes a single frame from the camera preview.
     *
     * This function is intended to be called for each frame from CameraX's `ImageAnalysis`.
     * It converts the [ImageProxy] to a [Bitmap] and then passes it to the [processBitmap] function.
     * It stops processing further frames once a barcode has been found.
     *
     * @param imageProxy The camera image frame to process.
     */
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


    /**
     * Resizes a bitmap to a maximum height while preserving its aspect ratio.
     *
     * @param bitmap The source [Bitmap].
     * @param maxHeight The maximum height for the resized bitmap. Defaults to 240 pixels.
     * @return The resized [Bitmap].
     */
    private fun resizeBitmap(bitmap: Bitmap, maxHeight: Int = 240): Bitmap {
        if (bitmap.height <= maxHeight) return bitmap
        val ratio = bitmap.height.toFloat() / bitmap.width.toFloat()
        val newWidth = (maxHeight / ratio).toInt()
        return Bitmap.createScaledBitmap(bitmap, newWidth, maxHeight, true)
    }

    /**
     * The core logic for processing a [Bitmap] to find and save a barcode.
     *
     * This function orchestrates the scanning process:
     * 1.  Calls the [BarcodeScanner] to detect a barcode and text in the image.
     * 2.  If a barcode is found, it attempts to identify a store name from the recognized text.
     * 3.  It crops the original image to an area containing the barcode and any associated numbers.
     * 4.  The cropped image is resized and compressed.
     * 5.  Finally, a new [ScannedBarcode] entity is created and inserted into the database.
     *
     * @param bitmap The [Bitmap] image to be processed.
     */
    private suspend fun processBitmap(bitmap: Bitmap) {
        if (_isBarcodeFound.value) return // Don't process if a barcode has already been found

        val scanResult = barcodeScanner.processImage(bitmap)

        if (scanResult != null && scanResult.barcode.rawValue != null) {
            if (_isBarcodeFound.value) return // Double-check after async operation
            _isBarcodeFound.value = true

            val barcode = scanResult.barcode
            val allText = scanResult.allText

            val sortedTextBlocks = allText.textBlocks.sortedBy { it.boundingBox?.top ?: Int.MAX_VALUE }
            var finalStoreName: String? = null

            // Try to find the store name from the text blocks at the top of the image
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

            // Find the text block below the barcode that contains the barcode's raw value
            val numberTextBlock = allText.textBlocks
                .filter { it.boundingBox != null && it.boundingBox?.top!! > barcodeBox.bottom }
                .find { block -> block.text.replace(Regex("[^0-9]"), "").contains(rawBarcodeValue) }

            // Create a combined bounding box around the barcode and its number
            val combinedBox = Rect(barcodeBox)
            numberTextBlock?.boundingBox?.let(combinedBox::union)

            val horizontalPadding = (combinedBox.width() * 0.1f).toInt()
            val verticalPadding = (combinedBox.height() * 0.1f).toInt()

            val left = max(0, combinedBox.left - horizontalPadding)
            val top = max(0, combinedBox.top)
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
                notifyWidgetDataChanged()
            }
        }
    }

    /**
     * Updates the name of a an existing barcode.
     *
     * @param barcodeToUpdate The [ScannedBarcode] to be updated.
     * @param newName The new name for the barcode.
     */
    fun onBarcodeNameChanged(barcodeToUpdate: ScannedBarcode, newName: String) {
        viewModelScope.launch {
            val updatedBarcode = barcodeToUpdate.copy(name = newName)
            barcodeDao.updateBarcode(updatedBarcode)
            notifyWidgetDataChanged()
        }
    }

    /**
     * Deletes a barcode from the database.
     *
     * If the deleted barcode was the currently selected one, the selection is cleared.
     *
     * @param barcode The [ScannedBarcode] to delete.
     */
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

/**
 * Converts an [android.media.Image] in YUV_420_888 format to a [Bitmap].
 *
 * This is a common conversion needed when working with CameraX's `ImageAnalysis` use case.
 *
 * @return The converted [Bitmap].
 */
private fun android.media.Image.toBitmap(): Bitmap {
    val yBuffer = planes[0].buffer
    val uBuffer = planes[1].buffer
    val vBuffer = planes[2].buffer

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
