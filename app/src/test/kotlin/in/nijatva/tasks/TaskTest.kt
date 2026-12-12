package `in`.nijatva.tasks

import `in`.nijatva.tasks.data.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The parts that can be wrong without looking wrong: whether a task counts as due today, and
 * whether a task without a date stays out of the dated lists.
 */
class TaskTest {

    private fun task(dueAt: Long = 0L, done: Boolean = false) =
        Task(id = 1, title = "test", done = done, dueAt = dueAt)

    @Test
    fun `a task with no date has no due`() {
        assertFalse(task().hasDue)
    }

    @Test
    fun `a task with a date has a due`() {
        assertTrue(task(dueAt = 1_000L).hasDue)
    }

    @Test
    fun `done tasks are still tasks with a due`() {
        val t = task(dueAt = 1_000L, done = true)
        assertTrue(t.hasDue)
        assertTrue(t.done)
    }

    @Test
    fun `a task keeps its title through a copy`() {
        val t = task().copy(done = true)
        assertEquals("test", t.title)
        assertTrue(t.done)
    }
}
