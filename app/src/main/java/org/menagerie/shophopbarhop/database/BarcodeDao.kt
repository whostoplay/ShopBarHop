package org.menagerie.shophopbarhop.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import org.menagerie.shophopbarhop.model.ScannedBarcode

/**
 * Data Access Object for the barcodes table.
 */
@Dao
interface BarcodeDao {
    /**
     * Retrieves all barcodes from the database in a flow.
     *
     * @return A [Flow] of a list of [ScannedBarcode]s.
     */
    @Query("SELECT * FROM barcodes")
    fun getAllBarcodes(): Flow<List<ScannedBarcode>>

    /**
     * Retrieves all barcodes from the database for the widget.
     *
     * @return A list of [ScannedBarcode]s.
     */
    @Query("SELECT * FROM barcodes")
    fun getBarcodesForWidget(): List<ScannedBarcode>

    /**
     * Inserts a barcode into the database. If the barcode already exists, it replaces it.
     *
     * @param barcode The [ScannedBarcode] to insert.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBarcode(barcode: ScannedBarcode)

    /**
     * Updates a barcode in the database.
     *
     * @param barcode The [ScannedBarcode] to update.
     */
    @Update
    suspend fun updateBarcode(barcode: ScannedBarcode)

    /**
     * Deletes a barcode from the database.
     *
     * @param barcode The [ScannedBarcode] to delete.
     */
    @Delete
    suspend fun deleteBarcode(barcode: ScannedBarcode)
}
