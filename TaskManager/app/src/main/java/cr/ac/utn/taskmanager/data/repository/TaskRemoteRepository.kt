package cr.ac.utn.taskmanager.data.repository

import cr.ac.utn.taskmanager.data.remote.TaskApiService
import cr.ac.utn.taskmanager.data.remote.safeApiCall
import cr.ac.utn.taskmanager.data.remote.toCreateRequest
import cr.ac.utn.taskmanager.data.remote.toUpdateRequest
import cr.ac.utn.taskmanager.data.remote.toApiException
import cr.ac.utn.taskmanager.data.remote.unwrap
import cr.ac.utn.taskmanager.domain.model.Task
import cr.ac.utn.taskmanager.domain.repository.ITaskRepository

class TaskRemoteRepository(
    private val apiService: TaskApiService
) : ITaskRepository {

    override suspend fun getTasks(): Result<List<Task>> = safeApiCall {
        apiService.getTasks().unwrap() ?: emptyList()
    }

    override suspend fun getById(id: Int): Result<Task?> = safeApiCall {
        val response = apiService.getTaskById(id)
        if (response.code() == 404) null else response.unwrap()
    }

    override suspend fun addTask(task: Task): Result<Task?> = safeApiCall {
        apiService.createTask(task.toCreateRequest()).unwrap()
    }

    override suspend fun updateTask(task: Task): Result<Unit> = safeApiCall {
        val response = apiService.updateTask(task.id, task.toUpdateRequest())
        if (!response.isSuccessful) throw response.toApiException()
    }

    override suspend fun deleteTask(id: Int): Result<Unit> = safeApiCall {
        val response = apiService.deleteTask(id)
        if (!response.isSuccessful) throw response.toApiException()
    }
}