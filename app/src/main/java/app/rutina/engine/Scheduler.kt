package app.rutina.engine

import app.rutina.data.AppState
import app.rutina.data.DayPart
import app.rutina.data.Settings
import app.rutina.data.ShiftType
import java.time.LocalDate
import java.time.LocalDateTime

enum class Kind { WAKE, MEAL, WORK, GYM, UBER, READING, CALL, MEALPREP, CUSTOM, WINDDOWN, SLEEP, FREE, NOTE }

data class PlanItem(
    val id: String,
    val kind: Kind,
    val title: String,
    val subtitle: String,
    val start: Int,
    val end: Int,
    val checkable: Boolean = true,
    /** minutos de antelación del aviso; null = sin aviso */
    val notifyLead: Int? = 0,
)

data class ResolvedDay(
    val date: LocalDate,
    val shift: ShiftType,
    val workStart: Int,
    val workEnd: Int,
    val uber: Boolean,
    val gym: Boolean,
    val endEdited: Boolean,
)

data class DayPlan(
    val day: ResolvedDay,
    val items: List<PlanItem>,
    val skippedItems: List<PlanItem>,
    val wake: Int,
    val bedtime: Int,
    val warnings: List<String>,
    val workout: Workout?,
    val done: Set<String>,
) {
    val checkable get() = items.filter { it.checkable }
    val doneCount get() = checkable.count { it.id in done }
    val score get() = if (checkable.isEmpty()) 0 else doneCount * 100 / checkable.size

    /** Lo que toca ahora (o lo siguiente) */
    fun current(now: Int): PlanItem? {
        val pending = items.filter { it.checkable && it.id !in done }
        return pending.firstOrNull { now >= it.start && now < maxOf(it.end, it.start + 1) }
            ?: pending.firstOrNull { it.start >= now }
            ?: pending.lastOrNull()
    }
}

/** Fecha "lógica": hasta las 4:00 de la madrugada sigue contando como el día anterior. */
fun logicalNow(now: LocalDateTime = LocalDateTime.now()): Pair<LocalDate, Int> {
    val shifted = now.minusHours(4)
    val date = shifted.toLocalDate()
    var minutes = now.hour * 60 + now.minute
    if (now.toLocalDate() != date) minutes += 1440
    return date to minutes
}

/** Hora en formato 12 h: "4:00 pm" */
fun fmt(min: Int): String {
    val m = ((min % 1440) + 1440) % 1440
    val h = m / 60
    val h12 = if (h % 12 == 0) 12 else h % 12
    return "%d:%02d %s".format(h12, m % 60, if (h < 12) "am" else "pm")
}

fun fmtDur(min: Int): String = when {
    min < 60 -> "$min min"
    min % 60 == 0 -> "${min / 60} h"
    else -> "${min / 60} h ${min % 60} min"
}

object Scheduler {

    fun resolve(state: AppState, date: LocalDate): ResolvedDay {
        val s = state.settings
        val dow = date.dayOfWeek.value
        val cfg = state.days[date.toString()]
        val shift = cfg?.shift ?: state.weekPattern[dow] ?: ShiftType.OFF
        val (defStart, defEnd) = when (shift) {
            ShiftType.MORNING -> s.morningStart to s.morningEnd
            ShiftType.NIGHT -> s.nightStart to (if (dow in 4..6) s.nightEndLong else s.nightEnd)
            ShiftType.OFF -> 0 to 0
        }
        val uberDefault = when (shift) {
            ShiftType.MORNING -> s.uberOnMorningShift
            ShiftType.OFF -> s.uberOnOff
            ShiftType.NIGHT -> false
        }
        return ResolvedDay(
            date = date,
            shift = shift,
            workStart = cfg?.workStart ?: defStart,
            workEnd = cfg?.workEnd ?: defEnd,
            uber = cfg?.uber ?: uberDefault,
            gym = cfg?.gym ?: (dow in s.gymDays),
            endEdited = cfg?.workEnd != null && cfg.workEnd != defEnd,
        )
    }

    fun gymTotal(s: Settings) = s.bikeToGym * 2 + s.gymMinutes + s.showerMinutes

    fun wake(state: AppState, date: LocalDate): Int {
        val s = state.settings
        val d = resolve(state, date)
        val base = when (d.shift) {
            ShiftType.MORNING -> s.wakeMorningShift
            ShiftType.NIGHT -> s.wakeNightShift
            ShiftType.OFF -> s.wakeOff
        }
        if (d.shift == ShiftType.MORNING && d.gym && s.gymBeforeMorningShift) {
            val latest = d.workStart - s.commuteToWork - 20 - gymTotal(s) - 15
            return minOf(base, latest)
        }
        if (d.shift != ShiftType.OFF) {
            // Al menos 30 min entre despertar y salir.
            return minOf(base, d.workStart - s.commuteToWork - 30)
        }
        return base
    }

    fun bedtime(state: AppState, date: LocalDate): Int =
        1440 + wake(state, date.plusDays(1)) - state.settings.sleepHours * 60

    fun plan(state: AppState, date: LocalDate): DayPlan {
        val s = state.settings
        val d = resolve(state, date)
        val prog = state.progress[date.toString()]
        val skipped = prog?.skipped ?: emptySet()
        val W = wake(state, date)
        val B = bedtime(state, date)
        val wdStart = B - s.windDown
        val warnings = mutableListOf<String>()
        val items = mutableListOf<PlanItem>()
        val notes = mutableListOf<PlanItem>()
        val busy = mutableListOf<IntRange>()
        val skippedItems = mutableListOf<PlanItem>()

        fun add(item: PlanItem) {
            if (item.id in skipped && item.kind !in setOf(Kind.WORK, Kind.SLEEP, Kind.WAKE)) {
                skippedItems += item; return
            }
            items += item
            if (item.end > item.start) busy += item.start until item.end
        }

        add(PlanItem("wake", Kind.WAKE, "Despertar", "Vaso de agua + café. Nada de quedarse en el móvil", W, W + 15, notifyLead = 0))

        val leave = d.workStart - s.commuteToWork
        val back = d.workEnd + s.commuteHome
        if (d.shift != ShiftType.OFF) {
            add(
                PlanItem(
                    "work", Kind.WORK,
                    "Trabajo ${fmt(d.workStart)} – ${fmt(d.workEnd)}",
                    "Sal de casa ${fmt(leave)} · en casa ${fmt(back)}",
                    leave, back, notifyLead = 10,
                )
            )
            if (d.shift == ShiftType.MORNING) {
                notes += PlanItem("note_lunch", Kind.NOTE, "Almuerzo en el trabajo", "Lleva táper: proteína + arroz/papa + verdura", 13 * 60, 13 * 60, false)
            } else {
                val mid = d.workStart + (d.workEnd - d.workStart) / 2
                notes += PlanItem("note_dinner", Kind.NOTE, "Cena en el descanso", "Táper. Evita comida rápida y refrescos", mid, mid, false)
            }
        }

        // Rutina de la noche y sueño
        add(PlanItem("winddown", Kind.WINDDOWN, "Desconectar", "Ducha/aseo, ropa del gym lista, pantalla abajo", wdStart, B, notifyLead = 0))
        add(PlanItem("sleep", Kind.SLEEP, "A dormir", "Luces fuera → ${s.sleepHours} h hasta las ${fmt(B + s.sleepHours * 60)}", B, B, notifyLead = 0))

        // Uber
        if (d.uber) {
            var start = if (d.shift != ShiftType.OFF) maxOf(s.uberStart, back + 15) else s.uberStart
            val gymAfterWork = d.shift == ShiftType.MORNING && d.gym && !s.gymBeforeMorningShift && "gym" !in skipped
            if (gymAfterWork) {
                // merienda 15' + gym + cena 30' antes de salir con el Uber
                val needed = back + 15 + gymTotal(s) + 30
                if (needed > start) {
                    start = needed
                    warnings += "Uber empieza a las ${fmt(start)} para que te dé tiempo al gym."
                }
            }
            val wanted = s.uberEnd - s.uberStart
            val limit = wdStart - 20
            val end = minOf(start + wanted, limit)
            if (end - start >= 60) {
                add(PlanItem("uber", Kind.UBER, "Uber", "${fmtDur(end - start)} de conducción", start, end, notifyLead = 15))
                if (end < start + wanted) warnings += "Uber recortado a las ${fmt(end)} para que duermas ${s.sleepHours} h."
            } else {
                warnings += "Hoy no cabe Uber sin quitarte horas de sueño."
            }
        }

        val freeA = W + 15
        val freeB = wdStart

        fun place(item: PlanItem, windows: List<Pair<Int, Int>>, late: Boolean = false, fallback: Boolean = true): Boolean {
            val dur = item.end - item.start
            val tries = if (fallback) windows + (freeA to freeB) else windows
            for ((a, b) in tries) {
                val slot = findSlot(busy, dur, maxOf(a, freeA), minOf(b, freeB), late) ?: continue
                add(item.copy(start = slot, end = slot + dur))
                return true
            }
            if (item.id in skipped) { skippedItems += item; return true }
            return false
        }

        val unplaced = mutableListOf<String>()
        fun p(item: PlanItem, windows: List<Pair<Int, Int>>, late: Boolean = false, fallback: Boolean = true) {
            if (!place(item, windows, late, fallback)) unplaced += item.title
        }

        fun dur(id: String, kind: Kind, title: String, sub: String, min: Int, lead: Int? = 0) =
            PlanItem(id, kind, title, sub, 0, min, notifyLead = lead)

        // Comidas
        p(dur("breakfast", Kind.MEAL, "Desayuno con proteína", "Huevos o yogur + café. El pan solo no llena", 20), listOf(W + 15 to W + 90), fallback = false)

        when (d.shift) {
            ShiftType.MORNING -> p(dur("snack", Kind.MEAL, "Merienda", "Fruta + algo de proteína, antes del gym", 15), listOf(back to back + 60), fallback = false)
            ShiftType.NIGHT -> p(dur("lunch", Kind.MEAL, "Almuerzo fuerte", "Comida principal del día, antes de salir", 30), listOf(13 * 60 to leave), late = true, fallback = false)
            ShiftType.OFF -> p(dur("lunch", Kind.MEAL, "Almuerzo", "Proteína + carbohidrato + verdura", 30), listOf(13 * 60 to 15 * 60 + 30), fallback = false)
        }

        // Gym
        var workout: Workout? = null
        if (d.gym) {
            workout = Workouts.forDate(state, date)
            val total = gymTotal(s)
            val gym = dur(
                "gym", Kind.GYM, "Gym · ${workout.name}",
                "Bici ${s.bikeToGym}' · entreno ${s.gymMinutes}' · bici ${s.bikeToGym}' · ducha ${s.showerMinutes}'",
                total, lead = 15,
            )
            val uberItem = items.firstOrNull { it.kind == Kind.UBER }
            val windows = when (d.shift) {
                ShiftType.MORNING ->
                    if (s.gymBeforeMorningShift) listOf(freeA to leave)
                    else listOf(back to (uberItem?.start?.minus(30) ?: freeB), back to freeB)
                ShiftType.NIGHT -> listOf(W + 50 to leave - 45, freeA to leave)
                ShiftType.OFF -> listOf(10 * 60 to 13 * 60, freeA to freeB)
            }
            if (!place(gym, windows)) warnings += "Hoy no cabe el gym. Revisa el turno o salta algo."
        }

        // Cena (si no se cena en el trabajo)
        if (d.shift != ShiftType.NIGHT) {
            val uberItem = items.firstOrNull { it.kind == Kind.UBER }
            val windows = if (uberItem != null) listOf(uberItem.start - 75 to uberItem.start)
            else listOf(18 * 60 + 30 to 21 * 60 + 30)
            p(dur("dinner", Kind.MEAL, "Cena ligera", "Proteína + verdura. Poco carbohidrato de noche", 30), windows, late = uberItem != null)
        }

        // Domingo: preparar comidas
        if (s.mealPrepSunday && date.dayOfWeek.value == 7) {
            p(dur("mealprep", Kind.MEALPREP, "Preparar comidas de la semana", "Tápers para el trabajo y el Uber", 60), listOf(11 * 60 to 18 * 60))
        }

        // Personal
        p(dur("call", Kind.CALL, "Llamar a tu novia", "Tiempo para ella, sin prisa", s.callMinutes), listOf(20 * 60 to freeB))
        p(dur("reading", Kind.READING, "Lectura", "${s.readingMinutes} min de libro (no pantalla)", s.readingMinutes), listOf(20 * 60 to freeB), late = true)

        for (t in state.customTasks) {
            if (!t.enabled || date.dayOfWeek.value !in t.days) continue
            val win = when (t.part) {
                DayPart.MORNING -> freeA to 12 * 60
                DayPart.AFTERNOON -> 12 * 60 to 19 * 60
                DayPart.EVENING -> 19 * 60 to freeB
                DayPart.ANY -> freeA to freeB
            }
            p(dur("c_${t.id}", Kind.CUSTOM, t.title, "${t.minutes} min · ${t.part.label.lowercase()}", t.minutes), listOf(win))
        }

        if (unplaced.isNotEmpty()) warnings += "No cupo hoy: ${unplaced.joinToString()}."
        if (d.shift != ShiftType.OFF && leave < W + 15) warnings += "Te levantas muy justo para llegar al trabajo."
        if (d.shift != ShiftType.OFF && back > wdStart) warnings += "Sales del trabajo muy tarde: hoy no llegas a ${s.sleepHours} h de sueño."

        // Huecos libres
        val sorted = items.sortedWith(compareBy({ it.start }, { it.end }))
        val free = mutableListOf<PlanItem>()
        var cursor = W
        for (it in sorted) {
            if (it.start - cursor >= 20) {
                free += PlanItem("free_$cursor", Kind.FREE, "Libre", "Descanso · ${fmtDur(it.start - cursor)}", cursor, it.start, checkable = false, notifyLead = null)
            }
            cursor = maxOf(cursor, it.end)
        }

        val all = (items + free + notes).sortedWith(compareBy({ it.start }, { if (it.kind == Kind.NOTE) 1 else 0 }))
        return DayPlan(d, all, skippedItems, W, B, warnings, workout, prog?.done ?: emptySet())
    }

    private fun findSlot(busy: List<IntRange>, dur: Int, a: Int, b: Int, late: Boolean): Int? {
        if (b - a < dur) return null
        val blocks = busy.filter { it.last >= a && it.first < b }.sortedBy { it.first }
        val segs = mutableListOf<Pair<Int, Int>>()
        var cur = a
        for (r in blocks) {
            if (r.first > cur) segs += cur to minOf(r.first, b)
            cur = maxOf(cur, r.last + 1)
            if (cur >= b) break
        }
        if (cur < b) segs += cur to b
        val ok = segs.filter { it.second - it.first >= dur }
        if (ok.isEmpty()) return null
        return if (late) ok.last().second - dur else ok.first().first
    }
}
