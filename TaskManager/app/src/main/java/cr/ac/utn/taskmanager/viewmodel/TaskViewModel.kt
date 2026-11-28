package cr.ac.utn.taskmanager.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cr.ac.utn.taskmanager.TaskManagerApp
import cr.ac.utn.taskmanager.domain.model.Task
import cr.ac.utn.taskmanager.domain.repository.ITaskRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import cr.ac.utn.taskmanager.domain.model.TaskStatus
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

    fun saveTask(
        task: Task,
        onComplete: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        viewModelScope.launch {
            try {
                if (task.assignedTo.isBlank()) {
                    throw IllegalArgumentException(
                        "A person must be assigned"
                    )
                }

                val newTask = task.copy(
                    id = "",
                    status = TaskStatus.PENDING,
                    cancellationReason = null,
                    statusChangedAt = null
                )

                validateParentTask(newTask)

                repository.addTask(newTask)

                onComplete()

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onError(e)
            }
        }
    }

    fun updateTask(
        task: Task,
        onComplete: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val existingTask = repository.getById(task.id)
                    ?: throw IllegalStateException("Task not found")

                if (existingTask.status == TaskStatus.COMPLETED ||
                    existingTask.status == TaskStatus.CANCELLED
                ) {
                    throw IllegalStateException(
                        "Finished tasks cannot be modified"
                    )
                }

                val validStatus = when (existingTask.status) {

                    TaskStatus.PENDING ->
                        task.status == TaskStatus.PENDING ||
                                task.status == TaskStatus.IN_PROGRESS ||
                                task.status == TaskStatus.CANCELLED

                    TaskStatus.IN_PROGRESS ->
                        task.status == TaskStatus.IN_PROGRESS ||
                                task.status == TaskStatus.COMPLETED ||
                                task.status == TaskStatus.CANCELLED

                    else -> false
                }

                if (!validStatus) {
                    throw IllegalStateException(
                        "Invalid status change"
                    )
                }

                if (task.status == TaskStatus.IN_PROGRESS &&
                    existingTask.status != TaskStatus.IN_PROGRESS &&
                    task.dueDate.isBefore(LocalDate.now())
                ) {
                    throw IllegalStateException(
                        "The task due date has expired"
                    )
                }

                if (task.status == TaskStatus.CANCELLED &&
                    task.cancellationReason.isNullOrBlank()
                ) {
                    throw IllegalArgumentException(
                        "Cancellation reason is required"
                    )
                }

                if (task.assignedTo.isBlank()) {
                    throw IllegalArgumentException(
                        "A person must be assigned"
                    )
                }

                validateParentTask(task)

                val updatedTask = task.copy(
                    creationDate = existingTask.creationDate,
                    statusChangedAt = if (
                        existingTask.status != task.status
                    ) {
                        LocalDateTime.now()
                    } else {
                        existingTask.statusChangedAt
                    }
                )

                repository.updateTask(updatedTask)

                onComplete()

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onError(e)
            }
        }
    }

    fun removeTask(
        id: String,
        onComplete: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val taskId = id.trim().toIntOrNull()
                    ?: throw IllegalArgumentException(
                        "Invalid task ID"
                    )

                val task = repository.getById(taskId.toString())
                    ?: throw IllegalStateException(
                        "Task not found"
                    )

                if (task.status == TaskStatus.COMPLETED ||
                    task.status == TaskStatus.CANCELLED
                ) {
                    throw IllegalStateException(
                        "Finished tasks cannot be deleted"
                    )
                }

                if (repository.countSubtasks(taskId.toString()) > 0) {
                    throw IllegalStateException(
                        "Cannot delete a task with subtasks"
                    )
                }

                repository.deleteTask(taskId.toString())

                onComplete()

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onError(e)
            }
        }
    }

    private suspend fun validateParentTask(task: Task) {

        val parentId = task.parentTaskId ?: return

        val parent = repository.getById(parentId)
            ?: throw IllegalStateException(
                "Parent task not found"
            )

        val existingTask = repository.getById(task.id)

        if (parentId != existingTask?.parentTaskId) {

            if (parent.status != TaskStatus.PENDING &&
                parent.status != TaskStatus.IN_PROGRESS
            ) {
                throw IllegalStateException(
                    "Invalid parent task status"
                )
            }
        }

        var ancestorId: String? = parentId

        val visitedIds = mutableListOf<String>()

        while (ancestorId != null) {

            val ancestor = repository.getById(ancestorId)
                ?: throw IllegalStateException(
                    "Parent task not found"
                )

            if (ancestor.id == task.id ||
                ancestor.id in visitedIds
            ) {
                throw IllegalStateException(
                    "Circular task relationship"
                )
            }

            visitedIds.add(ancestor.id)

            ancestorId = ancestor.parentTaskId
        }
    }
    class Factory (private val application: Application):
        ViewModelProvider.Factory{
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(TaskViewModel::class.java)){
                return TaskViewModel(application) as T
            }else{
                throw IllegalArgumentException("Unknown ViewModel class")
            }
        }

    }
}