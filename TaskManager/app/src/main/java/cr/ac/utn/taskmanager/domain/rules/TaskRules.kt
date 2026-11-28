package cr.ac.utn.taskmanager.domain.rules
import cr.ac.utn.taskmanager.domain.model.Task
import cr.ac.utn.taskmanager.domain.model.TaskStatus
import java.time.LocalDate

enum class TaskRuleError {
    TASK_NOT_FOUND,
    TASK_LOCKED,
    NEW_MUST_BE_PENDING,
    INVALID_TRANSITION,
    OVERDUE_CANNOT_START,
    CANCELLATION_REASON_REQUIRED,
    PARENT_NOT_ELIGIBLE,
    ASSIGNEE_REQUIRED,
    UNKNOWN
}

object TaskRules {
    val parentEligibleStatuses: Set<TaskStatus> =
        setOf(TaskStatus.PENDING, TaskStatus.IN_PROGRESS)

    fun isLocked(status: TaskStatus): Boolean =
        status == TaskStatus.COMPLETED || status == TaskStatus.CANCELLED

    fun allowedTargets(from: TaskStatus): List<TaskStatus> = when (from) {
        TaskStatus.PENDING -> listOf(TaskStatus.IN_PROGRESS, TaskStatus.CANCELLED)
        TaskStatus.IN_PROGRESS -> listOf(TaskStatus.COMPLETED, TaskStatus.CANCELLED)
        TaskStatus.COMPLETED, TaskStatus.CANCELLED -> emptyList()
    }

    fun selectableStatuses(current: TaskStatus): List<TaskStatus> =
        listOf(current) + allowedTargets(current)

    fun isEligibleParent(task: Task): Boolean =
        task.status in parentEligibleStatuses

    fun validateNew(task: Task, parent: Task?): TaskRuleError? {
        if (task.status != TaskStatus.PENDING) return TaskRuleError.NEW_MUST_BE_PENDING
        if (task.assignedTo.isBlank()) return TaskRuleError.ASSIGNEE_REQUIRED
        if (task.parentId != null && (parent == null || !isEligibleParent(parent))) {
            return TaskRuleError.PARENT_NOT_ELIGIBLE
        }
        return null
    }

    fun validateUpdate(current: Task, updated: Task, today: LocalDate): TaskRuleError? {
        if (isLocked(current.status)) return TaskRuleError.TASK_LOCKED
        if (updated.assignedTo.isBlank()) return TaskRuleError.ASSIGNEE_REQUIRED

        if (updated.status != current.status) {
            if (updated.status !in allowedTargets(current.status)) {
                return TaskRuleError.INVALID_TRANSITION
            }
            if (updated.status == TaskStatus.IN_PROGRESS && updated.dueDate.isBefore(today)) {
                return TaskRuleError.OVERDUE_CANNOT_START
            }
            if (updated.status == TaskStatus.CANCELLED &&
                updated.cancellationReason.isNullOrBlank()
            ) {
                return TaskRuleError.CANCELLATION_REASON_REQUIRED
            }
        }
        return null
    }
}