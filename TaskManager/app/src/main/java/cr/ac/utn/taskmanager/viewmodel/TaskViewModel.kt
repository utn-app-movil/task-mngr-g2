package cr.ac.utn.taskmanager.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cr.ac.utn.taskmanager.TaskManagerApp
import cr.ac.utn.taskmanager.domain.model.Task
import cr.ac.utn.taskmanager.domain.rules.TaskRuleError
import cr.ac.utn.taskmanager.domain.rules.TaskRules
import cr.ac.utn.taskmanager.domain.model.TaskStatus
import cr.ac.utn.taskmanager.domain.repository.ITaskRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

class TaskViewModel(application: Application) :
    AndroidViewModel(application) {

    private val repository: ITaskRepository =
        (application as TaskManagerApp).taskRepository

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

    suspend fun getTaskById(id: String): Task? {
        return repository.getById(id)
    }

    suspend fun getNextId(): String {
        return repository.getNextId()
    }

    fun saveTask(task: Task, onComplete: () -> Unit, onError: (TaskRuleError) -> Unit) {
        viewModelScope.launch {
            try {
                val parent = task.parentId?.let { repository.getById(it) }
                val error = TaskRules.validateNew(task, parent)
                if (error != null) {
                    onError(error)
                    return@launch
                }
                repository.addTask(
                    task.copy(
                        id = repository.getNextId(),
                        cancellationReason = null,
                        statusChangedAt = LocalDateTime.now()
                    )
                )
                onComplete()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onError(TaskRuleError.UNKNOWN)
            }
        }
    }
    fun updateTask(task: Task, onComplete: () -> Unit, onError: (TaskRuleError) -> Unit) {
        viewModelScope.launch {
            try {
                val current = repository.getById(task.id)
                if (current == null) {
                    onError(TaskRuleError.TASK_NOT_FOUND)
                    return@launch
                }
                val error = TaskRules.validateUpdate(current, task, LocalDate.now())
                if (error != null) {
                    onError(error)
                    return@launch
                }
                val statusChanged = task.status != current.status
                repository.updateTask(
                    task.copy(
                        creationDate = current.creationDate,
                        parentId = current.parentId,
                        cancellationReason = if (task.status == TaskStatus.CANCELLED)
                            task.cancellationReason?.trim() else null,
                        statusChangedAt = if (statusChanged) LocalDateTime.now()
                        else current.statusChangedAt
                    )
                )
                onComplete()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onError(TaskRuleError.UNKNOWN)
            }
        }
    }

    fun removeTask(id: String, onComplete: () -> Unit, onError: (TaskRuleError) -> Unit) {
        viewModelScope.launch {
            try {
                val current = repository.getById(id)
                if (current != null && TaskRules.isLocked(current.status)) {
                    onError(TaskRuleError.TASK_LOCKED)
                    return@launch
                }
                repository.deleteTask(id)
                onComplete()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onError(TaskRuleError.UNKNOWN)
            }
        }
    }

    class Factory(private val application: Application) :
        ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(TaskViewModel::class.java)) {
                return TaskViewModel(application) as T
            } else {
                throw IllegalArgumentException("Unknown ViewModel class")
            }
        }
    }
}