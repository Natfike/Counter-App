package com.example.counterapp.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import com.example.counterapp.CounterApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Receives the events of the home screen widgets, even when the app is closed. */
class CounterWidgetProvider : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        when (val action = intent.action) {
            ACTION_INCREMENT, ACTION_DECREMENT -> {
                val widgetId = intent.getIntExtra(
                    AppWidgetManager.EXTRA_APPWIDGET_ID,
                    AppWidgetManager.INVALID_APPWIDGET_ID,
                )
                runAsync { widgets(context).changeCounter(widgetId, action == ACTION_INCREMENT) }
            }
            else -> super.onReceive(context, intent)
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, widgetIds: IntArray) =
        runAsync { widgets(context).updateAll() }

    override fun onDeleted(context: Context, widgetIds: IntArray) = widgets(context).forget(widgetIds)

    private fun widgets(context: Context) =
        (context.applicationContext as CounterApplication).widgets

    /** Keeps the process alive until [action] is done. */
    private fun runAsync(action: suspend () -> Unit) {
        val pending: PendingResult? = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                action()
            } finally {
                pending?.finish()
            }
        }
    }

    companion object {
        const val ACTION_INCREMENT = "com.example.counterapp.INCREMENT"
        const val ACTION_DECREMENT = "com.example.counterapp.DECREMENT"
    }
}
