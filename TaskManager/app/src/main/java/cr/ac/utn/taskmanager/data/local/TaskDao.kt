package cr.ac.utn.taskmanager.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.LocalDateTime

@Dao
abstract class TaskDao {

    @Query("SELECT * FROM tasks")
    abstract fun getAllTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE status IN ('PENDING', 'IN_PROGRESS')")
    abstract fun getEligibleParentTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :idTask")
    abstract suspend fun getTaskById(idTask: String): TaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertTask(task: TaskEntity)

    @Update
    abstract suspend fun updateTask(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :idTask")
    abstract suspend fun deleteTaskById(idTask: String)

    @Insert
    abstract suspend fun insertHistory(entry: TaskStatusHistoryEntity)

    @Query("DELETE FROM task_status_history WHERE taskId = :idTask")
    abstract suspend fun deleteHistoryByTask(idTask: String)

    @Query("SELECT * FROM task_status_history WHERE taskId = :idTask ORDER BY changedAt DESC")
    abstract fun getHistoryByTask(idTask: String): Flow<List<TaskStatusHistoryEntity>>

    @Transaction
    open suspend fun insertTaskTracked(task: TaskEntity, changedAt: LocalDateTime) {
        insertTask(task)
        insertHistory(
            TaskStatusHistoryEntity(
                taskId = task.id,
                oldStatus = null,
                newStatus = task.status,
                changedAt = changedAt
            )
        )
    }

    @Transaction
    open suspend fun updateTaskTracked(task: TaskEntity, changedAt: LocalDateTime) {
        val old = getTaskById(task.id)
        updateTask(task)
        if (old != null && old.status != task.status) {
            insertHistory(
                TaskStatusHistoryEntity(
                    taskId = task.id,
                    oldStatus = old.status,
                    newStatus = task.status,
                    changedAt = changedAt
                )
            )
        }
    }

    @Transaction
    open suspend fun deleteTaskTracked(idTask: String) {
        deleteHistoryByTask(idTask)
        deleteTaskById(idTask)
    }
}