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
import java.time.LocalDateTime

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
    private lateinit var tvDueDate: TextView

    private var dueDay: Int = 0
    private var dueMonth: Int = 0
    private var dueYear: Int = 0
    private var isEditMode: Boolean = false
    private var originalStatus: TaskStatus = TaskStatus.PENDING
    private var eligibleParents: List<Task> = emptyList()
    private var selectedParentId: Int? = null
    private var selectedTaskId: Int = 0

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
        txtId.isEnabled = false

        txtTitle = findViewById(R.id.txtTitle_Task)
        txtDescription = findViewById(R.id.txtDescription_Task)
        spStatus = findViewById(R.id.spStatus_Task)
        spPriority = findViewById(R.id.spPriority_Task)
        txtObservation = findViewById(R.id.txtObservation_Task)
        txtCancellationReason = findViewById(R.id.txtCancellationReason_Task)
        spAssignTo = findViewById(R.id.spAssignTo_Task)
        spParentTask = findViewById(R.id.spParentTask_Task)
        tvDueDate = findViewById(R.id.tvDueDate_Task)

        setupSpinners()
        observeEligibleParents()

        val btnSearch = findViewById<ImageButton>(R.id.btnSearch_Task)
        val btnDueDate = findViewById<ImageButton>(R.id.btnDueDate_Task)

        btnSearch.isEnabled = false

        resetDate()

        val taskId = intent.getIntExtra(EXTRA_MESSAGE_ID, 0)

        if (taskId != 0) {
            searchTask(taskId)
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

        tvDueDate.text = getDateFormatString(
            dueDay,
            dueMonth,
            dueYear
        )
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
        updateStatusSpinner()

        val priorityAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            TaskPriority.entries.toTypedArray()
        )

        priorityAdapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        spPriority.adapter = priorityAdapter

        val peopleAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            util.loadPeopleFromAssets(this)
        )

        peopleAdapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        spAssignTo.adapter = peopleAdapter
    }

    private fun updateStatusSpinner() {
        val statusOptions = mutableListOf(originalStatus)

        if (isEditMode) {
            if (originalStatus == TaskStatus.PENDING) {
                statusOptions.add(TaskStatus.IN_PROGRESS)
                statusOptions.add(TaskStatus.CANCELLED)

            } else if (originalStatus == TaskStatus.IN_PROGRESS) {
                statusOptions.add(TaskStatus.COMPLETED)
                statusOptions.add(TaskStatus.CANCELLED)
            }
        }

        val statusAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            statusOptions
        )

        statusAdapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        spStatus.adapter = statusAdapter
        spStatus.setSelection(0)

        spStatus.isEnabled = isEditMode &&
                originalStatus != TaskStatus.COMPLETED &&
                originalStatus != TaskStatus.CANCELLED
    }

    private fun observeEligibleParents() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {

                taskViewModel.eligibleParentTasks.collect { parents ->

                    eligibleParents = parents

                    val parentOptions = mutableListOf(
                        "Ninguna (Tarea Principal)"
                    )

                    parents.map {
                        parentOptions.add(it.title)
                    }

                    val parentAdapter = ArrayAdapter(
                        this@TaskActivity,
                        android.R.layout.simple_spinner_item,
                        parentOptions
                    )

                    parentAdapter.setDropDownViewResource(
                        android.R.layout.simple_spinner_dropdown_item
                    )

                    spParentTask.adapter = parentAdapter

                    updateParentSpinnerSelection()
                }
            }
        }
    }

    private fun updateParentSpinnerSelection() {
        spParentTask.setSelection(0)

        for (i in 0 until eligibleParents.size) {
            if (eligibleParents[i].id == selectedParentId) {
                spParentTask.setSelection(i + 1)
            }
        }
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

    private fun searchTask(id: Int) {
        if (id == 0) return

        val progressDialog = util.showProgressDialog(
            this,
            getString(R.string.TextLoading)
        )

        lifecycleScope.launch {
            try {

                val task = taskViewModel.getTaskById(id)

                if (task != null) {

                    isEditMode = true
                    selectedTaskId = task.id

                    txtId.setText(task.id.toString())
                    txtId.isEnabled = false

                    txtTitle.setText(task.title)
                    txtDescription.setText(task.description)

                    originalStatus = task.status
                    updateStatusSpinner()

                    spPriority.setSelection(task.priority.ordinal)

                    val people = util.loadPeopleFromAssets(
                        this@TaskActivity
                    )

                    spAssignTo.setSelection(
                        people.indexOf(task.assignedTo)
                    )

                    selectedParentId = task.parentId
                    updateParentSpinnerSelection()

                    txtObservation.setText(task.notes)

                    txtCancellationReason.setText(
                        task.cancellationReason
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
        resetDate()

        isEditMode = false
        selectedTaskId = 0
        originalStatus = TaskStatus.PENDING

        txtId.isEnabled = false
        txtId.setText("")

        txtTitle.setText("")
        txtDescription.setText("")

        updateStatusSpinner()

        spPriority.setSelection(0)
        spAssignTo.setSelection(0)

        selectedParentId = null
        spParentTask.setSelection(0)

        txtObservation.setText("")
        txtCancellationReason.setText("")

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

        if (isEditMode) {

            val newStatus = spStatus.selectedItem as TaskStatus

            if (originalStatus == TaskStatus.COMPLETED ||
                originalStatus == TaskStatus.CANCELLED) {

                Toast.makeText(
                    this@TaskActivity,
                    getString(R.string.TextTaskClosed),
                    Toast.LENGTH_LONG
                ).show()

                return
            }

            if ((originalStatus == TaskStatus.PENDING &&
                        newStatus == TaskStatus.COMPLETED) ||
                (originalStatus == TaskStatus.IN_PROGRESS &&
                        newStatus == TaskStatus.PENDING)) {

                Toast.makeText(
                    this@TaskActivity,
                    getString(R.string.TextInvalidStatus),
                    Toast.LENGTH_LONG
                ).show()

                return
            }
        }

        if (isEditMode &&
            spStatus.selectedItem == TaskStatus.CANCELLED &&
            txtCancellationReason.text.toString().trim().isBlank()) {

            Toast.makeText(
                this@TaskActivity,
                getString(R.string.TextCancellationRequired),
                Toast.LENGTH_LONG
            ).show()

            return
        }

        if (!isValidationData()) {

            Toast.makeText(
                this@TaskActivity,
                "Datos incompletos",
                Toast.LENGTH_LONG
            ).show()

            return
        }

        if (isEditMode &&
            originalStatus == TaskStatus.PENDING &&
            spStatus.selectedItem == TaskStatus.IN_PROGRESS) {

            val dueDate = util.parseStringToDateModern(
                tvDueDate.text.toString(),
                "dd/MM/yyyy"
            )

            if (dueDate != null && dueDate < LocalDate.now()) {

                Toast.makeText(
                    this@TaskActivity,
                    getString(R.string.TextExpiredTask),
                    Toast.LENGTH_LONG
                ).show()

                return
            }
        }

        val progressDialog = util.showProgressDialog(
            this,
            getString(R.string.TextSaving)
        )

        lifecycleScope.launch {
            try {

                val existingTask = if (isEditMode) {
                    taskViewModel.getTaskById(selectedTaskId)
                } else {
                    null
                }

                val dueDate = util.parseStringToDateModern(
                    tvDueDate.text.toString(),
                    "dd/MM/yyyy"
                )

                val selectedStatus = if (!isEditMode) {
                    TaskStatus.PENDING
                } else {
                    spStatus.selectedItem as TaskStatus
                }

                val selectedPriority =
                    spPriority.selectedItem as TaskPriority

                val parentPosition = spParentTask.selectedItemPosition

                val parentId = if (parentPosition > 0) {
                    eligibleParents[parentPosition - 1].id
                } else {
                    null
                }

                if (parentId == selectedTaskId) {

                    progressDialog.dismiss()

                    Toast.makeText(
                        this@TaskActivity,
                        getString(R.string.TextInvalidParent),
                        Toast.LENGTH_LONG
                    ).show()

                } else {

                    val statusChangeDate = if (isEditMode &&
                        originalStatus != selectedStatus) {

                        LocalDateTime.now()

                    } else {
                        existingTask?.statusChangeDate
                    }

                    val task = Task(
                        selectedTaskId,
                        txtTitle.text.toString().trim(),
                        txtDescription.text.toString().trim(),
                        LocalDate.of(
                            dueDate?.year!!,
                            dueDate.month!!,
                            dueDate.dayOfMonth
                        ),
                        existingTask?.creationDate ?: LocalDate.now(),
                        selectedStatus,
                        spAssignTo.selectedItem?.toString() ?: "",
                        selectedPriority,
                        txtObservation.text.toString().trim(),
                        parentId,
                        if (selectedStatus == TaskStatus.CANCELLED) {
                            txtCancellationReason.text.toString().trim()
                        } else {
                            ""
                        },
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
                        taskViewModel.saveTask(
                            task,
                            onCompleteCallback
                        )
                    } else {
                        taskViewModel.updateTask(
                            task,
                            onCompleteCallback
                        )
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

        val id = selectedTaskId

        if (id == 0) return

        val progressDialog = util.showProgressDialog(
            this,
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