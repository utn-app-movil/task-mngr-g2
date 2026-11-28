package cr.ac.utn.taskmanager.domain.model

import java.time.LocalDate

enum class TaskStatus {
    PENDING,
    IN_PROGRESS,
    COMPLETED,
    CANCELLED;

    fun allowedNext(): List<TaskStatus> = when (this) {
        PENDING -> listOf(IN_PROGRESS, CANCELLED)
        IN_PROGRESS -> listOf(COMPLETED, CANCELLED)
        COMPLETED, CANCELLED -> emptyList()
    }

    fun isFinal(): Boolean = this == COMPLETED || this == CANCELLED
}

fun validateTransition(
    old: TaskStatus?,
    new: TaskStatus,
    dueDate: LocalDate,
    cancellationReason: String?,
    today: LocalDate = LocalDate.now()
): String? {
    if (old == null) {
        return if (new != TaskStatus.PENDING) "Toda tarea nueva debe iniciar en PENDING" else null
    }
    if (old.isFinal()) return "Una tarea completed o cancelled no se puede modificar"
    if (old == new) return null
    if (new !in old.allowedNext()) return "No se puede pasar de $old a $new"
    if (new == TaskStatus.CANCELLED && cancellationReason.isNullOrBlank()) {
        return "Debe indicar la razón de la cancelación"
    }
    if (new == TaskStatus.IN_PROGRESS && dueDate.isBefore(today)) {
        return "No se puede iniciar una tarea con fecha de vencimiento pasada"
    }
    return null
}