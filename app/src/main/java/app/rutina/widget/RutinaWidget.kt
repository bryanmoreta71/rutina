package app.rutina.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import app.rutina.R
import app.rutina.data.Repo
import app.rutina.data.ShiftType
import app.rutina.engine.Actions
import app.rutina.engine.PlanItem
import app.rutina.engine.Scheduler
import app.rutina.engine.Stats
import app.rutina.engine.fmt
import app.rutina.engine.logicalNow
import app.rutina.ui.MainActivity
import java.time.LocalDate

private val Bg = Color(0xFF0E1117)
private val Card = Color(0xFF181C25)
private val Accent = Color(0xFFC6F432)
private val TextMain = Color(0xFFF1F3F7)
private val TextDim = Color(0xFF8A93A6)

private val keyDate = ActionParameters.Key<String>("date")
private val keyId = ActionParameters.Key<String>("id")

class RutinaWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        Repo.init(context)
        provideContent {
            val state by Repo.state.collectAsState()
            val (date, now) = logicalNow()
            val plan = Scheduler.plan(state, date)
            val streak = Stats.gymStreak(state, date)
            Content(date, now, plan.items, plan.done, plan.day.shift, plan.day.workStart, plan.day.workEnd, plan.doneCount, plan.checkable.size, streak, plan.bedtime)
        }
    }

    companion object {
        suspend fun refresh(context: Context) = RutinaWidget().updateAll(context)
    }
}

@Composable
private fun Content(
    date: LocalDate, now: Int, items: List<PlanItem>, done: Set<String>, shift: ShiftType,
    ws: Int, we: Int, doneCount: Int, total: Int, streak: Int, bedtime: Int,
) {
    val pending = items.filter { it.checkable && it.id !in done }
    val current = pending.firstOrNull { now >= it.start && now < maxOf(it.end, it.start + 1) }
        ?: pending.firstOrNull { it.start >= now } ?: pending.lastOrNull()
    val rest = pending.filter { it != current }.let { list ->
        val upcoming = list.filter { it.start >= now }
        val late = list.filter { it.start < now }
        upcoming + late
    }

    Column(
        modifier = GlanceModifier.fillMaxSize().background(Bg).cornerRadius(24.dp).padding(14.dp)
            .clickable(actionStartActivity<MainActivity>()),
    ) {
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            val shiftTxt = when (shift) {
                ShiftType.OFF -> "Día libre"
                else -> "${shift.label} ${fmt(ws)}–${fmt(we)}"
            }
            Text(shiftTxt, style = TextStyle(color = ColorProvider(TextDim), fontSize = 12.sp, fontWeight = FontWeight.Medium))
            Spacer(GlanceModifier.defaultWeight())
            Text("$doneCount/$total", style = TextStyle(color = ColorProvider(TextDim), fontSize = 12.sp))
            if (streak > 0) {
                Spacer(GlanceModifier.width(8.dp))
                Text("🔥$streak", style = TextStyle(color = ColorProvider(Accent), fontSize = 12.sp, fontWeight = FontWeight.Bold))
            }
        }
        Spacer(GlanceModifier.height(8.dp))

        if (current == null) {
            Box(modifier = GlanceModifier.fillMaxWidth().background(Card).cornerRadius(16.dp).padding(14.dp)) {
                Text("✓ Día completado. A dormir a las ${fmt(bedtime)}",
                    style = TextStyle(color = ColorProvider(Accent), fontSize = 14.sp, fontWeight = FontWeight.Bold))
            }
            return@Column
        }

        Row(
            modifier = GlanceModifier.fillMaxWidth().background(Card).cornerRadius(16.dp).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(if (now >= current.start) "AHORA" else "SIGUIENTE · ${fmt(current.start)}",
                    style = TextStyle(color = ColorProvider(Accent), fontSize = 10.sp, fontWeight = FontWeight.Bold))
                Text(current.title, maxLines = 1,
                    style = TextStyle(color = ColorProvider(TextMain), fontSize = 17.sp, fontWeight = FontWeight.Bold))
                Text(timeRange(current), maxLines = 1, style = TextStyle(color = ColorProvider(TextDim), fontSize = 12.sp))
            }
            CheckButton(date, current.id, false, 40)
        }

        Spacer(GlanceModifier.height(6.dp))
        LazyColumn(modifier = GlanceModifier.fillMaxWidth()) {
            items(rest, itemId = { it.id.hashCode().toLong() }) { item ->
                Row(
                    modifier = GlanceModifier.fillMaxWidth().padding(vertical = 5.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(fmt(item.start), modifier = GlanceModifier.width(62.dp),
                        style = TextStyle(color = ColorProvider(TextDim), fontSize = 12.sp))
                    Text(item.title, maxLines = 1, modifier = GlanceModifier.defaultWeight(),
                        style = TextStyle(color = ColorProvider(TextMain), fontSize = 14.sp))
                    CheckButton(date, item.id, false, 28)
                }
            }
        }
    }
}

private fun timeRange(i: PlanItem) =
    if (i.end > i.start) "${fmt(i.start)} – ${fmt(i.end)}" else fmt(i.start)

@Composable
private fun CheckButton(date: LocalDate, id: String, checked: Boolean, size: Int) {
    Image(
        provider = ImageProvider(if (checked) R.drawable.ic_check_on else R.drawable.ic_check_off),
        contentDescription = "Marcar hecho",
        modifier = GlanceModifier.size(size.dp).clickable(
            actionRunCallback<ToggleAction>(actionParametersOf(keyDate to date.toString(), keyId to id))
        ),
    )
}

class ToggleAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val date = parameters[keyDate] ?: return
        val id = parameters[keyId] ?: return
        Actions.toggle(context, LocalDate.parse(date), id)
        RutinaWidget.refresh(context)
    }
}

class RutinaWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = RutinaWidget()
}
