package cr.ac.utn.taskmanager.data.remote

data class ApiResponse<T>(
    val data: T? = null,
    val responseCode: String? = null,
    val message: String? = null
)
