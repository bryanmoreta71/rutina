package app.rutina.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.json.Json
import java.io.File

/** Guarda todo el estado en un único JSON en el almacenamiento interno. */
object Repo {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private lateinit var file: File
    private val _state = MutableStateFlow(AppState())
    val state: StateFlow<AppState> get() = _state
    private var loaded = false
    private val listeners = mutableListOf<(Context) -> Unit>()
    private lateinit var appContext: Context

    @Synchronized
    fun init(context: Context) {
        if (loaded) return
        appContext = context.applicationContext
        file = File(appContext.filesDir, "rutina.json")
        val stored = if (file.exists()) runCatching { json.decodeFromString<AppState>(file.readText()) }.getOrNull() else null
        _state.value = stored?.migrate()
            ?: AppState(customTasks = defaultTasks(), schemaVersion = SCHEMA_VERSION)
        loaded = true
    }

    fun get(context: Context): AppState {
        init(context)
        return _state.value
    }

    fun onChange(listener: (Context) -> Unit) {
        listeners += listener
    }

    fun update(context: Context, block: (AppState) -> AppState) {
        init(context)
        synchronized(this) {
            val next = block(_state.value)
            if (next == _state.value) return
            _state.value = next
            val tmp = File(file.parentFile, "rutina.json.tmp")
            tmp.writeText(json.encodeToString(AppState.serializer(), next))
            tmp.renameTo(file)
        }
        listeners.forEach { it(appContext) }
    }

    // ---- atajos ----

    fun toggleDone(context: Context, date: String, itemId: String) = update(context) { s ->
        val p = s.progress[date] ?: DayProgress()
        val done = if (itemId in p.done) p.done - itemId else p.done + itemId
        s.copy(progress = s.progress + (date to p.copy(done = done, skipped = p.skipped - itemId)))
    }

    fun setDone(context: Context, date: String, itemId: String) = update(context) { s ->
        val p = s.progress[date] ?: DayProgress()
        s.copy(progress = s.progress + (date to p.copy(done = p.done + itemId, skipped = p.skipped - itemId)))
    }

    fun toggleSkip(context: Context, date: String, itemId: String) = update(context) { s ->
        val p = s.progress[date] ?: DayProgress()
        val sk = if (itemId in p.skipped) p.skipped - itemId else p.skipped + itemId
        s.copy(progress = s.progress + (date to p.copy(skipped = sk, done = p.done - itemId)))
    }

    fun updateDay(context: Context, date: String, block: (DayConfig) -> DayConfig) = update(context) { s ->
        s.copy(days = s.days + (date to block(s.days[date] ?: DayConfig())))
    }

    fun updateProgress(context: Context, date: String, block: (DayProgress) -> DayProgress) = update(context) { s ->
        s.copy(progress = s.progress + (date to block(s.progress[date] ?: DayProgress())))
    }

    fun updateSettings(context: Context, block: (Settings) -> Settings) = update(context) { s ->
        s.copy(settings = block(s.settings))
    }
}
