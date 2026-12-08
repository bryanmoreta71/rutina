package app.rutina

import app.rutina.data.AppState
import app.rutina.data.CustomTask
import app.rutina.data.migrate
import app.rutina.data.DayConfig
import app.rutina.data.ShiftType
import app.rutina.engine.Kind
import app.rutina.engine.Scheduler
import app.rutina.engine.fmt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SchedulerTest {
    // 2026-12-07 es lunes
    private val mon = LocalDate.of(2026, 12, 7)
    private val base = AppState().migrate()

    private fun dump(title: String, st: AppState, d: LocalDate) {
        val p = Scheduler.plan(st, d)
        println("\n=== $title (${d.dayOfWeek}) wake ${fmt(p.wake)} bed ${fmt(p.bedtime)}")
        p.items.forEach { println("  ${fmt(it.start).padStart(8)} – ${fmt(it.end).padStart(8)}  ${it.kind}  ${it.title}") }
        p.warnings.forEach { println("  ! $it") }
    }

    private fun noOverlap(st: AppState, d: LocalDate) {
        val items = Scheduler.plan(st, d).items.filter { it.kind != Kind.NOTE && it.end > it.start }.sortedBy { it.start }
        items.zipWithNext().forEach { (a, b) -> assertTrue("${a.title} se solapa con ${b.title}", a.end <= b.start) }
    }

    @Test fun morningShift() {
        val st = base.copy()
        dump("Turno mañana + gym + Uber", st, mon)
        noOverlap(st, mon)
        val p = Scheduler.plan(st, mon)
        val gym = p.items.first { it.kind == Kind.GYM }
        assertTrue(gym.start >= 16 * 60 + 12)
        assertEquals(9 * 60, p.wake)
    }

    @Test fun leftEarly() {
        val st = base.copy(days = mapOf(mon.toString() to DayConfig(workEnd = 14 * 60 + 30)))
        dump("Salí a las 2:30", st, mon)
        noOverlap(st, mon)
        assertTrue(Scheduler.plan(st, mon).items.first { it.kind == Kind.GYM }.start < 16 * 60)
    }

    @Test fun nightShiftThursday() {
        val thu = mon.plusDays(3)
        val st = base.copy(days = mapOf(thu.toString() to DayConfig(shift = ShiftType.NIGHT)))
        dump("Noche jueves", st, thu)
        noOverlap(st, thu)
        assertEquals(23 * 60, Scheduler.resolve(st, thu).workEnd)
    }

    @Test fun nightWithUberForced() {
        val st = base.copy(days = mapOf(mon.toString() to DayConfig(shift = ShiftType.NIGHT, uber = true)))
        dump("Noche + Uber forzado", st, mon)
        noOverlap(st, mon)
    }

    @Test fun earlyGymBeforeMorning() {
        val st = base.copy(settings = base.settings.copy(gymBeforeMorningShift = true))
        dump("Gym antes del turno de mañana", st, mon)
        noOverlap(st, mon)
    }

    @Test fun sunday() {
        val sun = mon.plusDays(6)
        dump("Domingo libre", base.copy(), sun)
        noOverlap(base.copy(), sun)
    }

    @Test fun leaveAt5() {
        val st = base.copy(days = mapOf(mon.toString() to DayConfig(workEnd = 17 * 60)))
        dump("Salida a las 5", st, mon)
        noOverlap(st, mon)
    }

    @Test fun carryOverAfterMidnight() {
        val tue = mon.plusDays(1)
        val carried = Scheduler.carryOver(base, tue)
        println("\n=== Martes 12:30 am, arrastrado del lunes")
        carried.forEach { println("  ${fmt(it.item.start)}  ${it.item.title}  (${it.date})") }
        assertTrue(carried.any { it.item.kind == Kind.SLEEP && it.item.start == 60 && it.date == mon })
        val cur = Scheduler.current(base, tue, 30)!!
        println("  Ahora a las 12:30 am: ${cur.item.title} (${cur.date})")
        assertEquals(mon, cur.date)
    }

    @Test fun cannotCheckBeforeTime() {
        val p = Scheduler.plan(base, mon)
        val uber = p.items.first { it.kind == Kind.UBER }
        assertTrue(!Scheduler.canCheck(base, mon, uber, mon.atTime(17, 0)))
        assertTrue(Scheduler.canCheck(base, mon, uber, mon.atTime(18, 50)))
    }

    @Test fun fixedTimeRoutine() {
        val st = base.copy(customTasks = base.customTasks + CustomTask("gf", "Buscar a mi novia", 30, fixedTime = 0, emoji = "❤️"))
        dump("Rutina fija a las 12:00 am", st, mon)
        val it = Scheduler.plan(st, mon).items.first { it.id == "c_gf" }
        assertEquals(1440, it.start)
    }

    @Test fun noPersonalDefaultsForNewUser() {
        val fresh = AppState(customTasks = app.rutina.data.defaultTasks(), schemaVersion = 2)
        assertTrue(Scheduler.plan(fresh, mon).items.none { it.title.contains("novia") })
    }
}
