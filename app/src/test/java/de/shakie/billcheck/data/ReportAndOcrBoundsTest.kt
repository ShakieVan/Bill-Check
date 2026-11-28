package de.shakie.billcheck.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportAndOcrBoundsTest {
    @Test
    fun `word boxes at the right image edge stay inside the image`() {
        val line = OcrNormalizedBounds(left = 0.005f, top = 0.1f, right = 1f, bottom = 0.2f)

        for (length in 2..40) {
            val word = HybridOcrPageBuilder.proportionalBounds(line, length - 1, length, length)
            requireNotNull(word)
            assertTrue("right edge for length $length", word.right <= 1f)
            assertEquals(1f, word.right, 1e-5f)
        }
    }

    @Test
    fun `long report lines are wrapped instead of cut`() {
        val summary = "Das Hotel berechnet drei Posten mehr als belegt. ".repeat(6).trim()

        val lines = wrapPdfLine(summary, 40)

        assertTrue(lines.all { it.length <= 40 })
        assertEquals(summary.split(' '), lines.joinToString(" ") { it.trim() }.split(' '))
        assertTrue(lines.drop(1).all { it.startsWith("  ") })
    }

    @Test
    fun `indented lines keep their indentation and long words are split`() {
        val lines = wrapPdfLine("  " + "x".repeat(25), 10)

        assertTrue(lines.all { it.length <= 10 })
        assertEquals("x".repeat(25), lines.joinToString("") { it.trim() })
        assertEquals(listOf("short"), wrapPdfLine("short", 10))
    }
}
