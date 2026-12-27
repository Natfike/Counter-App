package com.example.counterapp.ui.counters

import android.content.Context
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.counterapp.data.CounterRepository
import com.example.counterapp.data.local.CounterDatabase
import com.example.counterapp.data.local.CounterEntity
import com.example.counterapp.data.local.GroupEntity
import com.example.counterapp.ui.theme.CounterAppTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Rule

/** Drives the real screen, view model and repository on top of an in-memory database. */
abstract class ScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val database = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext<Context>(),
        CounterDatabase::class.java,
    ).build()
    protected val repository = CounterRepository(database)
    protected val restoration = StateRestorationTester(compose)

    @After
    fun closeDatabase() = database.close()

    protected fun showScreen() {
        val viewModel = CountersViewModel(repository)
        restoration.setContent { CounterAppTheme { CountersScreen(viewModel) } }
    }

    /** Waits for the only node matching, since the database answers asynchronously. */
    protected fun node(matcher: SemanticsMatcher): SemanticsNodeInteraction {
        compose.waitUntil(5_000) { compose.onAllNodes(matcher).fetchSemanticsNodes().size == 1 }
        return compose.onNode(matcher)
    }

    protected fun waitUntilGone(matcher: SemanticsMatcher) =
        compose.waitUntil(5_000) { compose.onAllNodes(matcher).fetchSemanticsNodes().isEmpty() }

    protected fun field(label: String) = node(hasSetTextAction() and hasText(label))

    protected fun dialogButton(label: String) =
        node(hasText(label) and hasClickAction() and hasAnyAncestor(isDialog()))

    protected fun click(description: String) =
        node(hasContentDescription(description)).performClick()

    protected fun chooseOption(menu: String, option: String) {
        click(menu)
        node(hasText(option) and hasClickAction()).performClick()
    }

    protected fun counters(): List<CounterEntity> = runBlocking { repository.counters.first() }

    protected fun groups(): List<GroupEntity> = runBlocking { repository.groups.first() }

    protected fun waitFor(condition: () -> Boolean) = compose.waitUntil(5_000) { condition() }
}
