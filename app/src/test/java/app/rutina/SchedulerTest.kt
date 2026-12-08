package app.rutina

import app.rutina.data.AppState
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
        val st = AppState()
        dump("Turno mañana + gym + Uber", st, mon)
        noOverlap(st, mon)
        val p = Scheduler.plan(st, mon)
        val gym = p.items.first { it.kind == Kind.GYM }
        assertTrue(gym.start >= 16 * 60 + 12)
        assertEquals(9 * 60, p.wake)
    }

    @Test fun leftEarly() {
        val st = AppState(days = mapOf(mon.toString() to DayConfig(workEnd = 14 * 60 + 30)))
        dump("Salí a las 2:30", st, mon)
        noOverlap(st, mon)
        assertTrue(Scheduler.plan(st, mon).items.first { it.kind == Kind.GYM }.start < 16 * 60)
    }

    @Test fun nightShiftThursday() {
        val thu = mon.plusDays(3)
        val st = AppState(days = mapOf(thu.toString() to DayConfig(shift = ShiftType.NIGHT)))
        dump("Noche jueves", st, thu)
        noOverlap(st, thu)
        assertEquals(23 * 60, Scheduler.resolve(st, thu).workEnd)
    }

    @Test fun nightWithUberForced() {
        val st = AppState(days = mapOf(mon.toString() to DayConfig(shift = ShiftType.NIGHT, uber = true)))
        dump("Noche + Uber forzado", st, mon)
        noOverlap(st, mon)
    }

    @Test fun earlyGymBeforeMorning() {
        val st = AppState(settings = AppState().settings.copy(gymBeforeMorningShift = true))
        dump("Gym antes del turno de mañana", st, mon)
        noOverlap(st, mon)
    }

    @Test fun sunday() {
        val sun = mon.plusDays(6)
        dump("Domingo libre", AppState(), sun)
        noOverlap(AppState(), sun)
    }

    @Test fun leaveAt5() {
        val st = AppState(days = mapOf(mon.toString() to DayConfig(workEnd = 17 * 60)))
        dump("Salida a las 5", st, mon)
        noOverlap(st, mon)
    }
}
