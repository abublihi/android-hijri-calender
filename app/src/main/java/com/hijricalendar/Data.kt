package com.hijricalendar

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import androidx.datastore.preferences.core.longPreferencesKey
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.content.Intent
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.util.Locale

// ---------------------------------------------------------------- events (Room)

/**
 * Dates are stored as epoch days (local "floating" dates) and times as minutes from midnight,
 * so switching calendar mode never changes event data and all-day events never shift days.
 */
@Entity(tableName = "events")
data class EventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val notes: String = "",
    val location: String = "",
    val startDay: Long,
    val endDay: Long,
    val startMin: Int = 540,
    val endMin: Int = 600,
    val allDay: Boolean = true,
    val color: Int = 5,
    /** NONE, DAILY, WEEKLY, GREG_MONTHLY, GREG_YEARLY, HIJRI_MONTHLY, HIJRI_YEARLY */
    val repeat: String = "NONE",
    /** minutes before the start; -1 = no reminder. All-day events are measured from 09:00 of the day. */
    val reminder: Int = 0,
    /** Comma-separated minutes before the start; empty = no reminders. Replaces [reminder]. */
    val reminders: String = "0",
)

/** All reminder offsets (minutes before the start) of an event, sorted. */
val EventEntity.reminderList: List<Int>
    get() = reminders.split(',').mapNotNull { it.trim().toIntOrNull() }.filter { it >= 0 }.distinct().sorted()

fun List<Int>.toReminderString(): String = distinct().sorted().joinToString(",")

val REPEATS = listOf("NONE", "DAILY", "WEEKLY", "GREG_MONTHLY", "GREG_YEARLY", "HIJRI_MONTHLY", "HIJRI_YEARLY")

fun Settings.repeatLabel(r: String) = when (r) {
    "DAILY" -> t("Daily", "يوميًا")
    "WEEKLY" -> t("Weekly", "أسبوعيًا")
    "GREG_MONTHLY" -> t("Monthly (Gregorian)", "شهريًا (ميلادي)")
    "GREG_YEARLY" -> t("Yearly (Gregorian)", "سنويًا (ميلادي)")
    "HIJRI_MONTHLY" -> t("Monthly (Hijri)", "شهريًا (هجري)")
    "HIJRI_YEARLY" -> t("Yearly (Hijri)", "سنويًا (هجري)")
    else -> t("Does not repeat", "لا يتكرر")
}

val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
    override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE events ADD COLUMN reminder INTEGER NOT NULL DEFAULT 0")
    }
}

val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
    override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE events ADD COLUMN reminders TEXT NOT NULL DEFAULT '0'")
        db.execSQL("UPDATE events SET reminders = CASE WHEN reminder >= 0 THEN CAST(reminder AS TEXT) ELSE '' END")
    }
}

@Dao
interface EventDao {
    @Query("SELECT * FROM events ORDER BY startDay, startMin")
    fun all(): Flow<List<EventEntity>>

    @Query("SELECT * FROM events")
    suspend fun snapshot(): List<EventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(e: EventEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(list: List<EventEntity>)

    @Delete
    suspend fun delete(e: EventEntity)

    @Query("DELETE FROM events")
    suspend fun clear()
}

@Database(entities = [EventEntity::class], version = 3, exportSchema = false)
abstract class AppDb : RoomDatabase() {
    abstract fun dao(): EventDao

    companion object {
        @Volatile private var inst: AppDb? = null
        fun get(ctx: Context): AppDb = inst ?: synchronized(this) {
            inst ?: Room.databaseBuilder(ctx.applicationContext, AppDb::class.java, "calendar.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .build().also { inst = it }
        }
    }
}

/** Expands events (including Hijri and Gregorian repeats) into a day -> events map. */
fun expand(events: List<EventEntity>, from: LocalDate, to: LocalDate): Map<LocalDate, List<EventEntity>> {
    val res = HashMap<LocalDate, MutableList<EventEntity>>()
    if (events.isEmpty()) return res
    val needsHijri = events.any { it.repeat.startsWith("HIJRI") }
    val starts = events.map { if (it.repeat.startsWith("HIJRI")) HijriEngine.toHijri(LocalDate.ofEpochDay(it.startDay)) else null }
    var d = from
    while (!d.isAfter(to)) {
        val ed = d.toEpochDay()
        val dh = if (needsHijri) HijriEngine.toHijri(d) else null
        // Last day of a Hijri month (for rules that fall on day 30 of a 29-day month)
        val lastOfMonth = dh != null && dh.day == 29 && HijriEngine.toHijri(d.plusDays(1)).day == 1
        for ((i, e) in events.withIndex()) {
            if (ed < e.startDay) continue
            val start = LocalDate.ofEpochDay(e.startDay)
            val hit = when (e.repeat) {
                "DAILY" -> true
                "WEEKLY" -> (ed - e.startDay) % 7 == 0L
                "GREG_MONTHLY" -> d.dayOfMonth == start.dayOfMonth ||
                    (start.dayOfMonth > d.lengthOfMonth() && d.dayOfMonth == d.lengthOfMonth())
                "GREG_YEARLY" -> d.monthValue == start.monthValue && d.dayOfMonth == start.dayOfMonth
                "HIJRI_MONTHLY" -> {
                    val sh = starts[i]!!
                    dh!!.day == sh.day || (sh.day == 30 && lastOfMonth)
                }
                "HIJRI_YEARLY" -> {
                    val sh = starts[i]!!
                    dh!!.month == sh.month && (dh.day == sh.day || (sh.day == 30 && lastOfMonth))
                }
                else -> ed <= e.endDay
            }
            if (hit) res.getOrPut(d) { mutableListOf() }.add(e)
        }
        d = d.plusDays(1)
    }
    return res
}

// ---------------------------------------------------------------- settings (DataStore)

internal val Context.ds by preferencesDataStore("settings")

object K {
    val mode = stringPreferencesKey("mode")
    val method = stringPreferencesKey("method")
    val adjust = intPreferencesKey("adjust")
    val weekStart = intPreferencesKey("weekStart")
    val weekend = intPreferencesKey("weekend")
    val arabic = booleanPreferencesKey("arabic")
    val theme = intPreferencesKey("theme")
    val amoled = booleanPreferencesKey("amoled")
    val accent = intPreferencesKey("accent")
    val fontFamily = intPreferencesKey("fontFamily")
    val fontScale = floatPreferencesKey("fontScale")
    val digits = intPreferencesKey("digits")
    val showSecondary = booleanPreferencesKey("showSecondary")
    val occasions = booleanPreferencesKey("occasions")
    val mawlid = booleanPreferencesKey("mawlid")
    val whiteDays = booleanPreferencesKey("whiteDays")
    val country = intPreferencesKey("country")
    val school = booleanPreferencesKey("school")
    val onboarded = booleanPreferencesKey("onboarded")
    val landing = intPreferencesKey("landing")
    val markers = intPreferencesKey("markers")
    val starsSeason = booleanPreferencesKey("starsSeason")
    val starsNawh = booleanPreferencesKey("starsNawh")
    val starsCard = booleanPreferencesKey("starsCard")
    val titleSub = booleanPreferencesKey("titleSub")
    val hour24 = booleanPreferencesKey("hour24")
    val defaultReminders = stringPreferencesKey("defaultReminders")
    val syncUri = stringPreferencesKey("syncUri")
    val syncName = stringPreferencesKey("syncName")
    val lastSync = longPreferencesKey("lastSync")
    val lastHash = stringPreferencesKey("lastHash")
    val holidays = booleanPreferencesKey("holidays")
    val skyMine = booleanPreferencesKey("skyMine")
    val skyLat = floatPreferencesKey("skyLat")
    val skyLon = floatPreferencesKey("skyLon")
    val monthNumber = booleanPreferencesKey("monthNumber")
}

private inline fun <reified E : Enum<E>> Preferences.enumOr(key: Preferences.Key<String>, def: E): E =
    runCatching { enumValueOf<E>(this[key] ?: "") }.getOrDefault(def)

private fun Preferences.toSettings(): Settings {
    val ar = this[K.arabic] ?: (Locale.getDefault().language == "ar")
    return Settings(
        mode = enumOr(K.mode, CalMode.HIJRI_PRIMARY),
        method = enumOr(K.method, HijriMethod.UMM_AL_QURA),
        adjust = this[K.adjust] ?: 0,
        weekStart = this[K.weekStart] ?: if (ar) 6 else 7,
        weekend = this[K.weekend] ?: 0,
        arabic = ar,
        theme = this[K.theme] ?: 0,
        amoled = this[K.amoled] ?: false,
        accent = this[K.accent] ?: 0,
        fontFamily = this[K.fontFamily] ?: 0,
        fontScale = this[K.fontScale] ?: 1f,
        digits = this[K.digits] ?: 0,
        showSecondary = this[K.showSecondary] ?: true,
        occasions = this[K.occasions] ?: true,
        mawlid = false,
        whiteDays = this[K.whiteDays] ?: false,
        country = this[K.country] ?: defaultCountry(),
        schoolCalendar = this[K.school] ?: false,
        landing = this[K.landing] ?: 1,
        titleSub = this[K.titleSub] ?: true,
        hour24 = this[K.hour24] ?: false,
        defaultReminders = this[K.defaultReminders] ?: "10",
        markers = this[K.markers] ?: 0,
        starsSeason = this[K.starsSeason] ?: true,
        starsNawh = this[K.starsNawh] ?: false,
        starsCard = this[K.starsCard] ?: true,
        holidays = this[K.holidays] ?: true,
        skyMine = this[K.skyMine] ?: false,
        skyLat = (this[K.skyLat] ?: 0f).toDouble(),
        skyLon = (this[K.skyLon] ?: 0f).toDouble(),
        monthNumber = this[K.monthNumber] ?: true,
    )
}

suspend fun loadSettings(ctx: Context): Settings = ctx.ds.data.first().toSettings()

// ---------------------------------------------------------------- view model

class AppViewModel(private val app: Application) : AndroidViewModel(app) {
    private val dao = AppDb.get(app).dao()

    /** null until the first read from disk completes */
    val settings: StateFlow<Settings?> = app.ds.data.map { it.toSettings() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** null until read; false on a fresh install (the first-run guide is shown). */
    val onboarded: StateFlow<Boolean?> = app.ds.data.map { it[K.onboarded] ?: false }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val events: StateFlow<List<EventEntity>> = dao.all()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun <T> put(key: Preferences.Key<T>, value: T) {
        viewModelScope.launch {
            app.ds.edit { it[key] = value }
            Reminders.scheduleNext(app)
        }
    }

    fun save(e: EventEntity) {
        viewModelScope.launch {
            dao.upsert(e)
            Reminders.scheduleNext(app)
        }
    }

    fun delete(e: EventEntity) {
        viewModelScope.launch {
            dao.delete(e)
            Reminders.scheduleNext(app)
        }
    }

    /** Writes all events to a JSON file chosen by the user. Returns the event count, or -1 on failure. */
    private fun sha(b: ByteArray) = java.security.MessageDigest.getInstance("SHA-256").digest(b).joinToString("") { "%02x".format(it) }

    suspend fun exportTo(uri: Uri): Int = withContext(Dispatchers.IO) {
        runCatching {
            val list = dao.snapshot()
            val arr = JSONArray()
            list.forEach { e ->
                arr.put(JSONObject().apply {
                    put("title", e.title); put("notes", e.notes); put("location", e.location)
                    put("startDay", e.startDay); put("endDay", e.endDay)
                    put("startMin", e.startMin); put("endMin", e.endMin)
                    put("allDay", e.allDay); put("color", e.color); put("repeat", e.repeat)
                    put("reminder", e.reminder); put("reminders", e.reminders)
                })
            }
            val root = JSONObject().put("app", "HijriCalendar").put("schema", 1).put("events", arr)
            val bytes = root.toString(2).toByteArray()
            app.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(bytes) }
            app.ds.edit { it[K.lastHash] = sha(bytes) }
            list.size
        }.getOrDefault(-1)
    }

    /** Replaces all events with the ones in a backup file. Returns the event count, or -1 on failure. */
    suspend fun importFrom(uri: Uri): Int = withContext(Dispatchers.IO) {
        runCatching {
            val raw = app.contentResolver.openInputStream(uri)!!.use { it.readBytes() }
            val text = String(raw)
            val arr = JSONObject(text).getJSONArray("events")
            val list = (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                EventEntity(
                    title = o.getString("title"), notes = o.optString("notes"), location = o.optString("location"),
                    startDay = o.getLong("startDay"), endDay = o.getLong("endDay"),
                    startMin = o.optInt("startMin", 540), endMin = o.optInt("endMin", 600),
                    allDay = o.optBoolean("allDay", true), color = o.optInt("color", 5),
                    repeat = o.optString("repeat", "NONE"),
                    reminder = o.optInt("reminder", 0),
                    reminders = if (o.has("reminders")) o.getString("reminders")
                    else o.optInt("reminder", 0).let { if (it >= 0) it.toString() else "" },
                )
            }
            dao.clear()
            dao.upsertAll(list)
            app.ds.edit { it[K.lastHash] = sha(raw) }
            Reminders.scheduleNext(app)
            list.size
        }.getOrDefault(-1)
    }

    // ------------------------------------------------------------ backup file (Drive or any folder)

    /** The backup file the user linked, or null. */
    val syncFile: StateFlow<Pair<String, Long>?> = app.ds.data
        .map { p -> p[K.syncUri]?.takeIf { it.isNotBlank() }?.let { (p[K.syncName] ?: "") to (p[K.lastSync] ?: 0L) } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** True when the linked file was changed elsewhere (another phone) after our last write. */
    val remoteNewer = MutableStateFlow(false)

    private fun lastModified(uri: Uri): Long = runCatching {
        app.contentResolver.query(uri, arrayOf(DocumentsContract.Document.COLUMN_LAST_MODIFIED), null, null, null)?.use {
            if (it.moveToFirst() && !it.isNull(0)) it.getLong(0) else 0L
        } ?: 0L
    }.getOrDefault(0L)

    private fun displayName(uri: Uri): String = runCatching {
        app.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        }
    }.getOrNull() ?: "backup.json"

    private suspend fun linkedUri(): Uri? = app.ds.data.first()[K.syncUri]?.takeIf { it.isNotBlank() }?.let(Uri::parse)

    /** Links a file chosen with the file picker and writes the current events to it. */
    fun linkFile(uri: Uri, writeNow: Boolean) {
        viewModelScope.launch {
            runCatching {
                app.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }
            app.ds.edit { it[K.syncUri] = uri.toString(); it[K.syncName] = displayName(uri) }
            if (writeNow) writeLinked()
        }
    }

    /** Links an existing backup file and loads its events right away (used by the first-run wizard). */
    fun linkAndRestore(uri: Uri, onDone: (Int) -> Unit) {
        viewModelScope.launch {
            runCatching {
                app.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }
            app.ds.edit { it[K.syncUri] = uri.toString(); it[K.syncName] = displayName(uri) }
            onDone(loadLinked())
        }
    }

    fun unlinkFile() {
        viewModelScope.launch {
            linkedUri()?.let { u -> runCatching {
                app.contentResolver.releasePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            } }
            app.ds.edit { it.remove(K.syncUri); it.remove(K.syncName); it.remove(K.lastSync) }
            remoteNewer.value = false
        }
    }

    /** Writes the events to the linked file. Returns true on success. */
    suspend fun writeLinked(): Boolean {
        val uri = linkedUri() ?: return false
        val n = exportTo(uri)
        if (n < 0) return false
        val t = withContext(Dispatchers.IO) { lastModified(uri) }.takeIf { it > 0 } ?: System.currentTimeMillis()
        app.ds.edit { it[K.lastSync] = t }
        remoteNewer.value = false
        return true
    }

    /** Replaces this device's events with the linked file. Returns the event count, or -1. */
    suspend fun loadLinked(): Int {
        val uri = linkedUri() ?: return -1
        val n = importFrom(uri)
        if (n >= 0) {
            val t = withContext(Dispatchers.IO) { lastModified(uri) }.takeIf { it > 0 } ?: System.currentTimeMillis()
            app.ds.edit { it[K.lastSync] = t }
        }
        remoteNewer.value = false
        return n
    }

    /** Called when the app opens: is the linked file newer than what we last wrote or read? */
    fun checkLinkedFile() {
        viewModelScope.launch {
            val p = app.ds.data.first()
            val uri = p[K.syncUri]?.takeIf { it.isNotBlank() }?.let(Uri::parse) ?: return@launch
            val t = withContext(Dispatchers.IO) { lastModified(uri) }
            var newer = t > (p[K.lastSync] ?: 0L) + 2000
            if (newer) {
                // The time can move without the content changing (Drive updates it after our own write). Compare content too.
                val same = withContext(Dispatchers.IO) {
                    runCatching { sha(app.contentResolver.openInputStream(uri)!!.use { it.readBytes() }) == p[K.lastHash] }.getOrDefault(false)
                }
                if (same) { newer = false; app.ds.edit { it[K.lastSync] = t } }
            }
            remoteNewer.value = newer
        }
    }

    /** True when a change has not been written to the linked file yet. */
    private var dirty = false

    /** True when the last write to the linked file failed. */
    val syncFailed = MutableStateFlow(false)

    val newEventRequest = MutableStateFlow(0)
    val openDayRequest = MutableStateFlow<Long?>(null)

    private val widgetRefresh = viewModelScope.launch {
        dao.all().debounce(500).collect { WidgetUpdater.all(app) }
    }

    /** Widgets follow the app's settings (layers, stars, digits, colours), so redraw them when those change. */
    @OptIn(FlowPreview::class)
    private val widgetSettingsRefresh = viewModelScope.launch {
        app.ds.data.drop(1).debounce(800).collect { WidgetUpdater.all(app) }
    }

    @OptIn(FlowPreview::class)
    private val autoWrite = viewModelScope.launch {
        dao.all().drop(1).onEach { dirty = true }.debounce(1000).collect { saveIfDirty() }
    }

    private suspend fun saveIfDirty() {
        if (!dirty || remoteNewer.value || linkedUri() == null) return
        if (writeLinked()) { dirty = false; syncFailed.value = false } else syncFailed.value = true
    }

    /** Called when the app goes to the background, so nothing waits for the timer. */
    fun flushSync() { viewModelScope.launch { saveIfDirty() } }

    // ------------------------------------------------------------ importing shared .ics events

    /** Events found in a shared calendar file, waiting for the user to confirm. */
    val pendingImport = MutableStateFlow<List<EventEntity>?>(null)

    fun readIcs(uri: Uri) {
        viewModelScope.launch {
            val found = withContext(Dispatchers.IO) {
                runCatching {
                    val text = app.contentResolver.openInputStream(uri)!!.use { String(it.readBytes()) }
                    Ics.parse(text, loadSettings(app).defaultReminders)
                }.getOrDefault(emptyList())
            }
            val have = dao.snapshot().map { Triple(it.title, it.startDay, it.startMin) }.toSet()
            pendingImport.value = found.filter { Triple(it.title, it.startDay, it.startMin) !in have }
        }
    }

    fun confirmImport() {
        val list = pendingImport.value ?: return
        pendingImport.value = null
        viewModelScope.launch {
            dao.upsertAll(list)
            Reminders.scheduleNext(app)
        }
    }

    fun cancelImport() { pendingImport.value = null }
}
