package org.menagerie.shophopbarhop.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import org.menagerie.shophopbarhop.model.ScannedBarcode

/**
 * The Room database for the application.
 *
 * This database stores the scanned barcodes and their metadata
 */
@Database(entities = [ScannedBarcode::class], version = 2)
abstract class AppDatabase : RoomDatabase() {
    /**
     * Returns the Data Access Object for the barcodes table.
     *
     * @return The [BarcodeDao] for this database.
     */
    abstract fun barcodeDao(): BarcodeDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        /**
         * Returns an instance of the [AppDatabase].
         *
         * @param context The application context.
         * @return The singleton instance of [AppDatabase].
         */
        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "barcode_database"
                ).fallbackToDestructiveMigration(true).allowMainThreadQueries().build()
                INSTANCE = instance
                instance
            }
        }
    }
}
