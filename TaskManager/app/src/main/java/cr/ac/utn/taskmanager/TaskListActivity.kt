package cr.ac.utn.taskmanager

import android.os.Bundle
import android.widget.EditText
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import cr.ac.utn.taskmanager.domain.model.Task
import cr.ac.utn.taskmanager.domain.model.TaskStatus
import cr.ac.utn.taskmanager.util.EXTRA_MESSAGE_ID
import cr.ac.utn.taskmanager.util.util
import cr.ac.utn.taskmanager.viewmodel.TaskViewModel
import kotlinx.coroutines.launch
import java.time.LocalDate

class TaskListActivity : AppCompatActivity(), OnItemClickListener {

    private val taskViewModel: TaskViewModel by viewModels {
        TaskViewModel.Factory(application)
    }

    private lateinit var taskAdapter: TaskListAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_task_list)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val recycler = findViewById<RecyclerView>(R.id.rvTasks_List)

        taskAdapter = TaskListAdapter(emptyList(), this) { task ->
            showStatusOptions(task)
        }

        recycler.layoutManager = LinearLayoutManager(applicationContext)
        recycler.adapter = taskAdapter

        val progressDialog = util.showProgressDialog(
            this, getString(R.string.TextLoading)
        )

        var isFirstLoad = true

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                taskViewModel.tasks.collect { tasks ->
                    taskAdapter.updateTasks(tasks)

                    if (isFirstLoad) {
                        isFirstLoad = false
                        progressDialog.dismiss()
                    }
                }
            }
        }
    }

    override fun onItemClick(task: Task) {
        util.openActivity(
            this,
            TaskActivity::class.java,
            EXTRA_MESSAGE_ID, task.id
        )
    }

    private fun showStatusOptions(task: Task) {

        val options = when (task.status) {

            TaskStatus.PENDING -> {
                if (task.dueDate.isBefore(LocalDate.now())) {
                    arrayOf(TaskStatus.CANCELLED)
                } else {
                    arrayOf(
                        TaskStatus.IN_PROGRESS,
                        TaskStatus.CANCELLED
                    )
                }
            }

            TaskStatus.IN_PROGRESS -> arrayOf(
                TaskStatus.COMPLETED,
                TaskStatus.CANCELLED
            )

            else -> {
                Toast.makeText(
                    this,
                    "La tarea está finalizada",
                    Toast.LENGTH_LONG
                ).show()
                return
            }
        }

        val names = options.map { it.name }.toTypedArray()

        AlertDialog.Builder(this)
            .setTitle("Cambiar estado")
            .setItems(names) { _, position ->

                val newStatus = options[position]

                if (newStatus == TaskStatus.CANCELLED) {
                    showCancellationDialog(task)
                } else {
                    changeStatus(task, newStatus)
                }
            }
            .setNegativeButton("Volver", null)
            .show()
    }

    private fun showCancellationDialog(task: Task) {

        val input = EditText(this)
        input.hint = "Razón de cancelación"

        val dialog = AlertDialog.Builder(this)
            .setTitle("Cancelar tarea")
            .setView(input)
            .setPositiveButton("Confirmar", null)
            .setNegativeButton("Volver", null)
            .create()

        dialog.show()

        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            .setOnClickListener {

                val reason = input.text.toString().trim()

                if (reason.isBlank()) {
                    input.error = "Debe indicar una razón"
                } else {
                    changeStatus(
                        task,
                        TaskStatus.CANCELLED,
                        reason
                    )
                    dialog.dismiss()
                }
            }
    }

    private fun changeStatus(
        task: Task,
        newStatus: TaskStatus,
        reason: String = ""
    ) {

        val updatedTask = task.copy(
            status = newStatus,
            cancellationReason = reason
        )

        taskViewModel.updateTask(updatedTask) {
            Toast.makeText(
                this,
                "Estado actualizado",
                Toast.LENGTH_SHORT
            ).show()
        }
    }
}
