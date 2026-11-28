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
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import cr.ac.utn.taskmanager.domain.model.Task
import cr.ac.utn.taskmanager.domain.model.TaskPriority
import cr.ac.utn.taskmanager.domain.rules.TaskRuleError
import cr.ac.utn.taskmanager.domain.rules.TaskRules
import cr.ac.utn.taskmanager.domain.model.TaskStatus
import cr.ac.utn.taskmanager.util.DATE_PATTERN
import cr.ac.utn.taskmanager.util.EXTRA_MESSAGE_ID
import cr.ac.utn.taskmanager.util.util
import cr.ac.utn.taskmanager.viewmodel.TaskViewModel
import kotlinx.coroutines.launch
import java.time.LocalDate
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
    private lateinit var lblCancellationReason: TextView
    private lateinit var tvStatusChange: TextView
    private lateinit var tvDueDate: TextView
    private lateinit var btnDueDate: ImageButton
    private lateinit var peopleAdapter: ArrayAdapter<String>

    private var eligibleParents: List<Task> = emptyList()
    private var loadedTask: Task? = null
    private var dueDay: Int = 0
    private var dueMonth: Int = 0
    private var dueYear: Int = 0
    private var isEditMode: Boolean = false

    private val taskViewModel: TaskViewModel by viewModels {
        TaskViewModel.Factory(application)
    }

    private val isLockedTask: Boolean
        get() = loadedTask?.let { TaskRules.isLocked(it.status) } == true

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
        tvStatusChange = findViewById(R.id.tvStatusChangeDate_Task)
        btnDueDate = findViewById(R.id.btnDueDate_Task)
        val btnSearch = findViewById<ImageButton>(R.id.btnSearch_Task)

        setupSpinners()
        renderParentSpinner()
        observeEligibleParents()
        applyEditability(false)
        updateCancellationVisibility()

        resetDate()
        val taskId = intent.getStringExtra(EXTRA_MESSAGE_ID)
        if (!taskId.isNullOrBlank()) {
            txtId.setText(taskId)
            searchTask(taskId)
        } else {
            showNextId()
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
        tvDueDate.text = util.formatDate(LocalDate.of(dueYear, dueMonth, dueDay))
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        val inflater: MenuInflater = menuInflater
        inflater.inflate(R.menu.crud_actions, menu)
        return true
    }

    override fun onPrepareOptionsMenu(menu: Menu?): Boolean {
        menu?.findItem(R.id.mnuSave)?.isVisible = !isLockedTask
        menu?.findItem(R.id.mnuDelete)?.isVisible = isEditMode && !isLockedTask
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

        val people = util.loadPeopleFromAssets(this)
        if (people.isEmpty()) {
            Toast.makeText(this, getString(R.string.TextPeopleLoadError), Toast.LENGTH_LONG).show()
        }
        peopleAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            people.toMutableList()
        )
        peopleAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spAssignTo.adapter = peopleAdapter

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

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun setStatusOptions(options: List<TaskStatus>, selected: TaskStatus = options.first()) {
        val statusAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            options
        )
        statusAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spStatus.adapter = statusAdapter
        spStatus.setSelection(options.indexOf(selected).coerceAtLeast(0))
    }

    private fun observeEligibleParents() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                taskViewModel.eligibleParentTasks.collect { parents ->
                    eligibleParents = parents
                    if (!isEditMode) renderParentSpinner()
                }
            }
        }
    }
    private fun renderParentSpinner() {
        val previousId = selectedParent()?.id
        val labels = mutableListOf(getString(R.string.TextNoParent))
        eligibleParents.forEach { labels.add("${it.id} - ${it.title}") }

        val parentAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            labels
        )
        parentAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spParentTask.adapter = parentAdapter
        spParentTask.isEnabled = true

        val index = eligibleParents.indexOfFirst { it.id == previousId }
        spParentTask.setSelection(if (index >= 0) index + 1 else 0)
    }
    private fun showParentReadOnly(parentId: String?, parent: Task?) {
        val label = when {
            parentId == null -> getString(R.string.TextNoParent)
            parent != null -> "${parent.id} - ${parent.title}"
            else -> parentId
        }
        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            listOf(label)
        )
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spParentTask.adapter = adapter
        spParentTask.isEnabled = false
    }

    private fun selectedParent(): Task? {
        if (isEditMode || spParentTask.adapter == null) return null
        val position = spParentTask.selectedItemPosition
        return if (position > 0) eligibleParents.getOrNull(position - 1) else null
    }

    private fun selectAssignee(name: String) {
        var position = peopleAdapter.getPosition(name)
        if (position < 0 && name.isNotBlank()) {
            peopleAdapter.add(name)
            position = peopleAdapter.getPosition(name)
        }
        if (position >= 0) spAssignTo.setSelection(position)
    }

    private fun updateCancellationVisibility() {
        val show = spStatus.selectedItem == TaskStatus.CANCELLED
        val visibility = if (show) View.VISIBLE else View.GONE
        lblCancellationReason.visibility = visibility
        txtCancellationReason.visibility = visibility
    }

    private fun applyEditability(locked: Boolean) {
        val enabled = !locked
        txtTitle.isEnabled = enabled
        txtDescription.isEnabled = enabled
        spPriority.isEnabled = enabled
        spAssignTo.isEnabled = enabled
        btnDueDate.isEnabled = enabled
        txtObservation.isEnabled = enabled
        txtCancellationReason.isEnabled = enabled
        spStatus.isEnabled = enabled && isEditMode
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

    private fun showStatusChange(task: Task?) {
        val changedAt = task?.statusChangedAt
        tvStatusChange.text = if (changedAt != null) {
            getString(R.string.TextStatusChangedAt, util.formatDateTime(changedAt))
        } else {
            ""
        }
    }

    private fun showNextId() {
        lifecycleScope.launch {
            try {
                val nextId = taskViewModel.getNextId()
                if (!isEditMode) txtId.setText(nextId)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun searchTask(id: String) {
        if (id.isBlank()) return
        val progressDialog = util.showProgressDialog(this, getString(R.string.TextLoading))
        lifecycleScope.launch {
            try {
                val task = taskViewModel.getTaskById(id)
                if (task != null) {
                    loadedTask = task
                    isEditMode = true
                    txtId.setText(task.id)
                    txtId.isEnabled = false
                    txtTitle.setText(task.title)
                    txtDescription.setText(task.description)
                    spPriority.setSelection(task.priority.ordinal)
                    selectAssignee(task.assignedTo)
                    txtObservation.setText(task.notes)
                    txtCancellationReason.setText(task.cancellationReason ?: "")

                    val parent = task.parentId?.let { taskViewModel.getTaskById(it) }
                    showParentReadOnly(task.parentId, parent)

                    tvDueDate.text = util.formatDate(task.dueDate)
                    dueDay = task.dueDate.dayOfMonth
                    dueMonth = task.dueDate.monthValue
                    dueYear = task.dueDate.year

                    setStatusOptions(TaskRules.selectableStatuses(task.status), task.status)
                    showStatusChange(task)
                    applyEditability(TaskRules.isLocked(task.status))
                    updateCancellationVisibility()
                    invalidateOptionsMenu()

                    if (TaskRules.isLocked(task.status)) {
                        Toast.makeText(
                            this@TaskActivity,
                            getString(R.string.TextRuleTaskLocked),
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

    private fun cleanScreen() {
        resetDate()
        isEditMode = false
        loadedTask = null
        txtId.isEnabled = true
        txtId.setText("")
        txtTitle.setText("")
        txtDescription.setText("")
        txtObservation.setText("")
        txtCancellationReason.setText("")
        tvDueDate.text = ""
        tvStatusChange.text = ""
        spPriority.setSelection(0)
        if (peopleAdapter.count > 0) spAssignTo.setSelection(0)
        setStatusOptions(listOf(TaskStatus.PENDING))
        renderParentSpinner()
        applyEditability(false)
        updateCancellationVisibility()
        showNextId()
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

    @StringRes
    private fun ruleErrorMessage(error: TaskRuleError): Int = when (error) {
        TaskRuleError.TASK_NOT_FOUND -> R.string.TextDataNoFound
        TaskRuleError.TASK_LOCKED -> R.string.TextRuleTaskLocked
        TaskRuleError.NEW_MUST_BE_PENDING -> R.string.TextRuleNewMustBePending
        TaskRuleError.INVALID_TRANSITION -> R.string.TextRuleInvalidTransition
        TaskRuleError.OVERDUE_CANNOT_START -> R.string.TextRuleOverdueCannotStart
        TaskRuleError.CANCELLATION_REASON_REQUIRED -> R.string.TextRuleCancellationReasonRequired
        TaskRuleError.PARENT_NOT_ELIGIBLE -> R.string.TextRuleParentNotEligible
        TaskRuleError.ASSIGNEE_REQUIRED -> R.string.TextRuleAssigneeRequired
        TaskRuleError.UNKNOWN -> R.string.TextRuleUnknown
    }

    private fun saveTask() {
        if (!isValidationData()) {
            Toast.makeText(
                this@TaskActivity,
                getString(R.string.TextIncompleteData),
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val dueDate = util.parseStringToDateModern(tvDueDate.text.toString(), DATE_PATTERN)
        if (dueDate == null) {
            Toast.makeText(
                this@TaskActivity,
                getString(R.string.TextInvalidDate),
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val current = loadedTask
        val selectedStatus = spStatus.selectedItem as TaskStatus
        val selectedPriority = spPriority.selectedItem as TaskPriority

        val task = Task(
            id = if (isEditMode && current != null) current.id else "",
            title = txtTitle.text.toString().trim(),
            description = txtDescription.text.toString().trim(),
            dueDate = dueDate,
            creationDate = current?.creationDate ?: LocalDate.now(),
            status = selectedStatus,
            assignedTo = spAssignTo.selectedItem?.toString() ?: "",
            priority = selectedPriority,
            notes = txtObservation.text.toString().trim(),
            parentId = if (isEditMode) current?.parentId else selectedParent()?.id,
            cancellationReason = txtCancellationReason.text.toString().trim().ifBlank { null },
            statusChangedAt = current?.statusChangedAt
        )

        val progressDialog = util.showProgressDialog(this, getString(R.string.TextSaving))

        val onComplete: () -> Unit = {
            progressDialog.dismiss()
            cleanScreen()
            Toast.makeText(
                this@TaskActivity,
                getString(R.string.TextSaveSuccess),
                Toast.LENGTH_LONG
            ).show()
        }
        val onError: (TaskRuleError) -> Unit = { error ->
            progressDialog.dismiss()
            Toast.makeText(
                this@TaskActivity,
                getString(ruleErrorMessage(error)),
                Toast.LENGTH_LONG
            ).show()
        }

        if (!isEditMode) {
            taskViewModel.saveTask(task, onComplete, onError)
        } else {
            taskViewModel.updateTask(task, onComplete, onError)
        }
    }

    private fun deleteTask() {
        val id = txtId.text.toString().trim()
        if (id.isBlank()) return
        val progressDialog = util.showProgressDialog(this, getString(R.string.TextDeleting))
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
            onError = { error ->
                progressDialog.dismiss()
                Toast.makeText(
                    this@TaskActivity,
                    getString(ruleErrorMessage(error)),
                    Toast.LENGTH_LONG
                ).show()
            }
        )
    }
}