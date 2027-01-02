package com.example.counterapp.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.edit
import com.example.counterapp.MainActivity
import com.example.counterapp.R
import com.example.counterapp.data.CounterRepository
import com.example.counterapp.ui.counters.PageContent
import com.example.counterapp.ui.counters.buildPages
import com.example.counterapp.ui.theme.readableContentColor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.text.NumberFormat

/** The names are stored on the device, so they must never change. */
enum class WidgetTargetType { COUNTER, GROUP, PAGE }

/** What a widget shows: a counter, or the total of a group or page. */
data class WidgetTarget(val type: WidgetTargetType, val id: Long)

/** Draws the home screen widgets and remembers what each one shows. */
class CounterWidgets(private val context: Context, private val repository: CounterRepository) {
    private val targets = context.getSharedPreferences("widgets", Context.MODE_PRIVATE)
    private val manager = AppWidgetManager.getInstance(context)
    private val drawing = Mutex()

    val pages: Flow<List<PageContent>> =
        combine(repository.pages, repository.groups, repository.counters, ::buildPages)

    fun targetOf(widgetId: Int): WidgetTarget? {
        val (type, id) = targets.getString(widgetId.toString(), null)?.split(':') ?: return null
        return WidgetTarget(WidgetTargetType.valueOf(type), id.toLong())
    }

    suspend fun setTarget(widgetId: Int, target: WidgetTarget) {
        targets.edit { putString(widgetId.toString(), "${target.type.name}:${target.id}") }
        updateAll()
    }

    fun forget(widgetIds: IntArray) = targets.edit { widgetIds.forEach { remove(it.toString()) } }

    /** Adds or removes the step of the counter shown by a widget. */
    suspend fun changeCounter(widgetId: Int, increase: Boolean) {
        val target = targetOf(widgetId)
        if (target?.type == WidgetTargetType.COUNTER) {
            if (increase) repository.increment(target.id) else repository.decrement(target.id)
        }
        updateAll()
    }

    /** Redraws the widgets after every change, until cancelled. */
    suspend fun keepUpdated() = pages.conflate().collect { updateAll() }

    // One at a time and always from fresh data, so that an old value never replaces a newer one.
    suspend fun updateAll() = drawing.withLock {
        val ids = manager.getAppWidgetIds(ComponentName(context, CounterWidgetProvider::class.java))
        if (ids.isEmpty()) return@withLock
        val content = pages.first()
        ids.forEach { manager.updateAppWidget(it, draw(it, content)) }
    }

    private fun draw(widgetId: Int, pages: List<PageContent>): RemoteViews {
        val target = targetOf(widgetId)
        val shown = target?.let { find(it, pages) }
        val views = RemoteViews(context.packageName, R.layout.counter_widget)
        val background = Color(shown?.color ?: TOTAL_COLOR)
        val foreground = readableContentColor(background).toArgb()

        views.setInt(R.id.widget_background, "setColorFilter", background.toArgb())
        views.setTextViewText(R.id.widget_name, shown?.name ?: context.getString(R.string.widget_choose))
        views.setTextColor(R.id.widget_name, foreground)
        views.setViewVisibility(R.id.widget_row, if (shown != null) View.VISIBLE else View.GONE)
        views.setOnClickPendingIntent(
            android.R.id.background,
            if (shown != null) openApp() else chooseTarget(widgetId),
        )
        if (shown == null) return views

        views.setTextViewText(R.id.widget_value, NumberFormat.getIntegerInstance().format(shown.value))
        views.setTextColor(R.id.widget_value, foreground)
        val isCounter = target.type == WidgetTargetType.COUNTER
        listOf(
            Triple(R.id.widget_decrement, CounterWidgetProvider.ACTION_DECREMENT, R.string.decrement_counter),
            Triple(R.id.widget_increment, CounterWidgetProvider.ACTION_INCREMENT, R.string.increment_counter),
        ).forEach { (button, action, description) ->
            views.setViewVisibility(button, if (isCounter) View.VISIBLE else View.GONE)
            views.setInt(button, "setColorFilter", foreground)
            views.setContentDescription(button, context.getString(description, shown.name))
            views.setOnClickPendingIntent(button, change(widgetId, action))
        }
        return views
    }

    private class Shown(val name: String, val value: Long, val color: Int)

    private fun find(target: WidgetTarget, pages: List<PageContent>): Shown? = when (target.type) {
        WidgetTargetType.COUNTER -> pages.flatMap { it.counters }.find { it.id == target.id }
            ?.let { Shown(it.name, it.value, it.color) }
        WidgetTargetType.GROUP -> pages.flatMap { it.sections }.find { it.group?.id == target.id }
            ?.let { Shown(it.group!!.name, it.total, TOTAL_COLOR) }
        WidgetTargetType.PAGE -> pages.find { it.page.id == target.id }
            ?.let { Shown(it.page.name, it.total, TOTAL_COLOR) }
    }

    // The widget id as request code keeps the intents of different widgets apart.
    private fun change(widgetId: Int, action: String) = PendingIntent.getBroadcast(
        context,
        widgetId,
        Intent(context, CounterWidgetProvider::class.java)
            .setAction(action)
            .addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId),
        PENDING_FLAGS,
    )

    private fun chooseTarget(widgetId: Int) = PendingIntent.getActivity(
        context,
        widgetId,
        Intent(context, WidgetConfigActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId),
        PENDING_FLAGS,
    )

    // Same intent as the launcher icon, to return to the app rather than open it twice.
    private fun openApp() = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java)
            .setAction(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PENDING_FLAGS,
    )

    private companion object {
        const val PENDING_FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

        /** Indigo of the app icon, since groups and pages have no color. */
        const val TOTAL_COLOR = 0xFF4355B9.toInt()
    }
}
