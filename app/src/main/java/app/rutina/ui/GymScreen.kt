package app.rutina.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.rutina.data.AppState
import app.rutina.data.Repo
import app.rutina.engine.Actions
import app.rutina.engine.Exercise
import app.rutina.engine.Workouts
import app.rutina.ui.theme.C
import java.time.DayOfWeek
import java.time.LocalDate

@Composable
fun GymScreen(state: AppState, today: LocalDate, modifier: Modifier) {
    val ctx = LocalContext.current
    val w = Workouts.forDate(state, today)
    val prog = state.progress[today.toString()]
    val sets = prog?.exercises ?: emptyMap()
    val gymDone = prog?.done?.contains("gym") == true
    val monday = today.with(DayOfWeek.MONDAY)
    val doneThisWeek = (0 until 7).mapNotNull { state.progress[monday.plusDays(it.toLong()).toString()]?.workoutDone }
    val all = w.exercises + Workouts.finisher
    val totalSets = all.sumOf { it.sets }
    val doneSets = all.sumOf { minOf(sets[it.id] ?: 0, it.sets) }

    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
        item {
            Text("HOY TOCA", style = MaterialTheme.typography.labelSmall, color = C.Lime)
            Text(w.name, style = MaterialTheme.typography.headlineLarge)
            Text(w.focus, color = C.Dim)
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                LinearBar(if (totalSets == 0) 0f else doneSets.toFloat() / totalSets, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(10.dp))
                Text("$doneSets/$totalSets series", color = C.Dim, fontSize = 12.sp)
            }
            SectionTitle("Semana")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Workouts.split.forEach { sw ->
                    val done = sw.id in doneThisWeek
                    val isToday = sw.id == w.id
                    Box(
                        Modifier.weight(1f).clip(CircleShape)
                            .background(if (done) C.Lime else if (isToday) C.Lime.copy(alpha = 0.15f) else C.Surface)
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(sw.name, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                            color = if (done) C.Bg else if (isToday) C.Lime else C.Dim, maxLines = 1)
                    }
                }
            }
            Text(
                "Si un día no vas, mañana toca el que faltó: así pierna nunca se queda atrás.",
                color = C.Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp),
            )
            SectionTitle("Ejercicios · toca cada serie")
        }
        items(all, key = { it.id }) { ex ->
            ExerciseRow(ex, sets[ex.id] ?: 0) { n ->
                Repo.updateProgress(ctx, today.toString()) { it.copy(exercises = it.exercises + (ex.id to n)) }
            }
        }
        item {
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {
                    Actions.toggle(ctx, today, "gym")?.let {
                        android.widget.Toast.makeText(ctx, "El gym de hoy se desbloquea a las $it", android.widget.Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = if (gymDone) C.Surface2 else C.Lime, contentColor = if (gymDone) C.Lime else C.Bg),
            ) {
                Icon(Icons.Rounded.Check, null); Spacer(Modifier.width(8.dp))
                Text(if (gymDone) "Entreno hecho ✓ (toca para deshacer)" else "Terminar entreno", fontWeight = FontWeight.Bold)
            }
            SectionTitle("Consejos para bajar grasa")
            Card(Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Tip("🚲", "Ir al gym en bici o caminando ya es cardio. Ida y vuelta suma.")
                    Tip("🍳", "Proteína en cada comida (huevo, pollo, atún, yogur). Te llena más que el pan.")
                    Tip("🥤", "Fuera de casa: agua o café sin azúcar. Refrescos y comida rápida son lo que más engorda.")
                    Tip("📈", "Sube un poco el peso o las reps cada semana. Anota mentalmente tu marca.")
                    Tip("😴", "Dormir 8 h baja el hambre y ayuda a quemar grasa. Es parte del entreno.")
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun Tip(e: String, t: String) {
    Row { Text(e); Spacer(Modifier.width(10.dp)); Text(t, color = C.Text.copy(alpha = 0.85f), fontSize = 14.sp) }
}

@Composable
private fun ExerciseRow(ex: Exercise, done: Int, onSet: (Int) -> Unit) {
    val complete = done >= ex.sets
    Card(Modifier.fillMaxWidth().padding(vertical = 4.dp), color = if (complete) C.Lime.copy(alpha = 0.08f) else C.Surface) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(ex.name, style = MaterialTheme.typography.titleMedium, color = if (complete) C.Lime else C.Text)
                    Text("${ex.sets} × ${ex.reps}" + if (ex.tip.isNotEmpty()) " · ${ex.tip}" else "", color = C.Dim, fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (i in 1..ex.sets) {
                    val on = i <= done
                    Box(
                        Modifier.size(36.dp).clip(CircleShape)
                            .background(if (on) C.Lime else C.Surface2)
                            .border(1.dp, if (on) C.Lime else C.Outline, CircleShape)
                            .clickable { onSet(if (done == i) i - 1 else i) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("$i", color = if (on) C.Bg else C.Dim, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
