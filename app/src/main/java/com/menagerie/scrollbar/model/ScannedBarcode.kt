package com.menagerie.scrollbar.model

import android.graphics.Bitmap
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "barcodes")
data class ScannedBarcode(
    @PrimaryKey
    val content: String,
    val image: Bitmap,
    val name: String? = null
)
