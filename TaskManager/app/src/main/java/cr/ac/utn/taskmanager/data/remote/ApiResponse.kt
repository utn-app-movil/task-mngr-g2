package cr.ac.utn.taskmanager.data.remote

import com.google.gson.annotations.SerializedName

data class ApiResponse<T>(
    // Acepta "data" (lo normal) y "datas" por si el API usa ese nombre.
    @SerializedName(value = "data", alternate = ["datas"])
    val data: T?,
    val responseCode: String?,
    val message: String?
)
