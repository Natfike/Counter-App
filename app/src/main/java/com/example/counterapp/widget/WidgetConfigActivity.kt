package com.example.counterapp.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.counterapp.CounterApplication
import com.example.counterapp.R
import com.example.counterapp.ui.counters.PageContent
import com.example.counterapp.ui.theme.CounterAppTheme
import kotlinx.coroutines.launch
import java.text.NumberFormat

/** Opened when a widget is placed, to choose what it shows. */
class WidgetConfigActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val widgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        )
        val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
        // Leaving without choosing cancels the placement of the widget.
        setResult(RESULT_CANCELED, result)
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val widgets = (application as CounterApplication).widgets
        enableEdgeToEdge()
        setContent {
            CounterAppTheme {
                val pages by widgets.pages.collectAsStateWithLifecycle(emptyList())
                WidgetTargetList(pages) { target ->
                    lifecycleScope.launch {
                        widgets.setTarget(widgetId, target)
                        setResult(RESULT_OK, result)
                        finish()
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetTargetList(pages: List<PageContent>, onSelect: (WidgetTarget) -> Unit) {
    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.widget_choose_title)) }) },
    ) { innerPadding ->
        LazyColumn(contentPadding = innerPadding) {
            pages.forEach { content ->
                title(content.page.name)
                target(WidgetTarget(WidgetTargetType.PAGE, content.page.id), null, content.total, onSelect)
                content.sections.forEach { section ->
                    val group = section.group
                    if (group != null) {
                        target(
                            WidgetTarget(WidgetTargetType.GROUP, group.id), group.name, section.total, onSelect,
                        )
                    }
                    section.counters.forEach {
                        target(
                            WidgetTarget(WidgetTargetType.COUNTER, it.id), it.name, it.value, onSelect,
                            indent = if (group != null) 24.dp else 0.dp,
                        )
                    }
                }
            }
        }
    }
}

private fun LazyListScope.title(name: String) = item {
    Text(
        text = name,
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier
            .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 4.dp)
            .semantics { heading() },
    )
}

/** One choice; [name] is null for the total of the page, already named by the title above. */
private fun LazyListScope.target(
    target: WidgetTarget,
    name: String?,
    value: Long,
    onSelect: (WidgetTarget) -> Unit,
    indent: Dp = 0.dp,
) = item(key = "${target.type}-${target.id}") {
    val number = NumberFormat.getIntegerInstance().format(value)
    val text = when (target.type) {
        WidgetTargetType.COUNTER -> stringResource(R.string.widget_counter_choice, name.orEmpty(), number)
        WidgetTargetType.GROUP -> stringResource(R.string.widget_group_choice, name.orEmpty(), number)
        WidgetTargetType.PAGE -> stringResource(R.string.page_total, number)
    }
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect(target) }
            .padding(start = 16.dp + indent, top = 14.dp, end = 16.dp, bottom = 14.dp),
    )
}
