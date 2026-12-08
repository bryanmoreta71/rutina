package app.rutina.engine

import android.content.Context
import app.rutina.data.AppState
import app.rutina.data.Repo
import java.time.DayOfWeek
import java.time.LocalDate

/** Acciones que tocan el estado y además mantienen la lógica (rotación del gym, etc.). */
object Actions {

    /**
     * Tacha o destacha. No deja tachar algo que todavía no ha llegado (salvo el margen de ajustes).
     * Devuelve null si se hizo, o la hora desde la que se podrá tachar.
     */
    fun toggle(context: Context, date: LocalDate, itemId: String, force: Boolean = false): String? {
        val state = Repo.get(context)
        val isDone = itemId in (state.progress[date.toString()]?.done ?: emptySet())
        if (!isDone && !force) {
            val item = Scheduler.plan(state, date).items.firstOrNull { it.id == itemId }
            if (item != null && !Scheduler.canCheck(state, date, item)) {
                val day = if (date == LocalDate.now()) "" else if (date == LocalDate.now().plusDays(1)) " de mañana" else " del ${date.dayOfMonth}"
                return fmt(item.start - state.settings.checkGrace) + day
            }
        }
        Repo.update(context) { s ->
            val key = date.toString()
            val p = s.progress[key] ?: app.rutina.data.DayProgress()
            val nowDone = itemId !in p.done
            val done = if (nowDone) p.done + itemId else p.done - itemId
            var np = p.copy(done = done, skipped = p.skipped - itemId)
            if (itemId == "gym") {
                np = np.copy(workoutDone = if (nowDone) Workouts.forDate(s, date).id else null)
            }
            s.copy(progress = s.progress + (key to np))
        }
        return null
    }

    fun markDone(context: Context, date: LocalDate, itemId: String, force: Boolean = false) {
        val s = Repo.get(context)
        if (itemId !in (s.progress[date.toString()]?.done ?: emptySet())) toggle(context, date, itemId, force)
    }

    /** "Salí antes/tarde": fija la hora real de salida y la app reacomoda el resto. */
    fun setWorkEnd(context: Context, date: LocalDate, minutes: Int) {
        Repo.updateDay(context, date.toString()) { it.copy(workEnd = minutes) }
    }
}

data class WeekStats(
    val days: List<Pair<LocalDate, Int>>, // fecha -> % cumplido (solo días pasados/hoy)
    val gymDone: Int,
    val gymPlanned: Int,
    val sleepOnTime: Int,
    val uberMinutes: Int,
    val readingDays: Int,
)

object Stats {

    /** Días de gym seguidos cumplidos (los días sin gym no rompen la racha). */
    fun gymStreak(state: AppState, today: LocalDate): Int {
        var streak = 0
        var d = today
        val todayDone = "gym" in (state.progress[today.toString()]?.done ?: emptySet())
        if (!todayDone) d = d.minusDays(1)
        repeat(400) {
            val r = Scheduler.resolve(state, d)
            val p = state.progress[d.toString()]
            val done = p?.done?.contains("gym") == true
            if (done) streak++
            else if (r.gym && p?.skipped?.contains("gym") != true) return streak
            d = d.minusDays(1)
            if (d.isBefore(firstUse(state))) return streak
        }
        return streak
    }

    /** Días seguidos con al menos 70 % del día cumplido. */
    fun dayStreak(state: AppState, today: LocalDate): Int {
        var streak = 0
        var d = today
        if (Scheduler.plan(state, today).score < 70) d = d.minusDays(1)
        while (!d.isBefore(firstUse(state))) {
            if (Scheduler.plan(state, d).score >= 70) streak++ else break
            d = d.minusDays(1)
        }
        return streak
    }

    private fun firstUse(state: AppState): LocalDate =
        state.progress.keys.minOrNull()?.let { LocalDate.parse(it) } ?: LocalDate.now()

    fun week(state: AppState, anyDay: LocalDate, today: LocalDate): WeekStats {
        val monday = anyDay.with(DayOfWeek.MONDAY)
        val days = mutableListOf<Pair<LocalDate, Int>>()
        var gymDone = 0; var gymPlanned = 0; var sleep = 0; var uber = 0; var reading = 0
        for (i in 0 until 7) {
            val d = monday.plusDays(i.toLong())
            val plan = Scheduler.plan(state, d)
            if (plan.day.gym) gymPlanned++
            if (!d.isAfter(today)) days += d to plan.score
            val done = plan.done
            if ("gym" in done) gymDone++
            if ("sleep" in done) sleep++
            if (done.any { it.startsWith("c_") }) reading++
            plan.items.firstOrNull { it.id == "uber" && it.id in done }?.let { uber += it.end - it.start }
        }
        return WeekStats(days, gymDone, gymPlanned, sleep, uber, reading)
    }
}
