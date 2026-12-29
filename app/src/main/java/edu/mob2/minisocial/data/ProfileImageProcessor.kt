package edu.mob2.minisocial.data

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import edu.mob2.minisocial.model.ProfilePhoto
import java.io.ByteArrayOutputStream

object ProfileImageProcessor {
    private const val MAX_SOURCE = 32 * 1024 * 1024

    fun prepare(resolver: ContentResolver, uri: Uri): ByteArray {
        val bytes = ByteArrayOutputStream()
        requireNotNull(resolver.openInputStream(uri)).use { input ->
            val buffer = ByteArray(16384)
            while (true) {
                val size = input.read(buffer)
                if (size < 0) break
                require(bytes.size() + size <= MAX_SOURCE)
                bytes.write(buffer, 0, size)
            }
        }
        return process(bytes.toByteArray())
    }

    private fun bounds(bytes: ByteArray) = BitmapFactory.Options().apply {
        inJustDecodeBounds = true
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, this)
        require(outWidth > 0 && outHeight > 0)
        inJustDecodeBounds = false
    }

    fun decode(bytes: ByteArray): Bitmap {
        require(bytes.size in 1..ProfilePhoto.MAX)
        val options = bounds(bytes)
        require(options.outMimeType == "image/jpeg")
        require(maxOf(options.outWidth, options.outHeight) <= ProfilePhoto.SIDE)
        return requireNotNull(BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options))
    }

    fun process(bytes: ByteArray): ByteArray {
        require(bytes.size in 1..MAX_SOURCE)
        val options = bounds(bytes)
        options.inSampleSize = 1
        while (maxOf(options.outWidth, options.outHeight) / options.inSampleSize > 2048) {
            options.inSampleSize *= 2
        }
        val original = requireNotNull(BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options))
        val rotation = runCatching {
            ExifInterface(bytes.inputStream()).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1)
        }.getOrDefault(1)
        val transform = Matrix()
        when (rotation) {
            2 -> transform.setScale(-1f, 1f)
            3 -> transform.setRotate(180f)
            4 -> transform.setScale(1f, -1f)
            5 -> { transform.setRotate(90f); transform.postScale(-1f, 1f) }
            6 -> transform.setRotate(90f)
            7 -> { transform.setRotate(-90f); transform.postScale(-1f, 1f) }
            8 -> transform.setRotate(-90f)
        }
        val ratio = minOf(1f, ProfilePhoto.SIDE.toFloat() / maxOf(original.width, original.height))
        transform.postScale(ratio, ratio)
        val clean = Bitmap.createBitmap(original, 0, 0, original.width, original.height, transform, true)
        val out = ByteArrayOutputStream()
        try {
            check(clean.compress(Bitmap.CompressFormat.JPEG, 88, out))
            require(out.size() in 1..ProfilePhoto.MAX)
            return out.toByteArray()
        } finally {
            if (clean !== original) clean.recycle()
            original.recycle()
        }
    }
}
