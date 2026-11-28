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
    private lateinit var tvDueDate: TextView
    private lateinit var btnDueDate: ImageButton
    private lateinit var txtCancellationReason: EditText
    private lateinit var tvStatusChangeDate: TextView
    private var dueDay: Int = 0
    private var dueMonth: Int = 0
    private var dueYear: Int = 0
    private var isEditMode: Boolean = false
    private var isEditableTask: Boolean = true
    private var currentTask: Task? = null
    private var currentParent: Task? = null
    private var eligibleParents: List<Task> = emptyList()
    private var people: List<String> = emptyList()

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
        btnDueDate = findViewById(R.id.btnDueDate_Task)
        txtCancellationReason = findViewById(R.id.txtCancellationReason_Task)
        tvStatusChangeDate = findViewById(R.id.tvStatusChangeDate_Task)

        setupSpinners()
        observeEligibleParents()

        val btnSearch = findViewById<ImageButton>(R.id.btnSearch_Task)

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
        menu?.findItem(R.id.mnuSave)?.isVisible = isEditableTask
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
        loadStatusSpinner(listOf(TaskStatus.PENDING))

        val priorityAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            TaskPriority.entries.toTypedArray()
        )
        priorityAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spPriority.adapter = priorityAdapter

        people = util.loadPeopleFromAssets(this)
        val peopleAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            people
        )
        peopleAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spAssignTo.adapter = peopleAdapter
    }

    private fun loadStatusSpinner(statuses: List<TaskStatus>) {
        val statusAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            statuses
        )
        statusAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spStatus.adapter = statusAdapter
        spStatus.isEnabled = statuses.size > 1
    }

    private fun getNextStatuses(status: TaskStatus): List<TaskStatus> {
        return when (status) {
            TaskStatus.PENDING -> listOf(TaskStatus.PENDING, TaskStatus.IN_PROGRESS, TaskStatus.CANCELLED)
            TaskStatus.IN_PROGRESS -> listOf(TaskStatus.IN_PROGRESS, TaskStatus.COMPLETED, TaskStatus.CANCELLED)
            TaskStatus.COMPLETED -> listOf(TaskStatus.COMPLETED)
            TaskStatus.CANCELLED -> listOf(TaskStatus.CANCELLED)
        }
    }

    private fun observeEligibleParents() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                taskViewModel.eligibleParentTasks.collect { parents ->
                    eligibleParents = parents
                    updateParentSpinnerSelection()
                }
            }
        }
    }

    private fun updateParentSpinnerSelection() {
        val parentOptions = mutableListOf("Ninguna (Tarea Principal)")
        if (isEditMode) {
            if (currentParent != null) {
                parentOptions.add("${currentParent?.id} - ${currentParent?.title}")
            }
        } else {
            for (parent in eligibleParents) {
                parentOptions.add("${parent.id} - ${parent.title}")
            }
        }

        val parentAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            parentOptions
        )
        parentAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spParentTask.adapter = parentAdapter

        if (isEditMode) {
            spParentTask.setSelection(parentOptions.size - 1)
        }
        spParentTask.isEnabled = !isEditMode
    }

    private fun setFormEnabled(enabled: Boolean) {
        txtTitle.isEnabled = enabled
        txtDescription.isEnabled = enabled
        btnDueDate.isEnabled = enabled
        spPriority.isEnabled = enabled
        spAssignTo.isEnabled = enabled
        txtCancellationReason.isEnabled = enabled
        txtObservation.isEnabled = enabled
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
                val task = taskViewModel.getTaskById(id.toInt())
                if (task != null) {
                    isEditMode = true
                    isEditableTask = task.status == TaskStatus.PENDING
                            || task.status == TaskStatus.IN_PROGRESS
                    currentTask = task
                    currentParent = null
                    if (task.parentId != null) {
                        currentParent = taskViewModel.getTaskById(task.parentId)
                    }
                    txtId.isEnabled = false
                    txtTitle.setText(task.title)
                    txtDescription.setText(task.description)
                    loadStatusSpinner(getNextStatuses(task.status))
                    spPriority.setSelection(task.priority.ordinal)
                    spAssignTo.setSelection(people.indexOf(task.assignedTo))
                    updateParentSpinnerSelection()

                    txtCancellationReason.setText(task.cancellationReason)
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
                    tvStatusChangeDate.text = "${getString(R.string.TextStatusChangeDate)} " +
                            util.formatDateTime(task.statusChangeDate, "dd/MM/yyyy HH:mm")

                    setFormEnabled(isEditableTask)
                    if (!isEditableTask) {
                        Toast.makeText(
                            this@TaskActivity,
                            getString(R.string.TextTaskNotEditable),
                            Toast.LENGTH_LONG
                        ).show()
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
        isEditableTask = true
        currentTask = null
        currentParent = null
        txtId.isEnabled = true
        txtId.setText("")
        txtTitle.setText("")
        txtDescription.setText("")
        loadStatusSpinner(listOf(TaskStatus.PENDING))
        spPriority.setSelection(0)
        spAssignTo.setSelection(0)
        updateParentSpinnerSelection()
        txtCancellationReason.setText("")
        txtObservation.setText("")
        tvDueDate.text = ""
        tvStatusChangeDate.text = ""
        setFormEnabled(true)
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

    private fun saveTask() {
        if (!isValidationData()) {
            Toast.makeText(
                this@TaskActivity,
                "Datos incompletos",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val selectedStatus = spStatus.selectedItem as TaskStatus
        val isStatusChanged = currentTask?.status != selectedStatus
        val cancellationReason = txtCancellationReason.text.toString().trim()
        val dueDate = util.parseStringToDateModern(
            tvDueDate.text.toString(),
            "dd/MM/yyyy"
        )

        if (selectedStatus == TaskStatus.CANCELLED && cancellationReason.isBlank()) {
            Toast.makeText(
                this@TaskActivity,
                getString(R.string.TextCancellationReasonRequired),
                Toast.LENGTH_LONG
            ).show()
            return
        }

        if (selectedStatus == TaskStatus.IN_PROGRESS && isStatusChanged
            && dueDate != null && dueDate.isBefore(LocalDate.now())) {
            Toast.makeText(
                this@TaskActivity,
                getString(R.string.TextDueDateExpired),
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val progressDialog = util.showProgressDialog(this, getString(R.string.TextSaving))
        try {
            val selectedPriority = spPriority.selectedItem as TaskPriority

            var parentId: Int? = null
            if (isEditMode) {
                parentId = currentTask?.parentId
            } else if (spParentTask.selectedItemPosition > 0) {
                parentId = eligibleParents[spParentTask.selectedItemPosition - 1].id
            }

            var statusChangeDate = LocalDateTime.now()
            if (!isStatusChanged) {
                statusChangeDate = currentTask!!.statusChangeDate
            }

            val task = Task(
                currentTask?.id ?: 0,
                txtTitle.text.toString().trim(),
                txtDescription.text.toString().trim(),
                LocalDate.of(
                    dueDate?.year!!,
                    dueDate.month!!,
                    dueDate.dayOfMonth
                ),
                LocalDate.now(),
                selectedStatus,
                spAssignTo.selectedItem?.toString() ?: "",
                selectedPriority,
                txtObservation.text.toString().trim(),
                parentId,
                if (selectedStatus == TaskStatus.CANCELLED) cancellationReason else "",
                statusChangeDate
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

    private fun deleteTask() {
        val id = txtId.text.toString().trim()
        if (id.isBlank()) return
        val progressDialog = util.showProgressDialog(this, getString(R.string.TextDeleting))
        taskViewModel.removeTask(id.toInt()) {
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
