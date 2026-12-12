package cr.ac.utn.taskmanager.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cr.ac.utn.taskmanager.TaskManagerApp
import cr.ac.utn.taskmanager.domain.model.Task
import cr.ac.utn.taskmanager.domain.model.TaskStatus
import cr.ac.utn.taskmanager.domain.repository.ITaskRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

class TaskViewModel(application: Application):
    AndroidViewModel(application) {

    private val repository: ITaskRepository =
            (application as TaskManagerApp).taskRepository

    val tasks: StateFlow<List<Task>> = repository.getTasks()
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList())

    val eligibleParentTasks: StateFlow<List<Task>> = repository.getEligibleParentTasks()
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

    suspend fun getTaskById(id: String): Task?{
        return repository.getById(id)
    }

    suspend fun generateNextId(): String {
        val currentTasks = tasks.value
        val maxId = currentTasks.mapNotNull { it.id.trim().toIntOrNull() }.maxOrNull() ?: 0
        return (maxId + 1).toString()
    }

    fun saveTask(task: Task, onComplete: () -> Unit, onError: (String) -> Unit = {}){
        viewModelScope.launch {
            try {
                // Req 2: Tasks must be inserted in pending state
                val taskToSave = if (task.status != TaskStatus.PENDING) {
                    task.copy(status = TaskStatus.PENDING, lastStatusChangeDateTime = LocalDateTime.now())
                } else {
                    task.copy(lastStatusChangeDateTime = task.lastStatusChangeDateTime ?: LocalDateTime.now())
                }
                repository.addTask(taskToSave)
                onComplete.invoke()
            } catch (e: Exception) {
                onError.invoke(e.message ?: "Error saving task")
            }
        }
    }

    fun updateTask(task: Task, onComplete: () -> Unit, onError: (String) -> Unit = {}){
        viewModelScope.launch {
            try {
                val existing = repository.getById(task.id)
                if (existing != null) {
                    // Req 3: A completed or cancelled task cannot be modified
                    if (existing.status == TaskStatus.COMPLETED || existing.status == TaskStatus.CANCELLED) {
                        throw IllegalStateException("Completed or cancelled tasks cannot be modified.")
                    }

                    var finalTask = task
                    if (existing.status != task.status) {
                        // Req 6: In progress cannot move to pending
                        if (existing.status == TaskStatus.IN_PROGRESS && task.status == TaskStatus.PENDING) {
                            throw IllegalStateException("An in-progress task cannot be moved to pending.")
                        }
                        // Req 9: Cannot move to in progress if due date < current date
                        if (task.status == TaskStatus.IN_PROGRESS && task.dueDate.isBefore(LocalDate.now())) {
                            throw IllegalStateException("A task cannot be moved to in-progress if its due date is in the past.")
                        }
                        // Req 8: When cancelled, reason must be indicated
                        if (task.status == TaskStatus.CANCELLED && task.cancellationReason.isNullOrBlank()) {
                            throw IllegalStateException("Cancellation reason is required when cancelling a task.")
                        }
                        // Req 9 (timestamp): Save date and time of state change
                        finalTask = task.copy(lastStatusChangeDateTime = LocalDateTime.now())
                    } else {
                        // If moving to cancelled in same status check reason if reason newly added
                        if (task.status == TaskStatus.CANCELLED && task.cancellationReason.isNullOrBlank()) {
                            throw IllegalStateException("Cancellation reason is required when cancelling a task.")
                        }
                        finalTask = task.copy(lastStatusChangeDateTime = existing.lastStatusChangeDateTime)
                    }
                    repository.updateTask(finalTask)
                    onComplete.invoke()
                } else {
                    throw IllegalArgumentException("Task not found.")
                }
            } catch (e: Exception) {
                onError.invoke(e.message ?: "Error updating task")
            }
        }
    }

    fun removeTask(id: String, onComplete: () -> Unit){
        viewModelScope.launch {
            repository.deleteTask(id)
            onComplete.invoke()
        }
    }

    class Factory (private val application: Application):
        ViewModelProvider.Factory{
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(TaskViewModel::class.java)){
                return TaskViewModel(application) as T
            }else{
                throw IllegalArgumentException("Unknown ViewModel class")
            }
        }

    }
}