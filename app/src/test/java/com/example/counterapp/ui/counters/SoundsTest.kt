package com.example.counterapp.ui.counters

import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.counterapp.data.CounterSound
import com.example.counterapp.data.PAGE
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class SoundsTest : ScreenTest() {
    private fun chooseSound(name: String) {
        node(hasText("Son")).performScrollTo().performClick()
        node(hasText(name) and hasClickAction() and hasAnyAncestor(isPopup())).performScrollTo().performClick()
    }

    @Test
    fun the_sound_of_the_page_is_previewed_and_saved() {
        showScreen()
        chooseOption("Plus d'options", "Son de la page")
        node(hasText("Son") and hasClickAction()).performClick()
        node(hasText("Cloche") and hasClickAction() and hasAnyAncestor(isPopup())).performClick()
        dialogButton("Enregistrer").performClick()
        waitFor { pages().single().sound == CounterSound.BELL }
        assertEquals(listOf(CounterSound.BELL to false), playedSounds)
    }

    @Test
    fun a_group_and_a_counter_can_have_their_own_sound() {
        runBlocking {
            repository.setPageSound(PAGE, CounterSound.BELL)
            repository.addCounter(PAGE, "Pompes", 0, groupId = repository.addGroup(PAGE, "Sport"))
        }
        showScreen()
        chooseOption("Options du groupe Sport", "Modifier")
        node(hasText("Comme la page (Cloche)"))
        chooseSound("Bois")
        dialogButton("Enregistrer").performClick()
        waitFor { groups().single().sound == CounterSound.WOOD }

        chooseOption("Options de Pompes", "Modifier")
        node(hasText("Comme le groupe (Bois)"))
        chooseSound("Clic")
        dialogButton("Enregistrer").performClick()
        waitFor { counters().single().sound == CounterSound.CLICK }
    }

    @Test
    fun a_sound_can_be_added_listened_to_chosen_and_deleted() {
        val file = File.createTempFile("Chat", ".mp3").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val name = file.nameWithoutExtension
        showScreen(pickedFile = file)
        chooseOption("Plus d'options", "Mes sons")
        dialogButton("Ajouter un son").performClick()
        node(hasText(name)).performClick()
        waitFor { playedSounds == listOf(CounterSound.custom(1) to false) }
        dialogButton("Fermer").performClick()

        chooseOption("Plus d'options", "Son de la page")
        node(hasText("Son") and hasClickAction()).performClick()
        node(hasText(name) and hasAnyAncestor(isPopup())).performScrollTo().performClick()
        dialogButton("Enregistrer").performClick()
        waitFor { pages().single().sound == CounterSound.custom(1) }

        chooseOption("Plus d'options", "Mes sons")
        chooseOption("Options du son $name", "Supprimer")
        dialogButton("Supprimer").performClick()
        waitFor { pages().single().sound == CounterSound.NONE }
        file.delete()
    }

    @Test
    fun each_counter_plays_the_closest_sound_chosen() {
        runBlocking {
            repository.setPageSound(PAGE, CounterSound.BELL)
            val sport = repository.addGroup(PAGE, "Sport")
            repository.updateGroup(sport, "Sport", PAGE, CounterSound.WOOD)
            val other = repository.addGroup(PAGE, "Autre")
            repository.addCounter(PAGE, "A", 0)
            repository.addCounter(PAGE, "B", 0, groupId = sport)
            repository.addCounter(PAGE, "C", 0, groupId = sport, sound = CounterSound.NONE)
            repository.addCounter(PAGE, "D", 0, groupId = other)
        }
        val content = runBlocking {
            buildPages(pages(), groups(), counters()).single()
        }
        assertEquals(
            mapOf(
                "A" to CounterSound.BELL,
                "B" to CounterSound.WOOD,
                "C" to CounterSound.NONE,
                "D" to CounterSound.BELL,
            ),
            content.counters.associate { it.name to content.soundOf(it) },
        )
    }

    @Test
    fun adding_and_removing_play_the_sound_and_removing_is_lower() {
        runBlocking {
            repository.setPageSound(PAGE, CounterSound.POP)
            repository.addCounter(PAGE, "A", 0)
        }
        showScreen()
        click("Augmenter A")
        waitFor { counters().single().value == 1L }
        click("Diminuer A")
        waitFor { counters().single().value == 0L }
        assertEquals(listOf(CounterSound.POP to false, CounterSound.POP to true), playedSounds)
    }

    @Test
    fun the_page_shows_the_total_of_grouped_and_ungrouped_counters() {
        runBlocking {
            val sport = repository.addGroup(PAGE, "Sport")
            repository.increment(repository.addCounter(PAGE, "A", 0, step = 10, groupId = sport))
            repository.decrement(repository.addCounter(PAGE, "B", 0, step = 3))
        }
        showScreen()
        node(hasText("Total de la page : 7"))
        node(hasText("Total : 10"))
    }
}
