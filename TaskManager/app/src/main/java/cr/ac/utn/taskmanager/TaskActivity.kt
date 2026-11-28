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
    private lateinit var lblCancellationReason: TextView
    private lateinit var txtCancellationReason: EditText
    private lateinit var tvStatusChangeDate: TextView
    private var parentTasks: List<Task> = emptyList()
    private var selectedParentId: String? = null
    private var dueDay: Int = 0
    private var dueMonth: Int = 0
    private var dueYear: Int = 0
    private var isEditMode: Boolean = false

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

    private fun setStatusOptions(options: List<TaskStatus>) {
        val statusAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            options
        )
        statusAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spStatus.adapter = statusAdapter
    }

    private fun updateCancellationVisibility() {
        val isCancelled = spStatus.selectedItem == TaskStatus.CANCELLED
        val visibility = if (isCancelled) View.VISIBLE else View.GONE
        lblCancellationReason.visibility = visibility
        txtCancellationReason.visibility = visibility
    }

    private fun setupSpinners() {
        setStatusOptions(listOf(TaskStatus.PENDING))
        spStatus.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: AdapterView<*>?,
                view: View?,
                position: Int,
                id: Long
            ) {
                updateCancellationVisibility()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {
            }
        }

        val peopleAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            util.loadPeopleFromAssets(this)
        )
        peopleAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spAssignTo.adapter = peopleAdapter

        val priorityAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            TaskPriority.entries.toTypedArray()
        )
        priorityAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spPriority.adapter = priorityAdapter
    }

    private fun observeEligibleParents() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                taskViewModel.eligibleParentTasks.collect { parents ->
                    val currentId = txtId.text.toString().trim()
                    parentTasks = parents.filter { it.id != currentId }

                    val parentOptions = mutableListOf(getString(R.string.TextNoParent))
                    parentTasks.forEach { parentOptions.add("${it.id} - ${it.title}") }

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
        val index = parentTasks.indexOfFirst { it.id == selectedParentId }
        spParentTask.setSelection(if (index >= 0) index + 1 else 0)
    }

    private fun showStatusChangeDate(date: LocalDateTime?) {
        tvStatusChangeDate.text = if (date == null) {
            ""
        } else {
            getString(
                R.string.TextStatusChangeDate,
                date.format(DateTimeFormatter.ofPattern(getString(R.string.TextDateTimeFormat)))
            )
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
                    setStatusOptions(task.status.allowedTransitions())
                    spStatus.setSelection(0)
                    spPriority.setSelection(task.priority.ordinal)
                    val personIndex = (0 until spAssignTo.count).firstOrNull {
                        spAssignTo.getItemAtPosition(it).toString() == task.assignedTo
                    }
                    if (personIndex != null) spAssignTo.setSelection(personIndex)
                    selectedParentId = task.parentId
                    spParentTask.isEnabled = false
                    updateParentSpinnerSelection()
                    txtCancellationReason.setText(task.cancellationReason)
                    showStatusChangeDate(task.statusChangeDate)
                    updateCancellationVisibility()
                    if (task.status.isFinal()) {
                        Toast.makeText(
                            this@TaskActivity,
                            getString(R.string.TextTaskNotEditable, task.status.name),
                            Toast.LENGTH_LONG
                        ).show()
                    }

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
        txtId.isEnabled = true
        txtId.setText("")
        txtTitle.setText("")
        txtDescription.setText("")
        setStatusOptions(listOf(TaskStatus.PENDING))
        spPriority.setSelection(0)
        spAssignTo.setSelection(0)
        txtObservation.setText("")
        txtCancellationReason.setText("")
        selectedParentId = null
        spParentTask.isEnabled = true
        spParentTask.setSelection(0)
        showStatusChangeDate(null)
        updateCancellationVisibility()
        tvDueDate.text = ""
        invalidateOptionsMenu()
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

    private fun showMessage(message: String) {
        Toast.makeText(this@TaskActivity, message, Toast.LENGTH_LONG).show()
    }

    private fun saveTask() {
        if (!isValidationData()) {
            showMessage(getString(R.string.TextIncompleteData))
            return
        }

        val progressDialog = util.showProgressDialog(this, getString(R.string.TextSaving))
        lifecycleScope.launch {
            try {
                val dueDate = util.parseStringToDateModern(
                    tvDueDate.text.toString(),
                    "dd/MM/yyyy"
                )
                if (dueDate == null) {
                    progressDialog.dismiss()
                    showMessage(getString(R.string.TextInvalidDueDate))
                    return@launch
                }
                val selectedStatus = spStatus.selectedItem as TaskStatus
                val selectedPriority = spPriority.selectedItem as TaskPriority
                val reason = txtCancellationReason.text.toString().trim()
                val now = LocalDateTime.now()

                val existingTask = if (isEditMode) {
                    taskViewModel.getTaskById(txtId.text.toString().trim())
                } else {
                    null
                }

                if (isEditMode && existingTask == null) {
                    progressDialog.dismiss()
                    showMessage(getString(R.string.TextDataNoFound))
                    return@launch
                }

                if (existingTask != null) {
                    if (existingTask.status.isFinal()) {
                        progressDialog.dismiss()
                        showMessage(getString(R.string.TextTaskNotEditable, existingTask.status.name))
                        return@launch
                    }
                    if (selectedStatus !in existingTask.status.allowedTransitions()) {
                        progressDialog.dismiss()
                        showMessage(getString(R.string.TextStatusChangeNotAllowed))
                        return@launch
                    }
                    if (selectedStatus == TaskStatus.IN_PROGRESS
                        && existingTask.status != TaskStatus.IN_PROGRESS
                        && dueDate.isBefore(LocalDate.now())
                    ) {
                        progressDialog.dismiss()
                        showMessage(getString(R.string.TextOverdueInProgress))
                        return@launch
                    }
                }

                if (selectedStatus == TaskStatus.CANCELLED && reason.isBlank()) {
                    progressDialog.dismiss()
                    showMessage(getString(R.string.TextCancellationReasonRequired))
                    return@launch
                }

                val statusChanged = existingTask == null || existingTask.status != selectedStatus
                val newId = existingTask?.id ?: taskViewModel.getNextId()
                val parentId = if (existingTask != null) {
                    existingTask.parentId
                } else {
                    val parentPosition = spParentTask.selectedItemPosition
                    if (parentPosition > 0) parentTasks[parentPosition - 1].id else null
                }

                val task = Task(
                    newId,
                    txtTitle.text.toString().trim(),
                    txtDescription.text.toString().trim(),
                    dueDate,
                    existingTask?.creationDate ?: LocalDate.now(),
                    selectedStatus,
                    spAssignTo.selectedItem?.toString() ?: "",
                    selectedPriority,
                    txtObservation.text.toString().trim(),
                    parentId,
                    if (selectedStatus == TaskStatus.CANCELLED) reason else "",
                    if (statusChanged) now else existingTask!!.statusChangeDate
                )

                val onCompleteCallback = {
                    progressDialog.dismiss()
                    cleanScreen()
                    showMessage(getString(R.string.TextSaveSuccessId, newId))
                }

                if (!isEditMode) {
                    taskViewModel.saveTask(task, onCompleteCallback)
                } else {
                    taskViewModel.updateTask(task, onCompleteCallback)
                }
            } catch (e: Exception) {
                progressDialog.dismiss()
                showMessage(e.message.toString())
            }
        }
    }

    private fun deleteTask() {
        val id = txtId.text.toString().trim()
        if (id.isBlank()) return
        lifecycleScope.launch {
            val task = taskViewModel.getTaskById(id)
            if (task != null && task.status.isFinal()) {
                showMessage(getString(R.string.TextTaskNotDeletable, task.status.name))
                return@launch
            }
            val progressDialog = util.showProgressDialog(
                this@TaskActivity,
                getString(R.string.TextDeleting)
            )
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
}