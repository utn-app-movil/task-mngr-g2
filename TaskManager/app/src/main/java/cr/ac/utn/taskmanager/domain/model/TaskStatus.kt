package cr.ac.utn.taskmanager.domain.model

enum class TaskStatus {
    PENDING,
    IN_PROGRESS,
    COMPLETED,
    CANCELLED;

    // Estados a los que se puede pasar desde el estado actual (incluye el mismo estado)
    fun availableStatuses(): List<TaskStatus> {
        return when (this) {
            PENDING -> listOf(PENDING, IN_PROGRESS, CANCELLED)
            IN_PROGRESS -> listOf(IN_PROGRESS, COMPLETED, CANCELLED)
            COMPLETED -> listOf(COMPLETED)
            CANCELLED -> listOf(CANCELLED)
        }
    }

    // Una tarea completed o cancelled no se puede modificar
    fun isClosed(): Boolean {
        return this == COMPLETED || this == CANCELLED
    }
}
