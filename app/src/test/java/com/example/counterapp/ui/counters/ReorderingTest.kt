package com.example.counterapp.ui.counters

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.counterapp.data.PAGE
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ReorderingTest : ScreenTest() {
    @Test
    fun arrows_move_a_counter_and_stop_at_both_ends() {
        runBlocking { listOf("A", "B").forEach { repository.addCounter(PAGE, it, 0) } }
        showScreen()
        click("Réorganiser")
        node(hasContentDescription("Monter A")).assertIsNotEnabled()
        node(hasContentDescription("Descendre B")).assertIsNotEnabled()
        click("Descendre A")

        waitFor { counters().map { it.name } == listOf("B", "A") }
        node(hasContentDescription("Monter A")).assertIsEnabled()
    }

    @Test
    fun arrows_move_a_group_with_its_counters() {
        runBlocking {
            repository.addCounter(PAGE, "Pompes", 0, groupId = repository.addGroup(PAGE, "Sport"))
            repository.addGroup(PAGE, "Maison")
        }
        showScreen()
        click("Réorganiser")
        click("Monter Maison")

        waitFor { groups().map { it.name } == listOf("Maison", "Sport") }
        waitFor { counters().single().groupId == groups().last().id }
    }

    @Test
    fun counting_is_hidden_until_reordering_is_done() {
        runBlocking { repository.addCounter(PAGE, "A", 0) }
        showScreen()
        click("Réorganiser")
        waitUntilGone(hasContentDescription("Augmenter A"))
        waitUntilGone(hasContentDescription("Nouveau compteur"))

        node(hasText("Terminé") and hasClickAction()).performClick()
        node(hasContentDescription("Augmenter A"))
        waitUntilGone(hasContentDescription("Monter A"))
    }
}
