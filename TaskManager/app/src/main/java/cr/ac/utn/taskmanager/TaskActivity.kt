package cr.ac.utn.taskmanager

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
import android.view.View
import android.widget.AdapterView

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

    private val taskViewModel: TaskViewModel by viewModels {
        TaskViewModel.Factory(application)
    }

    private lateinit var txtCancellationReason: EditText
    private lateinit var lblCancellationReason: TextView
    private lateinit var tvStatusChangeDate: TextView

    private var currentTask: Task? = null
    private var eligibleParents: List<Task> = emptyList()
    private var parentTaskIds: List<String?> = emptyList()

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
        txtCancellationReason = findViewById(R.id.txtCancellationReason_Task)
        lblCancellationReason = findViewById(R.id.lblCancellationReason_Task)
        tvStatusChangeDate = findViewById(R.id.tvStatusChangeDate_Task)

        setupSpinners()
        setupCancellationReason()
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

        val isFinished =
            currentTask?.status == TaskStatus.COMPLETED ||
                    currentTask?.status == TaskStatus.CANCELLED

        menu?.findItem(R.id.mnuSave)?.isVisible = !isFinished

        menu?.findItem(R.id.mnuDelete)?.isVisible =
            isEditMode && !isFinished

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

        setupStatusSpinner(null)

        val priorityAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            TaskPriority.entries.toTypedArray()
        )
        priorityAdapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )
        spPriority.adapter = priorityAdapter

        val people = util.loadPeopleFromAssets(this)

        val peopleAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            people
        )
        peopleAdapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )
        spAssignTo.adapter = peopleAdapter
    }

    private fun setupCancellationReason() {

        spStatus.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {

                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {

                    val selectedStatus =
                        spStatus.selectedItem as TaskStatus

                    val visibility =
                        if (selectedStatus == TaskStatus.CANCELLED) {
                            View.VISIBLE
                        } else {
                            View.GONE
                        }

                    lblCancellationReason.visibility = visibility
                    txtCancellationReason.visibility = visibility
                }

                override fun onNothingSelected(
                    parent: AdapterView<*>?
                ) {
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

        findViewById<ImageButton>(
            R.id.btnDueDate_Task
        ).isEnabled = enabled
    }

    private fun observeEligibleParents() {

        lifecycleScope.launch {

            repeatOnLifecycle(Lifecycle.State.STARTED) {

                taskViewModel.eligibleParentTasks.collect { tasks ->

                    val selectedParentId = if (
                        spParentTask.selectedItemPosition in parentTaskIds.indices
                    ) {
                        parentTaskIds[spParentTask.selectedItemPosition]
                    } else {
                        currentTask?.parentTaskId
                    }

                    eligibleParents = tasks

                    updateParentSpinnerSelection(selectedParentId)
                }
            }
        }
    }

    private fun updateParentSpinnerSelection(
        selectedParentId: String? = currentTask?.parentTaskId
    ) {

        val availableParents = eligibleParents.filter {
            it.id != currentTask?.id
        }

        val parentOptions = mutableListOf(getString(R.string.TextNoParentTask))
        val parentIds = mutableListOf<String?>(null)

        availableParents.forEach { task ->
            parentOptions.add(
                getString(R.string.TextParentFormat, task.id, task.title)
            )
            parentIds.add(task.id)
        }

        val currentParentId = currentTask?.parentTaskId

        if (currentParentId != null &&
            currentParentId !in parentIds
        ) {
            parentOptions.add(
                getString(R.string.TextCurrentParent, currentParentId)
            )
            parentIds.add(currentParentId)
        }

        parentTaskIds = parentIds

        val parentAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            parentOptions
        )

        parentAdapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        spParentTask.adapter = parentAdapter

        val position = parentTaskIds.indexOf(selectedParentId)

        spParentTask.setSelection(
            if (position >= 0) position else 0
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

        val progressDialog = util.showProgressDialog(
            this,
            getString(R.string.TextLoading)
        )

        lifecycleScope.launch {
            try {
                val task = taskViewModel.getTaskById(id)

                if (task != null) {

                    currentTask = task
                    isEditMode = true

                    txtId.setText(task.id)
                    txtId.isEnabled = false

                    txtTitle.setText(task.title)
                    txtDescription.setText(task.description)

                    setupStatusSpinner(task.status)

                    spPriority.setSelection(task.priority.ordinal)

                    val people = util.loadPeopleFromAssets(
                        this@TaskActivity
                    )

                    val personPosition = people.indexOf(
                        task.assignedTo
                    )

                    if (personPosition >= 0) {
                        spAssignTo.setSelection(personPosition)
                    } else {
                        spAssignTo.setSelection(
                            android.widget.AdapterView.INVALID_POSITION
                        )
                    }

                    txtObservation.setText(task.notes)

                    txtCancellationReason.setText(
                        task.cancellationReason ?: ""
                    )

                    tvStatusChangeDate.text =
                        task.statusChangedAt?.format(
                            java.time.format.DateTimeFormatter
                                .ofPattern("dd/MM/yyyy HH:mm:ss")
                        ) ?: ""

                    dueDay = task.dueDate.dayOfMonth
                    dueMonth = task.dueDate.monthValue
                    dueYear = task.dueDate.year

                    tvDueDate.text = getDateFormatString(
                        dueDay,
                        dueMonth,
                        dueYear
                    )

                    updateParentSpinnerSelection()

                    val isFinished =
                        task.status == TaskStatus.COMPLETED ||
                                task.status == TaskStatus.CANCELLED

                    setFieldsEnabled(!isFinished)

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
                    getString(R.string.TextLoadError),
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

        currentTask = null
        isEditMode = false

        setFieldsEnabled(true)

        txtId.isEnabled = true
        txtId.setText("")

        txtTitle.setText("")
        txtDescription.setText("")

        setupStatusSpinner(null)

        spPriority.setSelection(0)
        spAssignTo.setSelection(0)

        updateParentSpinnerSelection()

        txtObservation.setText("")
        txtCancellationReason.setText("")

        lblCancellationReason.visibility = View.GONE
        txtCancellationReason.visibility = View.GONE

        tvStatusChangeDate.text = ""
        tvDueDate.text = ""

        invalidateOptionsMenu()
    }

    private fun isValidationData(): Boolean {

        return (!isEditMode ||
                txtId.text.toString().trim().isNotBlank())

                && txtTitle.text.toString().trim().isNotBlank()
                && txtDescription.text.toString().trim().isNotBlank()
                && spStatus.selectedItem != null
                && spPriority.selectedItem != null
                && tvDueDate.text.toString().trim().isNotBlank()
                && txtObservation.text.toString().trim().isNotBlank()
                && spAssignTo.selectedItem != null
    }

    private fun getErrorMessage(
        exception: Exception,
        defaultMessage: Int
    ): String {

        val messageId = when (exception.message) {

            "Task not found" ->
                R.string.TextDataNoFound

            "Invalid status change" ->
                R.string.TextInvalidStatusChange

            "The task due date has expired" ->
                R.string.TextExpiredDueDate

            "Cancellation reason is required" ->
                R.string.TextCancellationRequired

            "Invalid task ID" ->
                R.string.TextInvalidTaskId

            "Finished tasks cannot be modified" ->
                R.string.TextFinishedTask

            "Finished tasks cannot be deleted" ->
                R.string.TextFinishedTaskDelete

            "Cannot delete a task with subtasks" ->
                R.string.TextTaskWithSubtasks

            "Circular task relationship" ->
                R.string.TextCircularRelationship

            "Parent task not found" ->
                R.string.TextParentNotFound

            "Invalid parent task status" ->
                R.string.TextInvalidParentStatus

            "A person must be assigned" ->
                R.string.TextPersonRequired

            else -> defaultMessage
        }

        return getString(messageId)
    }
    private fun saveTask() {

        if (!isValidationData()) {
            Toast.makeText(
                this,
                getString(R.string.TextIncompleteData),
                Toast.LENGTH_LONG
            ).show()
            return
        }

        lifecycleScope.launch {

            try {

                val existingTask = if (isEditMode) {
                    taskViewModel.getTaskById(
                        txtId.text.toString().trim()
                    ) ?: throw IllegalStateException(
                        getString(R.string.TextDataNoFound)
                    )
                } else {
                    null
                }

                val selectedStatus = if (existingTask == null) {
                    TaskStatus.PENDING
                } else {
                    spStatus.selectedItem as TaskStatus
                }

                val selectedPriority =
                    spPriority.selectedItem as TaskPriority

                val dueDate = LocalDate.of(
                    dueYear,
                    dueMonth,
                    dueDay
                )

                val cancellationReason =
                    txtCancellationReason.text.toString().trim()

                val parentId = parentTaskIds.getOrNull(
                    spParentTask.selectedItemPosition
                )

                val task = Task(
                    id = existingTask?.id ?: "",
                    title = txtTitle.text.toString().trim(),
                    description = txtDescription.text.toString().trim(),
                    dueDate = dueDate,
                    creationDate = existingTask?.creationDate
                        ?: LocalDate.now(),
                    status = selectedStatus,
                    assignedTo = spAssignTo.selectedItem.toString(),
                    priority = selectedPriority,
                    notes = txtObservation.text.toString().trim(),
                    parentTaskId = parentId,
                    cancellationReason = if (
                        selectedStatus == TaskStatus.CANCELLED
                    ) {
                        cancellationReason
                    } else {
                        null
                    },
                    statusChangedAt = existingTask?.statusChangedAt
                )

                val progressDialog = util.showProgressDialog(
                    this@TaskActivity,
                    getString(R.string.TextSaving)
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

                val onErrorCallback: (Exception) -> Unit = { e ->

                    progressDialog.dismiss()

                    Toast.makeText(
                        this@TaskActivity,
                        getErrorMessage(e, R.string.TextSaveError),
                        Toast.LENGTH_LONG
                    ).show()
                }

                if (isEditMode) {
                    taskViewModel.updateTask(
                        task,
                        onCompleteCallback,
                        onErrorCallback
                    )
                } else {
                    taskViewModel.saveTask(
                        task,
                        onCompleteCallback,
                        onErrorCallback
                    )
                }

            } catch (e: Exception) {

                Toast.makeText(
                    this@TaskActivity,
                    getErrorMessage(e, R.string.TextSaveError),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun deleteTask() {

        if (!isEditMode) return

        val id = currentTask?.id ?: return

        val progressDialog = util.showProgressDialog(
            this,
            getString(R.string.TextDeleting)
        )

        taskViewModel.removeTask(
            id,
            onComplete = {
                progressDialog.dismiss()
                cleanScreen()

                Toast.makeText(
                    this@TaskActivity,
                    getString(R.string.TextDeleteSuccess),
                    Toast.LENGTH_LONG
                ).show()
            },
            onError = { e ->
                progressDialog.dismiss()

                Toast.makeText(
                    this@TaskActivity,
                    getErrorMessage(e, R.string.TextDeleteError),
                    Toast.LENGTH_LONG
                ).show()
            }
        )
    }
    private fun setupStatusSpinner(status: TaskStatus?) {

        val availableStatuses = when (status) {

            null -> arrayOf(
                TaskStatus.PENDING
            )

            TaskStatus.PENDING -> arrayOf(
                TaskStatus.PENDING,
                TaskStatus.IN_PROGRESS,
                TaskStatus.CANCELLED
            )

            TaskStatus.IN_PROGRESS -> arrayOf(
                TaskStatus.IN_PROGRESS,
                TaskStatus.COMPLETED,
                TaskStatus.CANCELLED
            )

            TaskStatus.COMPLETED -> arrayOf(
                TaskStatus.COMPLETED
            )

            TaskStatus.CANCELLED -> arrayOf(
                TaskStatus.CANCELLED
            )
        }

        val statusAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            availableStatuses
        )

        statusAdapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        spStatus.adapter = statusAdapter
    }
}