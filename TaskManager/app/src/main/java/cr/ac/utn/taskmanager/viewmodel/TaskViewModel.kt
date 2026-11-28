package cr.ac.utn.taskmanager.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cr.ac.utn.taskmanager.R
import cr.ac.utn.taskmanager.TaskManagerApp
import cr.ac.utn.taskmanager.domain.model.Task
import cr.ac.utn.taskmanager.domain.model.TaskStatus
import cr.ac.utn.taskmanager.domain.repository.ITaskRepository
import cr.ac.utn.taskmanager.util.util
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.LocalDateTime

class TaskViewModel(application: Application):
    AndroidViewModel(application) {

    private val repository: ITaskRepository =
            (application as TaskManagerApp).taskRepository

    private val context = application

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

    fun getAllowedStatuses(status: TaskStatus?): List<TaskStatus> {
        return when (status) {
            TaskStatus.PENDING -> listOf(TaskStatus.PENDING, TaskStatus.IN_PROGRESS, TaskStatus.CANCELLED)
            TaskStatus.IN_PROGRESS -> listOf(TaskStatus.IN_PROGRESS, TaskStatus.COMPLETED, TaskStatus.CANCELLED)
            TaskStatus.COMPLETED -> listOf(TaskStatus.COMPLETED)
            TaskStatus.CANCELLED -> listOf(TaskStatus.CANCELLED)
            null -> listOf(TaskStatus.PENDING)
        }
    }

    private suspend fun validateParent(task: Task) {
        var parentId = task.parentTaskId ?: return
        val parent = repository.getById(parentId)
        if (parent == null || (parent.status != TaskStatus.PENDING &&
                parent.status != TaskStatus.IN_PROGRESS)) {
            throw IllegalArgumentException(context.getString(R.string.TextParentUnavailable))
        }
        while (true) {
            if (parentId == task.id) {
                throw IllegalArgumentException(context.getString(R.string.TextParentCycle))
            }
            parentId = repository.getById(parentId)?.parentTaskId ?: break
        }
    }

    suspend fun saveTask(task: Task): String {
        if (task.assignedTo.isBlank()) {
            throw IllegalArgumentException(context.getString(R.string.TextSelectPerson))
        }
        validateParent(task)
        val newTask = task.copy(
            id = "",
            status = TaskStatus.PENDING,
            cancellationReason = null,
            statusChangeDate = null,
            inProgressDate = null
        )
        return repository.addTask(newTask)
    }

    suspend fun updateTask(task: Task) {
        val existingTask = repository.getById(task.id) ?: throw IllegalArgumentException(context.getString(R.string.TextDataNoFound))
        if (existingTask.status == TaskStatus.COMPLETED ||
                existingTask.status == TaskStatus.CANCELLED) {
            throw IllegalArgumentException(context.getString(R.string.TextTaskLocked))
        }
        if (task.assignedTo.isBlank()) {
            throw IllegalArgumentException(context.getString(R.string.TextSelectPerson))
        }
        if (existingTask.parentTaskId != task.parentTaskId) {
            validateParent(task)
        }

        val statusChanged = existingTask.status != task.status
        if (statusChanged) {
            val validStatus = task.status in getAllowedStatuses(existingTask.status)
            if (!validStatus) {
                throw IllegalArgumentException(context.getString(R.string.TextInvalidStatus,
                    util.getMessage(context, existingTask.status), util.getMessage(context, task.status)))
            }
            if (task.status == TaskStatus.IN_PROGRESS && task.dueDate.isBefore(LocalDate.now())) {
                throw IllegalArgumentException(context.getString(R.string.TextExpiredTask))
            }
            if (task.status == TaskStatus.CANCELLED && task.cancellationReason.isNullOrBlank()) {
                throw IllegalArgumentException(context.getString(R.string.TextCancellationReasonRequired))
            }
        }

        val changeDate = if (statusChanged) LocalDateTime.now() else existingTask.statusChangeDate
        repository.updateTask(task.copy(
            creationDate = existingTask.creationDate,
            cancellationReason = if (task.status == TaskStatus.CANCELLED) task.cancellationReason else null,
            statusChangeDate = changeDate,
            inProgressDate = if (statusChanged && task.status == TaskStatus.IN_PROGRESS)
                changeDate else existingTask.inProgressDate
        ))
    }

    suspend fun removeTask(id: String) {
        val task = repository.getById(id) ?: throw IllegalArgumentException(context.getString(R.string.TextDataNoFound))
        if (task.status == TaskStatus.COMPLETED || task.status == TaskStatus.CANCELLED) {
            throw IllegalArgumentException(context.getString(R.string.TextTaskDeleteLocked))
        }
        if (repository.countSubtasks(task.id) > 0) {
            throw IllegalArgumentException(context.getString(R.string.TextTaskHasSubtasks))
        }
        repository.deleteTask(task.id)
    }

    class Factory (private val application: Application):
        ViewModelProvider.Factory{
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(TaskViewModel::class.java)){
                return TaskViewModel(application) as T
            }else{
                throw IllegalArgumentException(application.getString(R.string.TextUnknownViewModel))
            }
        }

    }
}
