package dev.focusdown.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import dev.focusdown.app.domain.model.DefaultCategories

@Database(
    entities = [CategoryEntity::class, PresetEntity::class, SessionEntity::class],
    version = 2,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun presetDao(): PresetDao
    abstract fun sessionDao(): SessionDao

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
                    "facedown.db",
                )
                    // Pre-release: no shipped installs to preserve data for yet, so a schema
                    // bump just recreates the DB instead of needing a real Migration written
                    // for it. Replace this with real migrations once there's a release to
                    // support upgrading from.
                    .fallbackToDestructiveMigration()
                    .addCallback(SeedDefaultsCallback)
                    .build()
                    .also { instance = it }
            }
    }
}

/**
 * Seeds default categories and presets the moment the tables are created (fresh install, or
 * a destructive migration). Doing it here rather than lazily from a ViewModel means the very
 * first query the UI runs already sees them — no empty first screen.
 */
private object SeedDefaultsCallback : RoomDatabase.Callback() {
    override fun onCreate(db: SupportSQLiteDatabase) = seed(db)
    override fun onDestructiveMigration(db: SupportSQLiteDatabase) = seed(db)

    private fun seed(db: SupportSQLiteDatabase) {
        DefaultCategories.all.forEach {
            db.execSQL("INSERT OR IGNORE INTO categories (id, label) VALUES (?, ?)", arrayOf<Any>(it.id, it.label))
        }
        listOf(15, 25, 30, 45, 60).forEach {
            db.execSQL("INSERT OR IGNORE INTO presets (minutes) VALUES (?)", arrayOf<Any>(it))
        }
    }
}
