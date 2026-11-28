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
    private lateinit var lblCancellationReason: TextView
    private lateinit var txtCancellationReason: EditText
    private lateinit var txtObservation: EditText
    private lateinit var tvDueDate: TextView
    private lateinit var tvStatusChangeDate: TextView
    private lateinit var btnDueDate: ImageButton
    private lateinit var btnSearch: ImageButton

    private var dueDay: Int = 0
    private var dueMonth: Int = 0
    private var dueYear: Int = 0
    private var isEditMode: Boolean = false
    private var isReadOnlyMode: Boolean = false
    private var originalTask: Task? = null

    private var eligibleParentsList: List<Task> = emptyList()
    private var peopleList: List<String> = emptyList()
    private var availableStatuses: List<TaskStatus> = listOf(TaskStatus.PENDING)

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
        spAssignTo = findViewById(R.id.spAssignTo_Task)
        spParentTask = findViewById(R.id.spParentTask_Task)
        lblCancellationReason = findViewById(R.id.lblCancellationReason_Task)
        txtCancellationReason = findViewById(R.id.txtCancellationReason_Task)
        txtObservation = findViewById(R.id.txtObservation_Task)
        tvDueDate = findViewById(R.id.tvDueDate_Task)
        tvStatusChangeDate = findViewById(R.id.tvStatusChangeDate_Task)
        btnSearch = findViewById(R.id.btnSearch_Task)
        btnDueDate = findViewById(R.id.btnDueDate_Task)

        setupSpinners()
        observeEligibleParents()

        resetDate()

        val taskId = intent.getStringExtra(EXTRA_MESSAGE_ID)
        if (!taskId.isNullOrBlank()) {
            txtId.setText(taskId)
            searchTask(taskId)
        } else {
            prepareNewTaskMode()
        }

        btnSearch.setOnClickListener {
            searchTask(txtId.text.trim().toString())
        }

        btnDueDate.setOnClickListener {
            if (!isReadOnlyMode) {
                showDatePickerDialog()
            }
        }

        spStatus.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (position >= 0 && position < availableStatuses.size) {
                    val selectedStatus = availableStatuses[position]
                    if (selectedStatus == TaskStatus.CANCELLED) {
                        lblCancellationReason.visibility = View.VISIBLE
                        txtCancellationReason.visibility = View.VISIBLE
                    } else {
                        lblCancellationReason.visibility = View.GONE
                        txtCancellationReason.visibility = View.GONE
                    }
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun prepareNewTaskMode() {
        isEditMode = false
        isReadOnlyMode = false
        originalTask = null
        txtId.isEnabled = false

        lifecycleScope.launch {
            val nextId = taskViewModel.getNextTaskId()
            txtId.setText(nextId)
        }

        availableStatuses = listOf(TaskStatus.PENDING)
        updateStatusSpinnerAdapter()
        spStatus.setSelection(0)
        spStatus.isEnabled = false

        lblCancellationReason.visibility = View.GONE
        txtCancellationReason.visibility = View.GONE
        tvStatusChangeDate.text = ""
        setFieldsEnabled(true)
        txtId.isEnabled = false
        invalidateOptionsMenu()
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
        menu?.findItem(R.id.mnuSave)?.isVisible = !isReadOnlyMode
        menu?.findItem(R.id.mnuDelete)?.isVisible = isEditMode && !isReadOnlyMode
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
        updateStatusSpinnerAdapter()

        val priorityAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            TaskPriority.entries.toTypedArray()
        )
        priorityAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spPriority.adapter = priorityAdapter

        peopleList = util.loadPeopleFromAssets(this, "people.json")
        val assignAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            peopleList
        )
        assignAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spAssignTo.adapter = assignAdapter
    }

    private fun updateStatusSpinnerAdapter() {
        val statusAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            availableStatuses
        )
        statusAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spStatus.adapter = statusAdapter
    }

    private fun observeEligibleParents() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                taskViewModel.eligibleParentTasks.collect { parents ->
                    eligibleParentsList = if (isEditMode && originalTask != null) {
                        parents.filter { it.id != originalTask!!.id }
                    } else {
                        parents
                    }

                    val parentOptions = mutableListOf(getString(R.string.TextNoParentTask))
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
        if (originalTask?.parentId != null) {
            val index = eligibleParentsList.indexOfFirst { it.id == originalTask!!.parentId }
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
                    originalTask = task
                    isEditMode = true
                    txtId.isEnabled = false
                    txtTitle.setText(task.title)
                    txtDescription.setText(task.description)

                    spPriority.setSelection(task.priority.ordinal)

                    val personIndex = peopleList.indexOf(task.assignedTo)
                    if (personIndex >= 0) {
                        spAssignTo.setSelection(personIndex)
                    }

                    txtObservation.setText(task.notes)
                    txtCancellationReason.setText(task.cancellationReason ?: "")

                    val dueDateStr = getDateFormatString(
                        task.dueDate.dayOfMonth,
                        task.dueDate.monthValue,
                        task.dueDate.year
                    )
                    tvDueDate.text = dueDateStr
                    dueDay = task.dueDate.dayOfMonth
                    dueMonth = task.dueDate.monthValue
                    dueYear = task.dueDate.year

                    if (task.statusChangeDateTime != null) {
                        val formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")
                        tvStatusChangeDate.text = getString(
                            R.string.TextStatusChangeDate,
                            task.statusChangeDateTime.format(formatter)
                        )
                    } else {
                        tvStatusChangeDate.text = ""
                    }

                    updateParentSpinnerSelection()

                    if (task.status == TaskStatus.COMPLETED || task.status == TaskStatus.CANCELLED) {
                        availableStatuses = listOf(task.status)
                        updateStatusSpinnerAdapter()
                        spStatus.setSelection(0)
                        spStatus.isEnabled = false

                        isReadOnlyMode = true
                        setFieldsEnabled(false)
                        Toast.makeText(
                            this@TaskActivity,
                            getString(R.string.TextTaskReadOnly, task.status.name),
                            Toast.LENGTH_LONG
                        ).show()
                    } else {
                        availableStatuses = listOf(TaskStatus.IN_PROGRESS, TaskStatus.COMPLETED, TaskStatus.CANCELLED)
                        updateStatusSpinnerAdapter()
                        val statusIndex = availableStatuses.indexOf(task.status)
                        if (statusIndex >= 0) {
                            spStatus.setSelection(statusIndex)
                        } else {
                            spStatus.setSelection(0)
                        }

                        isReadOnlyMode = false
                        setFieldsEnabled(true)
                        spStatus.isEnabled = true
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

    private fun setFieldsEnabled(enabled: Boolean) {
        txtTitle.isEnabled = enabled
        txtDescription.isEnabled = enabled
        spStatus.isEnabled = enabled
        spPriority.isEnabled = enabled
        spAssignTo.isEnabled = enabled
        spParentTask.isEnabled = enabled
        txtObservation.isEnabled = enabled
        txtCancellationReason.isEnabled = enabled
        btnDueDate.isEnabled = enabled
    }

    private fun getDateFormatString(dayOfMonth: Int, monthValue: Int, yearValue: Int): String {
        return "${if (dayOfMonth < 10) "0" else ""}$dayOfMonth/${if (monthValue < 10) "0" else ""}$monthValue/$yearValue"
    }

    private fun cleanScreen() {
        resetDate()
        prepareNewTaskMode()
        txtTitle.setText("")
        txtDescription.setText("")
        spPriority.setSelection(0)
        spAssignTo.setSelection(0)
        spParentTask.setSelection(0)
        txtObservation.setText("")
        txtCancellationReason.setText("")
        tvDueDate.text = ""
        tvStatusChangeDate.text = ""
    }

    private fun isValidationData(): Boolean {
        return txtId.text.toString().trim().isNotBlank()
                && txtTitle.text.toString().trim().isNotBlank()
                && txtDescription.text.toString().trim().isNotBlank()
                && spStatus.selectedItem != null
                && spPriority.selectedItem != null
                && tvDueDate.text.toString().trim().isNotBlank()
                && spAssignTo.selectedItem != null
    }

    private fun saveTask() {
        if (isReadOnlyMode) {
            Toast.makeText(
                this,
                getString(R.string.TextCannotModifyCompletedOrCancelled),
                Toast.LENGTH_LONG
            ).show()
            return
        }

        if (!isValidationData()) {
            Toast.makeText(
                this@TaskActivity,
                getString(R.string.TextIncompleteData),
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val selectedStatusPosition = spStatus.selectedItemPosition
        val selectedStatus = availableStatuses[selectedStatusPosition]
        val selectedPriority = spPriority.selectedItem as TaskPriority
        val assignedPerson = spAssignTo.selectedItem.toString()

        val parsedDueDate = util.parseStringToDateModern(
            tvDueDate.text.toString(),
            "dd/MM/yyyy"
        ) ?: LocalDate.of(dueYear, dueMonth, dueDay)

        if (isEditMode && originalTask != null) {
            val oldStatus = originalTask!!.status

            if (oldStatus == TaskStatus.PENDING && selectedStatus == TaskStatus.COMPLETED) {
                Toast.makeText(
                    this,
                    getString(R.string.TextInvalidPendingTransition),
                    Toast.LENGTH_LONG
                ).show()
                return
            }

            if (oldStatus == TaskStatus.IN_PROGRESS && selectedStatus == TaskStatus.PENDING) {
                Toast.makeText(
                    this,
                    getString(R.string.TextInvalidInProgressTransition),
                    Toast.LENGTH_LONG
                ).show()
                return
            }
        }

        if (selectedStatus == TaskStatus.IN_PROGRESS) {
            if (parsedDueDate.isBefore(LocalDate.now())) {
                Toast.makeText(
                    this,
                    getString(R.string.TextDueDateExpiredForInProgress),
                    Toast.LENGTH_LONG
                ).show()
                return
            }
        }

        val cancellationReasonStr = if (selectedStatus == TaskStatus.CANCELLED) {
            val reason = txtCancellationReason.text.toString().trim()
            if (reason.isBlank()) {
                Toast.makeText(
                    this,
                    getString(R.string.TextCancellationReasonRequired),
                    Toast.LENGTH_LONG
                ).show()
                return
            }
            reason
        } else {
            null
        }

        val parentPosition = spParentTask.selectedItemPosition
        val parentIdVal = if (parentPosition > 0 && parentPosition - 1 < eligibleParentsList.size) {
            eligibleParentsList[parentPosition - 1].id
        } else {
            null
        }

        val nowDateTime = LocalDateTime.now()
        val statusChangeDT = if (!isEditMode) {
            nowDateTime
        } else if (originalTask != null && originalTask!!.status != selectedStatus) {
            nowDateTime
        } else {
            originalTask?.statusChangeDateTime ?: nowDateTime
        }

        val progressDialog = util.showProgressDialog(this, getString(R.string.TextSaving))
        lifecycleScope.launch {
            try {
                val taskIdToSave = txtId.text.toString().trim()
                val existingTask = taskViewModel.getTaskById(taskIdToSave)

                if (existingTask != null && !isEditMode) {
                    progressDialog.dismiss()
                    Toast.makeText(
                        this@TaskActivity,
                        getString(R.string.TextDuplicateData),
                        Toast.LENGTH_LONG
                    ).show()
                } else {
                    val task = Task(
                        id = taskIdToSave,
                        title = txtTitle.text.toString().trim(),
                        description = txtDescription.text.toString().trim(),
                        dueDate = parsedDueDate,
                        creationDate = originalTask?.creationDate ?: LocalDate.now(),
                        status = selectedStatus,
                        assignedTo = assignedPerson,
                        priority = selectedPriority,
                        notes = txtObservation.text.toString().trim(),
                        parentId = parentIdVal,
                        cancellationReason = cancellationReasonStr,
                        statusChangeDateTime = statusChangeDT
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
        if (isReadOnlyMode) {
            Toast.makeText(
                this,
                getString(R.string.TextCannotModifyCompletedOrCancelled),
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
}