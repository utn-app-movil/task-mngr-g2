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

    suspend fun getTaskById(id: Int): Task?{
        return repository.getById(id)
    }


    fun validateStatusTransition(current: TaskStatus, next: TaskStatus, dueDate: LocalDate): String? {
        if (current == TaskStatus.COMPLETED || current == TaskStatus.CANCELLED)
            return "Una tarea completada o cancelada no se puede modificar."
        if (current == TaskStatus.IN_PROGRESS && next == TaskStatus.PENDING)
            return "Una tarea en progreso no puede volver a pendiente."
        if (next == TaskStatus.IN_PROGRESS && dueDate.isBefore(LocalDate.now()))
            return "No se puede iniciar una tarea con fecha de vencimiento vencida."
        if (current == TaskStatus.PENDING && next != TaskStatus.CANCELLED && next != TaskStatus.IN_PROGRESS && next != TaskStatus.PENDING)
            return "Una tarea pendiente solo puede pasar a En Progreso o Cancelada."
        return null
    }

    fun saveTask(task: Task, onComplete: () -> Unit){
        viewModelScope.launch {
            repository.addTask(task)
            onComplete?.invoke()
        }
    }

    fun updateTask(task: Task, onComplete: () -> Unit){
        viewModelScope.launch {
            repository.updateTask(task)
            onComplete?.invoke()
        }
    }

    fun removeTask(id: Int, onComplete: () -> Unit){
        viewModelScope.launch {
            repository.deleteTask(id)
            onComplete?.invoke()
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