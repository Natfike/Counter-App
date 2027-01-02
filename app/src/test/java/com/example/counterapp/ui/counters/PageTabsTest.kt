package com.example.counterapp.ui.counters

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.counterapp.data.PAGE
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PageTabsTest : ScreenTest() {
    private fun tab(name: String) =
        node(hasText(name) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))

    /** A first page with counter A, and a second one, "KH", with counter B. */
    private fun twoPages(): Long = runBlocking {
        val kh = repository.addPage("KH")
        repository.addCounter(PAGE, "A", 0)
        repository.addCounter(kh, "B", 0)
        kh
    }

    @Test
    fun tabs_and_swipes_show_the_counters_of_each_page() {
        twoPages()
        showScreen()
        node(hasText("A"))
        tab("KH").performClick()
        node(hasText("B"))
        waitUntilGone(hasText("A"))
        tab("Principal").performClick()
        node(hasText("A"))

        compose.onNode(isRoot()).performTouchInput { swipeLeft() }
        node(hasText("B"))
        tab("KH").assertIsSelected()
    }

    @Test
    fun a_new_page_is_shown_and_receives_new_counters() {
        showScreen()
        chooseOption("Plus d'options", "Nouvelle page")
        field("Nom").performTextReplacement("KH")
        dialogButton("Enregistrer").performClick()
        tab("KH")
        compose.waitUntil(5_000) {
            compose.onAllNodes(
                hasText("KH") and SemanticsMatcher.expectValue(SemanticsProperties.Selected, true),
            ).fetchSemanticsNodes().isNotEmpty()
        }

        click("Nouveau compteur")
        field("Nom").performTextReplacement("Victoires")
        dialogButton("Enregistrer").performClick()
        waitFor { counters().size == 1 }
        assertEquals(pages().last().id, counters().single().pageId)
    }

    @Test
    fun renaming_changes_the_displayed_page() {
        twoPages()
        showScreen()
        tab("KH").performClick()
        node(hasText("B"))
        chooseOption("Plus d'options", "Renommer la page")
        field("Nom").performTextReplacement("Jeux")
        dialogButton("Enregistrer").performClick()
        waitFor { pages().map { it.name } == listOf("Principal", "Jeux") }
    }

    @Test
    fun deleting_the_last_tab_asks_first_then_shows_the_remaining_page() {
        twoPages()
        showScreen()
        tab("KH").performClick()
        node(hasText("B"))
        chooseOption("Plus d'options", "Supprimer la page")
        dialogButton("Annuler").performClick()
        compose.waitForIdle()
        assertEquals(2, pages().size)

        chooseOption("Plus d'options", "Supprimer la page")
        dialogButton("Supprimer").performClick()
        node(hasText("A"))
        assertEquals(listOf("Principal"), pages().map { it.name })
        assertEquals(listOf("A"), counters().map { it.name })
    }

    @Test
    fun the_only_page_cannot_be_deleted() {
        showScreen()
        click("Plus d'options")
        node(hasText("Renommer la page"))
        waitUntilGone(hasText("Supprimer la page"))
    }

    @Test
    fun a_moved_page_stays_on_screen() {
        twoPages()
        showScreen()
        tab("KH").performClick()
        node(hasText("B"))
        click("Réorganiser")
        click("Déplacer la page à gauche")
        waitFor { pages().map { it.name } == listOf("KH", "Principal") }
        node(hasText("B"))
        tab("KH").assertIsSelected()
    }

    @Test
    fun displayed_page_survives_a_rotation() {
        twoPages()
        showScreen()
        tab("KH").performClick()
        node(hasText("B"))
        restoration.emulateSavedInstanceStateRestore()
        node(hasText("B"))
        tab("KH").assertIsSelected()
    }

    @Test
    fun a_counter_changes_page_from_its_form_and_leaves_its_group() {
        val kh = twoPages()
        runBlocking {
            val group = repository.addGroup(PAGE, "Sport")
            val a = counters().single { it.name == "A" }
            repository.updateCounter(a.id, "A", 0, 1, PAGE, group, null)
        }
        showScreen()
        chooseOption("Options de A", "Modifier")
        node(hasText("Page")).performClick()
        node(hasText("KH") and hasClickAction() and hasAnyAncestor(isPopup())).performClick()
        dialogButton("Enregistrer").performClick()

        waitFor { counters().single { it.name == "A" }.pageId == kh }
        assertEquals(null, counters().single { it.name == "A" }.groupId)
    }

    @Test
    fun a_group_changes_page_with_its_counters() {
        val kh = runBlocking {
            repository.addCounter(PAGE, "A", 0, groupId = repository.addGroup(PAGE, "Sport"))
            repository.addPage("KH")
        }
        showScreen()
        chooseOption("Options du groupe Sport", "Modifier")
        node(hasText("Page")).performClick()
        node(hasText("KH") and hasClickAction() and hasAnyAncestor(isPopup())).performClick()
        dialogButton("Enregistrer").performClick()

        waitFor { groups().single().pageId == kh }
        assertEquals(kh, counters().single().pageId)
        assertEquals(groups().single().id, counters().single().groupId)
    }
}
