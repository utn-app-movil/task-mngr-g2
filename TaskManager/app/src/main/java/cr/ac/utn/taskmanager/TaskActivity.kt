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
    private lateinit var txtCancellationReason: EditText
    private lateinit var tvDueDate: TextView
    private lateinit var tvStatusChangeDate: TextView
    private var dueDay: Int = 0
    private var dueMonth: Int = 0
    private var dueYear: Int = 0
    private var isEditMode: Boolean = false
    private var eligibleParentsList: List<Task> = emptyList()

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
        txtCancellationReason = findViewById(R.id.txtCancellationReason_Task)
        tvDueDate = findViewById(R.id.tvDueDate_Task)
        tvStatusChangeDate = findViewById(R.id.tvStatusChangeDate_Task)

        txtCancellationReason.visibility = View.GONE
        findViewById<TextView>(R.id.lblCancellationReason_Task).visibility = View.GONE
        setupSpinners(false)
        observeEligibleParents()

        val peopleList = util.loadPeopleFromAssets(this, "people.json")
        val assignAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, peopleList)
        assignAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spAssignTo.adapter = assignAdapter
        spStatus.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                val selectedStatus = parent.getItemAtPosition(position) as TaskStatus
                val lblCancellation = findViewById<TextView>(R.id.lblCancellationReason_Task)
                if (selectedStatus == TaskStatus.CANCELLED) {
                    txtCancellationReason.visibility = View.VISIBLE
                    lblCancellation.visibility = View.VISIBLE
                } else {
                    txtCancellationReason.visibility = View.GONE
                    lblCancellation.visibility = View.GONE
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>) {}
        }
        val btnSearch = findViewById<ImageButton>(R.id.btnSearch_Task)
        val btnDueDate = findViewById<ImageButton>(R.id.btnDueDate_Task)

        resetDate()
        val taskId = intent.getStringExtra(EXTRA_MESSAGE_ID)
        if (!taskId.isNullOrBlank()) {
            txtId.setText(taskId)
            searchTask(taskId)
        } else {
            lifecycleScope.launch {
                val nextId = taskViewModel.getNextId()
                txtId.setText(nextId)
                txtId.isEnabled = false
            }
            setupSpinners(false)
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
        menuInflater.inflate(R.menu.crud_actions, menu)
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

    private fun setupSpinners(editing: Boolean) {
        val statusList = if (editing) {
            TaskStatus.entries.filter { it != TaskStatus.PENDING }.toTypedArray()
        } else {
            arrayOf(TaskStatus.PENDING)
        }
        val statusAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, statusList)
        statusAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spStatus.adapter = statusAdapter
        spStatus.isEnabled = editing
        spStatus.setSelection(0)

        val priorityAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, TaskPriority.entries.toTypedArray())
        priorityAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spPriority.adapter = priorityAdapter
    }

    private fun observeEligibleParents() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                taskViewModel.eligibleParentTasks.collect { parents ->
                    eligibleParentsList = parents
                    val parentOptions = mutableListOf(getString(R.string.label_no_parent))
                    parentOptions.addAll(parents.map { "${it.id} - ${it.title}" })

                    val parentAdapter = ArrayAdapter(
                        this@TaskActivity,
                        android.R.layout.simple_spinner_item,
                        parentOptions
                    )
                    parentAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                    spParentTask.adapter = parentAdapter
                }
            }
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
                    txtTitle.setText(task.title)
                    txtDescription.setText(task.description)
                    setupSpinners(true)
                    if (task.status != TaskStatus.PENDING) {
                        val editStatusAdapter = spStatus.adapter as? ArrayAdapter<TaskStatus>
                        editStatusAdapter?.let {
                            val pos = it.getPosition(task.status)
                            if (pos >= 0) spStatus.setSelection(pos)
                        }
                    }
                    spPriority.setSelection(task.priority.ordinal)
                    txtObservation.setText(task.notes)
                    txtCancellationReason.setText(task.cancellationReason ?: "")
                    if (task.status == TaskStatus.CANCELLED) {
                        txtCancellationReason.visibility = View.VISIBLE
                        findViewById<TextView>(R.id.lblCancellationReason_Task).visibility = View.VISIBLE
                    } else {
                        txtCancellationReason.visibility = View.GONE
                        findViewById<TextView>(R.id.lblCancellationReason_Task).visibility = View.GONE
                    }
                    if (task.statusChangeDate != null) {
                        tvStatusChangeDate.text = "${getString(R.string.label_last_change)}${task.statusChangeDate}"
                    } else {
                        tvStatusChangeDate.text = ""
                    }
                    val assignAdapter = spAssignTo.adapter as? ArrayAdapter<String>
                    assignAdapter?.let {
                        val pos = it.getPosition(task.assignedTo)
                        if (pos >= 0) spAssignTo.setSelection(pos)
                    }
                    if (!task.parentTaskId.isNullOrBlank()) {
                        val parentIndex = eligibleParentsList.indexOfFirst { it.id == task.parentTaskId }
                        if (parentIndex >= 0) {
                            spParentTask.setSelection(parentIndex + 1)
                        }
                    }
                    val dueDateStr = getDateFormatString(task.dueDate.dayOfMonth, task.dueDate.monthValue, task.dueDate.year)
                    tvDueDate.text = dueDateStr
                    dueDay = task.dueDate.dayOfMonth
                    dueMonth = task.dueDate.monthValue
                    dueYear = task.dueDate.year
                    invalidateOptionsMenu()
                } else {
                    Toast.makeText(this@TaskActivity, getString(R.string.TextDataNoFound), Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                cleanScreen()
                Toast.makeText(this@TaskActivity, e.message.toString(), Toast.LENGTH_LONG).show()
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
        txtId.isEnabled = false
        txtTitle.setText("")
        txtDescription.setText("")
        setupSpinners(false)
        spPriority.setSelection(0)
        spAssignTo.setSelection(0)
        spParentTask.setSelection(0)
        txtObservation.setText("")
        txtCancellationReason.setText("")
        txtCancellationReason.visibility = View.GONE
        findViewById<TextView>(R.id.lblCancellationReason_Task).visibility = View.GONE
        tvDueDate.text = ""
        tvStatusChangeDate.text = ""
        lifecycleScope.launch {
            txtId.setText(taskViewModel.getNextId()) }
        invalidateOptionsMenu()
    }

    private fun isValidationData(): Boolean {
        return txtId.text.toString().trim().isNotBlank()
                && txtTitle.text.toString().trim().isNotBlank()
                && txtDescription.text.toString().trim().isNotBlank()
                && tvDueDate.text.toString().trim().isNotBlank()
    }

    private fun saveTask() {
        if (!isValidationData()) {
            Toast.makeText(this@TaskActivity, getString(R.string.msg_incomplete_data), Toast.LENGTH_LONG).show()
            return
        }

        val progressDialog = util.showProgressDialog(this, getString(R.string.TextSaving))
        lifecycleScope.launch {
            try {
                val existingTask = taskViewModel.getTaskById(txtId.text.toString().trim())
                val selectedStatus = if (isEditMode) spStatus.selectedItem as TaskStatus else TaskStatus.PENDING
                val dueDate = util.parseStringToDateModern(tvDueDate.text.toString(), "dd/MM/yyyy")!!
                val currentDate = LocalDate.now()

                if (existingTask != null && (existingTask.status == TaskStatus.COMPLETED || existingTask.status == TaskStatus.CANCELLED)) {
                    progressDialog.dismiss()
                    Toast.makeText(this@TaskActivity, getString(R.string.msg_error_completed_cancelled), Toast.LENGTH_LONG).show()
                    return@launch
                }

                if (existingTask == null && selectedStatus != TaskStatus.PENDING) {
                    progressDialog.dismiss()
                    Toast.makeText(this@TaskActivity, getString(R.string.msg_error_new_pending), Toast.LENGTH_LONG).show()
                    return@launch
                }

                if (existingTask?.status == TaskStatus.IN_PROGRESS && selectedStatus == TaskStatus.PENDING) {
                    progressDialog.dismiss()
                    Toast.makeText(this@TaskActivity, getString(R.string.msg_error_progress_pending), Toast.LENGTH_LONG).show()
                    return@launch
                }

                val cancellationReason = txtCancellationReason.text.toString().trim()
                if (selectedStatus == TaskStatus.CANCELLED && cancellationReason.isBlank()) {
                    progressDialog.dismiss()
                    Toast.makeText(this@TaskActivity, getString(R.string.msg_error_cancellation_reason), Toast.LENGTH_LONG).show()
                    return@launch
                }

                if (selectedStatus == TaskStatus.IN_PROGRESS && dueDate.isBefore(currentDate)) {
                    progressDialog.dismiss()
                    Toast.makeText(this@TaskActivity, getString(R.string.msg_error_due_date), Toast.LENGTH_LONG).show()
                    return@launch
                }

                val statusChangeDate = if (existingTask?.status != selectedStatus) {
                    LocalDateTime.now()
                } else {
                    existingTask?.statusChangeDate
                }

                val selectedParentPos = spParentTask.selectedItemPosition
                val parentTaskId = if (selectedParentPos > 0 && selectedParentPos - 1 < eligibleParentsList.size) {
                    eligibleParentsList[selectedParentPos - 1].id
                } else {
                    null
                }

                val task = Task(
                    id = txtId.text.toString().trim(),
                    title = txtTitle.text.toString().trim(),
                    description = txtDescription.text.toString().trim(),
                    dueDate = dueDate,
                    creationDate = existingTask?.creationDate ?: LocalDate.now(),
                    status = selectedStatus,
                    assignedTo = spAssignTo.selectedItem?.toString() ?: "",
                    priority = spPriority.selectedItem as TaskPriority,
                    notes = txtObservation.text.toString().trim(),
                    parentTaskId = parentTaskId,
                    cancellationReason = if (selectedStatus == TaskStatus.CANCELLED) cancellationReason else null,
                    statusChangeDate = statusChangeDate
                )

                val onCompleteCallback = {
                    progressDialog.dismiss()
                    cleanScreen()
                    Toast.makeText(this@TaskActivity, getString(R.string.TextSaveSuccess), Toast.LENGTH_LONG).show()
                }

                if (existingTask == null) {
                    taskViewModel.saveTask(task, onCompleteCallback)
                } else {
                    taskViewModel.updateTask(task, onCompleteCallback)
                }
            } catch (e: Exception) {
                progressDialog.dismiss()
                Toast.makeText(this@TaskActivity, e.message.toString(), Toast.LENGTH_LONG).show()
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
            Toast.makeText(this@TaskActivity, getString(R.string.TextDeleteSuccess), Toast.LENGTH_LONG).show()
        }
    }
}