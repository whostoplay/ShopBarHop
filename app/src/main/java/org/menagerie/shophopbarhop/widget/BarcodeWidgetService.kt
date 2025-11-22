package org.menagerie.shophopbarhop.widget

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import org.menagerie.shophopbarhop.R
import org.menagerie.shophopbarhop.database.AppDatabase
import org.menagerie.shophopbarhop.model.ScannedBarcode

/**
 * A [RemoteViewsService] that provides the views for the barcode widget.
 */
class BarcodeWidgetService : RemoteViewsService() {
    /**
     * Returns a [RemoteViewsFactory] that will be used to create the views for the widget.
     *
     * @param intent The [Intent] that started this service.
     * @return A [RemoteViewsFactory] that will be used to create the views for the widget.
     */
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return BarcodeRemoteViewsFactory(this.applicationContext)
    }
}

/**
 * A [RemoteViewsService.RemoteViewsFactory] that provides the data for the barcode widget.
 *
 * This class is responsible for fetching the barcode data from the database and creating the
 * [RemoteViews] for each item in the widget's list.
 *
 * @param context The application context.
 */
class BarcodeRemoteViewsFactory(private val context: Context) : RemoteViewsService.RemoteViewsFactory {

    private var barcodes: List<ScannedBarcode> = emptyList()

    /**
     * Called when the factory is first created.
     */
    override fun onCreate() {
    }

    /**
     * Called when the data set has changed. This is where you should fetch the new data.
     */
    override fun onDataSetChanged() {
        val barcodeDao = AppDatabase.getDatabase(context).barcodeDao()
        barcodes = barcodeDao.getBarcodesForWidget()
    }

    /**
     * Called when the factory is destroyed.
     */
    override fun onDestroy() {
        barcodes = emptyList()
    }

    /**
     * Returns the number of items in the data set.
     *
     * @return The number of items in the data set.
     */
    override fun getCount(): Int {
        return barcodes.size
    }

    /**
     * Resizes a bitmap to a maximum height while maintaining the aspect ratio.
     *
     * @param bitmap The bitmap to resize.
     * @return The resized bitmap.
     */
    private fun resizeBitmap(bitmap: Bitmap): Bitmap {
        val maxHeight = 240
        if (bitmap.height <= maxHeight) return bitmap

        val ratio = bitmap.height.toFloat() / bitmap.width.toFloat()
        val newWidth = (maxHeight / ratio).toInt()
        return Bitmap.createScaledBitmap(bitmap, newWidth, maxHeight, true)
    }

    /**
     * Returns the [RemoteViews] for the item at the specified position.
     *
     * @param position The position of the item in the data set.
     * @return The [RemoteViews] for the item at the specified position.
     */
    override fun getViewAt(position: Int): RemoteViews {
        val barcode = barcodes.getOrNull(position) ?: return RemoteViews(context.packageName, R.layout.barcode_widget_item)

        val views = RemoteViews(context.packageName, R.layout.barcode_widget_item)

        views.setTextViewText(R.id.widget_item_barcode_name, barcode.name ?: barcode.content)
        val bitmap = BitmapFactory.decodeByteArray(barcode.image, 0, barcode.image.size)
        val resizedBitmap = resizeBitmap(bitmap)
        views.setImageViewBitmap(R.id.widget_item_barcode_image, resizedBitmap)

        return views
    }

    /**
     * Returns the [RemoteViews] to display while the data is loading.
     *
     * @return The [RemoteViews] to display while the data is loading.
     */
    override fun getLoadingView(): RemoteViews? {
        return null
    }

    /**
     * Returns the number of view types.
     *
     * @return The number of view types.
     */
    override fun getViewTypeCount(): Int {
        return 1
    }

    /**
     * Returns the item ID for the item at the specified position.
     *
     * @param position The position of the item in the data set.
     * @return The item ID for the item at the specified position.
     */
    override fun getItemId(position: Int): Long {
        return barcodes.getOrNull(position)?.content?.hashCode()?.toLong() ?: position.toLong()
    }

    /**
     * Returns whether the item IDs are stable across changes to the underlying data.
     *
     * @return Whether the item IDs are stable.
     */
    override fun hasStableIds(): Boolean {
        return true
    }
}
