package cr.ac.utn.taskmanager.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [TaskEntity::class], version = 2, exportSchema = false)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun taskDao(): TaskDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""CREATE TABLE tasks_new (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    title TEXT NOT NULL, description TEXT NOT NULL,
                    dueDate TEXT NOT NULL, creationDate TEXT NOT NULL,
                    status TEXT NOT NULL, assignedTo TEXT NOT NULL,
                    priority TEXT NOT NULL, notes TEXT NOT NULL,
                    parentTaskId TEXT, cancellationReason TEXT,
                    statusChangeDate TEXT, inProgressDate TEXT)""")
                db.execSQL("""INSERT INTO tasks_new (id, title, description, dueDate,
                    creationDate, status, assignedTo, priority, notes)
                    SELECT CAST(id AS INTEGER), title, description, dueDate,
                    creationDate, status, assignedTo, priority, notes FROM tasks
                    WHERE CAST(id AS INTEGER) > 0 AND CAST(CAST(id AS INTEGER) AS TEXT) = id""")
                db.execSQL("""INSERT INTO tasks_new (title, description, dueDate,
                    creationDate, status, assignedTo, priority, notes)
                    SELECT title, description, dueDate, creationDate,
                    status, assignedTo, priority, notes FROM tasks
                    WHERE CAST(id AS INTEGER) <= 0 OR CAST(CAST(id AS INTEGER) AS TEXT) != id""")
                db.execSQL("DROP TABLE tasks")
                db.execSQL("ALTER TABLE tasks_new RENAME TO tasks")
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "task_database"
                ).addMigrations(MIGRATION_1_2).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
