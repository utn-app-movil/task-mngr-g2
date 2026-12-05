package cr.ac.utn.taskmanager.data.remote

import cr.ac.utn.taskmanager.domain.model.Task
import cr.ac.utn.taskmanager.domain.model.TaskPriority
import cr.ac.utn.taskmanager.domain.model.TaskStatus
import java.time.LocalDate

/**
 * Cuerpos de POST/PUT. Solo llevan lo que el cliente decide; id, creationDate,
 * statusChangeDateTime y statusHistory los genera el servidor (reglas 10 y 11).
 */
data class TaskCreateRequest(
    val title: String,
    val description: String,
    val dueDate: LocalDate,
    val assignedTo: String,
    val priority: TaskPriority,
    val notes: String,
    val parentTaskId: Int?,
    val productId: Int?
)

data class TaskUpdateRequest(
    val title: String,
    val description: String,
    val dueDate: LocalDate,
    val status: TaskStatus,
    val assignedTo: String,
    val priority: TaskPriority,
    val notes: String,
    val parentTaskId: Int?,
    val cancellationReason: String?,
    val productId: Int?
)

fun Task.toCreateRequest() = TaskCreateRequest(
    title = title, description = description, dueDate = dueDate, assignedTo = assignedTo,
    priority = priority, notes = notes, parentTaskId = parentTaskId, productId = productId
)

fun Task.toUpdateRequest() = TaskUpdateRequest(
    title = title, description = description, dueDate = dueDate, status = status,
    assignedTo = assignedTo, priority = priority, notes = notes, parentTaskId = parentTaskId,
    cancellationReason = cancellationReason, productId = productId
)
