
package cr.ac.utn.taskmanager.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import androidx.room.Transaction

@Dao
interface TaskDao {

    @Query("SELECT * FROM tasks")
    fun getAllTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :idTask")
    suspend fun getTaskById(idTask: String): TaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity)

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :idTask")
    suspend fun deleteTaskById(idTask: String)

    @Query("""
        SELECT * FROM tasks
        WHERE status IN ('PENDING', 'IN_PROGRESS')
    """)
    fun getEligibleParentTasks(): Flow<List<TaskEntity>>

    @Query("SELECT COALESCE(MAX(CAST(id AS INTEGER)), 0) FROM tasks")
    suspend fun getMaxTaskId(): Long

    @Transaction
    suspend fun insertTaskWithIncrementalId(task: TaskEntity): String {
        val nextId = getMaxTaskId() + 1
        val newTask = task.copy(id = nextId.toString())

        insertTask(newTask)

        return newTask.id
    }
}
