package dev.focusdown.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import dev.focusdown.app.domain.model.DefaultCategories
import dev.focusdown.app.widget.WidgetUpdates

@Database(
    entities = [CategoryEntity::class, PresetEntity::class, SessionEntity::class, GoalDayEntity::class],
    version = 5,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun presetDao(): PresetDao
    abstract fun sessionDao(): SessionDao
    abstract fun goalDayDao(): GoalDayDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        /**
         * Classic double-checked-locking singleton: whether this is called from the
         * ViewModel or the Service, both end up pointing at the same underlying database,
         * so writes from one are immediately visible as Flow emissions in the other.
         */
        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "flipfocus.db",
                )
                    // Real migrations from version 2 on, so history survives upgrades. The
                    // destructive fallback only covers the pre-release v1 schema, which no
                    // install should still be on.
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .fallbackToDestructiveMigration()
                    .addCallback(SeedDefaultsCallback)
                    .build()
                    .also {
                        instance = it
                        // Home-screen widgets show stats, so they follow every history change.
                        WidgetUpdates.watch(context, it)
                    }
            }
    }
}

/**
 * Seeds default categories and presets the moment the tables are created (fresh install, or
 * a destructive migration). Doing it here rather than lazily from a ViewModel means the very
 * first query the UI runs already sees them — no empty first screen.
 */
/**
 * v2 → v3: categories gain a `position` column for drag-to-reorder. Existing categories are
 * numbered in their current (creation) order, so nothing visibly moves on upgrade.
 */
private val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE categories ADD COLUMN position INTEGER NOT NULL DEFAULT 0")
        db.execSQL(
            "UPDATE categories SET position = " +
                "(SELECT COUNT(*) FROM categories AS earlier WHERE earlier.rowid < categories.rowid)",
        )
    }
}

/** v3 → v4: each day's daily goal, saved as it was at the time. */
private val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS goal_days (date TEXT NOT NULL, goalSeconds INTEGER NOT NULL, PRIMARY KEY(date))")
    }
}

/** v4 → v5: sessions keep when they ended, and which Pomodoro they were a round of. */
private val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE sessions ADD COLUMN endedAtEpochMillis INTEGER")
        db.execSQL("ALTER TABLE sessions ADD COLUMN pomodoroId INTEGER")
    }
}

private object SeedDefaultsCallback : RoomDatabase.Callback() {
    override fun onCreate(db: SupportSQLiteDatabase) = seed(db)
    override fun onDestructiveMigration(db: SupportSQLiteDatabase) = seed(db)

    private fun seed(db: SupportSQLiteDatabase) {
        DefaultCategories.all.forEachIndexed { index, it ->
            db.execSQL(
                "INSERT OR IGNORE INTO categories (id, label, position) VALUES (?, ?, ?)",
                arrayOf<Any>(it.id, it.label, index),
            )
        }
        listOf(15, 25, 30, 45, 60).forEach {
            db.execSQL("INSERT OR IGNORE INTO presets (minutes) VALUES (?)", arrayOf<Any>(it))
        }
    }
}
