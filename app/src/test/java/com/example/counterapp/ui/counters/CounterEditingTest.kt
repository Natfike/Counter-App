package com.example.counterapp.ui.counters

import android.content.Context
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.counterapp.data.CounterRepository
import com.example.counterapp.data.local.CounterDatabase
import com.example.counterapp.data.local.CounterEntity
import com.example.counterapp.ui.theme.CounterAppTheme
import com.example.counterapp.ui.theme.CounterColors
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CounterEditingTest {
    @get:Rule
    val compose = createComposeRule()

    private val database = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext<Context>(),
        CounterDatabase::class.java,
    ).build()
    private val repository = CounterRepository(database)
    private val restoration = StateRestorationTester(compose)

    @After
    fun tearDown() = database.close()

    private fun showScreen() {
        val viewModel = CountersViewModel(repository)
        restoration.setContent { CounterAppTheme { CountersScreen(viewModel) } }
    }

    private fun node(matcher: SemanticsMatcher) = run {
        compose.waitUntil(5_000) { compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
        compose.onNode(matcher)
    }

    private fun dialogButton(label: String) =
        node(hasText(label) and hasClickAction() and hasAnyAncestor(isDialog()))

    private fun openMenuItem(counter: String, item: String) {
        node(hasContentDescription("Options de $counter")).performClick()
        node(hasText(item) and hasClickAction()).performClick()
    }

    private fun counters(): List<CounterEntity> = runBlocking { repository.counters.first() }

    private fun waitForCounters(condition: (List<CounterEntity>) -> Boolean) =
        compose.waitUntil(5_000) { condition(counters()) }

    @Test
    fun creates_a_counter_with_name_step_and_color() {
        showScreen()
        node(hasContentDescription("Nouveau compteur")).performClick()
        node(hasSetTextAction() and hasText("Nom")).performTextReplacement("Pompes")
        node(hasSetTextAction() and hasText("Pas")).performTextReplacement("10")
        node(hasContentDescription("Bleu")).performScrollTo().performClick().assertIsSelected()
        dialogButton("Enregistrer").performClick()

        waitForCounters { it.size == 1 }
        val blue = CounterColors[7].color.toArgb()
        assertEquals(
            CounterEntity(counters().single().id, "Pompes", blue, value = 0, step = 10, position = 0),
            counters().single(),
        )
    }

    @Test
    fun blank_name_or_zero_step_cannot_be_saved() {
        showScreen()
        node(hasContentDescription("Nouveau compteur")).performClick()
        dialogButton("Enregistrer").assertIsNotEnabled()
        node(hasSetTextAction() and hasText("Nom")).performTextReplacement("   ")
        dialogButton("Enregistrer").assertIsNotEnabled()
        node(hasSetTextAction() and hasText("Nom")).performTextReplacement("A")
        dialogButton("Enregistrer").assertIsEnabled()
        node(hasSetTextAction() and hasText("Pas")).performTextReplacement("0")
        dialogButton("Enregistrer").assertIsNotEnabled()
    }

    @Test
    fun editing_changes_the_name_and_keeps_the_value() {
        runBlocking { repository.increment(repository.addCounter("Pompes", 0)) }
        showScreen()
        openMenuItem("Pompes", "Modifier")
        node(hasSetTextAction() and hasText("Nom")).performTextReplacement("Abdos")
        dialogButton("Enregistrer").performClick()

        waitForCounters { it.single().name == "Abdos" }
        assertEquals(1, counters().single().value)
    }

    @Test
    fun open_form_survives_a_rotation() {
        showScreen()
        node(hasContentDescription("Nouveau compteur")).performClick()
        node(hasSetTextAction() and hasText("Nom")).performTextReplacement("Brouillon")
        restoration.emulateSavedInstanceStateRestore()
        node(hasSetTextAction() and hasText("Brouillon")).assertExists()
    }

    @Test
    fun reset_asks_first() {
        runBlocking { repository.increment(repository.addCounter("Pompes", 0)) }
        showScreen()
        openMenuItem("Pompes", "Remettre à zéro")
        dialogButton("Annuler").performClick()
        compose.waitForIdle()
        assertEquals(1, counters().single().value)

        openMenuItem("Pompes", "Remettre à zéro")
        dialogButton("Remettre à zéro").performClick()
        waitForCounters { it.single().value == 0L }
    }

    @Test
    fun delete_asks_first() {
        runBlocking { repository.addCounter("Pompes", 0) }
        showScreen()
        openMenuItem("Pompes", "Supprimer")
        dialogButton("Annuler").performClick()
        compose.waitForIdle()
        assertEquals(1, counters().size)

        openMenuItem("Pompes", "Supprimer")
        dialogButton("Supprimer").performClick()
        waitForCounters { it.isEmpty() }
    }
}
