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

    private var currentStatusFilter: String? = null

    private val _tasks = MutableStateFlow<List<Task>>(emptyList())
    val tasks: StateFlow<List<Task>> = _tasks.asStateFlow()

    private val _eligibleParentTasks = MutableStateFlow<List<Task>>(emptyList())
    val eligibleParentTasks: StateFlow<List<Task>> = _eligibleParentTasks.asStateFlow()

    private val _taskMetrics = MutableStateFlow<TaskMetrics?>(null)
    val taskMetrics: StateFlow<TaskMetrics?> = _taskMetrics.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    init {
        loadTasks()
        loadEligibleParentTasks()
        fetchMetrics()
    }

    fun loadTasks(statusFilter: String? = currentStatusFilter) {
        currentStatusFilter = statusFilter
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            try {
                repository.getTasksByStatus(statusFilter).collect { list ->
                    _tasks.value = list
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Error al cargar las tareas"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun loadEligibleParentTasks() {
        viewModelScope.launch {
            try {
                repository.getEligibleParentTasks().collect { parents ->
                    _eligibleParentTasks.value = parents
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Error al cargar tareas padre"
            }
        }
    }

    fun fetchMetrics() {
        viewModelScope.launch {
            try {
                val metrics = repository.getTaskMetrics()
                if (metrics != null) {
                    _taskMetrics.value = metrics
                } else {
                    calculateLocalMetrics()
                }
            } catch (e: Exception) {
                calculateLocalMetrics()
            }
        }
    }

    private fun calculateLocalMetrics() {
        val currentTasks = _tasks.value
        val pending = currentTasks.count { it.status == TaskStatus.PENDING }
        val inProgress = currentTasks.count { it.status == TaskStatus.IN_PROGRESS }
        val completed = currentTasks.count { it.status == TaskStatus.COMPLETED }
        val cancelled = currentTasks.count { it.status == TaskStatus.CANCELLED }
        _taskMetrics.value = TaskMetrics(
            totalTasks = currentTasks.size,
            pendingCount = pending,
            inProgressCount = inProgress,
            completedCount = completed,
            cancelledCount = cancelled
        )
    }

    fun clearError() {
        _errorMessage.value = null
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
                loadTasks()
                loadEligibleParentTasks()
                fetchMetrics()
                onResult(true, null, insertedId)
            } catch (e: Exception) {
                onResult(false, e.message ?: "Error al guardar tarea", 0L)
            }
        }
    }

    fun updateTask(task: Task, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            try {
                repository.updateTask(task)
                loadTasks()
                loadEligibleParentTasks()
                fetchMetrics()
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
                loadTasks()
                loadEligibleParentTasks()
                fetchMetrics()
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
