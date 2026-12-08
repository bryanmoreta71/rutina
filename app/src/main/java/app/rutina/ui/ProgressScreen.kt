package app.rutina.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.rutina.data.AppState
import app.rutina.data.Repo
import app.rutina.engine.Stats
import app.rutina.engine.fmtDur
import app.rutina.ui.theme.C
import java.time.LocalDate

@Composable
fun ProgressScreen(state: AppState, today: LocalDate, modifier: Modifier) {
    val ctx = LocalContext.current
    val week = Stats.week(state, today, today)
    val gymStreak = Stats.gymStreak(state, today)
    val dayStreak = Stats.dayStreak(state, today)
    val goal = state.settings.weeklyUberGoalHours * 60

    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
        item {
            Text("Progreso", style = MaterialTheme.typography.headlineLarge)
            Text("Sin registrar nada: todo sale de lo que vas tachando.", color = C.Dim)
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("🔥 $gymStreak", "gyms seguidos", C.Orange, Modifier.weight(1f))
                StatTile("⚡ $dayStreak", "días ≥70 % seguidos", C.Lime, Modifier.weight(1f))
            }
            SectionTitle("Esta semana")
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().height(140.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                    for (i in 0 until 7) {
                        val score = week.days.getOrNull(i)?.second
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(score?.let { "$it" } ?: "", fontSize = 10.sp, color = C.Dim)
                            Box(Modifier.width(22.dp).height(100.dp), contentAlignment = Alignment.BottomCenter) {
                                Box(Modifier.fillMaxWidth().fillMaxHeight().clip(RoundedCornerShape(8.dp)).background(C.Surface2))
                                if (score != null) {
                                    Box(
                                        Modifier.fillMaxWidth().fillMaxHeight(score / 100f).clip(RoundedCornerShape(8.dp))
                                            .background(if (score >= 70) C.Lime else if (score >= 40) C.Amber else C.Orange)
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(dayShort[i], fontSize = 12.sp, color = C.Dim)
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("${week.gymDone}/${week.gymPlanned}", "gym", C.Lime, Modifier.weight(1f))
                StatTile("${week.sleepOnTime}/7", "a dormir a tiempo", C.Indigo, Modifier.weight(1f))
                StatTile("${week.readingDays}", "días con rutinas tuyas", C.Purple, Modifier.weight(1f))
            }
            if (state.settings.sideJobEnabled) { SectionTitle("${state.settings.sideJobName} (dinero)")
            Card(Modifier.fillMaxWidth()) {
                Column {
                    Row {
                        Text(fmtDur(week.uberMinutes), style = MaterialTheme.typography.headlineMedium, color = C.Amber)
                        Spacer(Modifier.weight(1f))
                        Text("meta ${state.settings.weeklyUberGoalHours} h", color = C.Dim, modifier = Modifier.align(Alignment.Bottom))
                    }
                    LinearBar(if (goal == 0) 0f else week.uberMinutes.toFloat() / goal, C.Amber)
                    Text("Cuenta las horas de cada bloque que tachas.", color = C.Dim, fontSize = 12.sp)
                }
            } }
            SectionTitle("Peso (opcional, 1 vez por semana)")
            WeightCard(state) { kg -> Repo.update(ctx) { it.copy(weights = it.weights + (today.toString() to kg)) } }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun WeightCard(state: AppState, onSave: (Float) -> Unit) {
    var txt by remember { mutableStateOf("") }
    val entries = state.weights.entries.sortedBy { it.key }.takeLast(12)
    Card(Modifier.fillMaxWidth()) {
        Column {
            if (entries.size >= 2) {
                val first = entries.first().value
                val last = entries.last().value
                val diff = last - first
                Text(
                    "%.1f kg  ·  %s%.1f kg".format(last, if (diff <= 0) "" else "+", diff),
                    style = MaterialTheme.typography.titleLarge, color = if (diff <= 0) C.Lime else C.Orange,
                )
                Spacer(Modifier.height(8.dp))
                val min = entries.minOf { it.value } - 0.5f
                val max = entries.maxOf { it.value } + 0.5f
                Canvas(Modifier.fillMaxWidth().height(90.dp)) {
                    val stepX = size.width / (entries.size - 1)
                    val path = Path()
                    entries.forEachIndexed { i, e ->
                        val x = i * stepX
                        val y = size.height * (1 - (e.value - min) / (max - min))
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        drawCircle(C.Lime, 4.dp.toPx(), Offset(x, y))
                    }
                    drawPath(path, C.Lime, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                }
            } else if (entries.size == 1) {
                Text("%.1f kg".format(entries.first().value), style = MaterialTheme.typography.titleLarge)
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    txt, { txt = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                    label = { Text("Peso de hoy (kg)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                FilledTonalButton(onClick = {
                    txt.replace(',', '.').toFloatOrNull()?.let { onSave(it); txt = "" }
                }) { Text("Guardar") }
            }
        }
    }
}
