package dev.focusdown.app.data.pending

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.pendingDataStore: DataStore<Preferences> by preferencesDataStore(name = "pending_sessions")

/** A finished session that isn't saved yet because it still needs a category. */
data class PendingSession(
    val startedAtEpochMillis: Long,
    val focusedSeconds: Long,
    val pickupCount: Int,
)

/**
 * Sessions started from the Timer widget finish without a category, so they wait here, on
 * disk, until one is picked in the app. Kept apart from the history (and from backups) until
 * then. Oldest first.
 */
class PendingSessionStore(context: Context) {

    private val dataStore = context.applicationContext.pendingDataStore

    val pending: Flow<List<PendingSession>> = dataStore.data.map { decode(it[KEY]) }

    suspend fun add(session: PendingSession) {
        dataStore.edit { prefs ->
            val list = decode(prefs[KEY])
            if (list.none { it.startedAtEpochMillis == session.startedAtEpochMillis }) prefs[KEY] = encode(list + session)
        }
    }

    suspend fun remove(startedAtEpochMillis: Long) {
        dataStore.edit { prefs ->
            prefs[KEY] = encode(decode(prefs[KEY]).filterNot { it.startedAtEpochMillis == startedAtEpochMillis })
        }
    }

    private fun encode(list: List<PendingSession>): String = JSONArray().apply {
        list.forEach {
            put(
                JSONObject()
                    .put("start", it.startedAtEpochMillis)
                    .put("seconds", it.focusedSeconds)
                    .put("pickups", it.pickupCount),
            )
        }
    }.toString()

    private fun decode(json: String?): List<PendingSession> {
        if (json.isNullOrEmpty()) return emptyList()
        return runCatching {
            val array = JSONArray(json)
            List(array.length()) { i ->
                val o = array.getJSONObject(i)
                PendingSession(o.getLong("start"), o.getLong("seconds"), o.getInt("pickups"))
            }
        }.getOrDefault(emptyList())
    }

    private companion object {
        val KEY = stringPreferencesKey("pending")
    }
}
