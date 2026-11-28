package cr.ac.utn.taskmanager

import java.time.LocalDateTime
import android.app.DatePickerDialog
import android.os.Bundle
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.ImageButton
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import cr.ac.utn.taskmanager.domain.model.Task
import cr.ac.utn.taskmanager.domain.model.TaskPriority
import cr.ac.utn.taskmanager.domain.model.TaskStatus
import cr.ac.utn.taskmanager.util.EXTRA_MESSAGE_ID
import cr.ac.utn.taskmanager.util.util
import cr.ac.utn.taskmanager.viewmodel.TaskViewModel
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Calendar
import org.json.JSONArray

class TaskActivity : AppCompatActivity(), DatePickerDialog.OnDateSetListener {

    private lateinit var txtId: EditText
    private lateinit var txtTitle: EditText
    private lateinit var txtDescription: EditText
    private lateinit var spStatus: Spinner
    private lateinit var spPriority: Spinner
    private lateinit var spAssignTo: Spinner
    private lateinit var spParentTask: Spinner
    private lateinit var txtObservation: EditText
    private lateinit var tvDueDate: TextView
    private var dueDay: Int = 0
    private var dueMonth: Int = 0
    private var dueYear: Int = 0
    private var isEditMode: Boolean = false

    private var eligibleParents: List<Task> = emptyList()

    private var selectedParentId: String? = null

    private var isTaskLocked: Boolean = false

    private val taskViewModel: TaskViewModel by viewModels {
        TaskViewModel.Factory(application)
    }

    private var originalStatus: TaskStatus? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_task)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        txtId = findViewById(R.id.txtId_Task)
        txtTitle = findViewById(R.id.txtTitle_Task)
        txtDescription = findViewById(R.id.txtDescription_Task)
        spStatus = findViewById(R.id.spStatus_Task)
        spPriority = findViewById(R.id.spPriority_Task)
        txtObservation = findViewById(R.id.txtObservation_Task)
        spAssignTo = findViewById(R.id.spAssignTo_Task)
        spParentTask = findViewById(R.id.spParentTask_Task)
        tvDueDate = findViewById(R.id.tvDueDate_Task)

        setupSpinners()
        observeEligibleParents()

        val btnSearch = findViewById<ImageButton>(R.id.btnSearch_Task)
        val btnDueDate = findViewById<ImageButton>(R.id.btnDueDate_Task)

        resetDate()
        val taskId = intent.getStringExtra(EXTRA_MESSAGE_ID)
        if (!taskId.isNullOrBlank()) {
            txtId.setText(taskId)
            searchTask(taskId)
        }

        btnSearch.setOnClickListener {
            searchTask(txtId.text.trim().toString())
        }

        btnDueDate.setOnClickListener {
            showDatePickerDialog()
        }
    }

    override fun onDateSet(view: android.widget.DatePicker?, year: Int, month: Int, dayOfMonth: Int) {
        dueDay = dayOfMonth
        dueMonth = month + 1
        dueYear = year
        tvDueDate.text = getDateFormatString(dueDay, dueMonth, dueYear)
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        val inflater: MenuInflater = menuInflater
        inflater.inflate(R.menu.crud_actions, menu)
        return true
    }

    override fun onPrepareOptionsMenu(menu: Menu?): Boolean {
        menu?.findItem(R.id.mnuDelete)?.isVisible = isEditMode
        return super.onPrepareOptionsMenu(menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.mnuSave -> {
                if (isEditMode) {
                    util.showDialogCondition(
                        this,
                        getString(R.string.TextSaveQuestion)
                    ) { saveTask() }
                } else {
                    saveTask()
                }
                true
            }
            R.id.mnuDelete -> {
                util.showDialogCondition(
                    this,
                    getString(R.string.TextDeleteQuestion)
                ) { deleteTask() }
                true
            }
            R.id.mnuCancel -> {
                cleanScreen()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun setupSpinners() {

        val statusAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            TaskStatus.entries.toTypedArray()
        )
        statusAdapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )
        spStatus.adapter = statusAdapter

        val priorityAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            TaskPriority.entries.toTypedArray()
        )
        priorityAdapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )
        spPriority.adapter = priorityAdapter

        loadPeople()
    }

    private fun observeEligibleParents() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                taskViewModel.eligibleParentTasks.collect { parents ->

                    eligibleParents = parents

                    val parentOptions = mutableListOf("Ninguna (Tarea Principal)")

                    parentOptions.addAll(
                        parents.map { "${it.id} - ${it.title}" }
                    )

                    val parentAdapter = ArrayAdapter(
                        this@TaskActivity,
                        android.R.layout.simple_spinner_item,
                        parentOptions
                    )

                    parentAdapter.setDropDownViewResource(
                        android.R.layout.simple_spinner_dropdown_item
                    )

                    spParentTask.adapter = parentAdapter

                    updateParentSpinnerSelection()
                }
            }
        }
    }

    private fun updateParentSpinnerSelection() {
        val index = eligibleParents.indexOfFirst {
            it.id == selectedParentId
        }

        spParentTask.setSelection(
            if (index >= 0) index + 1 else 0
        )
    }

    private fun resetDate() {
        val calendar = Calendar.getInstance()
        dueYear = calendar.get(Calendar.YEAR)
        dueMonth = calendar.get(Calendar.MONTH) + 1
        dueDay = calendar.get(Calendar.DAY_OF_MONTH)
    }

    private fun showDatePickerDialog() {
        val datePickerDialog = DatePickerDialog(this, this, dueYear, dueMonth - 1, dueDay)
        datePickerDialog.show()
    }

    private fun searchTask(id: String) {
        if (id.isBlank()) return
        val progressDialog = util.showProgressDialog(this, getString(R.string.TextLoading))
        lifecycleScope.launch {
            try {
                val task = taskViewModel.getTaskById(id)

                if (task != null) {
                    isEditMode = true
                    originalStatus = task.status

                    isTaskLocked = task.status == TaskStatus.COMPLETED ||
                            task.status == TaskStatus.CANCELLED
                    txtId.isEnabled = false
                    txtTitle.setText(task.title)
                    txtDescription.setText(task.description)
                    spStatus.setSelection(task.status.ordinal)
                    spPriority.setSelection(task.priority.ordinal)
                    selectedParentId = task.parentTaskId
                    updateParentSpinnerSelection()

                    txtObservation.setText(task.notes)
                    val dueDateStr = getDateFormatString(
                        task.dueDate.dayOfMonth,
                        task.dueDate.monthValue,
                        task.dueDate.year
                    )
                    tvDueDate.text = dueDateStr
                    dueDay = task.dueDate.dayOfMonth
                    dueMonth = task.dueDate.monthValue
                    dueYear = task.dueDate.year

                    txtTitle.isEnabled = !isTaskLocked
                    txtDescription.isEnabled = !isTaskLocked
                    spStatus.isEnabled = !isTaskLocked
                    spPriority.isEnabled = !isTaskLocked
                    spAssignTo.isEnabled = !isTaskLocked
                    spParentTask.isEnabled = !isTaskLocked
                    txtObservation.isEnabled = !isTaskLocked
                    findViewById<ImageButton>(R.id.btnDueDate_Task).isEnabled = !isTaskLocked
                    invalidateOptionsMenu()

                    isTaskLocked = task.status == TaskStatus.COMPLETED ||
                            task.status == TaskStatus.CANCELLED

                    if (isTaskLocked) {
                        Toast.makeText(
                            this@TaskActivity,
                            "Esta tarea está COMPLETADA o CANCELADA y no se puede modificar.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                } else {
                    Toast.makeText(
                        this@TaskActivity,
                        getString(R.string.TextDataNoFound),
                        Toast.LENGTH_LONG
                    ).show()
                }
            } catch (e: Exception) {
                cleanScreen()
                Toast.makeText(
                    this@TaskActivity,
                    e.message.toString(),
                    Toast.LENGTH_LONG
                ).show()
            } finally {
                progressDialog.dismiss()
            }
        }
    }

    private fun getDateFormatString(dayOfMonth: Int, monthValue: Int, yearValue: Int): String {
        return "${if (dayOfMonth < 10) "0" else ""}$dayOfMonth/${if (monthValue < 10) "0" else ""}$monthValue/$yearValue"
    }

    private fun cleanScreen() {
        resetDate()
        isEditMode = false
        txtId.isEnabled = true
        txtId.setText("")
        txtTitle.setText("")
        txtDescription.setText("")
        spStatus.setSelection(0)
        spPriority.setSelection(0)
        spAssignTo.setSelection(0)
        txtObservation.setText("")
        tvDueDate.text = ""
        invalidateOptionsMenu()
        selectedParentId = null
        spParentTask.setSelection(0)
        isTaskLocked = false
        txtTitle.isEnabled = true
        txtDescription.isEnabled = true
        spStatus.isEnabled = true
        spPriority.isEnabled = true
        spAssignTo.isEnabled = true
        spParentTask.isEnabled = true
        txtObservation.isEnabled = true
        findViewById<ImageButton>(R.id.btnDueDate_Task).isEnabled = true
        originalStatus = null
    }

    private fun isValidationData(): Boolean {
        val faltantes = mutableListOf<String>()

        if (txtTitle.text.toString().trim().isBlank()) {
            faltantes.add("Título")
        }

        if (txtDescription.text.toString().trim().isBlank()) {
            faltantes.add("Descripción")
        }

        if (spStatus.selectedItem == null) {
            faltantes.add("Estado")
        }

        if (spPriority.selectedItem == null) {
            faltantes.add("Prioridad")
        }

        if (tvDueDate.text.toString().trim().isBlank()) {
            faltantes.add("Fecha de vencimiento")
        }

        if (spAssignTo.selectedItem == null) {
            faltantes.add("Persona asignada")
        }

        if (faltantes.isNotEmpty()) {
            Toast.makeText(
                this,
                "Faltan estos datos: ${faltantes.joinToString(", ")}",
                Toast.LENGTH_LONG
            ).show()

            return false
        }

        return true
    }


    private fun saveTask() {
        if (isTaskLocked) {
            Toast.makeText(
                this,
                "No se puede modificar una tarea COMPLETADA o CANCELADA.",
                Toast.LENGTH_LONG
            ).show()
            return
        }
        if (!isValidationData()) {
            Toast.makeText(
                this@TaskActivity,
                "Datos incompletos",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val progressDialog = util.showProgressDialog(
            this,
            getString(R.string.TextSaving)
        )

        lifecycleScope.launch {
            try {
                val dueDate = util.parseStringToDateModern(
                    tvDueDate.text.toString(),
                    "dd/MM/yyyy"
                )

                val selectedPriority = spPriority.selectedItem as TaskPriority

                // Las tareas nuevas siempre comienzan en PENDING.
                val selectedStatus = if (isEditMode) {
                    spStatus.selectedItem as TaskStatus
                } else {
                    TaskStatus.PENDING
                }

                // Obtener la tarea anterior para conservar su fecha de cambio de estado.
                val previousTask = if (isEditMode) {
                    taskViewModel.getTaskById(txtId.text.toString().trim())
                } else {
                    null
                }

                // Registrar fecha y hora solamente cuando cambia el estado.
                val statusChangedAt = if (
                    isEditMode && originalStatus != selectedStatus
                ) {
                    LocalDateTime.now().toString()
                } else {
                    previousTask?.statusChangedAt
                }

                // No permitir IN_PROGRESS si la fecha de vencimiento ya pasó.
                if (selectedStatus == TaskStatus.IN_PROGRESS) {
                    val taskDueDate = LocalDate.of(
                        dueDate?.year!!,
                        dueDate.month!!,
                        dueDate.dayOfMonth!!
                    )

                    if (taskDueDate.isBefore(LocalDate.now())) {
                        progressDialog.dismiss()

                        Toast.makeText(
                            this@TaskActivity,
                            "No se puede iniciar una tarea cuya fecha de vencimiento ya pasó.",
                            Toast.LENGTH_LONG
                        ).show()

                        return@launch
                    }
                }

                // Validar las transiciones permitidas desde PENDING.
                if (isEditMode &&
                    originalStatus == TaskStatus.PENDING &&
                    selectedStatus !in listOf(
                        TaskStatus.PENDING,
                        TaskStatus.IN_PROGRESS,
                        TaskStatus.CANCELLED
                    )
                ) {
                    progressDialog.dismiss()

                    Toast.makeText(
                        this@TaskActivity,
                        "Una tarea PENDING solo puede cambiar a IN_PROGRESS o CANCELLED.",
                        Toast.LENGTH_LONG
                    ).show()

                    return@launch
                }

                // Una tarea IN_PROGRESS no puede regresar a PENDING.
                if (isEditMode &&
                    originalStatus == TaskStatus.IN_PROGRESS &&
                    selectedStatus == TaskStatus.PENDING
                ) {
                    progressDialog.dismiss()

                    Toast.makeText(
                        this@TaskActivity,
                        "Una tarea IN_PROGRESS no puede regresar a PENDING.",
                        Toast.LENGTH_LONG
                    ).show()

                    return@launch
                }

                //punt 7
                if (isEditMode &&
                    originalStatus == TaskStatus.IN_PROGRESS &&
                    selectedStatus !in listOf(
                        TaskStatus.IN_PROGRESS,
                        TaskStatus.CANCELLED,
                        TaskStatus.COMPLETED
                    )
                ) {
                    progressDialog.dismiss()

                    Toast.makeText(
                        this@TaskActivity,
                        "Una tarea IN_PROGRESS solo puede cambiar a CANCELLED o COMPLETED.",
                        Toast.LENGTH_LONG
                    ).show()

                    return@launch
                }

                //Punto 8
                if (selectedStatus == TaskStatus.CANCELLED &&
                    txtObservation.text.toString().trim().isBlank()
                ) {
                    progressDialog.dismiss()

                    Toast.makeText(
                        this@TaskActivity,
                        "Debe ingresar un motivo de cancelación.",
                        Toast.LENGTH_LONG
                    ).show()

                    txtObservation.requestFocus()
                    return@launch
                }

                val task = Task(
                    id = if (isEditMode) {
                        txtId.text.toString().trim()
                    } else {
                        ""
                    },
                    title = txtTitle.text.toString().trim(),
                    description = txtDescription.text.toString().trim(),
                    dueDate = LocalDate.of(
                        dueDate?.year!!,
                        dueDate.month!!,
                        dueDate.dayOfMonth!!
                    ),
                    creationDate = LocalDate.now(),
                    status = selectedStatus,
                    assignedTo = spAssignTo.selectedItem.toString(),
                    priority = selectedPriority,
                    notes = txtObservation.text.toString().trim(),
                    parentTaskId = if (spParentTask.selectedItemPosition == 0) {
                        null
                    } else {
                        eligibleParents.getOrNull(
                            spParentTask.selectedItemPosition - 1
                        )?.id
                    },
                    statusChangedAt = statusChangedAt
                )


                val onCompleteCallback = {
                    progressDialog.dismiss()
                    cleanScreen()

                    Toast.makeText(
                        this@TaskActivity,
                        getString(R.string.TextSaveSuccess),
                        Toast.LENGTH_LONG
                    ).show()
                }

                if (!isEditMode) {
                    taskViewModel.saveTask(task, onCompleteCallback)
                } else {
                    taskViewModel.updateTask(task, onCompleteCallback)
                }

            } catch (e: Exception) {
                progressDialog.dismiss()

                Toast.makeText(
                    this@TaskActivity,
                    e.message.toString(),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }


    private fun deleteTask() {
        if (isTaskLocked) {
            Toast.makeText(
                this,
                "No se puede eliminar una tarea COMPLETADA o CANCELADA.",
                Toast.LENGTH_LONG
            ).show()
            return
        }
        val id = txtId.text.toString().trim()
        if (id.isBlank()) return
        val progressDialog = util.showProgressDialog(this, getString(R.string.TextDeleting))
        taskViewModel.removeTask(id) {
            progressDialog.dismiss()
            cleanScreen()
            Toast.makeText(
                this@TaskActivity,
                getString(R.string.TextDeleteSuccess),
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun loadPeople() {

        val json = assets.open("people.json")
            .bufferedReader()
            .use { it.readText() }

        val peopleArray = JSONArray(json)
        val peopleNames = mutableListOf<String>()

        for (i in 0 until peopleArray.length()) {
            val person = peopleArray.getJSONObject(i)
            peopleNames.add(person.getString("name"))
        }

        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            peopleNames
        )

        adapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        spAssignTo.adapter = adapter
    }
}