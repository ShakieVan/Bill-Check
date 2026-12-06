package de.shakie.billcheck

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import de.shakie.billcheck.data.LocalAiModelChoice
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class LocalAiModelChoiceListUiTest {
    @get:Rule
    val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private val models = listOf(
        LocalAiModelChoice("qwen4-35b-a3b", "Qwen4 35B A3B", "Q4_K_M", loaded = true, readsImages = true),
        LocalAiModelChoice("qwen/qwen3.8-27b", "Qwen3.8 27B", "Q8_0", loaded = false, readsImages = true),
        LocalAiModelChoice("vendor/text-only", "Text Only", null, loaded = false, readsImages = false),
        LocalAiModelChoice("served-by-something-else"),
    )

    @Test
    fun rowsShowWhatTheServerReportedAndSelectByTheirId() {
        var selected by mutableStateOf("qwen4-35b-a3b")
        compose.setContent {
            MaterialTheme {
                Surface {
                    // As wide as the settings dialog leaves it on a phone.
                    Column(Modifier.padding(horizontal = 48.dp, vertical = 24.dp)) {
                        LocalAiModelChoiceList(models, selected) { selected = it }
                    }
                }
            }
        }
        val loaded = context.getString(R.string.local_ai_model_loaded)
        val notLoaded = context.getString(R.string.local_ai_model_not_loaded)
        val noImages = context.getString(R.string.local_ai_model_no_images)

        compose.onNodeWithText("Qwen4 35B A3B").assertIsDisplayed()
        compose.onNodeWithText("qwen4-35b-a3b · Q4_K_M · $loaded").assertIsDisplayed()
        compose.onNodeWithText("qwen/qwen3.8-27b · Q8_0 · $notLoaded").assertIsDisplayed()
        compose.onNodeWithText("vendor/text-only · $notLoaded · $noImages").assertIsDisplayed()
        // An id without details stands alone.
        compose.onNodeWithText("served-by-something-else").assertIsDisplayed()
        compose.onAllNodes(isSelected()).assertCountEquals(1)
        saveScreenshot("local-ai-model-list.png")

        compose.onNodeWithText("Qwen3.8 27B").performClick()
        compose.waitForIdle()

        assertEquals("qwen/qwen3.8-27b", selected)
        compose.onAllNodes(isSelected()).assertCountEquals(1)

        compose.onNodeWithText("served-by-something-else").performClick()
        compose.waitForIdle()

        assertEquals("served-by-something-else", selected)
    }

    /** Kept with the test results when the build asks for additional test output. */
    private fun saveScreenshot(name: String) {
        val directory = InstrumentationRegistry.getArguments().getString("additionalTestOutputDir") ?: return
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        File(directory).mkdirs()
        File(directory, name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
