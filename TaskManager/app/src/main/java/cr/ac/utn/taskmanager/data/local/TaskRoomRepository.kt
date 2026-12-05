package cr.ac.utn.taskmanager.data.local

import cr.ac.utn.taskmanager.domain.model.Task
import cr.ac.utn.taskmanager.domain.repository.ITaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * Implementación local de [ITaskRepository] respaldada por Room ([TaskDao]).
 * Traduce entidades de base de datos a modelos de dominio y encapsula operaciones
 * puntuales dentro de [Result].
 */
class TaskRoomRepository(
    private val taskDao: TaskDao
) : ITaskRepository {

    /**
     * Observa todas las tareas almacenadas en Room mapeadas al modelo de dominio.
     */
    fun observeTasks(): Flow<List<Task>> {
        return taskDao.getAllTasks().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    /**
     * Obtiene la lista actual de tareas como un [Result].
     */
    override suspend fun getTasks(): Result<List<Task>> = runCatching {
        taskDao.getAllTasks().first().map { it.toDomain() }
    }

    /**
     * Busca una tarea por su identificador único.
     */
    override suspend fun getById(id: Int): Result<Task?> = runCatching {
        taskDao.getTaskById(id)?.toDomain()
    }

    /**
     * Inserta una nueva tarea en Room y devuelve la tarea persistida con su ID asignado.
     */
    override suspend fun addTask(task: Task): Result<Task?> = runCatching {
        val insertedId = taskDao.insertTask(task.toEntity()).toInt()
        val finalId = if (insertedId > 0) insertedId else task.id
        taskDao.getTaskById(finalId)?.toDomain() ?: task.copy(id = finalId)
    }

    /**
     * Actualiza una tarea existente en la base de datos local.
     */
    override suspend fun updateTask(task: Task): Result<Unit> = runCatching {
        taskDao.updateTask(task.toEntity())
    }

    /**
     * Elimina una tarea de Room según su [id].*/
    override suspend fun deleteTask(id: Int): Result<Unit> = runCatching {
        taskDao.deleteTaskById(id)
    }
}