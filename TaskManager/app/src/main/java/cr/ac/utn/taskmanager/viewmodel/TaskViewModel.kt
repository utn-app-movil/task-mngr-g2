package cr.ac.utn.taskmanager.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cr.ac.utn.taskmanager.TaskManagerApp
import cr.ac.utn.taskmanager.domain.model.Task
import cr.ac.utn.taskmanager.domain.model.TaskMetrics
import cr.ac.utn.taskmanager.domain.model.TaskStatus
import cr.ac.utn.taskmanager.domain.repository.ITaskRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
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

    private val _eligibleParentTasks = MutableStateFlow<List<Task>>(emptyList())
    val eligibleParentTasks: StateFlow<List<Task>> = _eligibleParentTasks.asStateFlow()

    private val _taskMetrics = MutableStateFlow<TaskMetrics?>(null)
    val taskMetrics: StateFlow<TaskMetrics?> = _taskMetrics.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    fun clearError() {
        _errorMessage.value = null
    }

    init {
        refresh()
    }

    /** Vuelve a pedir al API la lista, las tareas padre elegibles y las métricas. */
    fun refresh() {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            try {
                // Una sola petición: de esta misma lista se sacan las tareas padre elegibles.
                val all = repository.getTasks().first()
                _tasks.value = all
                _eligibleParentTasks.value = all.filter {
                    (it.parentTaskId == null || it.parentTaskId == 0) &&
                            (it.status == TaskStatus.PENDING || it.status == TaskStatus.IN_PROGRESS)
                }
                loadMetrics()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("TaskViewModel", "refresh falló", e)
                _errorMessage.value = "No se pudieron cargar las tareas: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun fetchMetrics() {
        viewModelScope.launch { loadMetrics() }
    }

    private suspend fun loadMetrics() {
        val metrics = try {
            repository.getTaskMetrics()
        } catch (e: Exception) {
            null
        }
        _taskMetrics.value = metrics ?: calculateLocalMetrics()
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

    // Las reglas de negocio (transiciones, fecha de vencimiento, razón de cancelación,
    // tareas inmutables, stock) las valida el API; aquí solo se muestra su mensaje de error.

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
                val statusChanged = existingTask == null || existingTask.status != task.status
                val taskToUpdate = task.copy(
                    statusChangeDateTime = if (statusChanged) {
                        LocalDateTime.now()
                    } else {
                        existingTask?.statusChangeDateTime
                    }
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
