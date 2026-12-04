package de.shakie.billcheck.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.media.ExifInterface
import android.net.Uri
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer

/** Image bytes exactly as they are sent to an AI provider. */
internal class AiImagePayload(val mimeType: String, val bytes: ByteArray)

/**
 * Prepares a receipt or statement image for an AI provider.
 *
 * Phone cameras usually store a portrait photo as landscape pixels plus an EXIF orientation. The
 * local endpoint ignores that orientation, so the model read such a document turned by 90 degrees;
 * in the private image test this left currencies, quantities and check numbers empty. An image
 * whose EXIF orientation rotates or mirrors the pixels is therefore re-encoded upright. A file that
 * is already upright and small enough is sent unchanged.
 */
internal object AiImagePayloadReader {
    const val MAX_INLINE_BYTES = 18 * 1024 * 1024

    /** Keeps an ordinary 12-megapixel photo (4000 px) at full resolution when it is re-encoded. */
    const val MAX_IMAGE_EDGE = 4_096
    private const val JPEG_QUALITY = 94

    fun read(context: Context, uri: Uri): AiImagePayload {
        val resolver = context.contentResolver
        val mimeType = resolver.getType(uri)?.takeIf { it.startsWith("image/") } ?: "image/jpeg"
        val original = resolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Image cannot be opened")
        return prepare(mimeType, original)
    }

    fun prepare(mimeType: String, original: ByteArray): AiImagePayload {
        if (original.size <= MAX_INLINE_BYTES && !requiresUprightCopy(exifOrientation(original))) {
            return AiImagePayload(mimeType, original)
        }
        // ImageDecoder applies the EXIF orientation, so the decoded pixels are upright.
        val bitmap = ImageDecoder.decodeBitmap(
            ImageDecoder.createSource(ByteBuffer.wrap(original)),
        ) { decoder, info, _ ->
            val longest = maxOf(info.size.width, info.size.height)
            if (longest > MAX_IMAGE_EDGE) {
                val scale = MAX_IMAGE_EDGE.toFloat() / longest
                decoder.setTargetSize(
                    (info.size.width * scale).toInt().coerceAtLeast(1),
                    (info.size.height * scale).toInt().coerceAtLeast(1),
                )
            }
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
        return try {
            AiImagePayload(
                mimeType = "image/jpeg",
                bytes = ByteArrayOutputStream().use { output ->
                    check(bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)) {
                        "Image conversion failed"
                    }
                    output.toByteArray()
                },
            )
        } finally {
            bitmap.recycle()
        }
    }

    /** True for every EXIF orientation that rotates or mirrors the stored pixels (values 2 to 8). */
    fun requiresUprightCopy(exifOrientation: Int): Boolean =
        exifOrientation in ExifInterface.ORIENTATION_FLIP_HORIZONTAL..ExifInterface.ORIENTATION_ROTATE_270

    private fun exifOrientation(bytes: ByteArray): Int = runCatching {
        ExifInterface(ByteArrayInputStream(bytes))
            .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
}
