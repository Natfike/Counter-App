package com.example.counterapp.ui.counters

import android.content.Context
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.counterapp.data.CounterRepository
import com.example.counterapp.data.local.CounterDatabase
import com.example.counterapp.ui.theme.CounterAppTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Drives the real screen, view model and repository on top of an in-memory database. */
@RunWith(AndroidJUnit4::class)
class CountersScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val database = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext<Context>(),
        CounterDatabase::class.java,
    ).build()
    private val repository = CounterRepository(database)

    @After
    fun tearDown() = database.close()

    private fun showScreen() {
        val viewModel = CountersViewModel(repository)
        compose.setContent { CounterAppTheme { CountersScreen(viewModel) } }
    }

    private fun waitForText(text: String) =
        compose.waitUntil(5_000) {
            compose.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()
        }

    private fun clickDescription(description: String) {
        compose.waitUntil(5_000) {
            compose.onAllNodes(hasContentDescription(description)).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithContentDescription(description).performClick()
    }

    @Test
    fun empty_list_shows_a_message() {
        showScreen()
        waitForText("Aucun compteur pour le moment.\nAppuie sur + pour en créer un.")
    }

    @Test
    fun buttons_change_the_value_by_the_step() {
        runBlocking { repository.addCounter("Pompes", 0, step = 5) }
        showScreen()
        clickDescription("Augmenter Pompes")
        waitForText("5")
        clickDescription("Diminuer Pompes")
        waitForText("0")
        clickDescription("Diminuer Pompes")
        waitForText("-5")
        compose.onNodeWithText("Pompes").assertExists()
    }
}
