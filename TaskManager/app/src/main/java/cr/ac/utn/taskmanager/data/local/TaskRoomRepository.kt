package cr.ac.utn.taskmanager.data.local

import cr.ac.utn.taskmanager.domain.model.Task
import cr.ac.utn.taskmanager.domain.model.TaskStatus
import cr.ac.utn.taskmanager.domain.repository.ITaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class TaskRoomRepository(private val taskDao: TaskDao):
    ITaskRepository {

    override fun getTasks(): Flow<List<Task>> {
        return taskDao.getAllTasks().map { entities ->
            entities.map { it.toDomain() }
                .filter { it.status != TaskStatus.COMPLETED && it.status != TaskStatus.CANCELLED }

        }
    }

    override fun getEligibleParentTasks(): Flow<List<Task>> {
        return taskDao.getAllTasks().map { entities ->
            entities.map { it.toDomain() }
                .filter {
                    it.parentId == null
                            && it.status != TaskStatus.COMPLETED
                            && it.status != TaskStatus.CANCELLED
                }
        }
    }

    override suspend fun getById(id: String): Task? {
        return taskDao.getTaskById(id.trim())?.toDomain()
    }

    override suspend fun addTask(task: Task) {
        taskDao.insertTask(task.toEntity())
    }

    override suspend fun updateTask(task: Task) {
        taskDao.updateTask(task.toEntity())
    }

    override suspend fun deleteTask(id: String) {
        taskDao.deleteTaskById(id.trim())
    }

    override suspend fun getNextId(): String {
        val maxId = taskDao.getMaxId() ?: 0
        return (maxId + 1).toString()
    }
}