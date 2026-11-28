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
import java.time.format.DateTimeFormatter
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
    private lateinit var txtCancellationReason: EditText

    private lateinit var lblCancellationReason: TextView
    private lateinit var tvStatusChangeDate: TextView
    private lateinit var btnDueDate: ImageButton
    private var dueDay: Int = 0
    private var dueMonth: Int = 0
    private var dueYear: Int = 0
    private var isEditMode: Boolean = false
    private var isLocked: Boolean = false
    private lateinit var loadedTask: Task
    private var selectedParentId: Int = 0
    private var people: List<String> = listOf()
    private var eligibleParents: List<Task> = listOf()
    private var parentList: List<Task> = listOf()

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
        txtCancellationReason = findViewById(R.id.txtCancellationReason_Task)
        lblCancellationReason = findViewById(R.id.lblCancellationReason_Task)
        tvStatusChangeDate = findViewById(R.id.tvStatusChangeDate_Task)
        btnDueDate = findViewById(R.id.btnDueDate_Task)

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
        menu?.findItem(R.id.mnuSave)?.isVisible = !isLocked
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
        loadStatusSpinner(listOf(TaskStatus.PENDING), TaskStatus.PENDING)
        spStatus.isEnabled = false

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

        spStatus.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: AdapterView<*>?, view: View?, position: Int, id: Long
            ) {
                showCancellationReason()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {
            }
        }
    }

    private fun loadStatusSpinner(options: List<TaskStatus>, selected: TaskStatus) {
        val statusAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            options
        )
        statusAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spStatus.adapter = statusAdapter
        spStatus.setSelection(options.indexOf(selected))
    }

    private fun showCancellationReason() {
        if (spStatus.selectedItem == TaskStatus.CANCELLED) {
            lblCancellationReason.visibility = View.VISIBLE
            txtCancellationReason.visibility = View.VISIBLE
        } else {
            lblCancellationReason.visibility = View.GONE
            txtCancellationReason.visibility = View.GONE
        }
    }

    private fun isFinished(status: TaskStatus): Boolean {
        return status == TaskStatus.COMPLETED || status == TaskStatus.CANCELLED
    }

    private fun getAllowedStatuses(current: TaskStatus): List<TaskStatus> {
        if (current == TaskStatus.PENDING) {
            return listOf(TaskStatus.PENDING, TaskStatus.IN_PROGRESS, TaskStatus.CANCELLED)
        }
        if (current == TaskStatus.IN_PROGRESS) {
            return listOf(TaskStatus.IN_PROGRESS, TaskStatus.COMPLETED, TaskStatus.CANCELLED)
        }
        return listOf(current)
    }

    private fun enableFields(enabled: Boolean) {
        txtTitle.isEnabled = enabled
        txtDescription.isEnabled = enabled
        txtObservation.isEnabled = enabled
        txtCancellationReason.isEnabled = enabled
        spStatus.isEnabled = enabled
        spPriority.isEnabled = enabled
        spAssignTo.isEnabled = enabled
        btnDueDate.isEnabled = enabled
    }

    private fun observeEligibleParents() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                taskViewModel.eligibleParentTasks.collect { parents ->
                    eligibleParents = parents
                    if (!isEditMode) {
                        showParentList(parents)
                    }
                }
            }
        }
    }

    private fun showParentList(list: List<Task>) {
        parentList = list

        val parentOptions = mutableListOf("Ninguna (Tarea Principal)")
        for (parent in list) {
            parentOptions.add("${parent.id} - ${parent.title}")
        }

        val parentAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            parentOptions
        )
        parentAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spParentTask.adapter = parentAdapter

        updateParentSpinnerSelection()
    }

    private fun updateParentSpinnerSelection() {
        var position = 0
        for (i in parentList.indices) {
            if (parentList[i].id == selectedParentId) {
                position = i + 1
            }
        }
        spParentTask.setSelection(position)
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
        val taskNumber = id.trim().toIntOrNull()
        if (taskNumber == null) {
            showMessage("El Id debe ser un número")
            return
        }

        val progressDialog = util.showProgressDialog(this, getString(R.string.TextLoading))
        lifecycleScope.launch {
            try {
                val task = taskViewModel.getTaskById(taskNumber)
                if (task != null) {
                    loadedTask = task
                    isEditMode = true
                    isLocked = isFinished(task.status)
                    selectedParentId = task.parentTaskId

                    txtId.isEnabled = false
                    txtTitle.setText(task.title)
                    txtDescription.setText(task.description)

                    loadStatusSpinner(getAllowedStatuses(task.status), task.status)
                    spPriority.setSelection(task.priority.ordinal)

                    val personPosition = people.indexOf(task.assignedTo)
                    if (personPosition >= 0) {
                        spAssignTo.setSelection(personPosition)
                    }

                    txtObservation.setText(task.notes)
                    txtCancellationReason.setText(task.cancellationReason)

                    val dueDateStr = getDateFormatString(
                        task.dueDate.dayOfMonth,
                        task.dueDate.monthValue,
                        task.dueDate.year
                    )
                    tvDueDate.text = dueDateStr
                    dueDay = task.dueDate.dayOfMonth
                    dueMonth = task.dueDate.monthValue
                    dueYear = task.dueDate.year

                    val formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
                    tvStatusChangeDate.text =
                        "Último cambio de estado: " + task.statusChangeDate.format(formatter)

                    val parents = mutableListOf<Task>()
                    if (task.parentTaskId != 0) {
                        val parent = taskViewModel.getTaskById(task.parentTaskId)
                        if (parent != null) {
                            parents.add(parent)
                        }
                    }
                    showParentList(parents)
                    spParentTask.isEnabled = false

                    enableFields(!isLocked)
                    invalidateOptionsMenu()
                    if (isLocked) {
                        showMessage("Una tarea completada o cancelada no se puede modificar")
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

    private fun getDateFormatString(dayOfMonth: Int, monthValue: Int, yearValue: Int): String {
        return "${if (dayOfMonth < 10) "0" else ""}$dayOfMonth/${if (monthValue < 10) "0" else ""}$monthValue/$yearValue"
    }

    private fun cleanScreen() {
        resetDate()
        isEditMode = false
        isLocked = false
        selectedParentId = 0
        txtId.isEnabled = true
        txtId.setText("")
        txtTitle.setText("")
        txtDescription.setText("")
        loadStatusSpinner(listOf(TaskStatus.PENDING), TaskStatus.PENDING)
        spPriority.setSelection(0)
        spAssignTo.setSelection(0)
        txtObservation.setText("")
        txtCancellationReason.setText("")
        tvStatusChangeDate.text = ""
        tvDueDate.text = ""

        enableFields(true)
        spStatus.isEnabled = false
        spParentTask.isEnabled = true
        showParentList(eligibleParents)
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
        if (isLocked) {
            showMessage("Una tarea completada o cancelada no se puede modificar")
            return
        }

        if (!isValidationData()) {
            showMessage("Datos incompletos")
            return
        }

        val dueDate = util.parseStringToDateModern(
            tvDueDate.text.toString(),
            "dd/MM/yyyy"
        )
        if (dueDate == null) {
            showMessage("Fecha de vencimiento inválida")
            return
        }

        val selectedStatus = spStatus.selectedItem as TaskStatus
        val selectedPriority = spPriority.selectedItem as TaskPriority
        val reason = txtCancellationReason.text.toString().trim()

        if (isEditMode && selectedStatus != loadedTask.status) {

            if (selectedStatus == TaskStatus.IN_PROGRESS && dueDate.isBefore(LocalDate.now())) {
                showMessage("No se puede pasar a IN_PROGRESS: la fecha de vencimiento ya pasó")
                return
            }

            if (selectedStatus == TaskStatus.CANCELLED && reason.isBlank()) {
                showMessage("Debe indicar la razón de la cancelación")
                return
            }
        }

        var id = 0
        var creationDate = LocalDate.now()
        var statusChangeDate = LocalDateTime.now()
        var parentTaskId = 0
        var cancellationReason = ""
        var status = TaskStatus.PENDING

        if (isEditMode) {

            id = loadedTask.id
            creationDate = loadedTask.creationDate
            parentTaskId = loadedTask.parentTaskId
            cancellationReason = loadedTask.cancellationReason
            status = selectedStatus

            if (selectedStatus == loadedTask.status) {
                statusChangeDate = loadedTask.statusChangeDate
            }
            if (selectedStatus == TaskStatus.CANCELLED) {
                cancellationReason = reason
            }
        } else {
            val position = spParentTask.selectedItemPosition
            if (position > 0) {
                parentTaskId = parentList[position - 1].id
            }
        }

        val task = Task(
            id = id,
            title = txtTitle.text.toString().trim(),
            description = txtDescription.text.toString().trim(),
            dueDate = dueDate,
            creationDate = creationDate,
            status = status,
            assignedTo = spAssignTo.selectedItem.toString(),
            priority = selectedPriority,
            notes = txtObservation.text.toString().trim(),
            parentTaskId = parentTaskId,
            cancellationReason = cancellationReason,
            statusChangeDate = statusChangeDate
        )

        val progressDialog = util.showProgressDialog(this, getString(R.string.TextSaving))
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

    private fun deleteTask() {
        if (!isEditMode) return
        val progressDialog = util.showProgressDialog(this, getString(R.string.TextDeleting))
        taskViewModel.removeTask(loadedTask.id) {
            progressDialog.dismiss()
            cleanScreen()
            Toast.makeText(
                this@TaskActivity,
                getString(R.string.TextDeleteSuccess),
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun showMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
}