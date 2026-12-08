package app.rutina.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.rutina.engine.fmt
import app.rutina.engine.fmtDur
import app.rutina.ui.theme.C

@Composable
fun Card(modifier: Modifier = Modifier, color: Color = C.Surface, onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    Box(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .background(color)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(16.dp)
    ) { CompositionLocalProvider(LocalContentColor provides C.Text) { content() } }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(), style = MaterialTheme.typography.labelSmall, color = C.Dim,
        modifier = modifier.padding(start = 4.dp, top = 20.dp, bottom = 8.dp),
    )
}

@Composable
fun CheckCircle(checked: Boolean, color: Color = C.Lime, size: Dp = 30.dp, locked: Boolean = false, onClick: () -> Unit) {
    val bg by animateColorAsState(if (checked) color else Color.Transparent, label = "bg")
    val border by animateColorAsState(if (checked) color else C.Dim.copy(alpha = if (locked) 0.25f else 0.6f), label = "br")
    Box(
        Modifier.size(size).clip(CircleShape).background(bg).border(2.dp, border, CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) Icon(Icons.Rounded.Check, null, tint = C.Bg, modifier = Modifier.size(size * 0.62f))
        else if (locked) Icon(Icons.Rounded.Lock, "todavía no", tint = C.Dim.copy(alpha = 0.5f), modifier = Modifier.size(size * 0.45f))
    }
}

@Composable
fun ProgressRing(percent: Int, size: Dp = 64.dp, stroke: Dp = 7.dp, color: Color = C.Lime, label: @Composable () -> Unit) {
    val anim by animateFloatAsState(percent / 100f, label = "ring")
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val st = stroke.toPx()
            val d = this.size.minDimension - st
            val tl = Offset(st / 2, st / 2)
            drawArc(C.Surface2, 0f, 360f, false, tl, Size(d, d), style = Stroke(st))
            drawArc(color, -90f, 360f * anim, false, tl, Size(d, d), style = Stroke(st, cap = StrokeCap.Round))
        }
        label()
    }
}

@Composable
fun LinearBar(fraction: Float, color: Color = C.Lime, modifier: Modifier = Modifier) {
    val anim by animateFloatAsState(fraction.coerceIn(0f, 1f), label = "bar")
    Canvas(modifier.fillMaxWidth().padding(vertical = 6.dp).height(8.dp)) {
        val h = size.height
        drawRoundRect(C.Surface2, cornerRadius = CornerRadius(h / 2, h / 2))
        if (anim > 0f) drawRoundRect(color, size = Size(maxOf(size.width * anim, h), h), cornerRadius = CornerRadius(h / 2, h / 2))
    }
}

/** Fila de ajuste con −/+ */
@Composable
fun StepperRow(label: String, value: Int, step: Int = 5, min: Int = 0, max: Int = 600, unit: (Int) -> String = { fmtDur(it) }, onChange: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        FilledTonalIconButton(onClick = { onChange((value - step).coerceAtLeast(min)) }, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Rounded.Remove, "menos", Modifier.size(18.dp))
        }
        Text(unit(value), Modifier.width(96.dp).padding(horizontal = 4.dp), style = MaterialTheme.typography.titleMedium,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        FilledTonalIconButton(onClick = { onChange((value + step).coerceAtMost(max)) }, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Rounded.Add, "más", Modifier.size(18.dp))
        }
    }
}

@Composable
fun SwitchRow(label: String, sub: String? = null, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            if (sub != null) Text(sub, style = MaterialTheme.typography.labelMedium, color = C.Dim)
        }
        Switch(checked, onChange)
    }
}

/** Fila con hora editable (abre un reloj). */
@Composable
fun TimeRow(label: String, minutes: Int, onChange: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().clickable { open = true }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Box(Modifier.clip(RoundedCornerShape(10.dp)).background(C.Surface2).padding(horizontal = 12.dp, vertical = 6.dp)) {
            Text(fmt(minutes), style = MaterialTheme.typography.titleMedium, color = C.Lime)
        }
    }
    if (open) TimeDialog(label, minutes, onDismiss = { open = false }) { onChange(it); open = false }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeDialog(title: String, minutes: Int, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    val m = ((minutes % 1440) + 1440) % 1440
    val st = rememberTimePickerState(m / 60, m % 60, is24Hour = false)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = C.Surface,
        title = { Text(title) },
        text = {
            TimePicker(
                st,
                colors = TimePickerDefaults.colors(
                    clockDialColor = C.Surface2,
                    selectorColor = C.Lime,
                    timeSelectorSelectedContainerColor = Color(0xFF2B3510),
                    timeSelectorSelectedContentColor = C.Lime,
                    timeSelectorUnselectedContainerColor = C.Surface2,
                    periodSelectorSelectedContainerColor = Color(0xFF2B3510),
                    periodSelectorSelectedContentColor = C.Lime,
                ),
            )
        },
        confirmButton = { TextButton(onClick = { onPick(st.hour * 60 + st.minute) }) { Text("Listo") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
fun Pill(text: String, color: Color, modifier: Modifier = Modifier) {
    Box(modifier.clip(CircleShape).background(color.copy(alpha = 0.15f)).padding(horizontal = 10.dp, vertical = 4.dp)) {
        Text(text, color = color, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun StatTile(value: String, label: String, color: Color = C.Text, modifier: Modifier = Modifier) {
    Card(modifier) {
        Column {
            Text(value, style = MaterialTheme.typography.headlineMedium, color = color)
            Spacer(Modifier.size(2.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = C.Dim)
        }
    }
}

val dayShort = listOf("L", "M", "X", "J", "V", "S", "D")
val dayLong = listOf("Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo")

@Composable
fun DayChips(selected: Set<Int>, onToggle: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        for (i in 1..7) {
            val on = i in selected
            Box(
                Modifier.size(38.dp).clip(CircleShape)
                    .background(if (on) C.Lime else C.Surface2)
                    .clickable { onToggle(i) },
                contentAlignment = Alignment.Center,
            ) {
                Text(dayShort[i - 1], color = if (on) C.Bg else C.Dim, fontWeight = FontWeight.Bold)
            }
        }
    }
}
