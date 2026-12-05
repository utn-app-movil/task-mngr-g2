package cr.ac.utn.taskmanager.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cr.ac.utn.taskmanager.TaskManagerApp
import cr.ac.utn.taskmanager.domain.model.Task
import cr.ac.utn.taskmanager.domain.model.TaskMetrics
import cr.ac.utn.taskmanager.domain.model.TaskPriority
import cr.ac.utn.taskmanager.domain.model.TaskStatus
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Las reglas de negocio (transiciones de estado, fechas, razón de cancelación…)
 * ya las valida el API; aquí solo se envía la petición y se muestra el mensaje que devuelve.
 */
class TaskViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as TaskManagerApp
    private val repository = app.taskRepository

    private val _tasks = MutableStateFlow<List<Task>>(emptyList())
    val tasks: StateFlow<List<Task>> = _tasks.asStateFlow()

    /** Estadísticas por estado: se calculan siempre sobre la lista completa recibida del API. */
    val taskMetrics: StateFlow<TaskMetrics> = _tasks
        .map { list ->
            TaskMetrics(
                totalTasks = list.size,
                pendingCount = list.count { it.status == TaskStatus.PENDING },
                inProgressCount = list.count { it.status == TaskStatus.IN_PROGRESS },
                completedCount = list.count { it.status == TaskStatus.COMPLETED },
                cancelledCount = list.count { it.status == TaskStatus.CANCELLED }
            )
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, TaskMetrics())

    val eligibleParentTasks: StateFlow<List<Task>> = _tasks
        .map { list ->
            list.filter {
                (it.parentTaskId == null || it.parentTaskId == 0) &&
                        (it.status == TaskStatus.PENDING || it.status == TaskStatus.IN_PROGRESS)
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // El contrato del API define estos valores como enum (no hay endpoint de catálogo)
    private val _statuses = MutableStateFlow<List<TaskStatus>>(TaskStatus.entries.toList())
    val statuses: StateFlow<List<TaskStatus>> = _statuses.asStateFlow()

    private val _priorities = MutableStateFlow<List<TaskPriority>>(TaskPriority.entries.toList())
    val priorities: StateFlow<List<TaskPriority>> = _priorities.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _isLoading.value = true
            repository.getTasks()
                .onSuccess { _tasks.value = it }
                .onFailure { _messages.tryEmit("No se pudieron cargar las tareas: ${it.message}") }
            _isLoading.value = false
        }
    }

    suspend fun getTaskById(id: Int): Result<Task?> = repository.getById(id)

    fun saveTask(task: Task, onResult: (Boolean, String?, Long) -> Unit) {
        viewModelScope.launch {
            repository.addTask(task.copy(id = 0))
                .onSuccess { created ->
                    refresh()
                    onResult(true, null, (created?.id ?: 0).toLong())
                }
                .onFailure { onResult(false, it.message ?: "Error al guardar tarea", 0L) }
        }
    }

    fun updateTask(task: Task, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            repository.updateTask(task)
                .onSuccess {
                    refresh()
                    onResult(true, null)
                }
                .onFailure { onResult(false, it.message ?: "Error al actualizar tarea") }
        }
    }

    fun removeTask(id: Int, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            repository.deleteTask(id)
                .onSuccess {
                    refresh()
                    onResult(true, null)
                }
                .onFailure { onResult(false, it.message ?: "Error al eliminar tarea") }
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
