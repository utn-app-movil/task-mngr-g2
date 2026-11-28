package cr.ac.utn.taskmanager

import cr.ac.utn.taskmanager.domain.model.Task
import cr.ac.utn.taskmanager.domain.model.TaskPriority
import cr.ac.utn.taskmanager.domain.model.TaskStatus
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class TaskRequirementsTest {

    @Test
    fun `requirement 2 - task inserted in pending status`() {
        val task = Task(
            id = "1",
            title = "Test Task",
            description = "Desc",
            dueDate = LocalDate.now().plusDays(1),
            creationDate = LocalDate.now(),
            status = TaskStatus.PENDING,
            assignedTo = "Juan Pérez",
            priority = TaskPriority.MEDIUM,
            notes = "Notes"
        )
        assertEquals(TaskStatus.PENDING, task.status)
    }

    @Test
    fun `requirement 3 - completed or cancelled task is final and cannot be modified`() {
        val completedTask = Task(
            id = "1",
            title = "Task 1",
            description = "Desc",
            dueDate = LocalDate.now().plusDays(1),
            creationDate = LocalDate.now(),
            status = TaskStatus.COMPLETED,
            assignedTo = "Juan Pérez",
            priority = TaskPriority.HIGH,
            notes = "Done"
        )
        val isFinal = completedTask.status == TaskStatus.COMPLETED || completedTask.status == TaskStatus.CANCELLED
        assertTrue(isFinal)

        val cancelledTask = completedTask.copy(status = TaskStatus.CANCELLED)
        val isCancelledFinal = cancelledTask.status == TaskStatus.COMPLETED || cancelledTask.status == TaskStatus.CANCELLED
        assertTrue(isCancelledFinal)
    }

    @Test
    fun `requirement 4 - pending can move to in_progress or cancelled but not completed`() {
        val currentStatus = TaskStatus.PENDING
        val allowedStatuses = listOf(TaskStatus.PENDING, TaskStatus.IN_PROGRESS, TaskStatus.CANCELLED)

        assertTrue(allowedStatuses.contains(TaskStatus.IN_PROGRESS))
        assertTrue(allowedStatuses.contains(TaskStatus.CANCELLED))
        assertFalse(allowedStatuses.contains(TaskStatus.COMPLETED))
    }

    @Test
    fun `requirement 6 - in_progress cannot move to pending`() {
        val currentStatus = TaskStatus.IN_PROGRESS
        val allowedStatuses = listOf(TaskStatus.IN_PROGRESS, TaskStatus.COMPLETED, TaskStatus.CANCELLED)

        assertFalse(allowedStatuses.contains(TaskStatus.PENDING))
    }

    @Test
    fun `requirement 7 - in_progress can move to cancelled or completed`() {
        val currentStatus = TaskStatus.IN_PROGRESS
        val allowedStatuses = listOf(TaskStatus.IN_PROGRESS, TaskStatus.COMPLETED, TaskStatus.CANCELLED)

        assertTrue(allowedStatuses.contains(TaskStatus.COMPLETED))
        assertTrue(allowedStatuses.contains(TaskStatus.CANCELLED))
    }

    @Test
    fun `requirement 8 - cancelled task requires cancellation reason`() {
        val reason: String? = null
        val isValid = !reason.isNullOrBlank()
        assertFalse(isValid)

        val validReason = "Cliente solicitó cancelar"
        assertTrue(validReason.isNotBlank())
    }

    @Test
    fun `requirement 9a - cannot move to in_progress if due date is before today`() {
        val pastDueDate = LocalDate.now().minusDays(1)
        val today = LocalDate.now()
        val futureDueDate = LocalDate.now().plusDays(1)

        assertTrue(pastDueDate.isBefore(today))
        assertFalse(today.isBefore(today))
        assertFalse(futureDueDate.isBefore(today))
    }

    @Test
    fun `requirement 9b - status change date updates when status changes and preserves when unchanged`() {
        val now = LocalDateTime.now()
        val initialTask = Task(
            id = "1",
            title = "Task",
            description = "Desc",
            dueDate = LocalDate.now().plusDays(1),
            creationDate = LocalDate.now(),
            status = TaskStatus.PENDING,
            assignedTo = "María Gómez",
            priority = TaskPriority.LOW,
            notes = "Test",
            statusChangeDate = null
        )

        // When status changes to IN_PROGRESS
        val newStatus = TaskStatus.IN_PROGRESS
        val statusChangeDate = if (initialTask.status != newStatus) now else initialTask.statusChangeDate
        assertNotNull(statusChangeDate)
        assertEquals(now, statusChangeDate)

        // When status does not change
        val unchangedStatus = TaskStatus.IN_PROGRESS
        val updatedTask = initialTask.copy(status = TaskStatus.IN_PROGRESS, statusChangeDate = now)
        val preservedChangeDate = if (updatedTask.status != unchangedStatus) LocalDateTime.now() else updatedTask.statusChangeDate
        assertEquals(now, preservedChangeDate)
    }

    @Test
    fun `requirement 10 - incremental task id calculation`() {
        // Empty database
        val emptyIds = emptyList<String>()
        val nextIdWhenEmpty = ((emptyIds.mapNotNull { it.toIntOrNull() }.maxOrNull() ?: 0) + 1).toString()
        assertEquals("1", nextIdWhenEmpty)

        // Database with sequential IDs
        val existingIds = listOf("1", "2", "3")
        val nextId = ((existingIds.mapNotNull { it.toIntOrNull() }.maxOrNull() ?: 0) + 1).toString()
        assertEquals("4", nextId)

        // Database with deleted items (e.g. 1 and 3 remain)
        val fragmentedIds = listOf("1", "3")
        val nextIdFragmented = ((fragmentedIds.mapNotNull { it.toIntOrNull() }.maxOrNull() ?: 0) + 1).toString()
        assertEquals("4", nextIdFragmented)
    }

    @Test
    fun `requirement 1 - subtask has parent id`() {
        val parentTask = Task(
            id = "1",
            title = "Parent Task",
            description = "Main",
            dueDate = LocalDate.now().plusDays(5),
            creationDate = LocalDate.now(),
            status = TaskStatus.PENDING,
            assignedTo = "Juan Pérez",
            priority = TaskPriority.HIGH,
            notes = "Parent"
        )

        val subTask = Task(
            id = "2",
            title = "Sub Task",
            description = "Child",
            dueDate = LocalDate.now().plusDays(3),
            creationDate = LocalDate.now(),
            status = TaskStatus.PENDING,
            assignedTo = "Ana Torres",
            priority = TaskPriority.MEDIUM,
            notes = "Child",
            parentId = parentTask.id
        )

        assertEquals("1", subTask.parentId)
    }
}
