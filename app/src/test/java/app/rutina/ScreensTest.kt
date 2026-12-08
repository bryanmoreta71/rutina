package app.rutina

import androidx.compose.ui.Modifier
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import app.rutina.data.AppState
import app.rutina.data.DayProgress
import app.rutina.data.migrate
import app.rutina.ui.GymScreen
import app.rutina.ui.ProgressScreen
import app.rutina.ui.SettingsScreen
import app.rutina.ui.TodayScreen
import app.rutina.ui.WeekScreen
import app.rutina.ui.theme.RutinaTheme
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class ScreensTest {
    @get:Rule val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_6, theme = "android:Theme.Material.NoActionBar")
    private val mon = LocalDate.of(2026, 12, 7)
    private val st = app.rutina.data.AppState(
        progress = mapOf(
            mon.minusDays(3).toString() to DayProgress(done = setOf("gym", "wake"), workoutDone = "upper"),
            mon.toString() to DayProgress(done = setOf("wake", "breakfast", "work"), exercises = mapOf("upper_bench" to 4, "upper_row" to 2)),
        ),
        weights = mapOf("2026-11-16" to 92.4f, "2026-11-23" to 91.8f, "2026-11-30" to 91.1f, "2026-12-07" to 90.6f),
    ).migrate()

    @Test fun today() = paparazzi.snapshot { RutinaTheme { androidx.compose.material3.Surface(color = app.rutina.ui.theme.C.Bg) { TodayScreen(st, mon, 16 * 60 + 20, Modifier) {} } } }
    @Test fun afterMidnight() = paparazzi.snapshot { RutinaTheme { androidx.compose.material3.Surface(color = app.rutina.ui.theme.C.Bg) { TodayScreen(st, mon.plusDays(1), 30, Modifier) {} } } }
    @Test fun week() = paparazzi.snapshot { RutinaTheme { androidx.compose.material3.Surface(color = app.rutina.ui.theme.C.Bg) { WeekScreen(st, mon, Modifier) } } }
    @Test fun gym() = paparazzi.snapshot { RutinaTheme { androidx.compose.material3.Surface(color = app.rutina.ui.theme.C.Bg) { GymScreen(st, mon, Modifier) } } }
    @Test fun progress() = paparazzi.snapshot { RutinaTheme { androidx.compose.material3.Surface(color = app.rutina.ui.theme.C.Bg) { ProgressScreen(st, mon, Modifier) } } }
    @Test fun settings() = paparazzi.snapshot { RutinaTheme { androidx.compose.material3.Surface(color = app.rutina.ui.theme.C.Bg) { SettingsScreen(st, Modifier) } } }
}
