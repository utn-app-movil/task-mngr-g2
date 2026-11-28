package cr.ac.utn.taskmanager.domain.repository

import cr.ac.utn.taskmanager.domain.model.Task
import kotlinx.coroutines.flow.Flow

interface ITaskRepository {
    fun getTasks(): Flow<List<Task>>
    fun getEligibleParentTasks(excludeId: Int = -1): Flow<List<Task>>
    suspend fun getById(id: Int): Task?
    suspend fun addTask(task: Task): Int
    suspend fun updateTask(task: Task)
    suspend fun deleteTask(id: Int)
}