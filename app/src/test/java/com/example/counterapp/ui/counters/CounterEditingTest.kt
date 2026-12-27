package com.example.counterapp.ui.counters

import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.counterapp.data.PAGE
import com.example.counterapp.data.local.CounterEntity
import com.example.counterapp.ui.theme.CounterColors
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CounterEditingTest : ScreenTest() {
    @Test
    fun creates_a_counter_with_name_step_and_color() {
        showScreen()
        click("Nouveau compteur")
        field("Nom").performTextReplacement("Pompes")
        field("Pas").performTextReplacement("10")
        node(hasContentDescription("Bleu")).performScrollTo().performClick().assertIsSelected()
        dialogButton("Enregistrer").performClick()

        waitFor { counters().size == 1 }
        val blue = CounterColors[7].color.toArgb()
        assertEquals(
            CounterEntity(counters().single().id, "Pompes", blue, value = 0, step = 10, position = 0, pageId = PAGE),
            counters().single(),
        )
    }

    @Test
    fun blank_name_or_zero_step_cannot_be_saved() {
        showScreen()
        click("Nouveau compteur")
        dialogButton("Enregistrer").assertIsNotEnabled()
        field("Nom").performTextReplacement("   ")
        dialogButton("Enregistrer").assertIsNotEnabled()
        field("Nom").performTextReplacement("A")
        dialogButton("Enregistrer").assertIsEnabled()
        field("Pas").performTextReplacement("0")
        dialogButton("Enregistrer").assertIsNotEnabled()
    }

    @Test
    fun editing_changes_the_name_and_keeps_the_value() {
        runBlocking { repository.increment(repository.addCounter(PAGE, "Pompes", 0)) }
        showScreen()
        chooseOption("Options de Pompes", "Modifier")
        field("Nom").performTextReplacement("Abdos")
        dialogButton("Enregistrer").performClick()

        waitFor { counters().single().name == "Abdos" }
        assertEquals(1, counters().single().value)
    }

    @Test
    fun open_form_survives_a_rotation() {
        showScreen()
        click("Nouveau compteur")
        field("Nom").performTextReplacement("Brouillon")
        restoration.emulateSavedInstanceStateRestore()
        field("Brouillon").assertExists()
    }

    @Test
    fun reset_asks_first() {
        runBlocking { repository.increment(repository.addCounter(PAGE, "Pompes", 0)) }
        showScreen()
        chooseOption("Options de Pompes", "Remettre à zéro")
        dialogButton("Annuler").performClick()
        compose.waitForIdle()
        assertEquals(1, counters().single().value)

        chooseOption("Options de Pompes", "Remettre à zéro")
        dialogButton("Remettre à zéro").performClick()
        waitFor { counters().single().value == 0L }
    }

    @Test
    fun delete_asks_first() {
        runBlocking { repository.addCounter(PAGE, "Pompes", 0) }
        showScreen()
        chooseOption("Options de Pompes", "Supprimer")
        dialogButton("Annuler").performClick()
        compose.waitForIdle()
        assertEquals(1, counters().size)

        chooseOption("Options de Pompes", "Supprimer")
        dialogButton("Supprimer").performClick()
        waitFor { counters().isEmpty() }
    }
}
