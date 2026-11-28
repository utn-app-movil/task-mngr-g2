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
import android.widget.Toast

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

    fun saveTask(task: Task, onComplete: () -> Unit) {
        saveTask(task, { error ->
            Toast.makeText(getApplication<Application>(), error.message ?: "Error", Toast.LENGTH_LONG).show()
        }, onComplete)
    }

    fun saveTask(task: Task, onError: (Exception) -> Unit, onComplete: () -> Unit) {
        viewModelScope.launch {
            try {
                repository.addTask(task)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onError(e)
                return@launch
            }
            onComplete()
        }
    }

    fun updateTask(task: Task, onComplete: () -> Unit) {
        updateTask(task, { error ->
            Toast.makeText(getApplication<Application>(), error.message ?: "Error", Toast.LENGTH_LONG).show()
        }, onComplete)
    }

    fun updateTask(task: Task, onError: (Exception) -> Unit, onComplete: () -> Unit) {
        viewModelScope.launch {
            try {
                repository.updateTask(task)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onError(e)
                return@launch
            }
            onComplete()
        }
    }

    fun removeTask(id: String, onComplete: () -> Unit) {
        removeTask(id, { error ->
            Toast.makeText(getApplication<Application>(), error.message ?: "Error", Toast.LENGTH_LONG).show()
        }, onComplete)
    }

    fun removeTask(id: String, onError: (Exception) -> Unit, onComplete: () -> Unit) {
        viewModelScope.launch {
            try {
                repository.deleteTask(id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onError(e)
                return@launch
            }
            onComplete()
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