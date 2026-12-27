package com.example.counterapp.ui.counters

import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.counterapp.data.PAGE
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
class AccessibilityTest : ScreenTest() {
    @Test
    fun new_value_is_announced() {
        runBlocking { repository.increment(repository.addCounter(PAGE, "Pompes", 0, step = 42)) }
        showScreen()
        node(hasText("42")).assert(
            SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite),
        )
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp")
    fun counting_still_fits_a_small_screen_with_the_largest_text() {
        RuntimeEnvironment.setFontScale(2f)
        val name = "Un nom de compteur particulièrement long"
        runBlocking { repository.increment(repository.addCounter(PAGE, name, 0, step = 1_234_567_890)) }
        showScreen()
        node(hasText(name)).assertIsDisplayed()
        node(hasText("1,234,567,890")).assertIsDisplayed()
        listOf("Augmenter $name", "Diminuer $name", "Options de $name").forEach {
            val button = node(hasContentDescription(it)).assertIsDisplayed()
            // The touch area may be larger than the drawing.
            val touchArea = button.fetchSemanticsNode().touchBoundsInRoot.size
            val minimum = with(compose.density) { 48.dp.toPx() }
            assertTrue("$it: $touchArea", touchArea.minDimension >= minimum)
        }
    }
}
