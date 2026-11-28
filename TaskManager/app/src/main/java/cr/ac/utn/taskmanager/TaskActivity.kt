package cr.ac.utn.taskmanager

import android.app.DatePickerDialog
import androidx.appcompat.app.AlertDialog
import android.text.InputType
import android.os.Bundle
import android.view.Menu
import android.view.View
import android.widget.AdapterView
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

class TaskActivity : AppCompatActivity(), DatePickerDialog.OnDateSetListener {

    private lateinit var txtId: TextView
    private lateinit var txtTitle: EditText
    private lateinit var txtDescription: EditText
    private lateinit var tvStatus: TextView
    private lateinit var spStatus: Spinner
    private lateinit var txtCancellationReason: EditText
    private lateinit var lblCancellationReason: TextView
    private var currentTask: Task? = null
    private var eligibleParents: List<Task> = emptyList()
    private var parentIds: List<String?> = listOf(null)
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
        tvStatus = findViewById(R.id.tvStatus_Task)
        spStatus = findViewById(R.id.spStatus_Task)
        txtCancellationReason = findViewById(R.id.txtCancellationReason_Task)
        lblCancellationReason = findViewById(R.id.lblCancellationReason_Task)
        spStatus.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                updateCancellationVisibility()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {
                updateCancellationVisibility()
            }
        }
        configureStatus()
        spPriority = findViewById(R.id.spPriority_Task)
        txtObservation = findViewById(R.id.txtObservation_Task)
        spAssignTo = findViewById(R.id.spAssignTo_Task)
        spParentTask = findViewById(R.id.spParentTask_Task)
        tvDueDate = findViewById(R.id.tvDueDate_Task)

        setupSpinners()
        updateParentSpinnerSelection(null)
        observeEligibleParents()

        val btnSearch = findViewById<ImageButton>(R.id.btnSearch_Task)
        val btnDueDate = findViewById<ImageButton>(R.id.btnDueDate_Task)

        resetDate()
        val taskId = intent.getStringExtra(EXTRA_MESSAGE_ID)
        if (!taskId.isNullOrBlank()) {
            txtId.text = taskId
            searchTask(taskId)
        }

        btnSearch.setOnClickListener {
            val input = EditText(this)
            input.inputType = InputType.TYPE_CLASS_NUMBER
            input.hint = "ID"
            AlertDialog.Builder(this)
                .setTitle("Buscar tarea")
                .setView(input)
                .setPositiveButton("Buscar") { _, _ ->
                    searchTask(input.text.toString().trim())
                }
                .setNegativeButton("Cancelar", null)
                .show()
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
        val editable = currentTask?.status != TaskStatus.COMPLETED && currentTask?.status != TaskStatus.CANCELLED
        menu?.findItem(R.id.mnuSave)?.isVisible = editable
        menu?.findItem(R.id.mnuDelete)?.isVisible = isEditMode && editable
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

    private fun configureStatus() {
        val status = currentTask?.status ?: TaskStatus.PENDING
        val options = when (status) {
            TaskStatus.PENDING -> listOf(TaskStatus.PENDING, TaskStatus.IN_PROGRESS, TaskStatus.CANCELLED)
            TaskStatus.IN_PROGRESS -> listOf(TaskStatus.IN_PROGRESS, TaskStatus.COMPLETED, TaskStatus.CANCELLED)
            else -> listOf(status)
        }
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, options)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spStatus.adapter = adapter
        spStatus.setSelection(0)
        tvStatus.text = status.name
        tvStatus.visibility = if (isEditMode) View.GONE else View.VISIBLE
        spStatus.visibility = if (isEditMode) View.VISIBLE else View.GONE
        updateCancellationVisibility()
    }

    private fun updateCancellationVisibility() {
        val visible = isEditMode

        lblCancellationReason.visibility =
            if (visible) View.VISIBLE else View.GONE

        txtCancellationReason.visibility =
            if (visible) View.VISIBLE else View.GONE
    }

    private fun setupSpinners() {
        val priorityAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            TaskPriority.entries.toTypedArray()
        )
        priorityAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spPriority.adapter = priorityAdapter

        val peopleAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            util.loadPeopleFromAssets(this)
        )
        peopleAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spAssignTo.adapter = peopleAdapter
    }
    private fun observeEligibleParents() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                taskViewModel.eligibleParentTasks.collect { parents ->
                    val selectedId = parentIds.getOrNull(spParentTask.selectedItemPosition)
                    eligibleParents = parents
                    updateParentSpinnerSelection(selectedId)
                }
            }
        }
    }

    private fun updateParentSpinnerSelection(
        selectedId: String? = currentTask?.parentTaskId
    ) {
        val parents = eligibleParents.filter {
            it.id != currentTask?.id &&
                    (it.status == TaskStatus.PENDING ||
                            it.status == TaskStatus.IN_PROGRESS)
        }
        val ids = mutableListOf<String?>(null)
        val options = mutableListOf("Ninguna (Tarea Principal)")

        for (parent in parents) {
            ids.add(parent.id)
            options.add("${parent.id} - ${parent.title}")
        }

        // Conservar una relación existente aunque su padre haya finalizado.
        val savedParentId = currentTask?.parentTaskId
        if (savedParentId != null &&
            savedParentId != currentTask?.id &&
            savedParentId !in ids) {
            ids.add(savedParentId)
            options.add("$savedParentId - Tarea padre actual")
        }

        parentIds = ids
        val adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_item, options
        )
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spParentTask.adapter = adapter
        spParentTask.setSelection(parentIds.indexOf(selectedId).coerceAtLeast(0))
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
                    txtId.text = task.id

                    txtTitle.setText(task.title)
                    txtDescription.setText(task.description)
                    currentTask = task
                    updateParentSpinnerSelection()
                    configureStatus()
                    txtCancellationReason.setText(task.cancellationReason)
                    for (i in 0 until spAssignTo.count) {
                        if (spAssignTo.getItemAtPosition(i).toString() == task.assignedTo) {
                            spAssignTo.setSelection(i)
                            break
                        }
                    }
                    setFieldsEnabled(task.status != TaskStatus.COMPLETED && task.status != TaskStatus.CANCELLED)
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

    private fun setFieldsEnabled(enabled: Boolean) {
        spStatus.isEnabled = enabled
        txtCancellationReason.isEnabled = enabled
        txtTitle.isEnabled = enabled
        txtDescription.isEnabled = enabled
        spPriority.isEnabled = enabled
        spAssignTo.isEnabled = enabled
        spParentTask.isEnabled = enabled
        txtObservation.isEnabled = enabled
        findViewById<ImageButton>(R.id.btnDueDate_Task).isEnabled = enabled
    }

    private fun cleanScreen() {
        resetDate()
        isEditMode = false



        txtId.text = "Automático"
        txtTitle.setText("")
        txtDescription.setText("")
        currentTask = null
        updateParentSpinnerSelection(null)
        configureStatus()
        txtCancellationReason.setText("")
        setFieldsEnabled(true)
        spPriority.setSelection(0)
        spAssignTo.setSelection(0)
        txtObservation.setText("")
        tvDueDate.text = ""
        invalidateOptionsMenu()
    }

    private fun isValidationData(): Boolean {
        return txtTitle.text.toString().trim().isNotBlank()
                && txtDescription.text.toString().trim().isNotBlank()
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

        val progressDialog = util.showProgressDialog(this, getString(R.string.TextSaving))
        lifecycleScope.launch {
            try {
                val dueDate = util.parseStringToDateModern(
                    tvDueDate.text.toString(),
                    "dd/MM/yyyy"
                )
                val selectedStatus = if (isEditMode) {
                    spStatus.selectedItem as? TaskStatus ?: currentTask!!.status
                } else TaskStatus.PENDING
                val reason = txtCancellationReason.text.toString().trim()
                require(selectedStatus != TaskStatus.CANCELLED || reason.isNotBlank()) {
                    "Debe indicar la razón de cancelación"
                }
                val selectedPriority = spPriority.selectedItem as TaskPriority
                require(
                    !isEditMode ||
                            parentIds.getOrNull(spParentTask.selectedItemPosition) != currentTask?.id
                ) {
                    "Una tarea no puede ser su propia tarea padre"
                }
                val task = Task(
                    if (isEditMode) txtId.text.toString().trim() else "",
                    txtTitle.text.toString().trim(),
                    txtDescription.text.toString().trim(),
                    LocalDate.of(
                        dueDate?.year!!,
                        dueDate.month!!,
                        dueDate.dayOfMonth
                    ),
                    currentTask?.creationDate ?: LocalDate.now(),
                    selectedStatus,
                    spAssignTo.selectedItem?.toString() ?: "",
                    selectedPriority,
                    txtObservation.text.toString().trim(),
                    parentTaskId = parentIds.getOrNull(spParentTask.selectedItemPosition),
                    cancellationReason = if (selectedStatus == TaskStatus.CANCELLED) reason else "",
                    statusChangeDate = currentTask?.statusChangeDate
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

                val onErrorCallback: (Exception) -> Unit = { error ->
                    progressDialog.dismiss()
                    Toast.makeText(this@TaskActivity, error.message ?: "Error al guardar", Toast.LENGTH_LONG).show()
                }

                if (!isEditMode) {
                    taskViewModel.saveTask(task, onErrorCallback, onCompleteCallback)
                } else {
                    taskViewModel.updateTask(task, onErrorCallback, onCompleteCallback)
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
        if (!isEditMode) return
        val id = txtId.text.toString().trim()
        if (id.isBlank()) return
        val progressDialog = util.showProgressDialog(this, getString(R.string.TextDeleting))
        taskViewModel.removeTask(id, { error ->
            progressDialog.dismiss()
            Toast.makeText(this@TaskActivity, error.message ?: "Error al eliminar", Toast.LENGTH_LONG).show()
        }) {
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
