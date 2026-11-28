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
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import java.time.LocalDate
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
    private var currentTask: Task? = null
    private var currentParent: Task? = null
    private var eligibleParents = emptyList<Task>()
    private var parentTasks = emptyList<Task>()
    private var people = emptyList<String>()
    private var statuses = listOf(TaskStatus.PENDING)
    private val priorities = TaskPriority.entries.toList()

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
        btnDueDate = findViewById(R.id.btnDueDate_Task)
        txtId.hint = getString(R.string.TextAutomaticId)

        setupSpinners()
        observeEligibleParents()
        cleanScreen()

        val btnSearch = findViewById<ImageButton>(R.id.btnSearch_Task)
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
        menu?.findItem(R.id.mnuSave)?.isVisible = !isClosedTask()
        menu?.findItem(R.id.mnuDelete)?.isVisible = isEditMode && !isClosedTask()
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
            priorities.map { util.getMessage(this, it) }
        )
        priorityAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spPriority.adapter = priorityAdapter

        people = util.loadPeopleFromAssets(this)

        spStatus.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                updateCancellationReason()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun setupPeople(assignedTo: String? = null) {
        val options = mutableListOf(getString(R.string.TextSelectPerson))
        options.addAll(people)
        if (isClosedTask() && !assignedTo.isNullOrBlank() && assignedTo !in options) {
            options.add(assignedTo)
        }
        val peopleAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, options)
        peopleAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spAssignTo.adapter = peopleAdapter
        spAssignTo.setSelection(options.indexOf(assignedTo).coerceAtLeast(0))
    }

    private fun setupStatus() {
        statuses = taskViewModel.getAllowedStatuses(currentTask?.status)
        val statusAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item,
            statuses.map { util.getMessage(this, it) })
        statusAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spStatus.adapter = statusAdapter
        spStatus.setSelection(0)
        updateCancellationReason()
    }

    private fun updateCancellationReason() {
        val visibility = if (statuses.getOrNull(spStatus.selectedItemPosition) == TaskStatus.CANCELLED) View.VISIBLE else View.GONE
        lblCancellationReason.visibility = visibility
        txtCancellationReason.visibility = visibility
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

    private fun updateParentSpinnerSelection(parentId: String? = parentTasks.getOrNull(spParentTask.selectedItemPosition - 1)?.id) {
        val parents = eligibleParents.filter { it.id != currentTask?.id }.toMutableList()
        currentParent?.let { parent ->
            if (parents.none { it.id == parent.id }) parents.add(parent)
        }
        parentTasks = parents
        val parentOptions = mutableListOf(getString(R.string.TextNoParent))
        parentOptions.addAll(parentTasks.map { getString(R.string.TextParentOption, it.id, it.title) })
        val parentAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            parentOptions
        )
        parentAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spParentTask.adapter = parentAdapter
        spParentTask.setSelection(parentTasks.indexOfFirst { it.id == parentId } + 1)
    }

    private fun isClosedTask(): Boolean {
        return currentTask?.status == TaskStatus.COMPLETED || currentTask?.status == TaskStatus.CANCELLED
    }

    private fun updateEditFields() {
        val enabled = !isClosedTask()
        txtId.isEnabled = !isEditMode
        txtTitle.isEnabled = enabled
        txtDescription.isEnabled = enabled
        spStatus.isEnabled = enabled && isEditMode
        spPriority.isEnabled = enabled
        spAssignTo.isEnabled = enabled
        spParentTask.isEnabled = enabled
        txtObservation.isEnabled = enabled
        txtCancellationReason.isEnabled = enabled
        btnDueDate.isEnabled = enabled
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

    private fun searchTask(id: String) {
        if (id.isBlank()) return
        val progressDialog = util.showProgressDialog(this, getString(R.string.TextLoading))
        lifecycleScope.launch {
            try {
                val task = taskViewModel.getTaskById(id)
                if (task != null) {
                    currentTask = task
                    currentParent = task.parentTaskId?.let { taskViewModel.getTaskById(it) }
                    isEditMode = true
                    txtId.setText(task.id)
                    txtTitle.setText(task.title)
                    txtDescription.setText(task.description)
                    setupStatus()
                    spPriority.setSelection(task.priority.ordinal)
                    setupPeople(task.assignedTo)
                    updateParentSpinnerSelection(task.parentTaskId)
                    txtCancellationReason.setText(task.cancellationReason.orEmpty())
                    txtObservation.setText(task.notes)
                    val formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")
                    tvStatusChangeDate.text = task.statusChangeDate?.let {
                        getString(R.string.TextLastStatusChange, it.format(formatter))
                    }.orEmpty()
                    if (task.inProgressDate != null && task.inProgressDate != task.statusChangeDate) {
                        tvStatusChangeDate.append("\n" + getString(R.string.TextStartedAt, task.inProgressDate.format(formatter)))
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
                    updateEditFields()
                } else {
                    Toast.makeText(
                        this@TaskActivity,
                        getString(R.string.TextDataNoFound),
                        Toast.LENGTH_LONG
                    ).show()
                }
            } catch (e: Exception) {
                cleanScreen()
                Toast.makeText(this@TaskActivity, getString(R.string.TextLoadError), Toast.LENGTH_LONG).show()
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
        currentTask = null
        currentParent = null
        txtId.setText("")
        txtTitle.setText("")
        txtDescription.setText("")
        setupStatus()
        spPriority.setSelection(0)
        setupPeople()
        updateParentSpinnerSelection(null)
        txtCancellationReason.setText("")
        txtObservation.setText("")
        tvDueDate.text = ""
        tvStatusChangeDate.text = ""
        updateEditFields()
    }

    private fun isValidationData(): Boolean {
        return txtTitle.text.toString().trim().isNotBlank()
                && txtDescription.text.toString().trim().isNotBlank()
                && spStatus.selectedItem != null
                && spPriority.selectedItem != null
                && tvDueDate.text.toString().trim().isNotBlank()
                && txtObservation.text.toString().trim().isNotBlank()
                && spAssignTo.selectedItemPosition > 0
    }

    private fun saveTask() {
        if (isClosedTask()) return
        if (!isValidationData()) {
            Toast.makeText(this@TaskActivity, getString(R.string.TextIncompleteData), Toast.LENGTH_LONG).show()
            return
        }

        if (statuses.getOrNull(spStatus.selectedItemPosition) == TaskStatus.CANCELLED &&
            txtCancellationReason.text.toString().isBlank()) {
            Toast.makeText(this@TaskActivity, R.string.TextCancellationReasonRequired, Toast.LENGTH_LONG).show()
            return
        }

        val progressDialog = util.showProgressDialog(this, getString(R.string.TextSaving))
        lifecycleScope.launch {
            try {
                val dueDate = util.parseStringToDateModern(tvDueDate.text.toString(), "dd/MM/yyyy")
                    ?: throw IllegalArgumentException(getString(R.string.TextInvalidDueDate))
                val task = Task(
                    currentTask?.id ?: "",
                    txtTitle.text.toString().trim(),
                    txtDescription.text.toString().trim(),
                    dueDate,
                    currentTask?.creationDate ?: LocalDate.now(),
                    statuses[spStatus.selectedItemPosition],
                    spAssignTo.selectedItem.toString(),
                    priorities[spPriority.selectedItemPosition],
                    txtObservation.text.toString().trim(),
                    parentTasks.getOrNull(spParentTask.selectedItemPosition - 1)?.id,
                    txtCancellationReason.text.toString().trim()
                )

                val id = if (!isEditMode) {
                    taskViewModel.saveTask(task)
                } else {
                    taskViewModel.updateTask(task)
                    task.id
                }
                cleanScreen()
                Toast.makeText(
                    this@TaskActivity,
                    getString(R.string.TextSavedWithId, getString(R.string.TextSaveSuccess), id),
                    Toast.LENGTH_LONG
                ).show()
            } catch (e: Exception) {
                Toast.makeText(this@TaskActivity, if (e is IllegalArgumentException) e.message ?: getString(R.string.TextSaveError) else getString(R.string.TextSaveError), Toast.LENGTH_LONG).show()
            } finally {
                progressDialog.dismiss()
            }
        }
    }

    private fun deleteTask() {
        if (!isEditMode || isClosedTask()) return
        val id = txtId.text.toString().trim()
        if (id.isBlank()) return
        val progressDialog = util.showProgressDialog(this, getString(R.string.TextDeleting))
        lifecycleScope.launch {
            try {
                taskViewModel.removeTask(id)
                cleanScreen()
                Toast.makeText(
                    this@TaskActivity,
                    getString(R.string.TextDeleteSuccess),
                    Toast.LENGTH_LONG
                ).show()
            } catch (e: Exception) {
                Toast.makeText(this@TaskActivity, if (e is IllegalArgumentException) e.message ?: getString(R.string.TextDeleteError) else getString(R.string.TextDeleteError), Toast.LENGTH_LONG).show()
            } finally {
                progressDialog.dismiss()
            }
        }
    }
}
