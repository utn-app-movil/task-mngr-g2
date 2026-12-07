package cr.ac.utn.taskmanager.domain.model

import com.google.gson.annotations.SerializedName
import java.time.LocalDate
import java.time.LocalDateTime

data class Task(
    @SerializedName("id")
    val id: Int = 0,
    @SerializedName("title")
    val title: String,
    @SerializedName("description")
    val description: String,
    @SerializedName("dueDate")
    val dueDate: LocalDate,
    @SerializedName("creationDate")
    val creationDate: LocalDate = LocalDate.now(),
    @SerializedName("status")
    val status: TaskStatus = TaskStatus.PENDING,
    @SerializedName("assignedTo")
    val assignedTo: String,
    @SerializedName("priority")
    val priority: TaskPriority,
    @SerializedName("notes")
    val notes: String = "",
    @SerializedName("parentTaskId")
    val parentTaskId: Int? = null,
    @SerializedName("cancellationReason")
    val cancellationReason: String? = null,
    @SerializedName("statusChangeDateTime")
    val statusChangeDateTime: LocalDateTime? = null,
    @SerializedName("productId")
    val productId: Int? = null,
    @SerializedName("productNombre")
    val productNombre: String? = null,
    @SerializedName("statusHistory")
    val statusHistory: List<StatusHistoryEntry>? = emptyList()
)
