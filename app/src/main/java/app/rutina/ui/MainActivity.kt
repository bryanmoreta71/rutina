package app.rutina.ui

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.rutina.data.Repo
import app.rutina.engine.logicalNow
import app.rutina.notify.Alarms
import app.rutina.ui.theme.C
import app.rutina.ui.theme.RutinaTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private val askNotif = registerForActivityResult(ActivityResultContracts.RequestPermission()) { Alarms.refreshAll(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(C.Bg.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(C.Surface.toArgb()),
        )
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33) askNotif.launch(Manifest.permission.POST_NOTIFICATIONS)
        setContent { RutinaTheme { Root() } }
    }

    override fun onResume() {
        super.onResume()
        Alarms.refreshAll(this)
    }
}

private enum class Tab(val label: String) { TODAY("Hoy"), WEEK("Semana"), GYM("Gym"), PROGRESS("Progreso"), SETTINGS("Ajustes") }

@Composable
private fun Root() {
    val state by Repo.state.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(Tab.TODAY) }
    var tick by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) { delay(30_000); tick++ }
    }
    @Suppress("UNUSED_EXPRESSION") tick
    val (today, now) = logicalNow()

    Scaffold(
        containerColor = C.Bg,
        bottomBar = {
            NavigationBar(containerColor = C.Surface) {
                Tab.entries.forEach { t ->
                    val icon = when (t) {
                        Tab.TODAY -> Icons.Rounded.Today
                        Tab.WEEK -> Icons.Rounded.CalendarMonth
                        Tab.GYM -> Icons.Rounded.FitnessCenter
                        Tab.PROGRESS -> Icons.Rounded.Insights
                        Tab.SETTINGS -> Icons.Rounded.Tune
                    }
                    NavigationBarItem(
                        selected = tab == t, onClick = { tab = t },
                        icon = { Icon(icon, t.label) },
                        label = { Text(t.label, fontSize = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = C.Bg, indicatorColor = C.Lime,
                            selectedTextColor = C.Lime, unselectedIconColor = C.Dim, unselectedTextColor = C.Dim,
                        ),
                    )
                }
            }
        },
    ) { pad ->
        val m = Modifier.padding(pad)
        when (tab) {
            Tab.TODAY -> TodayScreen(state, today, now, m, openGym = { tab = Tab.GYM })
            Tab.WEEK -> WeekScreen(state, today, m)
            Tab.GYM -> GymScreen(state, today, m)
            Tab.PROGRESS -> ProgressScreen(state, today, m)
            Tab.SETTINGS -> SettingsScreen(state, m)
        }
    }
}
