package com.example.counterapp.ui.theme

import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CounterColorsTest {
    @Test
    fun palette_has_twelve_distinct_colors() {
        assertEquals(12, CounterColors.map { it.color }.distinct().size)
    }

    @Test
    fun text_is_readable_on_every_color() {
        CounterColors.forEach { (color, _) ->
            val levels = listOf(color.luminance(), readableContentColor(color).luminance())
            val contrast = (levels.max() + 0.05f) / (levels.min() + 0.05f)
            assertTrue("Contrast $contrast is below 4.5 on $color", contrast >= 4.5f)
        }
    }
}
