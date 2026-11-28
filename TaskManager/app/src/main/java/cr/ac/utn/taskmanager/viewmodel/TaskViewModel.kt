package cr.ac.utn.taskmanager.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cr.ac.utn.taskmanager.TaskManagerApp
import cr.ac.utn.taskmanager.domain.model.Task
import cr.ac.utn.taskmanager.domain.model.validateTransition
import cr.ac.utn.taskmanager.domain.repository.ITaskRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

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

    fun saveTask(task: Task, onComplete: () -> Unit, onError: (String) -> Unit) {
        val error = validateTransition(null, task.status, task.dueDate, task.cancellationReason)
        if (error != null) {
            onError(error)
            return
        }
        viewModelScope.launch {
            val parentId = task.parentId
            if (parentId != null) {
                val parent = repository.getById(parentId)
                if (parent == null || parent.status.isFinal()) {
                    onError("La tarea padre debe existir y estar en PENDING o IN_PROGRESS")
                    return@launch
                }
            }
            repository.addTask(task)
            onComplete()
        }
    }

    fun updateTask(task: Task, onComplete: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            val old = repository.getById(task.id)
            if (old == null) {
                onError("La tarea no existe")
                return@launch
            }
            val error = validateTransition(
                old.status, task.status, task.dueDate, task.cancellationReason
            )
            if (error != null) {
                onError(error)
                return@launch
            }
            repository.updateTask(task)
            onComplete()
        }
    }

    fun removeTask(id: String, onComplete: () -> Unit) {
        viewModelScope.launch {
            repository.deleteTask(id)
            onComplete()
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