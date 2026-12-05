package cr.ac.utn.taskmanager.data.remote

import com.google.gson.Gson
import retrofit2.Response

data class ApiResponse<T>(
    val data: T?,
    val responseCode: String?,
    val message: String?
)

fun <T> Response<ApiResponse<T>>.serverErrorMessage(default: String): String {
    return try {
        val errorJson = errorBody()?.string()
        val errorResponse = Gson().fromJson(errorJson, ApiResponse::class.java)
        errorResponse?.message ?: "$default (${code()})"
    } catch (e: Exception) {
        "$default (${code()})"
    }
}