package cr.ac.utn.taskmanager.domain.model

import com.google.gson.annotations.SerializedName

data class StatusHistoryEntry(
    @SerializedName("status")
    val status: TaskStatus,
    @SerializedName("dateTime")
    val dateTime: String
)
