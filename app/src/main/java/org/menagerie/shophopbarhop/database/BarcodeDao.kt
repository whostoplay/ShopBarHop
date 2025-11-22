package org.menagerie.shophopbarhop.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import org.menagerie.shophopbarhop.model.ScannedBarcode
import kotlinx.coroutines.flow.Flow

@Dao
interface BarcodeDao {
    @Query("SELECT * FROM barcodes")
    fun getAllBarcodes(): Flow<List<ScannedBarcode>>

    @Query("SELECT * FROM barcodes")
    fun getBarcodesForWidget(): List<ScannedBarcode>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBarcode(barcode: ScannedBarcode)

    @Update
    suspend fun updateBarcode(barcode: ScannedBarcode)

    @Delete
    suspend fun deleteBarcode(barcode: ScannedBarcode)
}
