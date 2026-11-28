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
    private lateinit var txtCancellationReason: EditText
    private lateinit var lblCancellationReason: TextView
    private lateinit var tvStatusChangeDate: TextView
    private lateinit var tvDueDate: TextView
    private lateinit var btnSearch: ImageButton
    // Id que se muestra (y se guarda) para una tarea nueva
    private var nextTaskId: Int = 0
    private var dueDay: Int = 0
    private var dueMonth: Int = 0
    private var dueYear: Int = 0
    private var isEditMode: Boolean = false

    // Lista de personas que se cargan desde people.json
    private var peopleList: List<String> = emptyList()

    // Tareas pending o in progress que se pueden elegir como tarea padre
    private var eligibleParents: List<Task> = emptyList()

    // Tareas que se estan mostrando en el spinner de tarea padre
    private var parentOptions: List<Task> = emptyList()

    // Tarea que se cargo al buscar (null si es una tarea nueva)
    private var loadedTask: Task? = null
    private var loadedParent: Task? = null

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
        txtCancellationReason = findViewById(R.id.txtCancellationReason_Task)
        lblCancellationReason = findViewById(R.id.lblCancellationReason_Task)
        tvStatusChangeDate = findViewById(R.id.tvStatusChangeDate_Task)
        spAssignTo = findViewById(R.id.spAssignTo_Task)
        spParentTask = findViewById(R.id.spParentTask_Task)
        tvDueDate = findViewById(R.id.tvDueDate_Task)

        setupSpinners()
        observeEligibleParents()

        btnSearch = findViewById(R.id.btnSearch_Task)
        val btnDueDate = findViewById<ImageButton>(R.id.btnDueDate_Task)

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
        // Una tarea nueva siempre se inserta en estado PENDING
        setStatusOptions(listOf(TaskStatus.PENDING), TaskStatus.PENDING)

        val priorityAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            TaskPriority.entries.toTypedArray()
        )
        priorityAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spPriority.adapter = priorityAdapter

        // La persona asignada se escoge de la lista que viene de people.json
        peopleList = util.loadPeopleFromAssets(this)
        val peopleAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            peopleList
        )
        peopleAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spAssignTo.adapter = peopleAdapter

        // La razon de cancelacion solo se muestra cuando el estado es CANCELLED
        spStatus.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: AdapterView<*>?,
                view: View?,
                position: Int,
                id: Long
            ) {
                showCancellationReason()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {
            }
        }
        showCancellationReason()
    }

    // Llena el spinner de estado solo con los estados permitidos
    private fun setStatusOptions(options: List<TaskStatus>, selected: TaskStatus) {
        val statusAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            options
        )
        statusAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spStatus.adapter = statusAdapter
        spStatus.setSelection(options.indexOf(selected))
        spStatus.isEnabled = options.size > 1
    }

    private fun showCancellationReason() {
        val visibility = if (spStatus.selectedItem == TaskStatus.CANCELLED) View.VISIBLE else View.GONE
        lblCancellationReason.visibility = visibility
        txtCancellationReason.visibility = visibility
    }

    private fun observeEligibleParents() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                taskViewModel.eligibleParentTasks.collect { parents ->
                    eligibleParents = parents
                    refreshParentSpinner()
                }
            }
        }
    }

    private fun refreshParentSpinner() {
        // Se recuerda la seleccion actual para no perderla al refrescar la lista
        val currentParentId = if (isEditMode) loadedTask?.parentTaskId else getSelectedParentId()

        // Una tarea no puede ser padre de si misma
        val parents = eligibleParents.filter { it.id != loadedTask?.id }.toMutableList()

        // Si la tarea es una subtarea cuyo padre ya no esta pending o in progress, igual se muestra
        val currentParent = loadedParent
        if (currentParent != null && parents.none { it.id == currentParent.id }) {
            parents.add(currentParent)
        }
        parentOptions = parents

        val options = mutableListOf(getString(R.string.TextNoParent))
        for (parent in parents) {
            options.add("#${parent.id} - ${parent.title}")
        }

        val parentAdapter = ArrayAdapter(
            this@TaskActivity,
            android.R.layout.simple_spinner_item,
            options
        )
        parentAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spParentTask.adapter = parentAdapter

        updateParentSpinnerSelection(currentParentId)
    }

    private fun updateParentSpinnerSelection(parentId: Int?) {
        val index = parentOptions.indexOfFirst { it.id == parentId }
        spParentTask.setSelection(if (index >= 0) index + 1 else 0)
    }

    // Posicion 0 es "Ninguna", entonces la tarea padre esta en la posicion - 1
    private fun getSelectedParentId(): Int? {
        val position = spParentTask.selectedItemPosition
        return if (position > 0 && position - 1 < parentOptions.size) {
            parentOptions[position - 1].id
        } else {
            null
        }
    }

    // En una tarea nueva se muestra el id que se le va a asignar, sin poder modificarlo
    private fun showNextId() {
        txtId.isEnabled = false
        btnSearch.isEnabled = false
        lifecycleScope.launch {
            nextTaskId = taskViewModel.getNextId()
            txtId.setText(nextTaskId.toString())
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
        val idNumber = id.toIntOrNull()
        if (idNumber == null) {
            Toast.makeText(
                this@TaskActivity,
                getString(R.string.TextDataNoFound),
                Toast.LENGTH_LONG
            ).show()
            return
        }
        val progressDialog = util.showProgressDialog(this, getString(R.string.TextLoading))
        lifecycleScope.launch {
            try {
                val task = taskViewModel.getTaskById(idNumber)
                if (task != null) {
                    isEditMode = true
                    loadedTask = task
                    loadedParent = task.parentTaskId?.let { taskViewModel.getTaskById(it) }
                    txtId.isEnabled = false
                    txtTitle.setText(task.title)
                    txtDescription.setText(task.description)

                    // Solo se pueden escoger los estados permitidos desde el estado actual
                    setStatusOptions(task.status.availableStatuses(), task.status)
                    spPriority.setSelection(task.priority.ordinal)
                    spAssignTo.setSelection(peopleList.indexOf(task.assignedTo).coerceAtLeast(0))

                    // La tarea padre se define al crear la tarea
                    refreshParentSpinner()
                    spParentTask.isEnabled = false

                    txtObservation.setText(task.notes)
                    txtCancellationReason.setText(task.cancellationReason)
                    showCancellationReason()
                    tvStatusChangeDate.text = getString(
                        R.string.TextStatusChangeDate,
                        task.statusChangeDate.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
                    )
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

                    if (task.status.isClosed()) {
                        Toast.makeText(
                            this@TaskActivity,
                            getString(R.string.TextTaskClosed),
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

    private fun getDateFormatString(dayOfMonth: Int, monthValue: Int, yearValue: Int): String {
        return "${if (dayOfMonth < 10) "0" else ""}$dayOfMonth/${if (monthValue < 10) "0" else ""}$monthValue/$yearValue"
    }

    private fun cleanScreen() {
        resetDate()
        isEditMode = false
        loadedTask = null
        loadedParent = null
        txtId.setText("")
        showNextId()
        txtTitle.setText("")
        txtDescription.setText("")
        setStatusOptions(listOf(TaskStatus.PENDING), TaskStatus.PENDING)
        spPriority.setSelection(0)
        spAssignTo.setSelection(0)
        spParentTask.isEnabled = true
        refreshParentSpinner()
        spParentTask.setSelection(0)
        txtObservation.setText("")
        txtCancellationReason.setText("")
        showCancellationReason()
        tvStatusChangeDate.text = ""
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

    private fun saveTask() {
        if (!isValidationData()) {
            Toast.makeText(
                this@TaskActivity,
                getString(R.string.TextIncompleteData),
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val currentTask = loadedTask
        val selectedStatus = spStatus.selectedItem as TaskStatus

        // Una tarea completed o cancelled no se puede modificar
        if (currentTask != null && currentTask.status.isClosed()) {
            Toast.makeText(
                this@TaskActivity,
                getString(R.string.TextTaskClosed),
                Toast.LENGTH_LONG
            ).show()
            return
        }

        // Solo se permiten los cambios de estado definidos en TaskStatus
        if (currentTask != null && selectedStatus !in currentTask.status.availableStatuses()) {
            Toast.makeText(
                this@TaskActivity,
                getString(R.string.TextInvalidStatusChange),
                Toast.LENGTH_LONG
            ).show()
            return
        }

        // Al cancelar una tarea se debe indicar la razon
        val cancellationReason = txtCancellationReason.text.toString().trim()
        if (selectedStatus == TaskStatus.CANCELLED && cancellationReason.isBlank()) {
            Toast.makeText(
                this@TaskActivity,
                getString(R.string.TextCancellationReasonRequired),
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val dueDate = util.parseStringToDateModern(
            tvDueDate.text.toString(),
            "dd/MM/yyyy"
        )
        if (dueDate == null) {
            Toast.makeText(
                this@TaskActivity,
                getString(R.string.TextIncompleteData),
                Toast.LENGTH_LONG
            ).show()
            return
        }

        // No se puede mover a in progress si la fecha de vencimiento ya paso
        if (selectedStatus == TaskStatus.IN_PROGRESS
            && currentTask?.status != TaskStatus.IN_PROGRESS
            && dueDate.isBefore(LocalDate.now())
        ) {
            Toast.makeText(
                this@TaskActivity,
                getString(R.string.TextDueDateExpired),
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val progressDialog = util.showProgressDialog(this, getString(R.string.TextSaving))
        lifecycleScope.launch {
            try {
                val selectedPriority = spPriority.selectedItem as TaskPriority

                // Si cambia el estado se guarda la fecha y hora del cambio
                val statusChangeDate =
                    if (currentTask != null && currentTask.status == selectedStatus) {
                        currentTask.statusChangeDate
                    } else {
                        LocalDateTime.now()
                    }

                // El id es incremental: una tarea nueva usa el id que se muestra en pantalla
                val task = Task(
                    currentTask?.id ?: nextTaskId,
                    txtTitle.text.toString().trim(),
                    txtDescription.text.toString().trim(),
                    dueDate,
                    currentTask?.creationDate ?: LocalDate.now(),
                    selectedStatus,
                    spAssignTo.selectedItem?.toString() ?: "",
                    selectedPriority,
                    txtObservation.text.toString().trim(),
                    if (currentTask != null) currentTask.parentTaskId else getSelectedParentId(),
                    statusChangeDate,
                    if (selectedStatus == TaskStatus.CANCELLED) cancellationReason else ""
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
    }

    private fun deleteTask() {
        val id = txtId.text.toString().trim().toIntOrNull() ?: return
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