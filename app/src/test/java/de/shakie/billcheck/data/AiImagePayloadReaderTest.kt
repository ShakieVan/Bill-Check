package de.shakie.billcheck.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AiImagePayloadReaderTest {
    @Test
    fun uprightOrUnknownOrientationIsSentUnchanged() {
        // 0 = tag missing or undefined, 1 = normal.
        assertFalse(AiImagePayloadReader.requiresUprightCopy(0))
        assertFalse(AiImagePayloadReader.requiresUprightCopy(1))
    }

    @Test
    fun everyRotatedOrMirroredOrientationIsReEncoded() {
        (2..8).forEach { orientation ->
            assertTrue("orientation $orientation", AiImagePayloadReader.requiresUprightCopy(orientation))
        }
    }

    @Test
    fun valuesOutsideTheExifRangeAreSentUnchanged() {
        assertFalse(AiImagePayloadReader.requiresUprightCopy(-1))
        assertFalse(AiImagePayloadReader.requiresUprightCopy(9))
    }
}
