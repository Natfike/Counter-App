package com.example.counterapp.ui.theme

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.example.counterapp.R

/** A color offered for counters, with a name that screen readers can announce. */
data class CounterColor(val color: Color, @param:StringRes val nameRes: Int)

val CounterColors = listOf(
    CounterColor(Color(0xFFD32F2F), R.string.color_red),
    CounterColor(Color(0xFFF57C00), R.string.color_orange),
    CounterColor(Color(0xFFFBC02D), R.string.color_yellow),
    CounterColor(Color(0xFF9CCC65), R.string.color_light_green),
    CounterColor(Color(0xFF388E3C), R.string.color_green),
    CounterColor(Color(0xFF00897B), R.string.color_teal),
    CounterColor(Color(0xFF29B6F6), R.string.color_light_blue),
    CounterColor(Color(0xFF1976D2), R.string.color_blue),
    CounterColor(Color(0xFF7B1FA2), R.string.color_purple),
    CounterColor(Color(0xFFEC407A), R.string.color_pink),
    CounterColor(Color(0xFF6D4C41), R.string.color_brown),
    CounterColor(Color(0xFF546E7A), R.string.color_gray),
)

/** Black or white, whichever contrasts most with [background] (WCAG formula). */
fun readableContentColor(background: Color): Color {
    val luminance = background.luminance()
    val contrastWithWhite = 1.05f / (luminance + 0.05f)
    val contrastWithBlack = (luminance + 0.05f) / 0.05f
    return if (contrastWithWhite >= contrastWithBlack) Color.White else Color.Black
}
