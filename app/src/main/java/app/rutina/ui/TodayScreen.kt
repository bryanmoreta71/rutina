package app.rutina.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.rutina.data.AppState
import app.rutina.data.Repo
import app.rutina.data.ShiftType
import app.rutina.engine.Actions
import app.rutina.engine.DayPlan
import app.rutina.engine.Kind
import app.rutina.engine.PlanItem
import app.rutina.engine.Scheduler
import app.rutina.engine.Stats
import app.rutina.engine.fmt
import app.rutina.engine.fmtDur
import app.rutina.ui.theme.C
import app.rutina.ui.theme.color
import app.rutina.ui.theme.icon
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val es = Locale("es")

fun dayTitle(date: LocalDate, today: LocalDate): String = when (date) {
    today -> "Hoy"
    today.minusDays(1) -> "Ayer"
    else -> date.format(DateTimeFormatter.ofPattern("EEEE", es)).replaceFirstChar { it.uppercase() }
}

@Composable
fun TodayScreen(state: AppState, today: LocalDate, now: Int, modifier: Modifier, openGym: () -> Unit) {
    val ctx = LocalContext.current
    var offset by rememberSaveable { mutableStateOf(0L) }
    val date = today.plusDays(offset)
    val plan = Scheduler.plan(state, date)
    val isToday = offset == 0L
    val nowRef = if (isToday) now else -1
    val streak = Stats.gymStreak(state, today)
    var editEnd by remember { mutableStateOf(false) }
    var editTask by remember { mutableStateOf<app.rutina.data.CustomTask?>(null) }
    val carried = if (isToday) Scheduler.carryOver(state, today) else emptyList()
    val showCarried = carried.isNotEmpty() && now < plan.wake + 60
    fun check(d: LocalDate, id: String) {
        Actions.toggle(ctx, d, id)?.let {
            android.widget.Toast.makeText(ctx, "Todavía no toca. Podrás tacharlo desde las $it", android.widget.Toast.LENGTH_SHORT).show()
        }
    }
    fun locked(d: LocalDate, item: PlanItem) = !Scheduler.canCheck(state, d, item)
    fun editFor(item: PlanItem): (() -> Unit)? =
        if (item.kind == Kind.CUSTOM) state.customTasks.firstOrNull { "c_${it.id}" == item.id }?.let { t -> { editTask = t } } else null

    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    ) {
        // Cabecera
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { offset-- }, Modifier.size(32.dp)) { Icon(Icons.Rounded.ChevronLeft, "anterior", tint = C.Dim) }
                        Text(dayTitle(date, today), style = MaterialTheme.typography.headlineLarge)
                        IconButton(onClick = { offset++ }, Modifier.size(32.dp)) { Icon(Icons.Rounded.ChevronRight, "siguiente", tint = C.Dim) }
                    }
                    Text(
                        date.format(DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", es)).replaceFirstChar { it.uppercase() },
                        color = C.Dim, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 8.dp),
                    )
                    if (!isToday) TextButton(onClick = { offset = 0 }) { Text("Volver a hoy") }
                }
                ProgressRing(plan.score, size = 72.dp) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${plan.score}%", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        if (streak > 0) Text("🔥 $streak", fontSize = 11.sp, color = C.Orange)
                    }
                }
            }
        }

        // Turno
        item {
            Spacer(Modifier.height(14.dp))
            ShiftSelector(plan.day.shift) { t ->
                Repo.updateDay(ctx, date.toString()) { it.copy(shift = t, workStart = null, workEnd = null) }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                FilterChip(
                    selected = plan.day.gym, onClick = { Repo.updateDay(ctx, date.toString()) { it.copy(gym = !plan.day.gym) } },
                    label = { Text("Gym") }, leadingIcon = { Icon(Icons.Rounded.FitnessCenter, null, Modifier.size(16.dp)) },
                    colors = chipColors(),
                )
                FilterChip(
                    selected = plan.day.uber, onClick = { Repo.updateDay(ctx, date.toString()) { it.copy(uber = !plan.day.uber) } },
                    label = { Text("Uber") }, leadingIcon = { Icon(Icons.Rounded.DirectionsCar, null, Modifier.size(16.dp)) },
                    colors = chipColors(),
                )
                if (plan.day.shift != ShiftType.OFF) {
                    FilterChip(
                        selected = plan.day.endEdited, onClick = { editEnd = true },
                        label = { Text("Salida ${fmt(plan.day.workEnd)}") },
                        leadingIcon = { Icon(Icons.Rounded.Schedule, null, Modifier.size(16.dp)) },
                        colors = chipColors(),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            SleepSummary(plan, state.settings.sleepHours)
        }

        // Avisos
        if (plan.warnings.isNotEmpty()) item {
            Spacer(Modifier.height(10.dp))
            Card(color = C.Warn.copy(alpha = 0.10f), modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    plan.warnings.forEach {
                        Row {
                            Icon(Icons.Rounded.WarningAmber, null, tint = C.Warn, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(it, color = C.Warn, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }

        // Ahora
        val currentEntry = if (isToday) Scheduler.current(state, today, now) else null
        if (currentEntry != null) item {
            val current = currentEntry.item
            Spacer(Modifier.height(14.dp))
            NowCard(current, now, locked = locked(currentEntry.date, current),
                onCheck = { check(currentEntry.date, current.id) },
                onOpen = { if (current.kind == Kind.GYM) openGym() },
                onLeftNow = if (currentEntry.date == date && current.kind == Kind.WORK && now in plan.day.workStart until plan.day.workEnd) {
                    { Actions.setWorkEnd(ctx, date, now); Actions.markDone(ctx, date, "work") }
                } else null,
            )
        }

        if (showCarried) {
            item { SectionTitle("De anoche · ${dayTitle(today.minusDays(1), today).lowercase()}") }
            items(carried, key = { "y_" + it.item.id }) { e ->
                TimelineRow(
                    item = e.item, done = e.done,
                    active = now >= e.item.start && now < e.item.end,
                    past = now >= e.item.end,
                    locked = locked(e.date, e.item),
                    onCheck = { check(e.date, e.item.id) },
                    onSkip = { Repo.toggleSkip(ctx, e.date.toString(), e.item.id) },
                    onOpen = {},
                    onEdit = editFor(e.item),
                )
            }
        }

        item { SectionTitle("Tu día") }

        items(plan.items, key = { it.id }) { item ->
            TimelineRow(
                item = item,
                done = item.id in plan.done,
                active = nowRef >= item.start && nowRef < item.end,
                past = nowRef >= item.end && nowRef >= 0,
                locked = locked(date, item),
                onCheck = { check(date, item.id) },
                onSkip = { Repo.toggleSkip(ctx, date.toString(), item.id) },
                onOpen = { if (item.kind == Kind.GYM) openGym() else if (item.kind == Kind.WORK) editEnd = true else editFor(item)?.invoke() },
                onEdit = editFor(item),
            )
        }

        if (plan.skippedItems.isNotEmpty()) {
            item { SectionTitle("Saltado hoy") }
            items(plan.skippedItems, key = { "sk_" + it.id }) { item ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 4.dp).alpha(0.6f),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(item.kind.icon(), null, tint = C.Dim, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(item.title, Modifier.weight(1f), textDecoration = TextDecoration.LineThrough)
                    TextButton(onClick = { Repo.toggleSkip(ctx, date.toString(), item.id) }) {
                        Icon(Icons.Rounded.Undo, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Recuperar")
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }

    editTask?.let { t ->
        RoutineDialog(t, onDismiss = { editTask = null }, onDelete = {
            Repo.update(ctx) { st -> st.copy(customTasks = st.customTasks.filter { it.id != t.id }) }; editTask = null
        }) { saved ->
            Repo.update(ctx) { st -> st.copy(customTasks = st.customTasks.map { if (it.id == saved.id) saved else it }) }
            editTask = null
        }
    }

    if (editEnd) {
        WorkEndDialog(
            plan = plan, isToday = isToday, now = now,
            onDismiss = { editEnd = false },
            onPick = { Actions.setWorkEnd(ctx, date, it); editEnd = false },
            onReset = { Repo.updateDay(ctx, date.toString()) { it.copy(workEnd = null) }; editEnd = false },
        )
    }
}

@Composable
private fun chipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = C.Lime.copy(alpha = 0.18f),
    selectedLabelColor = C.Lime,
    selectedLeadingIconColor = C.Lime,
    containerColor = C.Surface,
    labelColor = C.Dim,
    iconColor = C.Dim,
)

@Composable
fun ShiftSelector(selected: ShiftType, onSelect: (ShiftType) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        ShiftType.entries.forEachIndexed { i, t ->
            SegmentedButton(
                selected = selected == t,
                onClick = { onSelect(t) },
                shape = SegmentedButtonDefaults.itemShape(i, ShiftType.entries.size),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = C.Lime, activeContentColor = C.Bg,
                    inactiveContainerColor = C.Surface, inactiveContentColor = C.Dim,
                    activeBorderColor = C.Lime, inactiveBorderColor = C.Outline,
                ),
                icon = {},
            ) {
                Text(
                    when (t) { ShiftType.MORNING -> "☀ Mañana"; ShiftType.NIGHT -> "☾ Noche"; ShiftType.OFF -> "Libre" },
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun SleepSummary(plan: DayPlan, hours: Int) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Indigo.copy(alpha = 0.10f)).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("☀ ${fmt(plan.wake)}", color = C.Amber, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.weight(1f))
        Text("Dormir ${fmt(plan.bedtime)}", color = C.Indigo, fontWeight = FontWeight.Bold)
        Spacer(Modifier.weight(1f))
        Text("$hours h 😴", color = C.Dim)
    }
}

@Composable
private fun NowCard(item: PlanItem, now: Int, locked: Boolean, onCheck: () -> Unit, onOpen: () -> Unit, onLeftNow: (() -> Unit)?) {
    val c = item.kind.color()
    val started = now >= item.start
    Card(color = c.copy(alpha = 0.12f), modifier = Modifier.fillMaxWidth(), onClick = onOpen) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        if (started) "AHORA" else "SIGUIENTE · en ${fmtDur(item.start - now)}",
                        style = MaterialTheme.typography.labelSmall, color = c,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(item.title, style = MaterialTheme.typography.headlineMedium)
                    Text(
                        if (item.end > item.start) "${fmt(item.start)} – ${fmt(item.end)}" else fmt(item.start),
                        color = C.Dim,
                    )
                }
                CheckCircle(false, c, 48.dp, locked = locked, onClick = onCheck)
            }
            Text(item.subtitle, color = C.Text.copy(alpha = 0.8f), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
            if (onLeftNow != null) {
                Spacer(Modifier.height(10.dp))
                FilledTonalButton(onClick = onLeftNow) {
                    Icon(Icons.Rounded.Logout, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                    Text("Salí ahora — reacomodar el día")
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TimelineRow(
    item: PlanItem, done: Boolean, active: Boolean, past: Boolean, locked: Boolean,
    onCheck: () -> Unit, onSkip: () -> Unit, onOpen: () -> Unit, onEdit: (() -> Unit)? = null,
) {
    val c = item.kind.color()
    if (item.kind == Kind.NOTE) {
        Row(Modifier.fillMaxWidth().padding(start = 62.dp, top = 2.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(item.kind.icon(), null, tint = C.Dim, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
            Text("${fmt(item.start)} · ${item.title}: ${item.subtitle}", color = C.Dim, fontSize = 12.sp, fontStyle = FontStyle.Italic)
        }
        return
    }
    var menu by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().animateContentSize().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.width(58.dp)) {
            Text(fmt(item.start), fontSize = 13.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                color = if (active) c else C.Dim)
        }
        if (item.kind == Kind.FREE) {
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(C.Surface.copy(alpha = 0.5f)).padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text("${item.title} · ${item.subtitle.substringAfter("· ")}", color = C.Dim, fontSize = 13.sp)
            }
            return@Row
        }
        Box(Modifier.weight(1f)) {
            Row(
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (active) c.copy(alpha = 0.14f) else C.Surface)
                    .combinedClickable(onClick = onOpen, onLongClick = { menu = true })
                    .padding(12.dp)
                    .alpha(if (done || (past && !active)) 0.55f else 1f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(36.dp).clip(CircleShape).background(c.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                    if (item.emoji != null) Text(item.emoji, fontSize = 18.sp)
                    else Icon(item.kind.icon(), null, tint = c, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(item.title, style = MaterialTheme.typography.titleMedium,
                        textDecoration = if (done) TextDecoration.LineThrough else null)
                    Text(
                        (if (item.end > item.start) "${fmt(item.start)} – ${fmt(item.end)} · " else "") + item.subtitle,
                        color = C.Dim, fontSize = 12.sp, maxLines = 2,
                    )
                }
                if (item.checkable) {
                    Spacer(Modifier.width(8.dp))
                    CheckCircle(done, c, 30.dp, locked = locked && !done, onClick = onCheck)
                }
            }
            DropdownMenu(menu, onDismissRequest = { menu = false }, containerColor = C.Surface2) {
                DropdownMenuItem(text = { Text(if (done) "Desmarcar" else "Marcar hecho") }, onClick = { onCheck(); menu = false })
                if (onEdit != null) DropdownMenuItem(text = { Text("Editar rutina") }, onClick = { onEdit(); menu = false })
                if (item.kind !in setOf(Kind.WORK, Kind.SLEEP, Kind.WAKE)) {
                    DropdownMenuItem(text = { Text("Saltar hoy (libera el hueco)") }, onClick = { onSkip(); menu = false })
                }
            }
        }
    }
}

@Composable
private fun WorkEndDialog(plan: DayPlan, isToday: Boolean, now: Int, onDismiss: () -> Unit, onPick: (Int) -> Unit, onReset: () -> Unit) {
    var custom by remember { mutableStateOf(false) }
    if (custom) {
        TimeDialog("¿A qué hora sales?", plan.day.workEnd, onDismiss = { custom = false }, onPick = onPick)
        return
    }
    val quick = when (plan.day.shift) {
        ShiftType.MORNING -> listOf(15 * 60, 16 * 60, 17 * 60)
        else -> listOf(21 * 60, 22 * 60, 23 * 60)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = C.Surface,
        title = { Text("Hora de salida") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("La app reacomoda gym, comidas y lo demás según tu salida.", color = C.Dim)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    quick.forEach { q ->
                        FilledTonalButton(onClick = { onPick(q) }) { Text(fmt(q)) }
                    }
                }
                if (isToday && now in plan.day.workStart until plan.day.workEnd) {
                    FilledTonalButton(onClick = { onPick(now) }, modifier = Modifier.fillMaxWidth()) { Text("Salí ahora (${fmt(now)})") }
                }
                TextButton(onClick = { custom = true }) { Text("Otra hora…") }
            }
        },
        confirmButton = { TextButton(onClick = onReset) { Text("Horario normal") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } },
    )
}
