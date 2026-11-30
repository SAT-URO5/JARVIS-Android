package com.jarvis.mark

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.ByteArrayOutputStream

/** Holds the screenshot the system hands to the assistant when it is opened with the swipe gesture. */
object ScreenCtx {
    @Volatile private var shot: Bitmap? = null
    @Volatile private var at = 0L
    @Volatile var onShot: (() -> Unit)? = null

    fun set(b: Bitmap?) {
        shot = b
        at = System.currentTimeMillis()
        if (b != null) onShot?.invoke()
    }

    fun clear() { shot = null; at = 0L }

    /** The screenshot, if it is recent enough to still describe what is on screen. */
    fun fresh(): Bitmap? = if (System.currentTimeMillis() - at < 90_000) shot else null
}

object Images {
    fun toJpeg(src: Bitmap, maxSide: Int = 1280): ByteArray {
        val scale = maxSide.toFloat() / maxOf(src.width, src.height)
        val b = if (scale < 1f) Bitmap.createScaledBitmap(src, (src.width * scale).toInt(), (src.height * scale).toInt(), true) else src
        val out = ByteArrayOutputStream()
        b.compress(Bitmap.CompressFormat.JPEG, 82, out)
        return out.toByteArray()
    }

    fun load(ctx: Context, uri: Uri, maxSide: Int = 1280): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > maxSide * 2) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
    }
}
