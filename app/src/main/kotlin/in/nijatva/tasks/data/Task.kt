package `in`.nijatva.tasks.data

/**
 * One task. `dueAt` is 0 when the task has no date — the difference between "someday" and
 * "today" is the whole point of a task list, so it is a field, not a convention.
 */
data class Task(
    val id: Long,
    val title: String,
    val done: Boolean = false,
    val dueAt: Long = 0L,
    val createdAt: Long = System.currentTimeMillis(),
) {
    val hasDue: Boolean get() = dueAt > 0L
}
