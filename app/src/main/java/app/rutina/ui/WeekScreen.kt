package app.rutina.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.rutina.data.AppState
import app.rutina.data.Repo
import app.rutina.data.ShiftType
import app.rutina.engine.Scheduler
import app.rutina.engine.fmt
import app.rutina.ui.theme.C
import java.time.LocalDate

@Composable
fun WeekScreen(state: AppState, today: LocalDate, modifier: Modifier) {
    val ctx = LocalContext.current
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
        item {
            Text("Tu semana", style = MaterialTheme.typography.headlineLarge)
            Text("Toca el turno de cada día. Solo esto y la app arma todo lo demás.", color = C.Dim)
            SectionTitle("Próximos 14 días")
        }
        for (i in 0 until 14) {
            val date = today.plusDays(i.toLong())
            item(key = date.toString()) {
                val d = Scheduler.resolve(state, date)
                val plan = Scheduler.plan(state, date)
                Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    dayTitle(date, today) + (if (i > 0) " ${date.dayOfMonth}" else ""),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    when (d.shift) {
                                        ShiftType.OFF -> "Libre · dormir ${fmt(plan.bedtime)}"
                                        else -> "${fmt(d.workStart)} – ${fmt(d.workEnd)} · dormir ${fmt(plan.bedtime)}"
                                    },
                                    color = C.Dim, fontSize = 12.sp,
                                )
                            }
                            MiniToggle(Icons.Rounded.FitnessCenter, d.gym, C.Lime) {
                                Repo.updateDay(ctx, date.toString()) { it.copy(gym = !d.gym) }
                            }
                            Spacer(Modifier.width(6.dp))
                            MiniToggle(Icons.Rounded.DirectionsCar, d.uber, C.Amber) {
                                Repo.updateDay(ctx, date.toString()) { it.copy(uber = !d.uber) }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        ShiftSelector(d.shift) { t ->
                            Repo.updateDay(ctx, date.toString()) { it.copy(shift = t, workStart = null, workEnd = null) }
                        }
                    }
                }
            }
        }
        item {
            SectionTitle("Patrón por defecto")
            Text("Lo que se pone solo cuando no marcas nada para un día.", color = C.Dim, fontSize = 13.sp)
            Spacer(Modifier.height(8.dp))
        }
        for (dow in 1..7) {
            item(key = "pattern_$dow") {
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(dayLong[dow - 1], Modifier.width(96.dp))
                    Box(Modifier.weight(1f)) {
                        ShiftSelector(state.weekPattern[dow] ?: ShiftType.OFF) { t ->
                            Repo.update(ctx) { it.copy(weekPattern = it.weekPattern + (dow to t)) }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun MiniToggle(icon: androidx.compose.ui.graphics.vector.ImageVector, on: Boolean, color: Color, onClick: () -> Unit) {
    Box(
        Modifier.size(38.dp).clip(CircleShape)
            .background(if (on) color.copy(alpha = 0.2f) else C.Surface2)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = if (on) color else C.Dim.copy(alpha = 0.5f), modifier = Modifier.size(20.dp))
    }
}
