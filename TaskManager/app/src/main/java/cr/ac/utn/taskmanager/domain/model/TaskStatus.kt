package cr.ac.utn.taskmanager.domain.model

enum class TaskStatus {
    PENDING,
    IN_PROGRESS,
    COMPLETED,
    CANCELLED;

    fun allowedTransitions(): List<TaskStatus> {
        return when (this) {
            PENDING -> listOf(PENDING, IN_PROGRESS, CANCELLED)
            IN_PROGRESS -> listOf(IN_PROGRESS, CANCELLED, COMPLETED)
            COMPLETED -> listOf(COMPLETED)
            CANCELLED -> listOf(CANCELLED)
        }
    }

    fun isFinal(): Boolean {
        return this == COMPLETED || this == CANCELLED
    }
}