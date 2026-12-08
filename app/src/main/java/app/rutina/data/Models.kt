package app.rutina.data

import kotlinx.serialization.Serializable

/** Tipo de turno del día. */
@Serializable
enum class ShiftType(val label: String) {
    MORNING("Mañana"),
    NIGHT("Noche"),
    OFF("Libre"),
}

/**
 * Lo que se sabe de un día concreto. Los campos nulos usan el valor por defecto
 * (patrón semanal y ajustes). Minutos desde las 00:00.
 */
@Serializable
data class DayConfig(
    val shift: ShiftType? = null,
    val workStart: Int? = null,
    val workEnd: Int? = null,
    val uber: Boolean? = null,
    val gym: Boolean? = null,
)

@Serializable
enum class DayPart(val label: String) {
    ANY("Cuando quepa"),
    MORNING("Mañana"),
    AFTERNOON("Tarde"),
    EVENING("Noche"),
    BEDTIME("Antes de dormir"),
}

/** Cosas propias que el usuario quiere meter en su día. */
@Serializable
data class CustomTask(
    val id: String,
    val title: String,
    val minutes: Int = 30,
    val part: DayPart = DayPart.ANY,
    /** 1 = lunes … 7 = domingo */
    val days: Set<Int> = setOf(1, 2, 3, 4, 5, 6, 7),
    val enabled: Boolean = true,
    val emoji: String = "⭐",
    /** Hora fija (minutos desde las 00:00). null = la app le busca hueco. */
    val fixedTime: Int? = null,
    val note: String = "",
)

@Serializable
data class Settings(
    val commuteToWork: Int = 15,
    val commuteHome: Int = 12,
    val morningStart: Int = 10 * 60,
    val morningEnd: Int = 16 * 60,
    val nightStart: Int = 16 * 60,
    val nightEnd: Int = 22 * 60,
    /** Jueves, viernes y sábado de noche: hasta las 23:00 */
    val nightEndLong: Int = 23 * 60,
    val sleepHours: Int = 8,
    val windDown: Int = 30,
    val wakeMorningShift: Int = 9 * 60,
    val wakeNightShift: Int = 9 * 60,
    val wakeOff: Int = 9 * 60,
    val bikeToGym: Int = 10,
    val gymMinutes: Int = 75,
    val showerMinutes: Int = 15,
    /** En turno de mañana: entrenar antes de trabajar (madrugar) en vez de al salir. */
    val gymBeforeMorningShift: Boolean = false,
    /** Días con gym por defecto (1 = lunes). */
    val gymDays: Set<Int> = setOf(1, 2, 3, 4, 5),
    val uberStart: Int = 19 * 60,
    val uberEnd: Int = 22 * 60,
    /** Uber por defecto en días de turno de mañana. */
    val uberOnMorningShift: Boolean = true,
    val uberOnOff: Boolean = false,
    /** Nombre del trabajo extra (Uber, delivery, otro trabajo…) */
    val sideJobName: String = "Uber",
    val sideJobEnabled: Boolean = true,
    /** Cómo vas al gym (bici, carro, caminando…) */
    val gymTransport: String = "Bici",
    val mealsEnabled: Boolean = true,
    /** Minutos antes de su hora en los que ya se puede tachar algo. */
    val checkGrace: Int = 15,
    // Campos de la versión 1 (solo para migrar datos viejos)
    val readingMinutes: Int = 30,
    val callMinutes: Int = 20,
    val mealPrepSunday: Boolean = true,
    val notifications: Boolean = true,
    val notifyLead: Int = 10,
    val weeklyUberGoalHours: Int = 15,
)

@Serializable
data class DayProgress(
    val done: Set<String> = emptySet(),
    val skipped: Set<String> = emptySet(),
    /** id de ejercicio -> series hechas */
    val exercises: Map<String, Int> = emptyMap(),
    /** id del entreno hecho ese día (para la rotación) */
    val workoutDone: String? = null,
    val score: Int? = null,
)

@Serializable
data class AppState(
    val settings: Settings = Settings(),
    /** Patrón semanal por defecto: 1 = lunes … 7 = domingo */
    val weekPattern: Map<Int, ShiftType> = mapOf(
        1 to ShiftType.MORNING, 2 to ShiftType.MORNING, 3 to ShiftType.MORNING,
        4 to ShiftType.MORNING, 5 to ShiftType.MORNING, 6 to ShiftType.OFF, 7 to ShiftType.OFF,
    ),
    /** fecha ISO (yyyy-MM-dd) -> configuración del día */
    val days: Map<String, DayConfig> = emptyMap(),
    val progress: Map<String, DayProgress> = emptyMap(),
    val customTasks: List<CustomTask> = emptyList(),
    /** fecha ISO -> peso en kg */
    val weights: Map<String, Float> = emptyMap(),
    val onboarded: Boolean = false,
    val schemaVersion: Int = 1,
)

const val SCHEMA_VERSION = 2

/** Rutinas iniciales neutras para alguien que instala la app por primera vez. */
fun defaultTasks(): List<CustomTask> = listOf(
    CustomTask("reading", "Lectura", 30, DayPart.BEDTIME, emoji = "📖", note = "Libro, no pantalla"),
    CustomTask("mealprep", "Preparar comidas de la semana", 60, DayPart.AFTERNOON, setOf(7), emoji = "🍳", note = "Tápers para los días de trabajo"),
)

/** Pasa los datos de la versión 1 (lectura/llamada fijas) a rutinas editables. */
fun AppState.migrate(): AppState {
    if (schemaVersion >= SCHEMA_VERSION) return this
    val s = settings
    val tasks = buildList {
        add(CustomTask("reading", "Lectura", s.readingMinutes, DayPart.BEDTIME, emoji = "📖", note = "Libro, no pantalla"))
        add(CustomTask("call", "Llamar a mi novia", s.callMinutes, DayPart.EVENING, emoji = "📞", note = "Sin prisa"))
        add(CustomTask("mealprep", "Preparar comidas de la semana", 60, DayPart.AFTERNOON, setOf(7),
            enabled = s.mealPrepSunday, emoji = "🍳", note = "Tápers para los días de trabajo"))
    }
    val ids = customTasks.map { it.id }.toSet()
    return copy(customTasks = tasks.filter { it.id !in ids } + customTasks, schemaVersion = SCHEMA_VERSION)
}
