package org.menagerie.shophopbarhop.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "barcodes")
data class ScannedBarcode(
    @PrimaryKey
    val content: String,
    val image: ByteArray,
    val name: String? = null
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as ScannedBarcode

        if (content != other.content) return false
        if (!image.contentEquals(other.image)) return false
        if (name != other.name) return false

        return true
    }

    override fun hashCode(): Int {
        var result = content.hashCode()
        result = 31 * result + image.contentHashCode()
        result = 31 * result + (name?.hashCode() ?: 0)
        return result
    }
}
