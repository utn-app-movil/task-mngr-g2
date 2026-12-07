package cr.ac.utn.taskmanager.domain.model

import com.google.gson.annotations.SerializedName

data class TaskMetrics(
    @SerializedName("totalTasks")
    val totalTasks: Int = 0,
    @SerializedName("pendingCount")
    val pendingCount: Int = 0,
    @SerializedName("inProgressCount")
    val inProgressCount: Int = 0,
    @SerializedName("completedCount")
    val completedCount: Int = 0,
    @SerializedName("cancelledCount")
    val cancelledCount: Int = 0
)
