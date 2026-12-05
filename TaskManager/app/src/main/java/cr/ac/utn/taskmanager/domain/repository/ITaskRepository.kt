package cr.ac.utn.taskmanager.domain.repository

import cr.ac.utn.taskmanager.domain.model.Task

interface ITaskRepository {
    suspend fun getTasks(): Result<List<Task>>
    suspend fun getById(id: Int): Result<Task?>
    suspend fun addTask(task: Task): Result<Task?>
    suspend fun updateTask(task: Task): Result<Unit>
    suspend fun deleteTask(id: Int): Result<Unit>
}
