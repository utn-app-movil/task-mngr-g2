package cr.ac.utn.taskmanager.data.repository

import android.util.Log
import com.google.gson.Gson
import cr.ac.utn.taskmanager.data.remote.ApiResponse
import cr.ac.utn.taskmanager.data.remote.TaskApiService
import cr.ac.utn.taskmanager.domain.model.Task
import cr.ac.utn.taskmanager.domain.model.TaskMetrics
import cr.ac.utn.taskmanager.domain.model.TaskStatus
import cr.ac.utn.taskmanager.domain.repository.ITaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import retrofit2.Response

class TaskRemoteRepository(
    private val apiService: TaskApiService
) : ITaskRepository {

    private val tag = "TaskRemoteRepository"

    override fun getTasks(): Flow<List<Task>> = getTasksByStatus(null)

    // Esta consulta ya NO esconde los fallos: si algo sale mal lanza la excepción
    // y el ViewModel la muestra en pantalla (antes devolvía una lista vacía en silencio).
    override fun getTasksByStatus(statusFilter: String?): Flow<List<Task>> = flow {
        val status = if (statusFilter.isNullOrBlank() || statusFilter == "TODAS") null else statusFilter
        val response = apiService.getTasks(status)
        if (!response.isSuccessful) {
            val msg = parseErrorResponse(response)
            Log.e(tag, "getTasks HTTP ${response.code()}: $msg")
            throw Exception("Error ${response.code()}: $msg")
        }
        val body = response.body()
        val data = body?.data ?: run {
            Log.e(tag, "getTasks sin datos. responseCode=${body?.responseCode} message=${body?.message}")
            throw Exception("El API respondió sin datos (${body?.message ?: "cuerpo vacío"})")
        }
        Log.d(tag, "getTasks OK: ${data.size} tareas")
        emit(data)
    }

    override fun getEligibleParentTasks(): Flow<List<Task>> = flow {
        try {
            val response = apiService.getTasks()
            if (response.isSuccessful && response.body() != null) {
                val allTasks = response.body()?.data ?: emptyList()
                val eligible = allTasks.filter {
                    (it.parentTaskId == null || it.parentTaskId == 0) &&
                            (it.status == TaskStatus.PENDING || it.status == TaskStatus.IN_PROGRESS)
                }
                emit(eligible)
            } else {
                Log.e(tag, "getEligibleParentTasks HTTP ${response.code()}: ${parseErrorResponse(response)}")
                emit(emptyList())
            }
        } catch (e: Exception) {
            Log.e(tag, "getEligibleParentTasks falló", e)
            emit(emptyList())
        }
    }

    override suspend fun getById(id: Int): Task? {
        return try {
            val response = apiService.getTaskById(id)
            if (response.isSuccessful) {
                response.body()?.data
            } else {
                Log.e(tag, "getById($id) HTTP ${response.code()}: ${parseErrorResponse(response)}")
                null
            }
        } catch (e: Exception) {
            Log.e(tag, "getById($id) falló", e)
            null
        }
    }

    override suspend fun addTask(task: Task): Long {
        val response = apiService.createTask(task)
        if (response.isSuccessful && response.body() != null) {
            val created = response.body()?.data
                ?: throw Exception("El servidor no devolvió la tarea creada")
            return created.id.toLong()
        } else {
            throw Exception(parseErrorResponse(response))
        }
    }

    override suspend fun updateTask(task: Task) {
        val response = apiService.updateTask(task.id, task)
        if (!response.isSuccessful) {
            throw Exception(parseErrorResponse(response))
        }
    }

    override suspend fun deleteTask(id: Int) {
        val response = apiService.deleteTask(id)
        if (!response.isSuccessful) {
            throw Exception(parseErrorResponse(response))
        }
    }

    override suspend fun getTaskMetrics(): TaskMetrics? {
        return try {
            val response = apiService.getTaskMetrics()
            if (response.isSuccessful) {
                response.body()?.data
            } else {
                Log.e(tag, "getTaskMetrics HTTP ${response.code()}: ${parseErrorResponse(response)}")
                null
            }
        } catch (e: Exception) {
            Log.e(tag, "getTaskMetrics falló", e)
            null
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
