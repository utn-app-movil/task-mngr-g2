package cr.ac.utn.taskmanager.domain.model

data class StatusHistoryEntry(
    val status: TaskStatus = TaskStatus.PENDING,
    val dateTime: String = ""
)
