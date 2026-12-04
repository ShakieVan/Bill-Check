package de.shakie.billcheck.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.media.ExifInterface
import androidx.test.platform.app.InstrumentationRegistry
import java.io.ByteArrayInputStream
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class AiImagePayloadReaderInstrumentedTest {
    @Test
    fun uprightImageIsSentByteForByte() {
        val original = landscapeJpeg(ExifInterface.ORIENTATION_NORMAL)

        val payload = AiImagePayloadReader.prepare("image/jpeg", original)

        assertSame(original, payload.bytes)
        assertEquals("image/jpeg", payload.mimeType)
    }

    @Test
    fun portraitPhotoStoredAsLandscapeIsSentUpright() {
        // The usual camera case: landscape pixels, EXIF says "turn 90 degrees clockwise to view".
        val original = landscapeJpeg(ExifInterface.ORIENTATION_ROTATE_90)

        val payload = AiImagePayloadReader.prepare("image/jpeg", original)

        assertEquals("image/jpeg", payload.mimeType)
        // BitmapFactory ignores EXIF, so this shows the pixels exactly as a provider receives them.
        val sent = BitmapFactory.decodeByteArray(payload.bytes, 0, payload.bytes.size)
        assertEquals(SHORT_EDGE, sent.width)
        assertEquals(LONG_EDGE, sent.height)
        // Turning clockwise moves the stored left half (red) to the top and the right half (blue)
        // to the bottom.
        assertTrue("top must be red", sent.getPixel(SHORT_EDGE / 2, LONG_EDGE / 4).isMostly(Color.RED))
        assertTrue("bottom must be blue", sent.getPixel(SHORT_EDGE / 2, LONG_EDGE * 3 / 4).isMostly(Color.BLUE))
        // The copy carries no orientation that a provider could apply a second time.
        val orientation = ExifInterface(ByteArrayInputStream(payload.bytes))
            .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        assertFalse("orientation $orientation", AiImagePayloadReader.requiresUprightCopy(orientation))
    }

    @Test
    fun upsideDownPhotoIsSentUpright() {
        val original = landscapeJpeg(ExifInterface.ORIENTATION_ROTATE_180)

        val payload = AiImagePayloadReader.prepare("image/jpeg", original)

        val sent = BitmapFactory.decodeByteArray(payload.bytes, 0, payload.bytes.size)
        assertEquals(LONG_EDGE, sent.width)
        assertEquals(SHORT_EDGE, sent.height)
        assertTrue("left must be blue", sent.getPixel(LONG_EDGE / 4, SHORT_EDGE / 2).isMostly(Color.BLUE))
        assertTrue("right must be red", sent.getPixel(LONG_EDGE * 3 / 4, SHORT_EDGE / 2).isMostly(Color.RED))
    }

    /** A landscape JPEG with a red left and a blue right half and the given EXIF orientation. */
    private fun landscapeJpeg(orientation: Int): ByteArray {
        val bitmap = Bitmap.createBitmap(LONG_EDGE, SHORT_EDGE, Bitmap.Config.ARGB_8888)
        Canvas(bitmap).apply {
            drawRect(0f, 0f, LONG_EDGE / 2f, SHORT_EDGE.toFloat(), Paint().apply { color = Color.RED })
            drawRect(LONG_EDGE / 2f, 0f, LONG_EDGE.toFloat(), SHORT_EDGE.toFloat(), Paint().apply { color = Color.BLUE })
        }
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = File.createTempFile("ai-payload", ".jpg", context.cacheDir)
        return try {
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it) }
            ExifInterface(file.absolutePath).apply {
                setAttribute(ExifInterface.TAG_ORIENTATION, orientation.toString())
                saveAttributes()
            }
            file.readBytes()
        } finally {
            file.delete()
        }
    }

    private fun Int.isMostly(expected: Int): Boolean =
        kotlin.math.abs(Color.red(this) - Color.red(expected)) < 60 &&
            kotlin.math.abs(Color.green(this) - Color.green(expected)) < 60 &&
            kotlin.math.abs(Color.blue(this) - Color.blue(expected)) < 60

    private companion object {
        const val LONG_EDGE = 320
        const val SHORT_EDGE = 160
    }
}
