package cr.ac.utn.taskmanager

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.widget.AdapterView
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
import cr.ac.utn.taskmanager.domain.rules.TaskRuleError
import cr.ac.utn.taskmanager.domain.rules.TaskRules
import cr.ac.utn.taskmanager.util.EXTRA_MESSAGE_ID
import cr.ac.utn.taskmanager.util.util
import cr.ac.utn.taskmanager.viewmodel.TaskViewModel
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Calendar

class TaskActivity : AppCompatActivity(), DatePickerDialog.OnDateSetListener {

    private lateinit var txtId: EditText
    private lateinit var txtTitle: EditText
    private lateinit var txtDescription: EditText
    private lateinit var lblStatus: TextView
    private lateinit var spStatus: Spinner
    private lateinit var spPriority: Spinner
    private lateinit var spAssignTo: Spinner
    private lateinit var spParentTask: Spinner
    private lateinit var txtObservation: EditText
    private lateinit var txtCancellationReason: EditText
    private lateinit var lblCancellationReason: TextView
    private lateinit var tvStatusChangeDate: TextView
    private lateinit var tvDueDate: TextView
    private lateinit var btnDueDate: ImageButton
    private var dueDay: Int = 0
    private var dueMonth: Int = 0
    private var dueYear: Int = 0
    private var isEditMode: Boolean = false

    // Tarea cargada en pantalla (null = tarea nueva)
    private var currentTask: Task? = null
    private var assignees: List<String> = emptyList()
    private var availableParents: List<Task> = emptyList()
    private var parentOptions: List<Task> = emptyList()

    private val dateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")

    private val taskViewModel: TaskViewModel by viewModels {
        TaskViewModel.Factory(application)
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

        txtId = findViewById(R.id.txtId_Task)
        txtId.isEnabled = false
        txtId.isFocusable = false

        txtTitle = findViewById(R.id.txtTitle_Task)
        txtDescription = findViewById(R.id.txtDescription_Task)
        lblStatus = findViewById(R.id.lblStatus_Task)
        spStatus = findViewById(R.id.spStatus_Task)
        spPriority = findViewById(R.id.spPriority_Task)
        txtObservation = findViewById(R.id.txtObservation_Task)
        spAssignTo = findViewById(R.id.spAssignTo_Task)
        spParentTask = findViewById(R.id.spParentTask_Task)
        tvDueDate = findViewById(R.id.tvDueDate_Task)
        txtCancellationReason = findViewById(R.id.txtCancellationReason_Task)
        lblCancellationReason = findViewById(R.id.lblCancellationReason_Task)
        tvStatusChangeDate = findViewById(R.id.tvStatusChangeDate_Task)

        val btnSearch = findViewById<ImageButton?>(R.id.btnSearch_Task)
        btnSearch?.visibility = View.GONE
        btnDueDate = findViewById(R.id.btnDueDate_Task)

        setupSpinners()
        observeEligibleParents()

        resetDate()
        val taskId = intent.getStringExtra(EXTRA_MESSAGE_ID)
        if (!taskId.isNullOrBlank()) {
            txtId.setText(taskId)
            searchTask(taskId)
        } else {
            cleanScreen()
        }

        btnSearch?.setOnClickListener {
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
        // Una tarea completed o cancelled no se puede modificar ni eliminar
        val editable = currentTask?.let { TaskRules.isEditable(it.status) } ?: true
        menu?.findItem(R.id.mnuSave)?.isVisible = editable
        menu?.findItem(R.id.mnuDelete)?.isVisible = isEditMode && editable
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
        val priorityAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            TaskPriority.entries.toTypedArray()
        )
        priorityAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spPriority.adapter = priorityAdapter

        // Lista seleccionable de personas (assets/people.json)
        setAssignees(util.loadPeopleFromAssets(this))

        spStatus.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: AdapterView<*>?, view: View?, position: Int, id: Long
            ) {
                updateCancellationVisibility()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun setAssignees(list: List<String>) {
        assignees = list
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, assignees)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spAssignTo.adapter = adapter
    }

    private fun selectAssignee(name: String) {
        var index = assignees.indexOf(name)
        if (index < 0 && name.isNotBlank()) {
            // Persona que ya no está en la lista: se conserva para no perder el dato
            setAssignees(assignees + name)
            index = assignees.lastIndex
        }
        spAssignTo.setSelection(index.coerceAtLeast(0))
    }

    private fun setStatusOptions(options: List<TaskStatus>, selected: TaskStatus) {
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, options)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spStatus.adapter = adapter
        spStatus.setSelection(options.indexOf(selected).coerceAtLeast(0))
    }

    private fun updateCancellationVisibility() {
        val visibility = if (spStatus.selectedItem == TaskStatus.CANCELLED) View.VISIBLE else View.GONE
        lblCancellationReason.visibility = visibility
        txtCancellationReason.visibility = visibility
    }

    private fun applyEditableState(editable: Boolean) {
        txtTitle.isEnabled = editable
        txtDescription.isEnabled = editable
        txtObservation.isEnabled = editable
        txtCancellationReason.isEnabled = editable
        spPriority.isEnabled = editable
        spAssignTo.isEnabled = editable
        btnDueDate.isEnabled = editable
        // El estado solo se cambia en tareas existentes y editables
        spStatus.isEnabled = editable && currentTask != null
        // La tarea padre solo se elige al crear la tarea
        spParentTask.isEnabled = editable && currentTask == null
    }

    private fun observeEligibleParents() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                taskViewModel.eligibleParentTasks.collect { parents ->
                    availableParents = parents
                    rebuildParentSpinner()
                }
            }
        }
    }

    private fun selectedParentId(): String? {
        val position = spParentTask.selectedItemPosition
        return if (position <= 0) null else parentOptions.getOrNull(position - 1)?.id
    }

    private suspend fun rebuildParentSpinner() {
        val self = currentTask
        // Se conserva la selección actual cuando la tarea es nueva
        val wantedParentId = if (self != null) self.parentId else selectedParentId()

        val options = availableParents.filter { it.id != self?.id }.toMutableList()
        if (wantedParentId != null && options.none { it.id == wantedParentId }) {
            // El padre ya pudo pasar a completed/cancelled: se muestra igual
            taskViewModel.getTaskById(wantedParentId)?.let { options.add(it) }
        }
        parentOptions = options

        val labels = mutableListOf(getString(R.string.TextNoParent))
        labels.addAll(options.map { "#${it.id} - ${it.title}" })
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, labels)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spParentTask.adapter = adapter

        val index = if (wantedParentId == null) 0
        else options.indexOfFirst { it.id == wantedParentId } + 1
        spParentTask.setSelection(index.coerceAtLeast(0))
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
                    showTask(task)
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

    private suspend fun showTask(task: Task) {
        currentTask = task
        isEditMode = true
        txtId.setText(task.id)
        txtId.isEnabled = false
        txtId.isFocusable = false
        txtTitle.setText(task.title)
        txtDescription.setText(task.description)
        spPriority.setSelection(task.priority.ordinal)
        selectAssignee(task.assignedTo)
        txtObservation.setText(task.notes)
        txtCancellationReason.setText(task.cancellationReason ?: "")

        // Estado visible para modificación desde Task List
        lblStatus.visibility = View.VISIBLE
        spStatus.visibility = View.VISIBLE

        val editable = TaskRules.isEditable(task.status)
        val options = if (editable) TaskRules.allowedTransitions(task.status) else listOf(task.status)
        setStatusOptions(options, task.status)
        updateCancellationVisibility()

        tvDueDate.text = getDateFormatString(
            task.dueDate.dayOfMonth,
            task.dueDate.monthValue,
            task.dueDate.year
        )
        dueDay = task.dueDate.dayOfMonth
        dueMonth = task.dueDate.monthValue
        dueYear = task.dueDate.year

        tvStatusChangeDate.text = task.statusChangeDate?.let {
            getString(R.string.TextLastStatusChange, it.format(dateTimeFormatter))
        } ?: ""

        applyEditableState(editable)
        rebuildParentSpinner()
        invalidateOptionsMenu()
    }

    private fun getDateFormatString(dayOfMonth: Int, monthValue: Int, yearValue: Int): String {
        return "${if (dayOfMonth < 10) "0" else ""}$dayOfMonth/${if (monthValue < 10) "0" else ""}$monthValue/$yearValue"
    }

    private fun cleanScreen() {
        resetDate()
        currentTask = null
        isEditMode = false
        txtId.isEnabled = false
        txtId.isFocusable = false
        txtId.setText("")
        txtTitle.setText("")
        txtDescription.setText("")
        spPriority.setSelection(0)
        spAssignTo.setSelection(0)
        txtObservation.setText("")
        txtCancellationReason.setText("")
        tvDueDate.text = ""
        tvStatusChangeDate.text = ""

        // Estado oculto en la creación inicial (se insertan siempre en PENDING)
        lblStatus.visibility = View.GONE
        spStatus.visibility = View.GONE
        setStatusOptions(listOf(TaskStatus.PENDING), TaskStatus.PENDING)
        updateCancellationVisibility()
        applyEditableState(true)
        invalidateOptionsMenu()
        lifecycleScope.launch {
            // Id incremental: se muestra el siguiente id que se va a asignar
            txtId.setText(taskViewModel.getNextId())
            rebuildParentSpinner()
        }
    }

    private fun isValidationData(): Boolean {
        val baseValid = txtTitle.text.toString().trim().isNotBlank()
                && txtDescription.text.toString().trim().isNotBlank()
                && spPriority.selectedItem != null
                && tvDueDate.text.toString().trim().isNotBlank()
                && txtObservation.text.toString().trim().isNotBlank()
                && spAssignTo.selectedItem != null
        return if (isEditMode) {
            baseValid && spStatus.selectedItem != null
        } else {
            baseValid
        }
    }

    private fun errorMessage(error: TaskRuleError): String = getString(
        when (error) {
            TaskRuleError.TASK_LOCKED -> R.string.TextErrorTaskLocked
            TaskRuleError.NEW_TASK_MUST_BE_PENDING -> R.string.TextErrorNewMustBePending
            TaskRuleError.INVALID_TRANSITION -> R.string.TextErrorInvalidTransition
            TaskRuleError.CANCELLATION_REASON_REQUIRED -> R.string.TextErrorCancellationReason
            TaskRuleError.DUE_DATE_PASSED -> R.string.TextErrorDueDatePassed
        }
    )

    private fun saveTask() {
        if (!isValidationData()) {
            Toast.makeText(
                this@TaskActivity,
                "Datos incompletos",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        lifecycleScope.launch {
            try {
                // Se relee la tarea de la base de datos para validar contra el estado real
                val original = if (isEditMode) {
                    taskViewModel.getTaskById(txtId.text.toString().trim())
                } else null
                if (isEditMode && original == null) {
                    Toast.makeText(
                        this@TaskActivity,
                        getString(R.string.TextDataNoFound),
                        Toast.LENGTH_LONG
                    ).show()
                    return@launch
                }

                val dueDate = util.parseStringToDateModern(tvDueDate.text.toString(), "dd/MM/yyyy")
                if (dueDate == null) {
                    Toast.makeText(this@TaskActivity, "Datos incompletos", Toast.LENGTH_LONG).show()
                    return@launch
                }

                val selectedPriority = spPriority.selectedItem as TaskPriority
                val reason = txtCancellationReason.text.toString().trim()

                // Si se está editando desde Task List, se valida la regla de estado
                val selectedStatus = if (original != null) {
                    val status = spStatus.selectedItem as TaskStatus
                    val error = TaskRules.validate(original, status, dueDate, reason, LocalDate.now())
                    if (error != null) {
                        Toast.makeText(this@TaskActivity, errorMessage(error), Toast.LENGTH_LONG).show()
                        return@launch
                    }
                    status
                } else {
                    TaskStatus.PENDING
                }

                val progressDialog = util.showProgressDialog(this@TaskActivity, getString(R.string.TextSaving))
                try {
                    val now = LocalDateTime.now()
                    val title = txtTitle.text.toString().trim()
                    val description = txtDescription.text.toString().trim()
                    val assignedTo = spAssignTo.selectedItem.toString()
                    val notes = txtObservation.text.toString().trim()

                    val task = if (original == null) {
                        val newId = txtId.text.toString().trim().ifBlank { taskViewModel.getNextId() }
                        Task(
                            id = newId,
                            title = title,
                            description = description,
                            dueDate = dueDate,
                            creationDate = LocalDate.now(),
                            status = TaskStatus.PENDING,
                            assignedTo = assignedTo,
                            priority = selectedPriority,
                            notes = notes,
                            parentId = selectedParentId(),
                            cancellationReason = null,
                            statusChangeDate = now
                        )
                    } else {
                        original.copy(
                            title = title,
                            description = description,
                            dueDate = dueDate,
                            status = selectedStatus,
                            assignedTo = assignedTo,
                            priority = selectedPriority,
                            notes = notes,
                            cancellationReason = if (selectedStatus == TaskStatus.CANCELLED) reason else null,
                            statusChangeDate = if (selectedStatus != original.status) now
                            else original.statusChangeDate
                        )
                    }

                    val onCompleteCallback = {
                        progressDialog.dismiss()
                        cleanScreen()
                        Toast.makeText(
                            this@TaskActivity,
                            getString(R.string.TextSaveSuccess),
                            Toast.LENGTH_LONG
                        ).show()
                    }

                    if (original == null) {
                        taskViewModel.saveTask(task, onCompleteCallback)
                    } else {
                        taskViewModel.updateTask(task, onCompleteCallback)
                    }
                } catch (e: Exception) {
                    progressDialog.dismiss()
                    throw e
                }
            } catch (e: Exception) {
                Toast.makeText(
                    this@TaskActivity,
                    e.message.toString(),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun deleteTask() {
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
}
