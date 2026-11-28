package cr.ac.utn.taskmanager.data.local

import cr.ac.utn.taskmanager.domain.model.Task
import cr.ac.utn.taskmanager.domain.model.TaskStatus
import cr.ac.utn.taskmanager.domain.repository.ITaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.LocalDateTime

class TaskRoomRepository(private val taskDao: TaskDao):
    ITaskRepository {

    override fun getTasks(): Flow<List<Task>> {
        return taskDao.getAllTasks().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun getEligibleParentTasks(): Flow<List<Task>> {
        return taskDao.getEligibleParentTasks().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun getById(id: String): Task? {
        return taskDao.getTaskById(id.trim())?.toDomain()
    }

    override suspend fun addTask(task: Task) {

        validateParentTask(task)

        require(task.assignedTo.isNotBlank()) {
            "Debe asignar la tarea a una persona"
        }

        val newTask = task.copy(
            id = taskDao.getNextId().toString(),
            status = TaskStatus.PENDING,
            cancellationReason = "",
            statusChangeDate = LocalDateTime.now()
        )

        taskDao.insertTask(newTask.toEntity())
    }

    override suspend fun updateTask(task: Task) {

        val currentTask = taskDao.getTaskById(task.id)
            ?.toDomain()
            ?: throw IllegalArgumentException("La tarea no existe")

        require(
            currentTask.status != TaskStatus.COMPLETED &&
                    currentTask.status != TaskStatus.CANCELLED
        ) {
            "No se puede modificar una tarea finalizada"
        }

        require(task.assignedTo.isNotBlank()) {
            "Debe asignar la tarea a una persona"
        }

        if (task.parentTaskId != currentTask.parentTaskId) {
            validateParentTask(task)
        }

        if (currentTask.status != task.status) {

            when (currentTask.status) {

                TaskStatus.PENDING -> {
                    require(
                        task.status == TaskStatus.CANCELLED ||
                                task.status == TaskStatus.IN_PROGRESS
                    ) {
                        "Transición de estado no permitida"
                    }
                }

                TaskStatus.IN_PROGRESS -> {
                    require(
                        task.status == TaskStatus.CANCELLED ||
                                task.status == TaskStatus.COMPLETED
                    ) {
                        "Transición de estado no permitida"
                    }
                }

                else -> {
                    throw IllegalArgumentException(
                        "No se puede cambiar el estado"
                    )
                }
            }

            if (task.status == TaskStatus.IN_PROGRESS) {
                require(
                    !task.dueDate.isBefore(LocalDate.now())
                ) {
                    "La fecha de vencimiento ya pasó"
                }
            }

            if (task.status == TaskStatus.CANCELLED) {
                require(task.cancellationReason.isNotBlank()) {
                    "Debe indicar la razón de cancelación"
                }
            }
        }

        val updatedTask = task.copy(
            statusChangeDate =
                if (currentTask.status != task.status) {
                    LocalDateTime.now()
                } else {
                    currentTask.statusChangeDate
                },
            cancellationReason =
                if (task.status == TaskStatus.CANCELLED) {
                    task.cancellationReason
                } else {
                    ""
                }
        )

        taskDao.updateTask(updatedTask.toEntity())
    }

    override suspend fun deleteTask(id: String) {
        taskDao.deleteTaskById(id.trim())
    }

    private suspend fun validateParentTask(task: Task) {

        val parentId = task.parentTaskId ?: return

        require(parentId != task.id) {
            "Una tarea no puede ser su propia tarea padre"
        }

        val parentTask = taskDao.getTaskById(parentId)
            ?: throw IllegalArgumentException(
                "La tarea padre no existe"
            )

        require(
            parentTask.status == TaskStatus.PENDING ||
                    parentTask.status == TaskStatus.IN_PROGRESS
        ) {
            "La tarea padre debe estar pendiente o en progreso"
        }

        var ancestorId: String? = parentId
        val visited = mutableSetOf<String>()

        while (ancestorId != null) {

            val id = ancestorId

            require(id != task.id && visited.add(id)) {
                "No se permiten relaciones circulares entre tareas"
            }

            ancestorId = taskDao.getTaskById(id)?.parentTaskId
        }
    }
}