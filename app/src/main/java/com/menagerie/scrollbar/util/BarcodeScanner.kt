package com.menagerie.scrollbar.util

import android.graphics.Bitmap
import android.util.Log
import androidx.core.graphics.get
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.NotFoundException
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

class BarcodeScanner {

    private fun getLuminance(color: Int): Int {
        val r = (color shr 16) and 0xFF
        val g = (color shr 8) and 0xFF
        val b = color and 0xFF
        return (0.299 * r + 0.587 * g + 0.114 * b).toInt()
    }

    private fun isLowContrast(c1: Int, c2: Int, threshold: Int = 20): Boolean {
        return abs(getLuminance(c1) - getLuminance(c2)) < threshold
    }

    // High-precision scanner for clean, digital barcodes
    private fun scanDigitalBarcode(bitmap: Bitmap, left: Float, right: Float, topBound: Float, bottomBound: Float): Bitmap? {
        Log.d("BarcodeScanner", "Attempting high-precision digital scan...")
        val centerX = ((left + right) / 2).toInt()
        val scanY = ((topBound + bottomBound) / 2).toInt()

        var finalTop = -1
        for (y in scanY downTo 5) {
            var isSolidEdge = true
            for (i in 0..4) {
                if (!isLowContrast(bitmap[centerX, y], bitmap[centerX, y - i])) {
                    isSolidEdge = false
                    break
                }
            }
            if (isSolidEdge) {
                finalTop = y
                break
            }
        }

        var finalBottom = -1
        for (y in scanY until bitmap.height - 5) {
            var isSolidEdge = true
            for (i in 0..4) {
                if (!isLowContrast(bitmap[centerX, y], bitmap[centerX, y + i])) {
                    isSolidEdge = false
                    break
                }
            }
            if (isSolidEdge) {
                finalBottom = y
                break
            }
        }

        if (finalTop == -1 || finalBottom == -1 || finalTop >= finalBottom) {
            Log.d("BarcodeScanner", "High-precision scan failed. Not a clean digital image.")
            return null
        }

        // Add 10px padding for better visual presentation
        val padding = 10
        val paddedLeft = max(0, left.toInt() - padding)
        val paddedTop = max(0, finalTop - padding)
        val paddedRight = min(bitmap.width, right.toInt() + padding)
        val paddedBottom = min(bitmap.height, finalBottom + padding)

        val finalWidth = paddedRight - paddedLeft
        val finalHeight = paddedBottom - paddedTop

        if (finalWidth <= 0 || finalHeight <= 0) {
             Log.d("BarcodeScanner", "High-precision scan resulted in invalid dimensions after padding.")
            return null
        }

        Log.d("BarcodeScanner", "High-precision scan SUCCESS.")
        return Bitmap.createBitmap(bitmap, paddedLeft, paddedTop, finalWidth, finalHeight)
    }

    // Fallback scanner for noisy photos
    private fun scanPhotoFallback(bitmap: Bitmap, left: Float, right: Float, topBound: Float, bottomBound: Float): Bitmap? {
        Log.d("BarcodeScanner", "Executing fallback for photographed barcodes.")
        val width = right - left
        // Estimate a reasonable height. A 1.5:1 ratio provides a taller crop for photos.
        val estimatedHeight = width / 1.5f
        val centerY = (topBound + bottomBound) / 2.0f

        val cropTop = max(0f, centerY - estimatedHeight / 2.0f).toInt()
        val cropLeft = max(0f, left).toInt()
        val cropHeight = estimatedHeight.toInt()
        val cropWidth = width.toInt()

        if (cropWidth <= 0 || cropHeight <= 0) return null

        // Final boundary check for a safe crop
        val finalWidth = if (cropLeft + cropWidth > bitmap.width) bitmap.width - cropLeft else cropWidth
        val finalHeight = if (cropTop + cropHeight > bitmap.height) bitmap.height - cropTop else cropHeight
        if (finalWidth <= 0 || finalHeight <= 0) return null

        Log.d("BarcodeScanner", "Fallback scan SUCCESS.")
        return Bitmap.createBitmap(bitmap, cropLeft, cropTop, finalWidth, finalHeight)
    }

    fun scanBarcode(bitmap: Bitmap): Bitmap? {
        val intArray = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(intArray, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        val source = RGBLuminanceSource(bitmap.width, bitmap.height, intArray)
        val binaryBitmap = BinaryBitmap(HybridBinarizer(source))

        return try {
            val hints = mutableMapOf<DecodeHintType, Any>(DecodeHintType.TRY_HARDER to true)
            val result = MultiFormatReader().decode(binaryBitmap, hints)
            val resultPoints = result.resultPoints ?: return null

            if (resultPoints.size < 2) return null

            val left = min(resultPoints[0].x, resultPoints[1].x)
            val right = max(resultPoints[0].x, resultPoints[1].x)
            val topBound = min(resultPoints[0].y, resultPoints[1].y)
            val bottomBound = max(resultPoints[0].y, resultPoints[1].y)

            // First, try the high-precision method for digital barcodes.
            val digitalAttempt = scanDigitalBarcode(bitmap, left, right, topBound, bottomBound)
            if (digitalAttempt != null) {
                return digitalAttempt
            }

            // If that fails, it's a photo. Use the robust fallback method.
            scanPhotoFallback(bitmap, left, right, topBound, bottomBound)

        } catch (e: NotFoundException) {
            Log.d("BarcodeScanner", "Aborting: Barcode not found in image even with TRY_HARDER.")
            null
        } catch (e: Exception) {
            Log.e("BarcodeScanner", "Aborting: An unexpected error occurred.", e)
            null
        }
    }
}