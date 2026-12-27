package com.example.counterapp.ui.counters

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.counterapp.data.PAGE
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GroupsTest : ScreenTest() {
    @Test
    fun creates_and_renames_a_group() {
        showScreen()
        click("Nouveau groupe")
        dialogButton("Enregistrer").assertIsNotEnabled()
        field("Nom").performTextReplacement("Sport")
        dialogButton("Enregistrer").performClick()

        chooseOption("Options du groupe Sport", "Renommer")
        field("Nom").performTextReplacement("Santé")
        dialogButton("Enregistrer").performClick()

        waitFor { groups().map { it.name } == listOf("Santé") }
    }

    @Test
    fun counter_moves_to_the_group_chosen_in_its_form() {
        val group = runBlocking {
            repository.addCounter(PAGE, "Pompes", 0)
            repository.addGroup(PAGE, "Sport")
        }
        showScreen()
        chooseOption("Options de Pompes", "Modifier")
        node(hasText("Groupe")).performScrollTo().performClick()
        node(hasText("Sport") and hasClickAction() and hasNoToggleDescription).performClick()
        dialogButton("Enregistrer").performClick()

        waitFor { counters().single().groupId == group }
    }

    @Test
    fun group_shows_its_total_and_stays_folded() {
        runBlocking {
            val group = repository.addGroup(PAGE, "Sport")
            repository.increment(repository.addCounter(PAGE, "Pompes", 0, step = 10, groupId = group))
            repository.decrement(repository.addCounter(PAGE, "Abdos", 0, step = 3, groupId = group))
            repository.increment(repository.addCounter(PAGE, "Cafés", 0, step = 100))
        }
        showScreen()
        node(hasText("Total : 7"))
        click("Replier Sport")
        waitUntilGone(hasText("Pompes"))
        node(hasText("Total : 7"))
        node(hasText("Cafés"))
        waitFor { groups().single().collapsed }

        click("Déplier Sport")
        node(hasText("Pompes"))
    }

    @Test
    fun deleting_a_group_keeps_its_counters() {
        runBlocking { repository.addCounter(PAGE, "Pompes", 0, groupId = repository.addGroup(PAGE, "Sport")) }
        showScreen()
        chooseOption("Options du groupe Sport", "Supprimer")
        dialogButton("Supprimer").performClick()

        waitFor { groups().isEmpty() }
        node(hasText("Pompes"))
        assertEquals(null, counters().single().groupId)
    }

    // The group title behind the dialog also reads "Sport" and is clickable.
    private val hasNoToggleDescription =
        hasContentDescription("Replier Sport").not()
}
