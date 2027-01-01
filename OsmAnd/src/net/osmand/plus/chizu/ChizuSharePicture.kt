package net.osmand.plus.chizu

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream

/**
 * 白い熊 地図 5.6.0+018, after 白い熊 書類管理 (skui/SkSharePicture.kt): the small pictures a share pill can wear — the icon of
 * any app, or the middle square of a picture. Both are drawn once into a PNG of 96 × 96 px and kept with the pill as Base64
 * text, so that they stay when the app or the picture is gone, and travel in the export.
 */
object ChizuSharePicture {
    private const val SIZE = 96

    private fun encode(bitmap: Bitmap): String {
        val output = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
        return Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
    }

    fun decode(c: Context, picture: String): Drawable? = runCatching {
        val bytes = Base64.decode(picture, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.let { BitmapDrawable(c.resources, it) }
    }.getOrNull()

    fun ofIcon(icon: Drawable): String {
        val bitmap = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        icon.setBounds(0, 0, SIZE, SIZE)
        icon.draw(Canvas(bitmap))
        return encode(bitmap)
    }

    /** Reads the file, so not on the main thread. Null when it is no picture we can read. */
    fun ofFile(c: Context, file: Uri): String? = try {
        fun <T> read(of: (java.io.InputStream) -> T): T? = c.contentResolver.openInputStream(file)?.use(of)
        // The size first: a photo is never decoded whole for a small square.
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        read { BitmapFactory.decodeStream(it, null, options) }
        val shorter = minOf(options.outWidth, options.outHeight)
        if (shorter <= 0) null else {
            options.inJustDecodeBounds = false
            options.inSampleSize = 1
            while (shorter / (options.inSampleSize * 2) >= SIZE) options.inSampleSize *= 2
            val turned = runCatching { read { ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1) } }.getOrNull() ?: 1
            read { BitmapFactory.decodeStream(it, null, options) }?.let { encode(middleSquare(it, turned)) }
        }
    } catch (e: Exception) {
        null
    } catch (e: OutOfMemoryError) {
        null
    }

    // A camera says in the EXIF data which way up the picture is. The middle square is the same one however it is turned.
    private fun middleSquare(source: Bitmap, turned: Int): Bitmap {
        val scale = SIZE.toFloat() / minOf(source.width, source.height)
        val matrix = Matrix().apply {
            postTranslate(-source.width / 2f, -source.height / 2f)
            postScale(scale, scale)
            if (turned in intArrayOf(2, 4, 5, 7)) postScale(-1f, 1f)
            postRotate(when (turned) { 3, 4 -> 180f; 6, 7 -> 90f; 5, 8 -> 270f; else -> 0f })
            postTranslate(SIZE / 2f, SIZE / 2f)
        }
        return Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888).also {
            Canvas(it).drawBitmap(source, matrix, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        }
    }
}
