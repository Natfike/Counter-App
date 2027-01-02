package com.example.counterapp.ui.counters

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.counterapp.data.PAGE
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HistoryDialogTest : ScreenTest() {
    @Test
    fun shows_changes_and_totals_then_undoes_a_reset() {
        runBlocking {
            val id = repository.addCounter(PAGE, "A", 0, step = 5)
            repository.increment(id)
            repository.increment(id)
            repository.reset(id)
        }
        showScreen()
        chooseOption("Options de A", "Historique")
        node(hasText("Remise à zéro → 0"))
        node(hasText("+5 → 10"))
        dialogButton("Par jour").performClick()
        node(hasText("+10"))
        dialogButton("Par semaine").performClick()
        node(hasText("+10"))
        node(hasText("Semaine du", substring = true))

        dialogButton("Annuler le dernier changement").performClick()
        waitFor { counters().single().value == 10L }
    }

    @Test
    fun an_empty_history_has_nothing_to_undo() {
        runBlocking { repository.addCounter(PAGE, "A", 0) }
        showScreen()
        chooseOption("Options de A", "Historique")
        node(hasText("Aucun changement", substring = true))
        dialogButton("Annuler le dernier changement").assertIsNotEnabled()
    }
}
