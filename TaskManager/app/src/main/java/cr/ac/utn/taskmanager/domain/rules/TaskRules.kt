package cr.ac.utn.taskmanager.domain.rules

import cr.ac.utn.taskmanager.domain.model.Task
import cr.ac.utn.taskmanager.domain.model.TaskStatus
import java.time.LocalDate

enum class TaskRuleError {
    TASK_LOCKED,
    NEW_TASK_MUST_BE_PENDING,
    INVALID_TRANSITION,
    CANCELLATION_REASON_REQUIRED,
    DUE_DATE_PASSED
}

object TaskRules {

    /** Una tarea completed o cancelled no se puede modificar. */
    fun isEditable(status: TaskStatus): Boolean =
        status == TaskStatus.PENDING || status == TaskStatus.IN_PROGRESS

    /** Solo tareas pending o in progress pueden ser tarea padre. */
    fun canBeParent(status: TaskStatus): Boolean = isEditable(status)

    /** Estados a los que se puede pasar desde [from] (incluye el mismo estado). */
    fun allowedTransitions(from: TaskStatus): List<TaskStatus> = when (from) {
        TaskStatus.PENDING -> listOf(
            TaskStatus.PENDING, TaskStatus.IN_PROGRESS, TaskStatus.CANCELLED
        )
        TaskStatus.IN_PROGRESS -> listOf(
            TaskStatus.IN_PROGRESS, TaskStatus.COMPLETED, TaskStatus.CANCELLED
        )
        TaskStatus.COMPLETED -> listOf(TaskStatus.COMPLETED)
        TaskStatus.CANCELLED -> listOf(TaskStatus.CANCELLED)
    }

    /**
     * Valida un guardado. [original] es null cuando la tarea es nueva.
     * Devuelve null si todo es válido.
     */
    fun validate(
        original: Task?,
        newStatus: TaskStatus,
        dueDate: LocalDate,
        cancellationReason: String?,
        today: LocalDate
    ): TaskRuleError? {
        if (original == null) {
            return if (newStatus != TaskStatus.PENDING) TaskRuleError.NEW_TASK_MUST_BE_PENDING else null
        }
        if (!isEditable(original.status)) return TaskRuleError.TASK_LOCKED
        if (newStatus !in allowedTransitions(original.status)) return TaskRuleError.INVALID_TRANSITION
        if (newStatus == TaskStatus.CANCELLED && cancellationReason.isNullOrBlank()) {
            return TaskRuleError.CANCELLATION_REASON_REQUIRED
        }
        if (newStatus == TaskStatus.IN_PROGRESS &&
            original.status != TaskStatus.IN_PROGRESS &&
            dueDate.isBefore(today)
        ) {
            return TaskRuleError.DUE_DATE_PASSED
        }
        return null
    }
}
