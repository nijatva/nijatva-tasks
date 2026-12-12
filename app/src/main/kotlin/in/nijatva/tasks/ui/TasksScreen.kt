package `in`.nijatva.tasks.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import `in`.nijatva.tasks.R
import `in`.nijatva.tasks.data.Task
import `in`.nijatva.tasks.data.Tasks
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class Filter(val labelRes: Int) {
    Today(R.string.filter_today),
    Upcoming(R.string.filter_upcoming),
    Someday(R.string.filter_someday),
    Done(R.string.filter_done),
}

@Composable
fun TasksScreen() {
    val context = LocalContext.current
    var filter by remember { mutableStateOf(Filter.Today) }
    var adding by remember { mutableStateOf(false) }
    var version by remember { mutableStateOf(0) }

    // Re-reading on every change is cheap for a list this size and keeps one source of truth.
    val shown = remember(filter, version) {
        when (filter) {
            Filter.Today -> Tasks.dueToday(context)
            Filter.Upcoming -> Tasks.upcoming(context)
            Filter.Someday -> Tasks.someday(context)
            Filter.Done -> Tasks.done(context)
        }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { adding = true }) {
                Text("+", style = MaterialTheme.typography.headlineMedium)
            }
        },
    ) { inner ->
        Column(modifier = Modifier.fillMaxSize().padding(inner).padding(horizontal = 16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Filter.entries.forEach { f ->
                    FilterChip(
                        selected = filter == f,
                        onClick = { filter = f },
                        label = { Text(stringResource(f.labelRes)) },
                    )
                }
            }

            if (shown.isEmpty()) {
                Text(
                    text = stringResource(R.string.nothing_here),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 32.dp),
                )
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(shown, key = { it.id }) { task ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = task.done,
                                onCheckedChange = {
                                    Tasks.update(context, task.copy(done = !task.done))
                                    version++
                                },
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    textDecoration = if (task.done) TextDecoration.LineThrough else null,
                                    color = if (task.done) MaterialTheme.colorScheme.onSurfaceVariant
                                    else MaterialTheme.colorScheme.onSurface,
                                )
                                if (task.hasDue) {
                                    Text(
                                        text = due(task.dueAt),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (overdue(task)) MaterialTheme.colorScheme.error
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            TextButton(onClick = {
                                Tasks.remove(context, task.id)
                                version++
                            }) { Text(stringResource(R.string.delete)) }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    }
                }
            }
        }
    }

    if (adding) {
        AddTaskDialog(
            onDismiss = { adding = false },
            onSave = { title, dueAt ->
                Tasks.add(context, Task(id = System.currentTimeMillis(), title = title, dueAt = dueAt))
                adding = false
                version++
            },
        )
    }
}

@Composable
private fun AddTaskDialog(onDismiss: () -> Unit, onSave: (String, Long) -> Unit) {
    var title by remember { mutableStateOf("") }
    var when_ by remember { mutableStateOf(0) }  // 0 none, 1 today, 2 tomorrow, 3 next week

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.new_task)) },
        text = {
            Column {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.task_title)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        0 to R.string.when_none,
                        1 to R.string.when_today,
                        2 to R.string.when_tomorrow,
                        3 to R.string.when_week,
                    ).forEach { (value, labelRes) ->
                        FilterChip(
                            selected = when_ == value,
                            onClick = { when_ = value },
                            label = { Text(stringResource(labelRes)) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank(),
                onClick = { onSave(title.trim(), dueFor(when_)) },
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** 9am on the chosen day: a reminder at 00:00 is a reminder nobody sees. */
private fun dueFor(choice: Int): Long {
    if (choice == 0) return 0L
    val cal = Calendar.getInstance()
    when (choice) {
        1 -> Unit
        2 -> cal.add(Calendar.DAY_OF_YEAR, 1)
        3 -> cal.add(Calendar.DAY_OF_YEAR, 7)
    }
    cal.set(Calendar.HOUR_OF_DAY, 9)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    // Today at 9am may already have passed; then it means tomorrow.
    if (choice == 1 && cal.timeInMillis < System.currentTimeMillis()) {
        cal.add(Calendar.DAY_OF_YEAR, 1)
    }
    return cal.timeInMillis
}

private fun due(millis: Long): String =
    SimpleDateFormat("EEE, d MMM · HH:mm", Locale.getDefault()).format(Date(millis))

private fun overdue(task: Task): Boolean = task.hasDue && !task.done && task.dueAt < System.currentTimeMillis()
