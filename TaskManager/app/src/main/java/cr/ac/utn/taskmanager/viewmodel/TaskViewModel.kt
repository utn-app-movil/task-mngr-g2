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
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

class TaskViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: ITaskRepository = (application as TaskManagerApp).taskRepository

    // Filtro de status que está usando la lista (null = todas)
    private var currentStatusFilter: String? = null

    private val _tasks = MutableStateFlow<List<Task>>(emptyList())
    val tasks: StateFlow<List<Task>> = _tasks.asStateFlow()

    private val _eligibleParentTasks = MutableStateFlow<List<Task>>(emptyList())
    val eligibleParentTasks: StateFlow<List<Task>> = _eligibleParentTasks.asStateFlow()

    private val _taskMetrics = MutableStateFlow<TaskMetrics?>(null)
    val taskMetrics: StateFlow<TaskMetrics?> = _taskMetrics.asStateFlow()

    init {
        refreshAll()
    }

    // Vuelve a pedir al API las listas, las tareas padre y las métricas
    fun refreshAll() {
        loadTasks(currentStatusFilter)
        loadEligibleParents()
        fetchMetrics()
    }

    // status = null trae todas, si no, el API filtra con ?status=
    fun loadTasks(status: String?) {
        currentStatusFilter = status
        viewModelScope.launch {
            repository.getTasksByStatus(status).collect { list ->
                _tasks.value = list
            }
        }
    }

    private fun loadEligibleParents() {
        viewModelScope.launch {
            repository.getEligibleParentTasks().collect { list ->
                _eligibleParentTasks.value = list
            }
        }
    }

    fun fetchMetrics() {
        viewModelScope.launch {
            val metrics = repository.getTaskMetrics()
            if (metrics != null) {
                _taskMetrics.value = metrics
            }
        }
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
                    statusChangeDateTime = LocalDateTime.now(),
                    statusHistory = null
                )

                val insertedId = repository.addTask(taskToInsert)
                refreshAll()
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

                // Las validaciones (409, 400) las hace el API y su mensaje se muestra en pantalla
                val statusChanged = existingTask.status != task.status
                val taskToUpdate = task.copy(
                    statusChangeDateTime = if (statusChanged) LocalDateTime.now() else existingTask.statusChangeDateTime,
                    statusHistory = null
                )

                repository.updateTask(taskToUpdate)
                refreshAll()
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
                refreshAll()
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
