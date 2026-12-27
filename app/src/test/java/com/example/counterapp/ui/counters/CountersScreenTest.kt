package com.example.counterapp.ui.counters

import androidx.compose.ui.test.hasText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.counterapp.data.PAGE
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CountersScreenTest : ScreenTest() {
    @Test
    fun empty_list_shows_a_message() {
        showScreen()
        node(hasText("Aucun compteur dans cette page.\nAppuie sur + pour en créer un."))
    }

    @Test
    fun buttons_change_the_value_by_the_step() {
        runBlocking { repository.addCounter(PAGE, "Pompes", 0, step = 5) }
        showScreen()
        click("Augmenter Pompes")
        node(hasText("5"))
        click("Diminuer Pompes")
        node(hasText("0"))
        click("Diminuer Pompes")
        node(hasText("-5"))
        node(hasText("Pompes"))
    }
}
