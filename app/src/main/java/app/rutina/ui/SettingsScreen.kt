package app.rutina.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.rutina.data.AppState
import app.rutina.data.CustomTask
import app.rutina.data.DayPart
import app.rutina.data.Repo
import app.rutina.data.Settings
import app.rutina.engine.Scheduler
import app.rutina.engine.fmtDur
import app.rutina.ui.theme.C
import java.util.UUID

@Composable
fun SettingsScreen(state: AppState, modifier: Modifier) {
    val ctx = LocalContext.current
    val s = state.settings
    fun set(block: (Settings) -> Settings) = Repo.updateSettings(ctx, block)
    var addTask by remember { mutableStateOf<CustomTask?>(null) }

    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
        item {
            Text("Ajustes", style = MaterialTheme.typography.headlineLarge)
            Text("Todo se recalcula al momento.", color = C.Dim)

            SectionTitle("Mis cosas")
            Card(Modifier.fillMaxWidth()) {
                Column {
                    if (state.customTasks.isEmpty()) {
                        Text("Añade lo que quieras meter en tu día (estudiar, limpiar, inglés…). La app le busca hueco.", color = C.Dim, fontSize = 13.sp)
                    }
                    state.customTasks.forEach { t ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f).clickable { addTask = t }) {
                                Text(t.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${fmtDur(t.minutes)} · ${t.part.label} · " + t.days.sorted().joinToString("") { dayShort[it - 1] },
                                    color = C.Dim, fontSize = 12.sp,
                                )
                            }
                            Switch(t.enabled, { on ->
                                Repo.update(ctx) { st -> st.copy(customTasks = st.customTasks.map { if (it.id == t.id) it.copy(enabled = on) else it }) }
                            })
                            IconButton(onClick = {
                                Repo.update(ctx) { st -> st.copy(customTasks = st.customTasks.filter { it.id != t.id }) }
                            }) { Icon(Icons.Rounded.Delete, "borrar", tint = C.Dim) }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    FilledTonalButton(onClick = { addTask = CustomTask(UUID.randomUUID().toString(), "") }) {
                        Icon(Icons.Rounded.Add, null, Modifier.size(18.dp)); Text(" Añadir")
                    }
                }
            }

            SectionTitle("Sueño")
            Card(Modifier.fillMaxWidth()) {
                Column {
                    StepperRow("Horas de sueño", s.sleepHours, step = 1, min = 6, max = 10, unit = { "$it h" }) { v -> set { it.copy(sleepHours = v) } }
                    StepperRow("Desconectar antes", s.windDown, step = 5, min = 0, max = 90) { v -> set { it.copy(windDown = v) } }
                    HorizontalDivider(color = C.Outline)
                    Text("Despertar (la hora de dormir se calcula sola)", color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
                    TimeRow("Turno de mañana", s.wakeMorningShift) { v -> set { it.copy(wakeMorningShift = v) } }
                    TimeRow("Turno de noche", s.wakeNightShift) { v -> set { it.copy(wakeNightShift = v) } }
                    TimeRow("Día libre", s.wakeOff) { v -> set { it.copy(wakeOff = v) } }
                }
            }

            SectionTitle("Gym")
            Card(Modifier.fillMaxWidth()) {
                Column {
                    Text("Días de gym", color = C.Dim, fontSize = 12.sp)
                    Spacer(Modifier.height(8.dp))
                    DayChips(s.gymDays) { d -> set { it.copy(gymDays = if (d in it.gymDays) it.gymDays - d else it.gymDays + d) } }
                    Spacer(Modifier.height(8.dp))
                    StepperRow("Entreno", s.gymMinutes, step = 5, min = 30, max = 150) { v -> set { it.copy(gymMinutes = v) } }
                    StepperRow("Bici (cada trayecto)", s.bikeToGym, step = 1, min = 0, max = 45) { v -> set { it.copy(bikeToGym = v) } }
                    StepperRow("Ducha", s.showerMinutes, step = 5, min = 0, max = 40) { v -> set { it.copy(showerMinutes = v) } }
                    Text("Bloque total: ${fmtDur(Scheduler.gymTotal(s))}", color = C.Lime, fontSize = 13.sp)
                    SwitchRow(
                        "Entrenar antes del turno de mañana",
                        "Madrugas y llegas entrenado. Si está apagado, vas al salir del trabajo.",
                        s.gymBeforeMorningShift,
                    ) { v -> set { it.copy(gymBeforeMorningShift = v) } }
                }
            }

            SectionTitle("Trabajo y trayectos")
            Card(Modifier.fillMaxWidth()) {
                Column {
                    TimeRow("Mañana: entrada", s.morningStart) { v -> set { it.copy(morningStart = v) } }
                    TimeRow("Mañana: salida", s.morningEnd) { v -> set { it.copy(morningEnd = v) } }
                    TimeRow("Noche: entrada", s.nightStart) { v -> set { it.copy(nightStart = v) } }
                    TimeRow("Noche: salida (L-X, D)", s.nightEnd) { v -> set { it.copy(nightEnd = v) } }
                    TimeRow("Noche: salida (J-V-S)", s.nightEndLong) { v -> set { it.copy(nightEndLong = v) } }
                    HorizontalDivider(color = C.Outline)
                    StepperRow("Casa → trabajo", s.commuteToWork, step = 1, min = 0, max = 90) { v -> set { it.copy(commuteToWork = v) } }
                    StepperRow("Trabajo → casa", s.commuteHome, step = 1, min = 0, max = 90) { v -> set { it.copy(commuteHome = v) } }
                }
            }

            SectionTitle("Uber")
            Card(Modifier.fillMaxWidth()) {
                Column {
                    TimeRow("Empiezo", s.uberStart) { v -> set { it.copy(uberStart = v) } }
                    TimeRow("Termino", s.uberEnd) { v -> set { it.copy(uberEnd = v) } }
                    SwitchRow("Uber en días de turno de mañana", null, s.uberOnMorningShift) { v -> set { it.copy(uberOnMorningShift = v) } }
                    SwitchRow("Uber en días libres", null, s.uberOnOff) { v -> set { it.copy(uberOnOff = v) } }
                    StepperRow("Meta semanal", s.weeklyUberGoalHours, step = 1, min = 0, max = 60, unit = { "$it h" }) { v -> set { it.copy(weeklyUberGoalHours = v) } }
                    Text("Si el Uber choca con tus 8 h de sueño, la app lo recorta y te avisa.", color = C.Dim, fontSize = 12.sp)
                }
            }

            SectionTitle("Personal")
            Card(Modifier.fillMaxWidth()) {
                Column {
                    StepperRow("Lectura", s.readingMinutes, step = 5, min = 5, max = 120) { v -> set { it.copy(readingMinutes = v) } }
                    StepperRow("Llamada con tu novia", s.callMinutes, step = 5, min = 5, max = 120) { v -> set { it.copy(callMinutes = v) } }
                    SwitchRow("Preparar comidas el domingo", "1 h para tápers de la semana", s.mealPrepSunday) { v -> set { it.copy(mealPrepSunday = v) } }
                }
            }

            SectionTitle("Avisos")
            Card(Modifier.fillMaxWidth()) {
                Column {
                    SwitchRow("Notificaciones", "Gym, salir al trabajo, Uber, hora de dormir…", s.notifications) { v -> set { it.copy(notifications = v) } }
                }
            }
            Spacer(Modifier.height(32.dp))
        }
    }

    addTask?.let { t ->
        TaskDialog(t, onDismiss = { addTask = null }) { saved ->
            Repo.update(ctx) { st ->
                val exists = st.customTasks.any { it.id == saved.id }
                st.copy(customTasks = if (exists) st.customTasks.map { if (it.id == saved.id) saved else it } else st.customTasks + saved)
            }
            addTask = null
        }
    }
}

@Composable
private fun TaskDialog(initial: CustomTask, onDismiss: () -> Unit, onSave: (CustomTask) -> Unit) {
    var t by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = C.Surface,
        title = { Text("Nueva cosa") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(t.title, { t = t.copy(title = it) }, label = { Text("¿Qué?") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                StepperRow("Duración", t.minutes, step = 5, min = 5, max = 240) { t = t.copy(minutes = it) }
                Text("¿Cuándo prefieres?", color = C.Dim, fontSize = 12.sp)
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    DayPart.entries.forEachIndexed { i, p ->
                        SegmentedButton(
                            selected = t.part == p, onClick = { t = t.copy(part = p) },
                            shape = SegmentedButtonDefaults.itemShape(i, DayPart.entries.size),
                            icon = {},
                            colors = SegmentedButtonDefaults.colors(activeContainerColor = C.Lime, activeContentColor = C.Bg, inactiveContainerColor = C.Surface2),
                        ) { Text(if (p == DayPart.ANY) "Libre" else p.label, fontSize = 11.sp, maxLines = 1) }
                    }
                }
                Text("Días", color = C.Dim, fontSize = 12.sp)
                DayChips(t.days) { d -> t = t.copy(days = if (d in t.days) t.days - d else t.days + d) }
            }
        },
        confirmButton = { TextButton(enabled = t.title.isNotBlank() && t.days.isNotEmpty(), onClick = { onSave(t.copy(title = t.title.trim())) }) { Text("Guardar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
