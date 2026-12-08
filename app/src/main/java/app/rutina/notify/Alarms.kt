package app.rutina.notify

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import app.rutina.R
import app.rutina.data.Repo
import app.rutina.engine.Actions
import app.rutina.engine.Kind
import app.rutina.engine.Scheduler
import app.rutina.engine.logicalNow
import app.rutina.engine.fmt
import app.rutina.ui.MainActivity
import app.rutina.widget.RutinaWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

private data class Event(val at: LocalDateTime, val date: LocalDate, val itemId: String, val notify: Boolean,
                         val title: String, val body: String, val checkable: Boolean)

object Alarms {
    const val CHANNEL = "rutina"
    private const val PREFS = "alarms"

    fun createChannel(context: Context) {
        val ch = NotificationChannel(CHANNEL, "Rutina del día", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Avisos de tu rutina: gym, trabajo, hora de dormir…"
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
    }

    private fun events(context: Context): List<Event> {
        val state = Repo.get(context)
        val (today, _) = logicalNow()
        val out = mutableListOf<Event>()
        for (date in listOf(today.minusDays(1), today, today.plusDays(1))) {
            val plan = Scheduler.plan(state, date)
            val base = date.atStartOfDay()
            for (it in plan.items) {
                if (it.kind == Kind.FREE) continue
                // refresco del widget al empezar cada bloque
                out += Event(base.plusMinutes(it.start.toLong()), date, it.id, false, "", "", false)
                if (!state.settings.notifications) continue
                if (it.id in plan.done) continue
                val lead = if (it.kind == Kind.NOTE) 0 else it.notifyLead ?: continue
                val (title, body) = when {
                    it.kind == Kind.WINDDOWN -> "Hora de desconectar" to "A dormir a las ${fmt(plan.bedtime)} para tus ${state.settings.sleepHours} h. ${it.subtitle}"
                    it.kind == Kind.SLEEP -> "A dormir" to "Luces fuera. Mañana te levantas a las ${fmt(plan.bedtime + state.settings.sleepHours * 60)}."
                    it.kind == Kind.WORK -> "Sal en $lead min al trabajo" to it.title
                    lead > 0 -> "En $lead min: ${it.title}" to it.subtitle
                    else -> it.title to it.subtitle
                }
                out += Event(base.plusMinutes((it.start - lead).toLong()), date, it.id, true, title, body,
                    it.checkable && it.kind != Kind.WINDDOWN)
            }
        }
        return out.sortedBy { it.at }
    }

    /** Programa la siguiente alarma de la cadena. */
    fun scheduleNext(context: Context) {
        val now = LocalDateTime.now()
        val next = events(context).firstOrNull { it.at.isAfter(now) } ?: return
        val am = context.getSystemService(AlarmManager::class.java)
        val pi = PendingIntent.getBroadcast(
            context, 0, Intent(context, AlarmReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val at = next.at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
    }

    /** Publica los avisos vencidos desde la última vez y programa el siguiente. */
    fun fire(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val now = LocalDateTime.now()
        val last = prefs.getString("last", null)?.let { LocalDateTime.parse(it) } ?: now.minusMinutes(2)
        val from = maxOf(last, now.minusMinutes(20))
        events(context)
            .filter { it.notify && it.at.isAfter(from) && !it.at.isAfter(now.plusSeconds(30)) }
            .forEach { post(context, it) }
        prefs.edit().putString("last", now.plusSeconds(30).toString()).apply()
        scheduleNext(context)
    }

    private fun post(context: Context, e: Event) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val nid = (e.date.toString() + e.itemId).hashCode()
        val open = PendingIntent.getActivity(
            context, nid, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val b = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle(e.title)
            .setContentText(e.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(e.body))
            .setColor(0xFFC6F432.toInt())
            .setContentIntent(open)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
        if (e.checkable) {
            val done = PendingIntent.getBroadcast(
                context, nid,
                Intent(context, DoneReceiver::class.java)
                    .putExtra("date", e.date.toString()).putExtra("id", e.itemId).putExtra("nid", nid),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            b.addAction(0, "✓ Hecho", done)
        }
        NotificationManagerCompat.from(context).notify(nid, b.build())
    }

    fun refreshAll(context: Context) {
        scheduleNext(context)
        CoroutineScope(Dispatchers.Default).launch { RutinaWidget.refresh(context) }
    }
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                Alarms.fire(context)
                RutinaWidget.refresh(context)
            } finally {
                pending.finish()
            }
        }
    }
}

class DoneReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val date = intent.getStringExtra("date") ?: return
        val id = intent.getStringExtra("id") ?: return
        Actions.markDone(context, LocalDate.parse(date), id, force = true)
        NotificationManagerCompat.from(context).cancel(intent.getIntExtra("nid", 0))
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Alarms.refreshAll(context)
    }
}
