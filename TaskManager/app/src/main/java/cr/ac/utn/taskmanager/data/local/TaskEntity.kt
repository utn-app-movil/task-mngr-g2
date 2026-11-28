package cr.ac.utn.taskmanager.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import cr.ac.utn.taskmanager.domain.model.Task
import cr.ac.utn.taskmanager.domain.model.TaskPriority
import cr.ac.utn.taskmanager.domain.model.TaskStatus
import java.time.LocalDate
import java.time.LocalDateTime

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val dueDate: LocalDate,
    val creationDate: LocalDate,
    val status: TaskStatus,
    val assignedTo: String,
    val priority: TaskPriority,
    val notes: String,
    val parentId: String? = null,
    val cancellationReason: String? = null
)

@Entity(tableName = "task_status_history", indices = [Index("taskId")])
data class TaskStatusHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: String,
    val oldStatus: TaskStatus?,
    val newStatus: TaskStatus,
    val changedAt: LocalDateTime
)

fun TaskEntity.toDomain() = Task(
    id = id, title = title, description = description, dueDate = dueDate,
    creationDate = creationDate, status = status, assignedTo = assignedTo,
    priority = priority, notes = notes, parentId = parentId,
    cancellationReason = cancellationReason
)

fun Task.toEntity() = TaskEntity(
    id = id, title = title, description = description, dueDate = dueDate,
    creationDate = creationDate, status = status, assignedTo = assignedTo,
    priority = priority, notes = notes, parentId = parentId,
    cancellationReason = cancellationReason
)