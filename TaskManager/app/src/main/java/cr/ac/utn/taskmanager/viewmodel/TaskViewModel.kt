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

    fun saveTask(task: Task, onComplete: () -> Unit){
        viewModelScope.launch {
            val taskToSave = task.copy(
                status = TaskStatus.PENDING,
                statusChangeTimestamp = LocalDateTime.now()
            )
            repository.addTask(taskToSave)
            onComplete.invoke()
        }
    }

    fun updateTask(task: Task, onComplete: () -> Unit){
        viewModelScope.launch {
            val existing = repository.getById(task.id)
            if (existing != null) {
                if (existing.status == TaskStatus.COMPLETED || existing.status == TaskStatus.CANCELLED) {
                    throw IllegalStateException("Una tarea completed o cancelled no se puede modificar.")
                }

                if (existing.status == TaskStatus.IN_PROGRESS && task.status == TaskStatus.PENDING) {
                    throw IllegalStateException("Una tarea in progress no puede moverse a pending.")
                }

                if (task.status == TaskStatus.CANCELLED && task.cancellationReason.isNullOrBlank()) {
                    throw IllegalStateException("Debe indicar la razón de la cancelación.")
                }

                if (task.status == TaskStatus.IN_PROGRESS && task.dueDate.isBefore(LocalDate.now())) {
                    throw IllegalStateException("No se puede mover a in progress si la fecha de vencimiento es menor a la fecha actual.")
                }

                val statusChanged = existing.status != task.status
                val timestamp = if (statusChanged) LocalDateTime.now() else existing.statusChangeTimestamp

                val updatedTask = task.copy(statusChangeTimestamp = timestamp)
                repository.updateTask(updatedTask)
            } else {
                repository.updateTask(task)
            }
            onComplete.invoke()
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
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(TaskViewModel::class.java)){
                return TaskViewModel(application) as T
            }else{
                throw IllegalArgumentException("Unknown ViewModel class")
            }
        }

    }
}
