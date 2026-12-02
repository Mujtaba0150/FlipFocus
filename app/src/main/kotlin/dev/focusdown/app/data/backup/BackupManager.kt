package dev.focusdown.app.data.backup

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import dev.focusdown.app.data.local.AppDatabase
import dev.focusdown.app.data.goals.GoalHistory
import dev.focusdown.app.data.repository.BackupGoalDay
import dev.focusdown.app.data.repository.BackupSession
import dev.focusdown.app.data.repository.BackupSnapshot
import dev.focusdown.app.data.repository.SessionRepository
import dev.focusdown.app.domain.model.SessionCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import dev.focusdown.app.R

/**
 * Export / import / auto-backup. Files are read and written through the Storage Access
 * Framework, so "online backup" works with whatever the person picks — a local folder, or a
 * cloud provider exposed as a document provider (Google Drive, Nextcloud, OneDrive, …) —
 * without this app needing any accounts or API keys of its own.
 */
class BackupManager(private val context: Context) {

    private val repository = SessionRepository(AppDatabase.getInstance(context))
    private val goalHistory = GoalHistory(context)

    /** Up to date, goal days included. */
    private suspend fun snapshot() = goalHistory.saveUpToToday().let { repository.snapshot() }

    suspend fun exportJson(target: Uri) = withContext(Dispatchers.IO) {
        val json = encode(snapshot())
        writeText(target, json)
    }

    suspend fun exportCsv(target: Uri) = withContext(Dispatchers.IO) {
        val snapshot = snapshot()
        val labels = snapshot.categories.associate { it.id to it.label }
        val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
        val csv = buildString {
            appendLine("started_at,ended_at,duration_minutes,duration_seconds,pickups,category,pomodoro,notes")
            snapshot.sessions.forEach { s ->
                val started = Instant.ofEpochMilli(s.startedAtEpochMillis).atZone(ZoneId.systemDefault()).format(formatter)
                val ended = s.endedAtEpochMillis?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).format(formatter) }
                append(started).append(',')
                append(ended.orEmpty()).append(',')
                append("%.2f".format(s.focusedSeconds / 60.0)).append(',')
                append(s.focusedSeconds).append(',')
                append(s.pickupCount).append(',')
                append(csvField(s.categoryId?.let { labels[it] ?: it }.orEmpty())).append(',')
                // The Pomodoro's start time: rounds of the same one share it.
                append(s.pomodoroId?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).format(formatter) }.orEmpty()).append(',')
                appendLine(csvField(s.notes.orEmpty()))
            }
        }
        writeText(target, csv)
    }

    /** @return number of sessions added. Throws on unreadable or invalid files. */
    suspend fun importJson(source: Uri): Int = withContext(Dispatchers.IO) {
        val text = context.contentResolver.openInputStream(source)?.use { it.bufferedReader().readText() }
            ?: error(context.getString(R.string.error_open_file))
        repository.mergeBackup(decode(text))
    }

    /**
     * Writes the full backup into [folderUri] (a tree URI the person picked), overwriting the
     * previous one. Called after every recorded session when auto-backup is on.
     */
    suspend fun backupToFolder(folderUri: Uri) = withContext(Dispatchers.IO) {
        val folder = DocumentFile.fromTreeUri(context, folderUri) ?: error(context.getString(R.string.error_backup_folder_unavailable))
        val file = folder.findFile(AUTO_BACKUP_FILE_NAME)
            ?: folder.createFile("application/json", AUTO_BACKUP_FILE_NAME)
            ?: error(context.getString(R.string.error_create_backup_file))
        writeText(file.uri, encode(snapshot()))
    }

    private fun writeText(target: Uri, text: String) {
        // "wt" truncates, so overwriting a longer old backup doesn't leave trailing garbage.
        context.contentResolver.openOutputStream(target, "wt")?.use { it.write(text.toByteArray()) }
            ?: error(context.getString(R.string.error_write_file))
    }

    private fun JSONObject.optLongOrNull(name: String): Long? = if (isNull(name)) null else optLong(name)

    private fun csvField(value: String): String =
        if (value.any { it == ',' || it == '"' || it == '\n' }) "\"" + value.replace("\"", "\"\"") + "\"" else value

    private fun encode(snapshot: BackupSnapshot): String {
        val root = JSONObject()
        root.put("format", FORMAT_NAME)
        root.put("version", FORMAT_VERSION)
        root.put("exportedAt", System.currentTimeMillis())
        root.put(
            "categories",
            JSONArray().apply {
                snapshot.categories.forEach { put(JSONObject().put("id", it.id).put("label", it.label)) }
            },
        )
        root.put("presets", JSONArray().apply { snapshot.presetMinutes.forEach { put(it) } })
        root.put(
            "sessions",
            JSONArray().apply {
                snapshot.sessions.forEach { s ->
                    put(
                        JSONObject()
                            .put("startedAt", s.startedAtEpochMillis)
                            .put("focusedSeconds", s.focusedSeconds)
                            .put("pickups", s.pickupCount)
                            .put("categoryId", s.categoryId ?: JSONObject.NULL)
                            .put("notes", s.notes ?: JSONObject.NULL)
                            .put("endedAt", s.endedAtEpochMillis ?: JSONObject.NULL)
                            .put("pomodoroId", s.pomodoroId ?: JSONObject.NULL),
                    )
                }
            },
        )
        root.put(
            "goalDays",
            JSONArray().apply {
                snapshot.goalDays.forEach { put(JSONObject().put("date", it.date).put("goalSeconds", it.goalSeconds)) }
            },
        )
        return root.toString(2)
    }

    private fun decode(text: String): BackupSnapshot {
        val root = JSONObject(text)
        require(root.optString("format") in ACCEPTED_FORMATS) { context.getString(R.string.error_not_a_backup) }

        val categories = root.optJSONArray("categories").objects().map {
            SessionCategory(id = it.getString("id"), label = it.getString("label"))
        }
        val presets = root.optJSONArray("presets")?.let { arr -> (0 until arr.length()).map { arr.getInt(it) } }.orEmpty()
        val sessions = root.optJSONArray("sessions").objects().map {
            BackupSession(
                startedAtEpochMillis = it.getLong("startedAt"),
                focusedSeconds = it.getLong("focusedSeconds"),
                pickupCount = it.optInt("pickups", 0),
                categoryId = it.optStringOrNull("categoryId"),
                notes = it.optStringOrNull("notes"),
                endedAtEpochMillis = it.optLongOrNull("endedAt"),
                pomodoroId = it.optLongOrNull("pomodoroId"),
            )
        }
        val goalDays = root.optJSONArray("goalDays").objects().mapNotNull {
            val date = it.optString("date")
            // Skips anything that isn't a real date.
            if (runCatching { java.time.LocalDate.parse(date) }.isFailure) null else BackupGoalDay(date, it.optLong("goalSeconds", 0L).coerceAtLeast(0L))
        }
        return BackupSnapshot(categories, presets, sessions, goalDays)
    }

    private fun JSONArray?.objects(): List<JSONObject> =
        if (this == null) emptyList() else (0 until length()).map { getJSONObject(it) }

    private fun JSONObject.optStringOrNull(key: String): String? =
        if (isNull(key)) null else optString(key).takeIf { it.isNotEmpty() }

    companion object {
        const val AUTO_BACKUP_FILE_NAME = "flipfocus-backup.json"
        private const val FORMAT_NAME = "flipfocus"
        /** Backups made before the app was renamed from FaceDown OSS say "facedown-oss". */
        private val ACCEPTED_FORMATS = setOf(FORMAT_NAME, "facedown-oss")
        private const val FORMAT_VERSION = 1
    }
}
