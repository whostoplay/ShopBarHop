package org.menagerie.shophopbarhop.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.tasks.await
import org.menagerie.shophopbarhop.model.ScanResult
import kotlin.math.pow

/**
 * A utility class for scanning barcodes and text from images.
 *
 * This class uses ML Kit to perform barcode and text recognition on a given [Bitmap]. It includes
 * logic to preprocess the image (grayscale, invert) to improve recognition accuracy, especially for
 * text on different backgrounds.
 */
class BarcodeScanner {

    /**
     * Converts a [Bitmap] to a grayscale version.
     *
     * @param bitmap The input [Bitmap].
     * @return The grayscale [Bitmap].
     */
    private fun toGrayscale(bitmap: Bitmap): Bitmap {
        val grayscaleBitmap = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(grayscaleBitmap)
        val paint = Paint()
        val matrix = ColorMatrix().apply { setSaturation(0f) }
        paint.colorFilter = ColorMatrixColorFilter(matrix)
        canvas.drawBitmap(bitmap, 0f, 0f, paint)
        return grayscaleBitmap
    }

    /**
     * Inverts the colors of a [Bitmap].
     *
     * This is useful for text recognition where the text might be light on a dark background.
     *
     * @param bitmap The input [Bitmap].
     * @return The color-inverted [Bitmap].
     */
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

    /**
     * Calculates the Laplacian variance of a bitmap to detect blurriness.
     *
     * A higher variance indicates a sharper image. A common threshold for blur is 100.0,
     * but this may need to be tuned based on the specific use case.
     *
     * @param bitmap The input [Bitmap].
     * @return The Laplacian variance.
     */
    private fun calculateLaplacianVariance(bitmap: Bitmap): Double {
        val grayscaleBitmap = toGrayscale(bitmap)
        val width = grayscaleBitmap.width
        val height = grayscaleBitmap.height
        val pixels = IntArray(width * height)
        grayscaleBitmap.getPixels(pixels, 0, width, 0, 0, width, height)

        var laplacianMean = 0.0
        val laplacianValues = DoubleArray(width * height)

        for (y in 1 until height - 1) {
            for (x in 1 until width - 1) {
                val p = pixels[y * width + x] and 0xFF // Current pixel grayscale value
                val laplacian = (
                        (pixels[y * width + (x - 1)] and 0xFF) +      // Left
                        (pixels[y * width + (x + 1)] and 0xFF) +      // Right
                        (pixels[(y - 1) * width + x] and 0xFF) +      // Top
                        (pixels[(y + 1) * width + x] and 0xFF)        // Bottom
                        ) - (4 * p)
                val index = y * width + x
                laplacianValues[index] = laplacian.toDouble()
                laplacianMean += laplacian
            }
        }

        val count = (width - 2) * (height - 2)
        if (count == 0) return 0.0
        laplacianMean /= count.toDouble()

        var variance = 0.0
        for (y in 1 until height - 1) {
            for (x in 1 until width - 1) {
                val index = y * width + x
                variance += (laplacianValues[index] - laplacianMean).pow(2.0)
            }
        }

        variance /= count.toDouble()
        return variance
    }

    /**
     * Counts the number of "meaningful" words (more than one letter) in the top half of the image.
     *
     * This is used to determine which version of the image (normal or inverted) provides better
     * text recognition results.
     *
     * @param text The [Text] object from ML Kit.
     * @param bitmapHeight The height of the source bitmap.
     * @return The count of meaningful words in the top half of the image.
     */
    private fun countMeaningfulWordsInTopHalf(text: Text, bitmapHeight: Int): Int {
        val topHalf = bitmapHeight / 2
        return text.textBlocks.sumOf { block ->
            block.lines.sumOf { line ->
                line.elements.count { element ->
                    val word = element.text
                    val centerY = element.boundingBox?.centerY() ?: (topHalf + 1)
                    val isMeaningful = word.count { it.isLetter() } > 1
                    val isInTopHalf = centerY < topHalf
                    isMeaningful && isInTopHalf
                }
            }
        }
    }

    /**
     * Processes a [Bitmap] image to find a barcode and associated text.
     *
     * This function performs the following steps:
     * 1. Creates grayscale and inverted versions of the input bitmap to enhance text recognition.
     * 2. Initializes ML Kit's barcode and text recognizers.
     * 3. Runs barcode scanning on the original image and text recognition on both the original and
     *    the inverted grayscale image in parallel.
     * 4. If a barcode is found, it compares the text recognition results from the normal and
     *    inverted images by counting meaningful words in the top half of the image.
     * 5. It returns a [ScanResult] containing the first detected barcode and the best text result.
     *
     * @param bitmap The input [Bitmap] to process.
     * @return A [ScanResult] if a barcode is found, otherwise null.
     */
    suspend fun processImage(bitmap: Bitmap): ScanResult? = coroutineScope {
        val variance = calculateLaplacianVariance(bitmap)
        // A common threshold for blur is 100.0. This can be tuned for better results.
        if (variance < 200.0) {
            return@coroutineScope null
        }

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

            val normalWordCount = countMeaningfulWordsInTopHalf(textResult, bitmap.height)
            val invertedWordCount = countMeaningfulWordsInTopHalf(invertedTextResult, bitmap.height)

            // Choose the text result with the most meaningful words in the top half
            val bestTextResult = if (invertedWordCount > normalWordCount) {
                invertedTextResult
            } else {
                textResult
            }

            ScanResult(barcodeResult.first(), bestTextResult)
        } catch (e: Exception) {
            null
        }
    }
}
