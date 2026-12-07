package cr.ac.utn.taskmanager.data.repository

import com.google.gson.Gson
import cr.ac.utn.taskmanager.data.remote.ApiResponse
import cr.ac.utn.taskmanager.data.remote.TaskApiService
import cr.ac.utn.taskmanager.domain.model.Task
import cr.ac.utn.taskmanager.domain.model.TaskMetrics
import cr.ac.utn.taskmanager.domain.model.TaskStatus
import cr.ac.utn.taskmanager.domain.repository.ITaskRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import retrofit2.Response
import java.io.IOException

class TaskRemoteRepository(
    private val apiService: TaskApiService
) : ITaskRepository {

    override fun getTasks(): Flow<List<Task>> = getTasksByStatus(null)

    override fun getTasksByStatus(statusFilter: String?): Flow<List<Task>> = flow {
        val response = executeRequest { apiService.getTasks(statusFilter) }
        if (response.isSuccessful) {
            emit(response.body()?.data ?: emptyList())
        } else {
            throw Exception(parseErrorResponse(response))
        }
    }

    override fun getEligibleParentTasks(): Flow<List<Task>> = flow {
        val response = executeRequest { apiService.getTasks() }
        if (response.isSuccessful) {
            val allTasks = response.body()?.data ?: emptyList()
            val eligible = allTasks.filter {
                (it.parentTaskId == null || it.parentTaskId == 0) &&
                        (it.status == TaskStatus.PENDING || it.status == TaskStatus.IN_PROGRESS)
            }
            emit(eligible)
        } else {
            throw Exception(parseErrorResponse(response))
        }
    }

    override suspend fun getById(id: Int): Task? {
        val response = executeRequest { apiService.getTaskById(id) }
        if (response.isSuccessful) {
            return response.body()?.data
        } else if (response.code() == 404) {
            return null
        } else {
            throw Exception(parseErrorResponse(response))
        }
    }

    override suspend fun addTask(task: Task): Long {
        val response = executeRequest { apiService.createTask(task) }
        if (response.isSuccessful && response.body() != null) {
            val created = response.body()?.data
            return created?.id?.toLong() ?: 1L
        } else {
            val errorMsg = parseErrorResponse(response)
            throw Exception(errorMsg)
        }
    }

    override suspend fun updateTask(task: Task) {
        val response = executeRequest { apiService.updateTask(task.id, task) }
        if (!response.isSuccessful) {
            val errorMsg = parseErrorResponse(response)
            throw Exception(errorMsg)
        }
    }

    override suspend fun deleteTask(id: Int) {
        val response = executeRequest { apiService.deleteTask(id) }
        if (!response.isSuccessful) {
            val errorMsg = parseErrorResponse(response)
            throw Exception(errorMsg)
        }
    }

    override suspend fun getTaskMetrics(): TaskMetrics? {
        return try {
            val response = apiService.getTaskMetrics()
            if (response.isSuccessful) {
                response.body()?.data
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }
    }

    private suspend fun <T> executeRequest(request: suspend () -> Response<ApiResponse<T>>): Response<ApiResponse<T>> {
        try {
            return request()
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            e.printStackTrace()
            throw Exception("No se pudo conectar con el servidor. Verifique su conexión a internet.")
        } catch (e: Exception) {
            e.printStackTrace()
            throw Exception("La respuesta del servidor no tiene el formato esperado.")
        }
    }

    private fun <T> parseErrorResponse(response: Response<ApiResponse<T>>): String {
        return try {
            val errorJson = response.errorBody()?.string()
            val errorResponse = Gson().fromJson(errorJson, ApiResponse::class.java)
            errorResponse?.message ?: "Error en el servidor (${response.code()})"
        } catch (e: Exception) {
            "Error en el servidor (${response.code()})"
        }
    }
}
