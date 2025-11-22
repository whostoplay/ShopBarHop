package org.menagerie.shophopbarhop.model

import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.text.Text

/**
 * Represents the result of a barcode scan, containing both the detected barcode and any
 * associated text found in the scanned image.
 *
 * @property barcode The detected [Barcode] object from ML Kit.
 * @property allText The detected [Text] object from ML Kit, which contains all recognized text blocks.
 */
data class ScanResult(
    val barcode: Barcode,
    val allText: Text
)
