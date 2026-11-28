package cr.ac.utn.taskmanager.domain

import cr.ac.utn.taskmanager.domain.model.Task
import cr.ac.utn.taskmanager.domain.model.TaskPriority
import cr.ac.utn.taskmanager.domain.model.TaskStatus
import cr.ac.utn.taskmanager.domain.rules.TaskRuleError
import cr.ac.utn.taskmanager.domain.rules.TaskRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class TaskRulesTest {

    private val today = LocalDate.of(2026, 11, 28)

    private fun task(status: TaskStatus, due: LocalDate = today.plusDays(5)) = Task(
        id = "1", title = "t", description = "d", dueDate = due,
        creationDate = today, status = status, assignedTo = "Ana",
        priority = TaskPriority.LOW, notes = "n"
    )

    @Test
    fun newTaskMustBePending() {
        assertNull(TaskRules.validate(null, TaskStatus.PENDING, today, null, today))
        assertEquals(
            TaskRuleError.NEW_TASK_MUST_BE_PENDING,
            TaskRules.validate(null, TaskStatus.IN_PROGRESS, today, null, today)
        )
    }

    @Test
    fun completedAndCancelledAreLocked() {
        for (s in listOf(TaskStatus.COMPLETED, TaskStatus.CANCELLED)) {
            assertFalse(TaskRules.isEditable(s))
            assertEquals(
                TaskRuleError.TASK_LOCKED,
                TaskRules.validate(task(s), s, today, "x", today)
            )
        }
    }

    @Test
    fun pendingTransitions() {
        assertEquals(
            listOf(TaskStatus.PENDING, TaskStatus.IN_PROGRESS, TaskStatus.CANCELLED),
            TaskRules.allowedTransitions(TaskStatus.PENDING)
        )
        assertEquals(
            TaskRuleError.INVALID_TRANSITION,
            TaskRules.validate(task(TaskStatus.PENDING), TaskStatus.COMPLETED, today, null, today)
        )
    }

    @Test
    fun inProgressCannotGoBackToPending() {
        assertEquals(
            TaskRuleError.INVALID_TRANSITION,
            TaskRules.validate(task(TaskStatus.IN_PROGRESS), TaskStatus.PENDING, today, null, today)
        )
        assertNull(TaskRules.validate(task(TaskStatus.IN_PROGRESS), TaskStatus.COMPLETED, today, null, today))
    }

    @Test
    fun cancellingRequiresReason() {
        assertEquals(
            TaskRuleError.CANCELLATION_REASON_REQUIRED,
            TaskRules.validate(task(TaskStatus.PENDING), TaskStatus.CANCELLED, today, " ", today)
        )
        assertNull(TaskRules.validate(task(TaskStatus.PENDING), TaskStatus.CANCELLED, today, "Ya no aplica", today))
    }

    @Test
    fun cannotStartTaskWithPastDueDate() {
        val past = today.minusDays(1)
        assertEquals(
            TaskRuleError.DUE_DATE_PASSED,
            TaskRules.validate(task(TaskStatus.PENDING, past), TaskStatus.IN_PROGRESS, past, null, today)
        )
        // Vence hoy: todavía se puede iniciar
        assertNull(TaskRules.validate(task(TaskStatus.PENDING, today), TaskStatus.IN_PROGRESS, today, null, today))
        // Ya estaba en progreso: no se vuelve a validar la fecha
        assertNull(TaskRules.validate(task(TaskStatus.IN_PROGRESS, past), TaskStatus.IN_PROGRESS, past, null, today))
    }

    @Test
    fun onlyPendingOrInProgressCanBeParent() {
        assertTrue(TaskRules.canBeParent(TaskStatus.PENDING))
        assertTrue(TaskRules.canBeParent(TaskStatus.IN_PROGRESS))
        assertFalse(TaskRules.canBeParent(TaskStatus.COMPLETED))
        assertFalse(TaskRules.canBeParent(TaskStatus.CANCELLED))
    }
}
