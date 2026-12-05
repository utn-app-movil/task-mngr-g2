package cr.ac.utn.taskmanager.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cr.ac.utn.taskmanager.TaskManagerApp
import cr.ac.utn.taskmanager.domain.model.Task
import cr.ac.utn.taskmanager.domain.model.TaskMetrics
import cr.ac.utn.taskmanager.domain.model.TaskStatus
import cr.ac.utn.taskmanager.domain.repository.ITaskRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

class TaskViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: ITaskRepository = (application as TaskManagerApp).taskRepository

    private val _tasks = MutableStateFlow<List<Task>>(emptyList())
    val tasks: StateFlow<List<Task>> = _tasks.asStateFlow()

    private val _taskMetrics = MutableStateFlow<TaskMetrics?>(null)
    val taskMetrics: StateFlow<TaskMetrics?> = _taskMetrics.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private var refreshJob: Job? = null

    fun refresh() {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            try {
                _tasks.value = repository.getTasks().first()
                fetchMetrics()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "No se pudo conectar con el servidor"
            }
            _isLoading.value = false
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }

    private suspend fun fetchMetrics() {
        _taskMetrics.value = try {
            repository.getTaskMetrics() ?: calculateLocalMetrics()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            calculateLocalMetrics()
        }
    }

    private fun calculateLocalMetrics(): TaskMetrics {
        val currentTasks = _tasks.value
        return TaskMetrics(
            totalTasks = currentTasks.size,
            pendingCount = currentTasks.count { it.status == TaskStatus.PENDING },
            inProgressCount = currentTasks.count { it.status == TaskStatus.IN_PROGRESS },
            completedCount = currentTasks.count { it.status == TaskStatus.COMPLETED },
            cancelledCount = currentTasks.count { it.status == TaskStatus.CANCELLED }
        )
    }

    suspend fun getTaskById(id: Int): Task? {
        return repository.getById(id)
    }

    fun saveTask(task: Task, onResult: (Boolean, String?, Long) -> Unit) {
        viewModelScope.launch {
            try {
                val taskToInsert = task.copy(
                    id = 0,
                    status = TaskStatus.PENDING,
                    creationDate = LocalDate.now(),
                    statusChangeDateTime = LocalDateTime.now()
                )

                val insertedId = repository.addTask(taskToInsert)
                refresh()
                onResult(true, null, insertedId)
            } catch (e: Exception) {
                onResult(false, e.message ?: "Error al guardar tarea", 0L)
            }
        }
    }

    fun updateTask(task: Task, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            try {
                val existingTask = repository.getById(task.id)
                if (existingTask == null) {
                    onResult(false, "La tarea no existe")
                    return@launch
                }

                if (existingTask.status == TaskStatus.COMPLETED || existingTask.status == TaskStatus.CANCELLED) {
                    onResult(false, "Una tarea completada o cancelada no se puede modificar")
                    return@launch
                }

                val currentStatus = existingTask.status
                val newStatus = task.status

                if (currentStatus == TaskStatus.IN_PROGRESS && newStatus == TaskStatus.PENDING) {
                    onResult(false, "Una tarea en progreso no puede moverse a estado Pendiente")
                    return@launch
                }

                if (newStatus == TaskStatus.IN_PROGRESS && task.dueDate.isBefore(LocalDate.now())) {
                    onResult(false, "No se puede mover a En Progreso porque la fecha de vencimiento es menor a la fecha actual")
                    return@launch
                }

                if (newStatus == TaskStatus.CANCELLED && task.cancellationReason.isNullOrBlank()) {
                    onResult(false, "Debe indicar la razón de cancelación")
                    return@launch
                }

                val updatedStatusDateTime = if (currentStatus != newStatus) {
                    LocalDateTime.now()
                } else {
                    existingTask.statusChangeDateTime
                }

                val taskToUpdate = task.copy(
                    creationDate = existingTask.creationDate,
                    statusHistory = existingTask.statusHistory,
                    statusChangeDateTime = updatedStatusDateTime
                )

                repository.updateTask(taskToUpdate)
                refresh()
                onResult(true, null)
            } catch (e: Exception) {
                onResult(false, e.message ?: "Error al actualizar tarea")
            }
        }
    }

    fun removeTask(id: Int, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            try {
                val existingTask = repository.getById(id)
                if (existingTask != null && (existingTask.status == TaskStatus.COMPLETED || existingTask.status == TaskStatus.CANCELLED)) {
                    onResult(false, "Una tarea completada o cancelada no se puede eliminar/modificar")
                    return@launch
                }

                repository.deleteTask(id)
                refresh()
                onResult(true, null)
            } catch (e: Exception) {
                onResult(false, e.message ?: "Error al eliminar tarea")
            }
        }
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(TaskViewModel::class.java)) {
                return TaskViewModel(application) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}