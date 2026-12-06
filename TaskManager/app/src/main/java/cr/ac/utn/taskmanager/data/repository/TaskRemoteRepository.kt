package cr.ac.utn.taskmanager.data.repository

import android.content.Context
import com.google.gson.Gson
import cr.ac.utn.taskmanager.R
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
    private val apiService: TaskApiService,
    private val context: Context
) : ITaskRepository {

    override fun getTasks(): Flow<List<Task>> = getTasksByStatus(null)

    override fun getTasksByStatus(statusFilter: String?): Flow<List<Task>> = flow {
        emit(requireData(apiService.getTasks(statusFilter)))
    }

    override fun getEligibleParentTasks(): Flow<List<Task>> = flow {
        val allTasks = requireData(apiService.getTasks())
        val eligible = allTasks.filter {
            (it.parentTaskId == null || it.parentTaskId == 0) &&
                    (it.status == TaskStatus.PENDING || it.status == TaskStatus.IN_PROGRESS)
        }
        emit(eligible)
    }

    override suspend fun getById(id: Int): Task? {
        return requireData(apiService.getTaskById(id))
    }

    override suspend fun addTask(task: Task): Long {
        return requireData(apiService.createTask(task)).id.toLong()
    }

    override suspend fun updateTask(task: Task) {
        requireData(apiService.updateTask(task.id, task))
    }

    override suspend fun deleteTask(id: Int) {
        val response = apiService.deleteTask(id)
        if (!requireData(response)) {
            throw Exception(response.body()?.message ?: context.getString(R.string.TextServerError, response.code()))
        }
    }

    override suspend fun getTaskMetrics(): TaskMetrics? {
        return requireData(apiService.getTaskMetrics())
    }

    private fun <T : Any> requireData(response: Response<ApiResponse<T>>): T {
        if (!response.isSuccessful) {
            throw Exception(parseErrorResponse(response))
        }
        return response.body()?.data
            ?: throw Exception(response.body()?.message ?: context.getString(R.string.TextServerError, response.code()))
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
