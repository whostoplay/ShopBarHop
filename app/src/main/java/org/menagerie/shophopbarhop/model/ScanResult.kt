package org.menagerie.shophopbarhop.model

import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.text.Text

data class ScanResult(
    val barcode: Barcode,
    val allText: Text
)
