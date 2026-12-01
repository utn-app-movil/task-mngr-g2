package cr.ac.utn.taskmanagerg2

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import cr.ac.utn.taskmanagerg2.data.memory.TaskMemoryManager
import cr.ac.utn.taskmanagerg2.domain.model.Task
import cr.ac.utn.taskmanagerg2.domain.model.TaskPriority
import cr.ac.utn.taskmanagerg2.domain.model.TaskStatus
import cr.ac.utn.taskmanagerg2.viewmodel.TaskViewModel
import java.time.LocalDate

class TaskActivity : AppCompatActivity() {
    private lateinit var txtId: EditText
    private lateinit var txtTitle: EditText
    private lateinit var txtDescription: EditText
    private lateinit var txtStatus: EditText
    private lateinit var txtPriority: EditText
    private lateinit var txtAssignTo: EditText
    private lateinit var txtObservation: EditText
    private lateinit var tvDueDate: TextView
    private var dueDay: Int = 0
    private var dueMonth: Int = 0
    private var dueYear: Int = 0

    // ViewModel que usa el repositorio en memoria
    private val taskViewModel = TaskViewModel(TaskMemoryManager())

    // true cuando la tarea mostrada en pantalla ya existe (se buscó con la lupa)
    private var isEditing: Boolean = false

    // Limpia todos los campos de la pantalla
    private fun cleanForm() {
        txtId.setText("")
        txtTitle.setText("")
        txtDescription.setText("")
        txtStatus.setText("")
        txtPriority.setText("")
        txtAssignTo.setText("")
        txtObservation.setText("")
        tvDueDate.text = ""
        dueDay = 0
        dueMonth = 0
        dueYear = 0
        isEditing = false
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_task)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        txtId = findViewById<EditText>(R.id.txtId_Task)
        txtTitle = findViewById<EditText>(R.id.txtTitle_Task)
        txtDescription = findViewById<EditText>(R.id.txtDescription_Task)
        txtStatus = findViewById<EditText>(R.id.txtStatus_Task)
        txtPriority = findViewById<EditText>(R.id.txtPriority_Task)
        txtAssignTo = findViewById<EditText>(R.id.txtAssignTo_Task)
        txtObservation = findViewById<EditText>(R.id.txtObservation_Task)
        tvDueDate = findViewById<TextView>(R.id.tvDueDate_Task)

        val btnSave = findViewById<Button>(R.id.btnSave_Task)
        val btnRemove = findViewById<Button>(R.id.btnRemove_Task)
        val btnCancel = findViewById<Button>(R.id.btnCancel_Task)
        val btnSearch = findViewById<ImageButton>(R.id.btnSearch_Task)
        val btnDueDate = findViewById<ImageButton>(R.id.btnDueDate_Task)

        // BUSCAR: busca la tarea por id y muestra sus datos en pantalla
        btnSearch.setOnClickListener(View.OnClickListener{ view ->
            val id = txtId.text.toString().trim()
            if (id.isEmpty()) {
                Toast.makeText(this,
                    getString(R.string.TextInvalidData),
                    Toast.LENGTH_LONG).show()
            } else {
                val task = taskViewModel.getTaskById(id)
                if (task == null) {
                    Toast.makeText(this,
                        getString(R.string.TextNotFound),
                        Toast.LENGTH_LONG).show()
                } else {
                    txtTitle.setText(task.title)
                    txtDescription.setText(task.description)
                    txtStatus.setText(task.status.name)
                    txtPriority.setText(task.priority.name)
                    txtAssignTo.setText(task.assignedTo)
                    txtObservation.setText(task.notes)
                    dueDay = task.dueDate.dayOfMonth
                    dueMonth = task.dueDate.monthValue
                    dueYear = task.dueDate.year
                    tvDueDate.text = task.dueDate.toString()
                    isEditing = true
                }
            }
        })

        // FECHA DE VENCIMIENTO: coloca la fecha de hoy en pantalla
        btnDueDate.setOnClickListener(View.OnClickListener{ view ->
            val today = LocalDate.now()
            dueDay = today.dayOfMonth
            dueMonth = today.monthValue
            dueYear = today.year
            tvDueDate.text = today.toString()
        })

        // GUARDAR: valida, pregunta con un dialog y guarda (crea o modifica)
        btnSave.setOnClickListener(View.OnClickListener{ view ->
            val id = txtId.text.toString().trim()
            val title = txtTitle.text.toString().trim()

            // Se convierten los textos a los enums; si no coinciden hay error
            val status = try {
                TaskStatus.valueOf(txtStatus.text.toString().trim().uppercase())
            } catch (e: Exception) {
                null
            }
            val priority = try {
                TaskPriority.valueOf(txtPriority.text.toString().trim().uppercase())
            } catch (e: Exception) {
                null
            }

            if (id.isEmpty() || title.isEmpty() || dueYear == 0
                || status == null || priority == null) {
                Toast.makeText(this,
                    getString(R.string.TextInvalidData),
                    Toast.LENGTH_LONG).show()
            } else if (!isEditing && taskViewModel.getTaskById(id) != null) {
                // Es una tarea nueva pero el id ya existe
                Toast.makeText(this,
                    getString(R.string.TextDuplicateData),
                    Toast.LENGTH_LONG).show()
            } else if (isEditing
                && taskViewModel.getTaskById(id)?.status == TaskStatus.COMPLETED
                && status == TaskStatus.CANCELLED) {
                // Una tarea completa no puede ser anulada
                Toast.makeText(this,
                    getString(R.string.TextTaskCompleted),
                    Toast.LENGTH_LONG).show()
            } else {
                val dialog = AlertDialog.Builder(this)
                dialog.setMessage(R.string.TextSaveQuestion)
                dialog.setPositiveButton(R.string.TextYes) { d, which ->
                    try {
                        val task = Task(
                            id,
                            title,
                            txtDescription.text.toString().trim(),
                            // Al modificar se conserva la fecha de creación original
                            taskViewModel.getTaskById(id)?.creationDate ?: LocalDate.now(),
                            LocalDate.of(dueYear, dueMonth, dueDay),
                            status,
                            txtAssignTo.text.toString().trim(),
                            priority,
                            txtObservation.text.toString().trim()
                        )
                        if (isEditing)
                            taskViewModel.updateTask(task)
                        else
                            taskViewModel.createTask(task)
                        Toast.makeText(this,
                            getString(R.string.TextSaveSuccess),
                            Toast.LENGTH_LONG).show()
                        cleanForm()
                    } catch (e: Exception) {
                        Toast.makeText(this,
                            getString(R.string.TextSaveError),
                            Toast.LENGTH_LONG).show()
                    }
                }
                dialog.setNegativeButton(R.string.TextNo, null)
                dialog.show()
            }
        })

        // ELIMINAR: verifica que exista y que no esté completa, pregunta y elimina
        btnRemove.setOnClickListener(View.OnClickListener{ view ->
            val id = txtId.text.toString().trim()
            val task = if (id.isEmpty()) null else taskViewModel.getTaskById(id)

            if (task == null) {
                Toast.makeText(this,
                    getString(R.string.TextNotFound),
                    Toast.LENGTH_LONG).show()
            } else if (task.status == TaskStatus.COMPLETED) {
                Toast.makeText(this,
                    getString(R.string.TextTaskCompleted),
                    Toast.LENGTH_LONG).show()
            } else {
                val dialog = AlertDialog.Builder(this)
                dialog.setMessage(R.string.TextDeleteQuestion)
                dialog.setPositiveButton(R.string.TextYes) { d, which ->
                    try {
                        taskViewModel.removeTask(id)
                        Toast.makeText(this,
                            getString(R.string.TextDeleteSuccess),
                            Toast.LENGTH_LONG).show()
                        cleanForm()
                    } catch (e: Exception) {
                        Toast.makeText(this,
                            getString(R.string.TextDeleteError),
                            Toast.LENGTH_LONG).show()
                    }
                }
                dialog.setNegativeButton(R.string.TextNo, null)
                dialog.show()
            }
        })

        // CANCELAR: limpia la pantalla para empezar de nuevo
        btnCancel.setOnClickListener(View.OnClickListener{ view ->
            cleanForm()
        })
    }
}
