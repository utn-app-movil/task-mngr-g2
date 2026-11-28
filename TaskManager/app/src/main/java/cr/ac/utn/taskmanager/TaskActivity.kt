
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
    private lateinit var lblCancellationReason: TextView
    private lateinit var txtCancellationReason: EditText
    private lateinit var tvDueDate: TextView
    private lateinit var btnDueDate: ImageButton
    private var dueDay: Int = 0
    private var dueMonth: Int = 0
    private var dueYear: Int = 0
    private var isEditMode: Boolean = false
    private var peopleList: List<String> = emptyList()
    private var currentTask: Task? = null

    private var statusOptions: List<TaskStatus> = listOf(TaskStatus.PENDING)

    private var eligibleParents: List<Task> = emptyList()
    private var parentIds: List<String?> = listOf(null)
    private var pendingParentId: String? = null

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

        setupSpinners()
        setupAssignSpinner()
        observeEligibleParents()

        spStatus.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: AdapterView<*>?, view: View?, position: Int, id: Long
            ) {
                updateReasonVisibility()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        val btnSearch = findViewById<ImageButton>(R.id.btnSearch_Task)
        btnDueDate = findViewById(R.id.btnDueDate_Task)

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

    override fun onDateSet(
        view: android.widget.DatePicker?,
        year: Int,
        month: Int,
        dayOfMonth: Int
    ) {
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
        val isReadOnly = currentTask?.status?.isFinal() == true
        menu?.findItem(R.id.mnuSave)?.isVisible = !isReadOnly
        menu?.findItem(R.id.mnuDelete)?.isVisible = isEditMode
        return super.onPrepareOptionsMenu(menu)
    }

    private fun applyTaskFieldsState() {
        val isReadOnly = currentTask?.status?.isFinal() == true

        txtId.isEnabled = !isEditMode
        txtTitle.isEnabled = !isReadOnly
        txtDescription.isEnabled = !isReadOnly
        spStatus.isEnabled = !isReadOnly
        spPriority.isEnabled = !isReadOnly
        spAssignTo.isEnabled = !isReadOnly
        spParentTask.isEnabled = !isEditMode && !isReadOnly
        txtObservation.isEnabled = !isReadOnly
        txtCancellationReason.isEnabled = !isReadOnly
        btnDueDate.isEnabled = !isReadOnly

        invalidateOptionsMenu()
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
        refreshStatusSpinner(null)

        val priorityAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            TaskPriority.entries.toTypedArray()
        )
        priorityAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spPriority.adapter = priorityAdapter
    }

    private fun refreshStatusSpinner(current: TaskStatus?) {
        statusOptions = if (current == null) {
            listOf(TaskStatus.PENDING)
        } else {
            listOf(current) + current.allowedNext()
        }

        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            statusOptions
        )
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spStatus.adapter = adapter
        spStatus.setSelection(0)
        updateReasonVisibility()
    }

    private fun updateReasonVisibility() {
        val visibility = if (spStatus.selectedItem == TaskStatus.CANCELLED)
            View.VISIBLE else View.GONE

        lblCancellationReason.visibility = visibility
        txtCancellationReason.visibility = visibility
    }

    private fun setupAssignSpinner() {
        peopleList = util.loadPeopleFromAssets(this)

        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            peopleList
        )
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spAssignTo.adapter = adapter
    }

    private fun observeEligibleParents() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                taskViewModel.eligibleParentTasks.collect { parents ->
                    eligibleParents = parents
                    pendingParentId = selectedParentId()
                    refreshParentSpinner()
                }
            }
        }
    }

    private fun selectedParentId(): String? {
        return parentIds.getOrNull(spParentTask.selectedItemPosition)
    }

    private fun refreshParentSpinner() {
        val ids = mutableListOf<String?>(null)
        val labels = mutableListOf("Ninguna (Tarea Principal)")

        eligibleParents.forEach {
            ids.add(it.id)
            labels.add("${it.id} - ${it.title}")
        }

        val currentParent = currentTask?.parentId
        if (currentParent != null && currentParent !in ids) {
            ids.add(currentParent)
            labels.add("$currentParent (actual)")
        }

        parentIds = ids

        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            labels
        )
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spParentTask.adapter = adapter

        val index = ids.indexOf(pendingParentId)
        spParentTask.setSelection(if (index >= 0) index else 0)
    }

    private fun resetDate() {
        val calendar = Calendar.getInstance()
        dueYear = calendar.get(Calendar.YEAR)
        dueMonth = calendar.get(Calendar.MONTH) + 1
        dueDay = calendar.get(Calendar.DAY_OF_MONTH)
    }

    private fun showDatePickerDialog() {
        val datePickerDialog = DatePickerDialog(
            this,
            this,
            dueYear,
            dueMonth - 1,
            dueDay
        )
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
                    txtTitle.setText(task.title)
                    txtDescription.setText(task.description)

                    refreshStatusSpinner(task.status)

                    spPriority.setSelection(task.priority.ordinal)

                    val personIndex = peopleList.indexOf(task.assignedTo)
                    if (personIndex >= 0) {
                        spAssignTo.setSelection(personIndex)
                    }

                    txtObservation.setText(task.notes)
                    txtCancellationReason.setText(
                        task.cancellationReason ?: ""
                    )

                    tvDueDate.text = getDateFormatString(
                        task.dueDate.dayOfMonth,
                        task.dueDate.monthValue,
                        task.dueDate.year
                    )

                    dueDay = task.dueDate.dayOfMonth
                    dueMonth = task.dueDate.monthValue
                    dueYear = task.dueDate.year

                    pendingParentId = task.parentId
                    refreshParentSpinner()

                    applyTaskFieldsState()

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

    private fun getDateFormatString(
        dayOfMonth: Int,
        monthValue: Int,
        yearValue: Int
    ): String {
        return "${if (dayOfMonth < 10) "0" else ""}$dayOfMonth/${if (monthValue < 10) "0" else ""}$monthValue/$yearValue"
    }

    private fun cleanScreen() {
        currentTask = null
        resetDate()
        isEditMode = false

        txtId.setText("")
        txtTitle.setText("")
        txtDescription.setText("")

        refreshStatusSpinner(null)

        spPriority.setSelection(0)
        spAssignTo.setSelection(0)

        txtObservation.setText("")
        txtCancellationReason.setText("")
        tvDueDate.text = ""

        pendingParentId = null
        refreshParentSpinner()

        applyTaskFieldsState()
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
        if (currentTask?.status?.isFinal() == true) return

        if (!isValidationData()) {
            Toast.makeText(
                this,
                "Datos incompletos",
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
                this,
                "Fecha inválida",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val id = txtId.text.toString().trim()
        val title = txtTitle.text.toString().trim()
        val description = txtDescription.text.toString().trim()
        val status = spStatus.selectedItem as TaskStatus
        val priority = spPriority.selectedItem as TaskPriority
        val assignedTo = spAssignTo.selectedItem.toString()
        val notes = txtObservation.text.toString().trim()

        val reason = if (status == TaskStatus.CANCELLED)
            txtCancellationReason.text.toString().trim() else null

        val base = currentTask

        val task = if (isEditMode && base != null) {
            base.copy(
                title = title,
                description = description,
                dueDate = dueDate,
                status = status,
                assignedTo = assignedTo,
                priority = priority,
                notes = notes,
                cancellationReason = reason
            )
        } else {
            Task(
                id = id,
                title = title,
                description = description,
                dueDate = dueDate,
                creationDate = LocalDate.now(),
                status = status,
                assignedTo = assignedTo,
                priority = priority,
                notes = notes,
                parentId = selectedParentId(),
                cancellationReason = reason
            )
        }

        val progressDialog = util.showProgressDialog(
            this,
            getString(R.string.TextSaving)
        )

        val onComplete = {
            progressDialog.dismiss()
            cleanScreen()

            Toast.makeText(
                this,
                getString(R.string.TextSaveSuccess),
                Toast.LENGTH_LONG
            ).show()
        }

        val onError: (String) -> Unit = { msg ->
            progressDialog.dismiss()

            Toast.makeText(
                this,
                msg,
                Toast.LENGTH_LONG
            ).show()
        }

        lifecycleScope.launch {
            try {
                if (!isEditMode && taskViewModel.getTaskById(id) != null) {
                    progressDialog.dismiss()

                    Toast.makeText(
                        this@TaskActivity,
                        getString(R.string.TextDuplicateData),
                        Toast.LENGTH_LONG
                    ).show()

                    return@launch
                }

                if (isEditMode) {
                    taskViewModel.updateTask(task, onComplete, onError)
                } else {
                    taskViewModel.saveTask(task, onComplete, onError)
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

        val progressDialog = util.showProgressDialog(
            this,
            getString(R.string.TextDeleting)
        )

        taskViewModel.removeTask(id) {
            progressDialog.dismiss()
            cleanScreen()

            Toast.makeText(
                this,
                getString(R.string.TextDeleteSuccess),
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
