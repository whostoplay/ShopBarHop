package org.menagerie.shophopbarhop.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.util.Log
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import org.menagerie.shophopbarhop.model.ScanResult
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.tasks.await

class BarcodeScanner {

    private fun toGrayscale(bitmap: Bitmap): Bitmap {
        val grayscaleBitmap = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(grayscaleBitmap)
        val paint = Paint()
        val matrix = ColorMatrix().apply { setSaturation(0f) }
        paint.colorFilter = ColorMatrixColorFilter(matrix)
        canvas.drawBitmap(bitmap, 0f, 0f, paint)
        return grayscaleBitmap
    }

    private fun invertBitmapColors(bitmap: Bitmap): Bitmap {
        val invertedBitmap = bitmap.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(invertedBitmap)
        val paint = Paint()
        val matrix = ColorMatrix().apply {
            set(floatArrayOf(
                -1.0f, 0.0f, 0.0f, 0.0f, 255.0f,
                0.0f, -1.0f, 0.0f, 0.0f, 255.0f,
                0.0f, 0.0f, -1.0f, 0.0f, 255.0f,
                0.0f, 0.0f, 0.0f, 1.0f, 0.0f
            ))
        }
        paint.colorFilter = ColorMatrixColorFilter(matrix)
        canvas.drawBitmap(bitmap, 0f, 0f, paint)
        return invertedBitmap
    }

    private fun countMeaningfulWordsInTopHalf(text: Text, bitmapHeight: Int, scanType: String): Int {
        val topHalf = bitmapHeight / 2
        Log.d("BarcodeScanner", "--- Analyzing $scanType Text ---")
        return text.textBlocks.sumOf { block ->
            block.lines.sumOf { line ->
                line.elements.count { element ->
                    val word = element.text
                    val centerY = element.boundingBox?.centerY() ?: (topHalf + 1)
                    val isMeaningful = word.count { it.isLetter() } > 1
                    val isInTopHalf = centerY < topHalf
                    Log.d("BarcodeScanner",
                        "Word: '$word', CenterY: $centerY, IsMeaningful: $isMeaningful, IsInTopHalf: $isInTopHalf")
                    isMeaningful && isInTopHalf
                }
            }
        }
    }

    suspend fun processImage(bitmap: Bitmap): ScanResult? = coroutineScope {
        val image = InputImage.fromBitmap(bitmap, 0)

        // Create processed versions of the bitmap for text recognition
        val grayscaleBitmap = toGrayscale(bitmap)
        val invertedBitmap = invertBitmapColors(grayscaleBitmap)
        val invertedImage = InputImage.fromBitmap(invertedBitmap, 0)

        // Get clients
        val barcodeScanner = BarcodeScanning.getClient(BarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_ALL_FORMATS).build())
        val textRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

        try {
            // Run all tasks in parallel
            val barcodeTask = async { barcodeScanner.process(image).await() }
            val textTask = async { textRecognizer.process(image).await() }
            val invertedTextTask = async { textRecognizer.process(invertedImage).await() }

            val barcodeResult = barcodeTask.await()
            if (barcodeResult.isEmpty()) return@coroutineScope null

            val textResult = textTask.await()
            val invertedTextResult = invertedTextTask.await()

            val normalWordCount = countMeaningfulWordsInTopHalf(textResult, bitmap.height, "Normal")
            val invertedWordCount = countMeaningfulWordsInTopHalf(invertedTextResult, bitmap.height, "Inverted Grayscale")

            Log.d("BarcodeScanner", "Normal word count (top half): $normalWordCount")
            Log.d("BarcodeScanner", "Inverted word count (top half): $invertedWordCount")

            // Choose the text result with the most meaningful words in the top half
            val bestTextResult = if (invertedWordCount > normalWordCount) {
                Log.d("BarcodeScanner", "Choosing inverted text result.")
                invertedTextResult
            } else {
                Log.d("BarcodeScanner", "Choosing normal text result.")
                textResult
            }

            ScanResult(barcodeResult.first(), bestTextResult)
        } catch (e: Exception) {
            null
        }
    }
}
