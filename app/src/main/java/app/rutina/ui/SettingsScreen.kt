package app.rutina.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.rutina.data.AppState
import app.rutina.data.CustomTask
import app.rutina.data.DayPart
import app.rutina.data.Repo
import app.rutina.data.Settings
import app.rutina.engine.Scheduler
import app.rutina.engine.fmt
import app.rutina.engine.fmtDur
import app.rutina.ui.theme.C
import java.util.UUID

@Composable
fun SettingsScreen(state: AppState, modifier: Modifier) {
    val ctx = LocalContext.current
    val s = state.settings
    fun set(block: (Settings) -> Settings) = Repo.updateSettings(ctx, block)
    var editing by remember { mutableStateOf<CustomTask?>(null) }

    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
        item {
            Text("Ajustes", style = MaterialTheme.typography.headlineLarge)
            Text("Todo se recalcula al momento.", color = C.Dim)

            SectionTitle("Mis rutinas")
            Card(Modifier.fillMaxWidth()) {
                Column {
                    Text("Todo lo tuyo: lectura, llamadas, estudiar, limpiar… Toca una para editarla.", color = C.Dim, fontSize = 13.sp)
                    Spacer(Modifier.height(6.dp))
                    state.customTasks.forEach { t ->
                        Row(
                            Modifier.fillMaxWidth().clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                                .clickable { editing = t }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(38.dp).clip(CircleShape).background(C.Surface2), contentAlignment = Alignment.Center) {
                                Text(t.emoji, fontSize = 18.sp)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(t.title, style = MaterialTheme.typography.titleMedium, color = if (t.enabled) C.Text else C.Dim)
                                Text(
                                    fmtDur(t.minutes) + " · " + (t.fixedTime?.let { "a las ${fmt(it)}" } ?: t.part.label.lowercase()) +
                                        " · " + daysLabel(t.days),
                                    color = C.Dim, fontSize = 12.sp,
                                )
                            }
                            Switch(t.enabled, { on ->
                                Repo.update(ctx) { st -> st.copy(customTasks = st.customTasks.map { if (it.id == t.id) it.copy(enabled = on) else it }) }
                            })
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    FilledTonalButton(onClick = { editing = CustomTask(UUID.randomUUID().toString(), "") }) {
                        Icon(Icons.Rounded.Add, null, Modifier.size(18.dp)); Text(" Nueva rutina")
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
                    TextSetting("Cómo vas al gym", s.gymTransport) { v -> set { it.copy(gymTransport = v) } }
                    StepperRow("Trayecto (cada uno)", s.bikeToGym, step = 1, min = 0, max = 45) { v -> set { it.copy(bikeToGym = v) } }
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

            SectionTitle("Trabajo extra")
            Card(Modifier.fillMaxWidth()) {
                Column {
                    SwitchRow("Tengo un trabajo extra", "Uber, delivery, otro empleo…", s.sideJobEnabled) { v -> set { it.copy(sideJobEnabled = v) } }
                    if (s.sideJobEnabled) {
                        TextSetting("Nombre", s.sideJobName) { v -> set { it.copy(sideJobName = v) } }
                        TimeRow("Empiezo", s.uberStart) { v -> set { it.copy(uberStart = v) } }
                        TimeRow("Termino", s.uberEnd) { v -> set { it.copy(uberEnd = v) } }
                        SwitchRow("En días de turno de mañana", null, s.uberOnMorningShift) { v -> set { it.copy(uberOnMorningShift = v) } }
                        SwitchRow("En días libres", null, s.uberOnOff) { v -> set { it.copy(uberOnOff = v) } }
                        StepperRow("Meta semanal", s.weeklyUberGoalHours, step = 1, min = 0, max = 60, unit = { "$it h" }) { v -> set { it.copy(weeklyUberGoalHours = v) } }
                        Text("Si choca con tus horas de sueño, la app lo recorta y te avisa.", color = C.Dim, fontSize = 12.sp)
                    }
                }
            }

            SectionTitle("Comidas")
            Card(Modifier.fillMaxWidth()) {
                SwitchRow("Sugerir comidas", "Desayuno, merienda, almuerzo y cena según tu turno", s.mealsEnabled) { v -> set { it.copy(mealsEnabled = v) } }
            }

            SectionTitle("Tachar y avisos")
            Card(Modifier.fillMaxWidth()) {
                Column {
                    StepperRow("Se puede tachar desde", s.checkGrace, step = 5, min = 0, max = 120, unit = { "$it min antes" }) { v -> set { it.copy(checkGrace = v) } }
                    Text("Así no puedes tachar todo el día de golpe: cada cosa se desbloquea cerca de su hora.", color = C.Dim, fontSize = 12.sp)
                    SwitchRow("Notificaciones", "Gym, salir al trabajo, trabajo extra, hora de dormir…", s.notifications) { v -> set { it.copy(notifications = v) } }
                }
            }
            Spacer(Modifier.height(32.dp))
        }
    }

    editing?.let { t ->
        val exists = state.customTasks.any { it.id == t.id }
        RoutineDialog(
            t,
            onDismiss = { editing = null },
            onDelete = if (exists) ({
                Repo.update(ctx) { st -> st.copy(customTasks = st.customTasks.filter { it.id != t.id }) }; editing = null
            }) else null,
        ) { saved ->
            Repo.update(ctx) { st ->
                st.copy(customTasks = if (exists) st.customTasks.map { if (it.id == saved.id) saved else it } else st.customTasks + saved)
            }
            editing = null
        }
    }
}

fun daysLabel(days: Set<Int>): String = when (days) {
    (1..7).toSet() -> "todos los días"
    (1..5).toSet() -> "L-V"
    setOf(6, 7) -> "fines de semana"
    else -> days.sorted().joinToString("") { dayShort[it - 1] }
}

@Composable
private fun TextSetting(label: String, value: String, onChange: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().clickable { open = true }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Text(value, color = C.Lime, style = MaterialTheme.typography.titleMedium)
    }
    if (open) {
        var txt by remember { mutableStateOf(value) }
        AlertDialog(
            onDismissRequest = { open = false }, containerColor = C.Surface,
            title = { Text(label) },
            text = { OutlinedTextField(txt, { txt = it }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
            confirmButton = { TextButton(enabled = txt.isNotBlank(), onClick = { onChange(txt.trim()); open = false }) { Text("Guardar") } },
            dismissButton = { TextButton(onClick = { open = false }) { Text("Cancelar") } },
        )
    }
}

private val emojis = listOf("⭐", "📖", "📞", "❤️", "📚", "🧘", "🍳", "🧹", "💼", "💻", "🎸", "🙏", "🚶", "💧", "🛒", "🐶")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoutineDialog(initial: CustomTask, onDismiss: () -> Unit, onDelete: (() -> Unit)? = null, onSave: (CustomTask) -> Unit) {
    var t by remember { mutableStateOf(initial) }
    var pickTime by remember { mutableStateOf(false) }
    val chip = FilterChipDefaults.filterChipColors(
        selectedContainerColor = C.Lime, selectedLabelColor = C.Bg, containerColor = C.Surface2, labelColor = C.Dim,
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = C.Surface,
        title = { Text(if (initial.title.isEmpty()) "Nueva rutina" else "Editar rutina") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(t.title, { t = t.copy(title = it) }, label = { Text("Nombre") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(t.note, { t = t.copy(note = it) }, label = { Text("Nota (opcional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    emojis.forEach { e ->
                        Box(
                            Modifier.size(36.dp).clip(CircleShape)
                                .background(if (t.emoji == e) C.Lime.copy(alpha = 0.3f) else C.Surface2)
                                .clickable { t = t.copy(emoji = e) },
                            contentAlignment = Alignment.Center,
                        ) { Text(e, fontSize = 17.sp) }
                    }
                }
                StepperRow("Duración", t.minutes, step = 5, min = 5, max = 240) { t = t.copy(minutes = it) }
                Text("¿Cuándo?", color = C.Dim, fontSize = 12.sp)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DayPart.entries.forEach { p ->
                        FilterChip(t.fixedTime == null && t.part == p, { t = t.copy(part = p, fixedTime = null) }, label = { Text(p.label) }, colors = chip)
                    }
                    FilterChip(
                        t.fixedTime != null, { pickTime = true },
                        label = { Text(t.fixedTime?.let { "A las ${fmt(it)}" } ?: "Hora fija…") }, colors = chip,
                    )
                }
                Text("Días", color = C.Dim, fontSize = 12.sp)
                DayChips(t.days) { d -> t = t.copy(days = if (d in t.days) t.days - d else t.days + d) }
                if (onDelete != null) {
                    TextButton(onClick = onDelete) { Text("Borrar rutina", color = C.Orange) }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = t.title.isNotBlank() && t.days.isNotEmpty(), onClick = { onSave(t.copy(title = t.title.trim(), note = t.note.trim())) }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
    if (pickTime) {
        TimeDialog("Hora fija", t.fixedTime ?: 20 * 60, onDismiss = { pickTime = false }) { t = t.copy(fixedTime = it); pickTime = false }
    }
}
