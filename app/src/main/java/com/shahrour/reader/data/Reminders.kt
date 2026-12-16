package com.shahrour.reader.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat

import com.shahrour.reader.MainActivity
import com.shahrour.reader.R
import java.util.Calendar

/** Schedules a daily reading reminder with AlarmManager. */
object Reminders {

    private const val CHANNEL = "reading_reminder"
    private const val REQ = 4201

    fun channel(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, "یادآوری کتاب‌خوانی", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "یادآوری روزانهٔ مطالعه"
                }
            )
        }
    }

    fun schedule(ctx: Context, hour: Int, minute: Int) {
        channel(ctx)
        val am = ctx.getSystemService(android.app.AlarmManager::class.java)
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
        }
        val pi = PendingIntent.getBroadcast(
            ctx, REQ,
            Intent(ctx, ReminderReceiver::class.java).setAction("com.shahrour.reader.REMIND"),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        am.setInexactRepeating(android.app.AlarmManager.RTC_WAKEUP, cal.timeInMillis, android.app.AlarmManager.INTERVAL_DAY, pi)
    }

    fun cancel(ctx: Context) {
        val am = ctx.getSystemService(android.app.AlarmManager::class.java)
        val pi = PendingIntent.getBroadcast(
            ctx, REQ,
            Intent(ctx, ReminderReceiver::class.java).setAction("com.shahrour.reader.REMIND"),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        am.cancel(pi)
    }

    fun notifyNow(ctx: Context, title: String, text: String) {
        channel(ctx)
        val pi = PendingIntent.getActivity(
            ctx, 0, Intent(ctx, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(text)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        ctx.getSystemService(NotificationManager::class.java).notify(REQ + 1, n)
    }
}

class ReminderReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val last = Library.books.maxByOrNull { it.lastOpenedAt }
        val msg = if (last != null) "ادامهٔ مطالعهٔ «${last.title}» — ${(last.progress * 100).toInt()}٪ خوانده‌اید"
        else "وقت مطالعه است؛ کتابخانه‌تان منتظر شماست."
        Reminders.notifyNow(context, "یادآوری کتاب‌خوانی", msg)
    }
}
