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
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import cr.ac.utn.taskmanager.R

class TaskViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: ITaskRepository = (application as TaskManagerApp).taskRepository
    val tasks: StateFlow<List<Task>> = repository.getTasks()
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

    val eligibleParentTasks: StateFlow<List<Task>> = repository.getEligibleParentTasks()
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

    private val _taskMetrics = MutableStateFlow<TaskMetrics?>(null)
    val taskMetrics: StateFlow<TaskMetrics?> = _taskMetrics.asStateFlow()

    init {
        fetchMetrics()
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
        val currentTasks = tasks.value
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
                fetchMetrics()
                onResult(true, null, insertedId)
            } catch (e: Exception) {
                onResult(
                    false,
                    e.message ?: getApplication<Application>().getString(R.string.TextSaveError),
                    0L
                )
            }
        }
    }

    fun updateTask(task: Task, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            try {
                val existingTask = repository.getById(task.id)

                if (existingTask == null) {
                    onResult(
                        false,
                        getApplication<Application>().getString(R.string.TextDataNoFound)
                    )
                    return@launch
                }

                if (existingTask.status == TaskStatus.COMPLETED ||
                    existingTask.status == TaskStatus.CANCELLED
                ) {
                    onResult(
                        false,
                        getApplication<Application>().getString(R.string.error_task_immutable_update)
                    )
                    return@launch
                }

                val currentStatus = existingTask.status
                val newStatus = task.status

                if (currentStatus == TaskStatus.IN_PROGRESS &&
                    newStatus == TaskStatus.PENDING
                ) {
                    onResult(
                        false,
                        getApplication<Application>().getString(R.string.error_invalid_status_transition)
                    )
                    return@launch
                }

                if (newStatus == TaskStatus.IN_PROGRESS &&
                    task.dueDate.isBefore(LocalDate.now())
                ) {
                    onResult(
                        false,
                        getApplication<Application>().getString(R.string.error_expired_due_date)
                    )
                    return@launch
                }

                if (newStatus == TaskStatus.CANCELLED &&
                    task.cancellationReason.isNullOrBlank()
                ) {
                    onResult(
                        false,
                        getApplication<Application>().getString(R.string.error_cancellation_reason)
                    )
                    return@launch
                }

                val updatedStatusDateTime = if (currentStatus != newStatus) {
                    LocalDateTime.now()
                } else {
                    existingTask.statusChangeDateTime
                }

                val taskToUpdate = task.copy(
                    statusChangeDateTime = updatedStatusDateTime
                )

                repository.updateTask(taskToUpdate)
                fetchMetrics()
                onResult(true, null)

            } catch (e: Exception) {
                onResult(
                    false,
                    e.message ?: getApplication<Application>().getString(R.string.error_updating_task)
                )
            }
        }
    }

    fun removeTask(id: Int, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            try {
                val existingTask = repository.getById(id)
                if (existingTask != null &&
                    (existingTask.status == TaskStatus.COMPLETED ||
                            existingTask.status == TaskStatus.CANCELLED)
                ) {
                    onResult(
                        false,
                        getApplication<Application>().getString(R.string.error_task_immutable_delete)
                    )
                    return@launch
                }
                repository.deleteTask(id)
                fetchMetrics()
                onResult(true, null)

            } catch (e: Exception) {
                onResult(
                    false,
                    e.message ?: getApplication<Application>().getString(R.string.TextDeleteError)
                )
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
