package cr.ac.utn.taskmanager.domain.repository

import cr.ac.utn.taskmanager.domain.model.Task
import kotlinx.coroutines.flow.Flow

interface ITaskRepository {
    fun getTasks(): Flow<List<Task>>
    fun getEligibleParentTasks(): Flow<List<Task>>
    suspend fun getById(id: String): Task?
    suspend fun addTask(task: Task): String
    suspend fun updateTask(task: Task)
    suspend fun countSubtasks(id: String): Int
    suspend fun deleteTask(id: String)
}
