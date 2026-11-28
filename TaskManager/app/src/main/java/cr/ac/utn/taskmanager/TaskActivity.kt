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
    private lateinit var tvDueDate: TextView
    private lateinit var lblCancellationReason: TextView
    private lateinit var txtCancellationReason: EditText
    private lateinit var tvStatusChangeDate: TextView
    private var dueDay: Int = 0
    private var dueMonth: Int = 0
    private var dueYear: Int = 0
    private var isEditMode: Boolean = false
    private var originalTask: Task? = null
    private var parentTasks: List<Task> = emptyList()
    private var currentParentId: String? = null
    private var peopleList: List<String> = emptyList()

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
        spStatus.isEnabled = false
        showCancellationReason(false)
        observeEligibleParents()

        val btnSearch = findViewById<ImageButton>(R.id.btnSearch_Task)
        val btnDueDate = findViewById<ImageButton>(R.id.btnDueDate_Task)

        resetDate()
        val taskId = intent.getStringExtra(EXTRA_MESSAGE_ID)
        if (!taskId.isNullOrBlank()) {
            txtId.setText(taskId)
            searchTask(taskId)
        }else {
            loadNextId()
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

    private fun setupSpinners() {
        val statusAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            TaskStatus.entries.toTypedArray()
        )
        statusAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spStatus.adapter = statusAdapter

        val priorityAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            TaskPriority.entries.toTypedArray()
        )
        priorityAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spPriority.adapter = priorityAdapter

        peopleList = util.loadPeopleFromAssets(this)
        val peopleAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            peopleList
        )
        peopleAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spAssignTo.adapter = peopleAdapter

        spStatus.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                showCancellationReason(spStatus.selectedItem == TaskStatus.CANCELLED)
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {
            }
        }
    }

    private fun observeEligibleParents() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                taskViewModel.eligibleParentTasks.collect { parents ->

                    parentTasks = parents

                    val parentOptions = mutableListOf("Ninguna (Tarea Principal)")
                    for (parent in parents) {
                        parentOptions.add(parent.id + " - " + parent.title)
                    }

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
        val index = parentTasks.indexOfFirst { it.id == currentParentId }
        spParentTask.setSelection(index + 1)
    }

    private fun resetDate() {
        val calendar = Calendar.getInstance()
        dueYear = calendar.get(Calendar.YEAR)
        dueMonth = calendar.get(Calendar.MONTH) + 1
        dueDay = calendar.get(Calendar.DAY_OF_MONTH)
    }

    private fun showCancellationReason(show: Boolean) {
        val visibility = if (show) View.VISIBLE else View.GONE
        lblCancellationReason.visibility = visibility
        txtCancellationReason.visibility = visibility
    }

    private fun loadNextId() {
        lifecycleScope.launch {
            txtId.setText(taskViewModel.getNextId())
        }
    }

    private fun isValidStatusChange(oldStatus: TaskStatus, newStatus: TaskStatus): Boolean {
        if (oldStatus == newStatus) return true
        return when (oldStatus) {
            TaskStatus.PENDING ->
                newStatus == TaskStatus.IN_PROGRESS || newStatus == TaskStatus.CANCELLED
            TaskStatus.IN_PROGRESS ->
                newStatus == TaskStatus.COMPLETED || newStatus == TaskStatus.CANCELLED
            else -> false
        }
    }

    private fun isValidationRules(): Boolean {
        val newStatus = spStatus.selectedItem as TaskStatus
        val oldTask = originalTask

        if (oldTask != null) {
            if (oldTask.status == TaskStatus.COMPLETED || oldTask.status == TaskStatus.CANCELLED) {
                Toast.makeText(
                    this,
                    "Una tarea completada o cancelada no se puede modificar.",
                    Toast.LENGTH_LONG
                ).show()
                return false
            }
            if (!isValidStatusChange(oldTask.status, newStatus)) {
                Toast.makeText(
                    this,
                    "Cambio de estado no permitido.",
                    Toast.LENGTH_LONG
                ).show()
                return false
            }
            if (newStatus == TaskStatus.IN_PROGRESS && oldTask.status != TaskStatus.IN_PROGRESS) {
                val dueDate = util.parseStringToDateModern(tvDueDate.text.toString(), "dd/MM/yyyy")
                if (dueDate != null && dueDate.isBefore(LocalDate.now())) {
                    Toast.makeText(
                        this,
                        "No puede pasar a IN_PROGRESS: la fecha de vencimiento ya pasó.",
                        Toast.LENGTH_LONG
                    ).show()
                    return false
                }
            }
        }

        if (newStatus == TaskStatus.CANCELLED
            && txtCancellationReason.text.toString().trim().isBlank()) {
            Toast.makeText(
                this,
                "Debe indicar la razón de la cancelación.",
                Toast.LENGTH_LONG
            ).show()
            return false
        }
        return true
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
                    originalTask = task
                    spStatus.isEnabled = true
                    spParentTask.isEnabled = false
                    currentParentId = task.parentId
                    updateParentSpinnerSelection()
                    spAssignTo.setSelection(peopleList.indexOf(task.assignedTo).coerceAtLeast(0))
                    txtCancellationReason.setText(task.cancellationReason)
                    tvStatusChangeDate.text = "Último cambio de estado: " +
                            task.statusChangeDate.toString().replace("T", " ")
                    txtId.isEnabled = false
                    txtTitle.setText(task.title)
                    txtDescription.setText(task.description)
                    spStatus.setSelection(task.status.ordinal)
                    spPriority.setSelection(task.priority.ordinal)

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
        originalTask = null
        currentParentId = null
        spStatus.isEnabled = false
        spParentTask.isEnabled = true
        txtCancellationReason.setText("")
        tvStatusChangeDate.text = ""
        showCancellationReason(false)
        updateParentSpinnerSelection()
        txtId.isEnabled = true
        txtId.setText("")
        txtTitle.setText("")
        txtDescription.setText("")
        spStatus.setSelection(0)
        spPriority.setSelection(0)
        spAssignTo.setSelection(0)
        txtObservation.setText("")
        tvDueDate.text = ""
        loadNextId()
        invalidateOptionsMenu()
    }

    private fun isValidationData(): Boolean {
        return txtId.text.toString().trim().isNotBlank()
                && txtTitle.text.toString().trim().isNotBlank()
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
        if (!isValidationRules()) return

        val progressDialog = util.showProgressDialog(this, getString(R.string.TextSaving))
        lifecycleScope.launch {
            try {
                val existingTask = taskViewModel.getTaskById(txtId.text.toString().trim())
                if (existingTask != null && !isEditMode) {
                    progressDialog.dismiss()
                    Toast.makeText(
                        this@TaskActivity,
                        getString(R.string.TextDuplicateData),
                        Toast.LENGTH_LONG
                    ).show()
                } else {
                    val oldTask = originalTask
                    val dueDate = util.parseStringToDateModern(
                        tvDueDate.text.toString(),
                        "dd/MM/yyyy"
                    )

                    val taskId = if (oldTask == null) {
                        taskViewModel.getNextId()
                    } else {
                        txtId.text.toString().trim()
                    }
                    val selectedStatus = if (oldTask == null) {
                        TaskStatus.PENDING
                    } else {
                        spStatus.selectedItem as TaskStatus
                    }
                    val selectedPriority = spPriority.selectedItem as TaskPriority

                    val parentId: String? = if (oldTask != null) {
                        oldTask.parentId
                    } else if (spParentTask.selectedItemPosition > 0) {
                        parentTasks[spParentTask.selectedItemPosition - 1].id
                    } else {
                        null
                    }

                    val cancellationReason = if (selectedStatus == TaskStatus.CANCELLED) {
                        txtCancellationReason.text.toString().trim()
                    } else {
                        ""
                    }

                    val statusChangeDate = if (oldTask == null || oldTask.status != selectedStatus) {
                        LocalDateTime.now()
                    } else {
                        oldTask.statusChangeDate
                    }

                    val task = Task(
                        taskId,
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
                        cancellationReason,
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