package com.example.counterapp.ui.counters

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.core.app.ActivityOptionsCompat
import androidx.test.core.app.ApplicationProvider
import com.example.counterapp.data.CounterRepository
import com.example.counterapp.data.backup.BackupFiles
import com.example.counterapp.data.local.CounterEntity
import com.example.counterapp.data.local.GroupEntity
import com.example.counterapp.data.local.PageEntity
import com.example.counterapp.data.inMemoryDatabase
import com.example.counterapp.ui.theme.CounterAppTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Rule
import java.io.File

/** Drives the real screen, view model and repository on top of an in-memory database. */
abstract class ScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val database = inMemoryDatabase()
    protected val repository = CounterRepository(database)
    protected val restoration = StateRestorationTester(compose)
    protected var pickerIntent: Intent? = null

    @After
    fun closeDatabase() = database.close()

    /** [pickedFile] is what the fake system file picker returns. */
    protected fun showScreen(pickedFile: File? = null) {
        val files = BackupFiles(ApplicationProvider.getApplicationContext<Context>().contentResolver, "Principal")
        val viewModel = CountersViewModel(repository, files)
        val picker = object : ActivityResultRegistryOwner {
            override val activityResultRegistry = object : ActivityResultRegistry() {
                override fun <I, O> onLaunch(
                    requestCode: Int,
                    contract: ActivityResultContract<I, O>,
                    input: I,
                    options: ActivityOptionsCompat?,
                ) {
                    pickerIntent = contract.createIntent(ApplicationProvider.getApplicationContext(), input)
                    dispatchResult(requestCode, pickedFile?.let { Uri.fromFile(it) })
                }
            }
        }
        restoration.setContent {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides picker) {
                CounterAppTheme { CountersScreen(viewModel) }
            }
        }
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

    protected fun pages(): List<PageEntity> = runBlocking { repository.pages.first() }

    protected fun waitFor(condition: () -> Boolean) = compose.waitUntil(5_000) {
        // Lets the main thread run, since pending work may need it before reaching the database.
        compose.waitForIdle()
        condition()
    }
}
