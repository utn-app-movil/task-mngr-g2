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
import cr.ac.utn.taskmanager.domain.model.Task
import cr.ac.utn.taskmanager.domain.model.TaskPriority
import cr.ac.utn.taskmanager.domain.model.TaskStatus
import cr.ac.utn.taskmanager.util.EXTRA_MESSAGE_ID
import cr.ac.utn.taskmanager.util.util
import cr.ac.utn.taskmanager.viewmodel.TaskViewModel
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.Calendar
import androidx.lifecycle.lifecycleScope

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
    private lateinit var lblCancellationReason: TextView
    private lateinit var txtCancellationReason: EditText
    private lateinit var tvStatusChangeDate: TextView

    private var dueDay: Int = 0
    private var dueMonth: Int = 0
    private var dueYear: Int = 0
    private var isEditMode: Boolean = false
    private var currentTaskId: Int = 0
    private var originalStatus: TaskStatus = TaskStatus.PENDING
    private var statusChangedAt: LocalDateTime? = null
    private var eligibleParentList: List<Task> = emptyList()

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

        setupSpinners()
        setupStatusChangeListener()
        observeEligibleParents()
        resetDate()

        val taskId = intent.getIntExtra(EXTRA_MESSAGE_ID, -1)
        if (taskId != -1) {
            txtId.setText(taskId.toString())
            searchTask(taskId)
        }

        val btnSearch = findViewById<ImageButton>(R.id.btnSearch_Task)
        btnSearch.setOnClickListener {
            val idText = txtId.text.toString().trim()
            if (idText.isNotBlank()) {
                searchTask(idText.toInt())
            }
        }

        val btnDueDate = findViewById<ImageButton>(R.id.btnDueDate_Task)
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
        val isLocked = isEditMode && (originalStatus == TaskStatus.COMPLETED || originalStatus == TaskStatus.CANCELLED)
        if (isLocked) {
            menu?.findItem(R.id.mnuSave)?.isEnabled = false
            menu?.findItem(R.id.mnuSave)?.title = "🔒 Guardar"
        }
        return super.onPrepareOptionsMenu(menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.mnuSave -> {
                if (isEditMode) {
                    util.showDialogCondition(this, getString(R.string.TextSaveQuestion)) { saveTask() }
                } else {
                    saveTask()
                }
                true
            }
            R.id.mnuDelete -> {
                util.showDialogCondition(this, getString(R.string.TextDeleteQuestion)) { deleteTask() }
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
        val people = util.loadPeopleFromAssets(this)
        val peopleAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, people)
        peopleAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spAssignTo.adapter = peopleAdapter

        val priorityAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            TaskPriority.entries.toTypedArray()
        )
        priorityAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spPriority.adapter = priorityAdapter

        setupStatusSpinner(TaskStatus.PENDING)
    }

    private fun setupStatusSpinner(currentStatus: TaskStatus) {
        val allowedStatuses = when (currentStatus) {
            TaskStatus.PENDING     -> listOf(TaskStatus.PENDING, TaskStatus.IN_PROGRESS, TaskStatus.CANCELLED)
            TaskStatus.IN_PROGRESS -> listOf(TaskStatus.IN_PROGRESS, TaskStatus.COMPLETED, TaskStatus.CANCELLED)
            TaskStatus.COMPLETED   -> listOf(TaskStatus.COMPLETED)
            TaskStatus.CANCELLED   -> listOf(TaskStatus.CANCELLED)
        }
        val statusAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, allowedStatuses)
        statusAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spStatus.adapter = statusAdapter
        spStatus.setSelection(allowedStatuses.indexOf(currentStatus).coerceAtLeast(0))
    }

    private fun setupStatusChangeListener() {
        spStatus.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val selected = spStatus.selectedItem as? TaskStatus ?: return
                if (selected == TaskStatus.CANCELLED) {
                    lblCancellationReason.visibility = View.VISIBLE
                    txtCancellationReason.visibility = View.VISIBLE
                } else {
                    lblCancellationReason.visibility = View.GONE
                    txtCancellationReason.visibility = View.GONE
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun observeEligibleParents(excludeId: Int = -1) {
        lifecycleScope.launch {
            val parents = taskViewModel.getEligibleParentTasksOnce(excludeId)
            eligibleParentList = parents

            val options = mutableListOf("Ninguna (Tarea Principal)")
            for (task in parents) {
                options.add("#${task.id} - ${task.title}")
            }

            val adapter = ArrayAdapter(this@TaskActivity, android.R.layout.simple_spinner_item, options)
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            spParentTask.adapter = adapter
        }
    }

    private fun selectParentInSpinner(parentTaskId: Int?) {
        if (parentTaskId == null) {
            spParentTask.setSelection(0)
            return
        }
        for (i in eligibleParentList.indices) {
            if (eligibleParentList[i].id == parentTaskId) {
                spParentTask.setSelection(i + 1)
                return
            }
        }
        spParentTask.setSelection(0)
    }

    private fun searchTask(id: Int) {
        val progressDialog = util.showProgressDialog(this, getString(R.string.TextLoading))
        lifecycleScope.launch {
            try {
                val task = taskViewModel.getTaskById(id)
                if (task != null) {
                    isEditMode = true
                    originalStatus = task.status
                    statusChangedAt = task.statusChangedAt
                    currentTaskId = task.id

                    txtId.setText(task.id.toString())
                    txtTitle.setText(task.title)
                    txtDescription.setText(task.description)
                    txtObservation.setText(task.notes)

                    dueDay = task.dueDate.dayOfMonth
                    dueMonth = task.dueDate.monthValue
                    dueYear = task.dueDate.year
                    tvDueDate.text = getDateFormatString(dueDay, dueMonth, dueYear)

                    if (task.statusChangedAt != null) {
                        val formatter = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")
                        tvStatusChangeDate.text = "Último cambio de estado: ${task.statusChangedAt.format(formatter)}"
                    }

                    setupStatusSpinner(task.status)

                    if (task.status == TaskStatus.CANCELLED) {
                        lblCancellationReason.visibility = View.VISIBLE
                        txtCancellationReason.visibility = View.VISIBLE
                        txtCancellationReason.setText(task.cancellationReason ?: "")
                    }

                    spPriority.setSelection(task.priority.ordinal)

                    val people = util.loadPeopleFromAssets(this@TaskActivity)
                    val personIndex = people.indexOf(task.assignedTo)
                    if (personIndex >= 0) spAssignTo.setSelection(personIndex)

                    val isLocked = task.status == TaskStatus.COMPLETED || task.status == TaskStatus.CANCELLED
                    setFormEnabled(!isLocked)

                    observeEligibleParents(excludeId = task.id)
                    spParentTask.post {
                        selectParentInSpinner(task.parentTaskId)
                    }

                    invalidateOptionsMenu()
                } else {
                    Toast.makeText(this@TaskActivity, getString(R.string.TextDataNoFound), Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@TaskActivity, e.message.toString(), Toast.LENGTH_LONG).show()
            } finally {
                progressDialog.dismiss()
            }
        }
    }

    private fun setFormEnabled(enabled: Boolean) {
        val fields = listOf(txtTitle, txtDescription, txtObservation, txtCancellationReason)
        val spinners = listOf(spStatus, spPriority, spAssignTo, spParentTask)

        for (field in fields) field.isEnabled = enabled
        for (spinner in spinners) spinner.isEnabled = enabled

        tvDueDate.isEnabled = enabled
        findViewById<ImageButton>(R.id.btnDueDate_Task).isEnabled = enabled
    }

    private fun saveTask() {
        if (!isValidationData()) {
            Toast.makeText(this, "Datos incompletos", Toast.LENGTH_LONG).show()
            return
        }

        val selectedStatus = spStatus.selectedItem as TaskStatus

        if (selectedStatus == TaskStatus.CANCELLED && txtCancellationReason.text.toString().trim().isBlank()) {
            Toast.makeText(this, "Debe indicar la razón de la cancelación.", Toast.LENGTH_LONG).show()
            return
        }

        val dueDate = util.parseStringToDateModern(tvDueDate.text.toString(), "dd/MM/yyyy")
        if (selectedStatus == TaskStatus.IN_PROGRESS && dueDate != null && dueDate.isBefore(LocalDate.now())) {
            Toast.makeText(this, "No se puede iniciar: la fecha de vencimiento ya pasó.", Toast.LENGTH_LONG).show()
            return
        }

        val newStatusChangedAt = if (isEditMode && selectedStatus != originalStatus) {
            LocalDateTime.now()
        } else {
            statusChangedAt
        }

        val parentTaskId: Int? = if (spParentTask.selectedItemPosition == 0) {
            null
        } else {
            eligibleParentList.getOrNull(spParentTask.selectedItemPosition - 1)?.id
        }

        val progressDialog = util.showProgressDialog(this, getString(R.string.TextSaving))
        lifecycleScope.launch {
            try {
                val task = Task(
                    id = currentTaskId,
                    title = txtTitle.text.toString().trim(),
                    description = txtDescription.text.toString().trim(),
                    dueDate = LocalDate.of(dueDate?.year!!, dueDate.month!!, dueDate.dayOfMonth),
                    creationDate = LocalDate.now(),
                    status = if (!isEditMode) TaskStatus.PENDING else selectedStatus,
                    assignedTo = spAssignTo.selectedItem?.toString() ?: "",
                    priority = spPriority.selectedItem as TaskPriority,
                    notes = txtObservation.text.toString().trim(),
                    parentTaskId = parentTaskId,
                    cancellationReason = if (selectedStatus == TaskStatus.CANCELLED)
                        txtCancellationReason.text.toString().trim() else null,
                    statusChangedAt = newStatusChangedAt
                )

                if (!isEditMode) {
                    taskViewModel.saveTask(task) { newId ->
                        progressDialog.dismiss()
                        cleanScreen()
                        Toast.makeText(this@TaskActivity, "Tarea guardada con ID: $newId", Toast.LENGTH_LONG).show()
                    }
                } else {
                    taskViewModel.updateTask(task) {
                        progressDialog.dismiss()
                        cleanScreen()
                        Toast.makeText(this@TaskActivity, getString(R.string.TextSaveSuccess), Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                progressDialog.dismiss()
                Toast.makeText(this@TaskActivity, e.message.toString(), Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun deleteTask() {
        if (currentTaskId == 0) return
        val progressDialog = util.showProgressDialog(this, getString(R.string.TextDeleting))
        taskViewModel.removeTask(currentTaskId) {
            progressDialog.dismiss()
            cleanScreen()
            Toast.makeText(this@TaskActivity, getString(R.string.TextDeleteSuccess), Toast.LENGTH_LONG).show()
        }
    }

    private fun isValidationData(): Boolean {
        return txtTitle.text.toString().trim().isNotBlank()
                && txtDescription.text.toString().trim().isNotBlank()
                && spStatus.selectedItem != null
                && spPriority.selectedItem != null
                && tvDueDate.text.toString().trim().isNotBlank()
                && txtObservation.text.toString().trim().isNotBlank()
                && spAssignTo.selectedItem != null
    }

    private fun cleanScreen() {
        resetDate()
        isEditMode = false
        currentTaskId = 0
        originalStatus = TaskStatus.PENDING
        statusChangedAt = null
        txtId.setText("")
        txtTitle.setText("")
        txtDescription.setText("")
        txtObservation.setText("")
        txtCancellationReason.setText("")
        tvDueDate.text = ""
        tvStatusChangeDate.text = ""
        setupStatusSpinner(TaskStatus.PENDING)
        spPriority.setSelection(0)
        spAssignTo.setSelection(0)
        lblCancellationReason.visibility = View.GONE
        txtCancellationReason.visibility = View.GONE
        setFormEnabled(true)
        observeEligibleParents()
        invalidateOptionsMenu()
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

    private fun getDateFormatString(dayOfMonth: Int, monthValue: Int, yearValue: Int): String {
        return "${if (dayOfMonth < 10) "0" else ""}$dayOfMonth/${if (monthValue < 10) "0" else ""}$monthValue/$yearValue"
    }
}