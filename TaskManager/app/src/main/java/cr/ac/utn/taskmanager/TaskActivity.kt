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
    private lateinit var spStatus: Spinner
    private lateinit var spPriority: Spinner
    private lateinit var spAssignTo: Spinner
    private lateinit var spParentTask: Spinner
    private lateinit var txtObservation: EditText
    private lateinit var tvDueDate: TextView
    private lateinit var btnDueDate: ImageButton
    private lateinit var lblCancellationReason: TextView
    private lateinit var txtCancellationReason: EditText
    private lateinit var tvStatusChangeDate: TextView
    private var dueDay: Int = 0
    private var dueMonth: Int = 0
    private var dueYear: Int = 0
    private var isEditMode: Boolean = false
    private var loadedTaskStatus: TaskStatus? = null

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
        txtTitle = findViewById(R.id.txtTitle_Task)
        txtDescription = findViewById(R.id.txtDescription_Task)
        spStatus = findViewById(R.id.spStatus_Task)
        spPriority = findViewById(R.id.spPriority_Task)
        txtObservation = findViewById(R.id.txtObservation_Task)
        spAssignTo = findViewById(R.id.spAssignTo_Task)
        spParentTask = findViewById(R.id.spParentTask_Task)
        tvDueDate = findViewById(R.id.tvDueDate_Task)
        lblCancellationReason = findViewById(R.id.lblCancellationReason_Task)
        txtCancellationReason = findViewById(R.id.txtCancellationReason_Task)
        tvStatusChangeDate = findViewById(R.id.tvStatusChangeDate_Task)

        lblCancellationReason.visibility = View.GONE
        txtCancellationReason.visibility = View.GONE
        tvStatusChangeDate.visibility = View.GONE

        spStatus.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val selectedStatus = spStatus.selectedItem as? TaskStatus
                if (selectedStatus == TaskStatus.CANCELLED) {
                    lblCancellationReason.visibility = View.VISIBLE
                    txtCancellationReason.visibility = View.VISIBLE
                } else {
                    lblCancellationReason.visibility = View.GONE
                    txtCancellationReason.visibility = View.GONE
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        setupSpinners()
        observeEligibleParents()

        val btnSearch = findViewById<ImageButton>(R.id.btnSearch_Task)
        btnDueDate = findViewById(R.id.btnDueDate_Task)

        resetDate()
        spStatus.setSelection(TaskStatus.PENDING.ordinal)
        spStatus.isEnabled = false
        val taskId = intent.getStringExtra(EXTRA_MESSAGE_ID)
        if (!taskId.isNullOrBlank()) {
            txtId.setText(taskId)
            searchTask(taskId)
        } else {
            loadNextIncrementalId()
        }

        btnSearch.setOnClickListener {
            searchTask(txtId.text.trim().toString())
        }

        btnDueDate.setOnClickListener {
            showDatePickerDialog()
        }
    }

    private fun loadNextIncrementalId() {
        lifecycleScope.launch {
            val nextId = taskViewModel.getNextTaskId()
            if (!isEditMode) {
                txtId.setText(nextId)
            }
        }
    }

    private fun setFormEditable(editable: Boolean) {
        txtTitle.isEnabled = editable
        txtDescription.isEnabled = editable
        spStatus.isEnabled = editable
        spPriority.isEnabled = editable
        spAssignTo.isEnabled = editable
        spParentTask.isEnabled = editable
        txtObservation.isEnabled = editable
        btnDueDate.isEnabled = editable
        txtCancellationReason.isEnabled = editable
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
        val isFinalStatus = loadedTaskStatus == TaskStatus.COMPLETED || loadedTaskStatus == TaskStatus.CANCELLED
        menu?.findItem(R.id.mnuSave)?.isVisible = !isFinalStatus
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

    private var peopleList: List<String> = emptyList()

    private fun updateStatusSpinner(currentStatus: TaskStatus?) {
        val allowedStatuses = when (currentStatus) {
            TaskStatus.PENDING -> listOf(TaskStatus.PENDING, TaskStatus.IN_PROGRESS, TaskStatus.CANCELLED)
            TaskStatus.IN_PROGRESS -> listOf(TaskStatus.IN_PROGRESS, TaskStatus.COMPLETED, TaskStatus.CANCELLED)
            TaskStatus.COMPLETED -> listOf(TaskStatus.COMPLETED)
            TaskStatus.CANCELLED -> listOf(TaskStatus.CANCELLED)
            null -> listOf(TaskStatus.PENDING)
        }
        val statusAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            allowedStatuses
        )
        statusAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spStatus.adapter = statusAdapter

        if (currentStatus != null) {
            val pos = allowedStatuses.indexOf(currentStatus)
            spStatus.setSelection(if (pos >= 0) pos else 0)
        } else {
            spStatus.setSelection(0)
        }
    }

    private fun setupSpinners() {
        updateStatusSpinner(null)

        val priorityAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            TaskPriority.entries.toTypedArray()
        )
        priorityAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spPriority.adapter = priorityAdapter

        peopleList = util.loadPeopleFromAssets(this)
        val assignAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            peopleList
        )
        assignAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spAssignTo.adapter = assignAdapter
    }

    private var eligibleParentsList: List<Task> = emptyList()
    private var currentParentId: String? = null

    private fun observeEligibleParents() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                taskViewModel.eligibleParentTasks.collect { parents ->
                    val currentId = txtId.text.toString().trim()
                    eligibleParentsList = parents.filter { it.id != currentId }

                    val parentOptions = mutableListOf("Ninguna (Tarea Principal)")
                    parentOptions.addAll(eligibleParentsList.map { "${it.id} - ${it.title}" })

                    val parentAdapter = ArrayAdapter(
                        this@TaskActivity,
                        android.R.layout.simple_spinner_item,
                        parentOptions
                    )
                    parentAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                    spParentTask.adapter = parentAdapter

                    updateParentSpinnerSelection()
                }
            }
        }
    }

    private fun updateParentSpinnerSelection() {
        if (currentParentId != null) {
            val index = eligibleParentsList.indexOfFirst { it.id == currentParentId }
            if (index >= 0) {
                spParentTask.setSelection(index + 1)
            } else {
                spParentTask.setSelection(0)
            }
        } else {
            spParentTask.setSelection(0)
        }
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
                    txtId.isEnabled = false
                    loadedTaskStatus = task.status
                    val isFinalStatus = task.status == TaskStatus.COMPLETED || task.status == TaskStatus.CANCELLED

                    txtTitle.setText(task.title)
                    txtDescription.setText(task.description)
                    updateStatusSpinner(task.status)
                    spStatus.isEnabled = !isFinalStatus
                    spPriority.setSelection(task.priority.ordinal)

                    val assignPos = peopleList.indexOf(task.assignedTo)
                    if (assignPos >= 0) {
                        spAssignTo.setSelection(assignPos)
                    }

                    currentParentId = task.parentId
                    updateParentSpinnerSelection()

                    txtObservation.setText(task.notes)
                    if (task.cancellationReason != null) {
                        txtCancellationReason.setText(task.cancellationReason)
                    } else {
                        txtCancellationReason.setText("")
                    }

                    if (task.status == TaskStatus.CANCELLED) {
                        lblCancellationReason.visibility = View.VISIBLE
                        txtCancellationReason.visibility = View.VISIBLE
                    } else {
                        lblCancellationReason.visibility = View.GONE
                        txtCancellationReason.visibility = View.GONE
                    }

                    if (task.statusChangeDate != null) {
                        val formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")
                        tvStatusChangeDate.text = "Fecha de cambio de estado: ${task.statusChangeDate.format(formatter)}"
                        tvStatusChangeDate.visibility = View.VISIBLE
                    } else {
                        tvStatusChangeDate.text = ""
                        tvStatusChangeDate.visibility = View.GONE
                    }

                    val dueDateStr = getDateFormatString(
                        task.dueDate.dayOfMonth,
                        task.dueDate.monthValue,
                        task.dueDate.year
                    )
                    tvDueDate.text = dueDateStr
                    dueDay = task.dueDate.dayOfMonth
                    dueMonth = task.dueDate.monthValue
                    dueYear = task.dueDate.year

                    if (isFinalStatus) {
                        setFormEditable(false)
                        Toast.makeText(
                            this@TaskActivity,
                            "Esta tarea está finalizada y no se puede modificar",
                            Toast.LENGTH_LONG
                        ).show()
                    } else {
                        setFormEditable(true)
                    }

                    invalidateOptionsMenu()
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
        loadedTaskStatus = null
        txtId.isEnabled = true
        txtTitle.setText("")
        txtDescription.setText("")
        txtCancellationReason.setText("")
        lblCancellationReason.visibility = View.GONE
        txtCancellationReason.visibility = View.GONE
        tvStatusChangeDate.text = ""
        tvStatusChangeDate.visibility = View.GONE
        setFormEditable(true)
        updateStatusSpinner(null)
        spStatus.isEnabled = false
        spPriority.setSelection(0)
        spAssignTo.setSelection(0)
        currentParentId = null
        spParentTask.setSelection(0)
        txtObservation.setText("")
        tvDueDate.text = ""
        loadNextIncrementalId()
        invalidateOptionsMenu()
    }

    private fun isValidationData(): Boolean {
        return (isEditMode || txtId.text.toString().trim().isNotBlank())
                && txtTitle.text.toString().trim().isNotBlank()
                && txtDescription.text.toString().trim().isNotBlank()
                && spStatus.selectedItem != null
                && spPriority.selectedItem != null
                && tvDueDate.text.toString().trim().isNotBlank()
                && txtObservation.text.toString().trim().isNotBlank()
                && spAssignTo.selectedItem != null
                && spAssignTo.selectedItem.toString().isNotBlank()
    }

    private fun saveTask() {
        if (!isValidationData()) {
            Toast.makeText(
                this@TaskActivity,
                "Datos incompletos",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val progressDialog = util.showProgressDialog(this, getString(R.string.TextSaving))
        lifecycleScope.launch {
            try {
                val taskIdToSave = if (!isEditMode) {
                    taskViewModel.getNextTaskId()
                } else {
                    txtId.text.toString().trim()
                }

                val existingTask = if (isEditMode) {
                    taskViewModel.getTaskById(taskIdToSave)
                } else {
                    null
                }

                if (existingTask != null && (existingTask.status == TaskStatus.COMPLETED || existingTask.status == TaskStatus.CANCELLED)) {
                    progressDialog.dismiss()
                    Toast.makeText(
                        this@TaskActivity,
                        "No se puede modificar una tarea completada o cancelada",
                        Toast.LENGTH_LONG
                    ).show()
                    return@launch
                }

                val newStatus = spStatus.selectedItem as TaskStatus
                if (existingTask != null && existingTask.status == TaskStatus.PENDING && newStatus == TaskStatus.COMPLETED) {
                    progressDialog.dismiss()
                    Toast.makeText(
                        this@TaskActivity,
                        "Una tarea pendiente solo se puede mover a En Proceso o Cancelada",
                        Toast.LENGTH_LONG
                    ).show()
                    return@launch
                }
                if (existingTask != null && existingTask.status == TaskStatus.IN_PROGRESS && newStatus == TaskStatus.PENDING) {
                    progressDialog.dismiss()
                    Toast.makeText(
                        this@TaskActivity,
                        "Una tarea en proceso no puede volver a Pendiente",
                        Toast.LENGTH_LONG
                    ).show()
                    return@launch
                }

                val selectedStatus = if (!isEditMode) TaskStatus.PENDING else newStatus

                if (selectedStatus == TaskStatus.CANCELLED && txtCancellationReason.text.toString().trim().isBlank()) {
                    progressDialog.dismiss()
                    Toast.makeText(
                        this@TaskActivity,
                        "Debe indicar la razón de la cancelación",
                        Toast.LENGTH_LONG
                    ).show()
                    return@launch
                }

                val dueDate = util.parseStringToDateModern(
                    tvDueDate.text.toString(),
                    "dd/MM/yyyy"
                )

                if (dueDate != null) {
                    val dueDateLocal = LocalDate.of(dueDate.year, dueDate.month, dueDate.dayOfMonth)
                    if (selectedStatus == TaskStatus.IN_PROGRESS && dueDateLocal.isBefore(LocalDate.now())) {
                        progressDialog.dismiss()
                        Toast.makeText(
                            this@TaskActivity,
                            "No se puede mover a En Proceso si la fecha de vencimiento es menor a la fecha actual",
                            Toast.LENGTH_LONG
                        ).show()
                        return@launch
                    }
                } else {
                    progressDialog.dismiss()
                    Toast.makeText(
                        this@TaskActivity,
                        "Fecha de vencimiento inválida",
                        Toast.LENGTH_LONG
                    ).show()
                    return@launch
                }

                val selectedPriority = spPriority.selectedItem as TaskPriority

                val selectedParentPos = spParentTask.selectedItemPosition
                val selectedParentId = if (selectedParentPos > 0 && selectedParentPos - 1 < eligibleParentsList.size) {
                    eligibleParentsList[selectedParentPos - 1].id
                } else {
                    null
                }

                val cancellationReasonToSave = if (selectedStatus == TaskStatus.CANCELLED) {
                    txtCancellationReason.text.toString().trim()
                } else {
                    null
                }

                val statusChangeDateToSave = if (existingTask != null && existingTask.status != selectedStatus) {
                    LocalDateTime.now()
                } else {
                    existingTask?.statusChangeDate
                }

                val task = Task(
                    id = taskIdToSave,
                    title = txtTitle.text.toString().trim(),
                    description = txtDescription.text.toString().trim(),
                    dueDate = LocalDate.of(
                        dueDate.year,
                        dueDate.month,
                        dueDate.dayOfMonth
                    ),
                    creationDate = existingTask?.creationDate ?: LocalDate.now(),
                    status = selectedStatus,
                    assignedTo = spAssignTo.selectedItem?.toString() ?: "",
                    priority = selectedPriority,
                    notes = txtObservation.text.toString().trim(),
                    parentId = selectedParentId,
                    cancellationReason = cancellationReasonToSave,
                    statusChangeDate = statusChangeDateToSave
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
