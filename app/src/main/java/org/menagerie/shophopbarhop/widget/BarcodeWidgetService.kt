package org.menagerie.shophopbarhop.widget

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import org.menagerie.shophopbarhop.R
import org.menagerie.shophopbarhop.database.AppDatabase
import org.menagerie.shophopbarhop.model.ScannedBarcode

class BarcodeWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return BarcodeRemoteViewsFactory(this.applicationContext)
    }
}

class BarcodeRemoteViewsFactory(private val context: Context) : RemoteViewsService.RemoteViewsFactory {

    private var barcodes: List<ScannedBarcode> = emptyList()

    override fun onCreate() {
        Log.d("BarcodeWidget", "RemoteViewsFactory onCreate")
    }

    override fun onDataSetChanged() {
        Log.d("BarcodeWidget", "onDataSetChanged called")
        val barcodeDao = AppDatabase.getDatabase(context).barcodeDao()
        barcodes = barcodeDao.getBarcodesForWidget()
        Log.d("BarcodeWidget", "Loaded ${barcodes.size} barcodes")
    }

    override fun onDestroy() {
        barcodes = emptyList()
    }

    override fun getCount(): Int {
        Log.d("BarcodeWidget", "getCount returning ${barcodes.size}")
        return barcodes.size
    }

    private fun resizeBitmap(bitmap: Bitmap): Bitmap {
        val maxHeight = 240
        if (bitmap.height <= maxHeight) return bitmap

        val ratio = bitmap.height.toFloat() / bitmap.width.toFloat()
        val newWidth = (maxHeight / ratio).toInt()
        Log.d("BarcodeWidget", "Resizing bitmap from ${bitmap.width}x${bitmap.height} to ${newWidth}x$maxHeight")
        return Bitmap.createScaledBitmap(bitmap, newWidth, maxHeight, true)
    }

    override fun getViewAt(position: Int): RemoteViews {
        Log.d("BarcodeWidget", "getViewAt position $position")
        val barcode = barcodes.getOrNull(position) ?: return RemoteViews(context.packageName, R.layout.barcode_widget_item)

        val views = RemoteViews(context.packageName, R.layout.barcode_widget_item)

        views.setTextViewText(R.id.widget_item_barcode_name, barcode.name ?: barcode.content)
        val bitmap = BitmapFactory.decodeByteArray(barcode.image, 0, barcode.image.size)
        val resizedBitmap = resizeBitmap(bitmap)
        views.setImageViewBitmap(R.id.widget_item_barcode_image, resizedBitmap)

        return views
    }

    override fun getLoadingView(): RemoteViews? {
        return null
    }

    override fun getViewTypeCount(): Int {
        return 1
    }

    override fun getItemId(position: Int): Long {
        return barcodes.getOrNull(position)?.content?.hashCode()?.toLong() ?: position.toLong()
    }

    override fun hasStableIds(): Boolean {
        return true
    }
}
