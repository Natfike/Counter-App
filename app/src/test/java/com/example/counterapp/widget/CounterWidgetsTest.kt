package com.example.counterapp.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.view.View
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.counterapp.CounterApplication
import com.example.counterapp.R
import com.example.counterapp.data.PAGE
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

@RunWith(AndroidJUnit4::class)
class CounterWidgetsTest {
    private val app = ApplicationProvider.getApplicationContext<CounterApplication>()
    private val repository = app.repository
    private val widgets = app.widgets
    private val manager = shadowOf(AppWidgetManager.getInstance(app))
    private val widgetId =
        manager.createWidget(CounterWidgetProvider::class.java, R.layout.counter_widget)

    private fun <T : View> view(id: Int): T = manager.getViewFor(widgetId).findViewById(id)

    private fun text(id: Int) = view<TextView>(id).text.toString()

    private fun show(type: WidgetTargetType, id: Long) =
        runBlocking { widgets.setTarget(widgetId, WidgetTarget(type, id)) }

    @Test
    fun a_counter_widget_shows_and_changes_its_counter() = runBlocking {
        val id = repository.addCounter(PAGE, "Pompes", 0, step = 5)
        show(WidgetTargetType.COUNTER, id)
        assertEquals("Pompes", text(R.id.widget_name))
        assertEquals("0", text(R.id.widget_value))
        assertEquals(View.VISIBLE, view<View>(R.id.widget_increment).visibility)

        widgets.changeCounter(widgetId, increase = true)
        widgets.changeCounter(widgetId, increase = true)
        widgets.changeCounter(widgetId, increase = false)
        assertEquals("5", text(R.id.widget_value))
        assertEquals(5L, repository.counters.first().single().value)
    }

    @Test
    fun group_and_page_widgets_show_totals_without_buttons() = runBlocking {
        val group = repository.addGroup(PAGE, "Sport")
        repository.increment(repository.addCounter(PAGE, "A", 0, step = 2, groupId = group))
        repository.increment(repository.addCounter(PAGE, "B", 0, step = 7))

        show(WidgetTargetType.GROUP, group)
        assertEquals("Sport", text(R.id.widget_name))
        assertEquals("2", text(R.id.widget_value))
        assertEquals(View.GONE, view<View>(R.id.widget_increment).visibility)
        assertEquals(View.GONE, view<View>(R.id.widget_decrement).visibility)

        show(WidgetTargetType.PAGE, PAGE)
        assertEquals("Principal", text(R.id.widget_name))
        assertEquals("9", text(R.id.widget_value))
    }

    @Test
    fun a_widget_whose_counter_was_deleted_asks_to_choose_again() = runBlocking {
        val id = repository.addCounter(PAGE, "A", 0)
        show(WidgetTargetType.COUNTER, id)
        repository.deleteCounter(id)
        widgets.updateAll()
        assertEquals("Touche pour choisir un compteur", text(R.id.widget_name))
        assertEquals(View.GONE, view<View>(R.id.widget_row).visibility)
    }

    @Test
    fun a_removed_widget_is_forgotten() {
        show(WidgetTargetType.PAGE, PAGE)
        widgets.forget(intArrayOf(widgetId))
        assertNull(widgets.targetOf(widgetId))
    }

    @Test
    fun leaving_the_choice_cancels_the_widget() {
        val intent = Intent(app, WidgetConfigActivity::class.java)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
        ActivityScenario.launchActivityForResult<WidgetConfigActivity>(intent).use {
            it.onActivity { activity -> activity.finish() }
            assertEquals(Activity.RESULT_CANCELED, it.result.resultCode)
        }
    }
}
