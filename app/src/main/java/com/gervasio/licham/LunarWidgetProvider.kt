package com.gervasio.licham

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import java.time.LocalDate
import java.time.ZoneId

class LunarWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        val views = buildViews(context)
        for (id in appWidgetIds) manager.updateAppWidget(id, views)
        scheduleMidnight(context)
    }

    override fun onEnabled(context: Context) {
        scheduleMidnight(context)
    }

    override fun onDisabled(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java)
        am?.cancel(midnightIntent(context))
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_MIDNIGHT,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_BOOT_COMPLETED -> updateAll(context)
        }
    }

    companion object {
        const val ACTION_MIDNIGHT = "com.gervasio.licham.MIDNIGHT"

        private val CELL = intArrayOf(R.id.cell0, R.id.cell1, R.id.cell2, R.id.cell3, R.id.cell4)
        private val WEEKDAY = intArrayOf(R.id.wd0, R.id.wd1, R.id.wd2, R.id.wd3, R.id.wd4)
        private val SOLAR = intArrayOf(R.id.sd0, R.id.sd1, R.id.sd2, R.id.sd3, R.id.sd4)
        private val LUNAR = intArrayOf(R.id.ld0, R.id.ld1, R.id.ld2, R.id.ld3, R.id.ld4)

        private val WHITE = Color.parseColor("#FFFFFF")
        private val DIM = Color.parseColor("#99FFFFFF")
        private val LUNAR_COLOR = Color.parseColor("#CCFFFFFF")
        private val SUNDAY = Color.parseColor("#FF7A7A")
        private val SPECIAL = Color.parseColor("#FFB74D") // mùng 1 và rằm

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, LunarWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                val views = buildViews(context)
                for (id in ids) manager.updateAppWidget(id, views)
            }
            scheduleMidnight(context)
        }

        fun buildViews(context: Context): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_lunar)
            val today = LocalDate.now()

            for (i in 0 until 5) {
                val date = today.plusDays(i.toLong())
                val lunar = LunarCalendar.fromSolar(date)
                val isSunday = date.dayOfWeek.value == 7
                val isSpecial = lunar.day == 1 || lunar.day == 15

                views.setTextViewText(WEEKDAY[i], LunarCalendar.weekdayShort(date))
                views.setTextColor(WEEKDAY[i], if (isSunday) SUNDAY else DIM)

                views.setTextViewText(SOLAR[i], date.dayOfMonth.toString())
                views.setTextColor(SOLAR[i], if (isSunday) SUNDAY else WHITE)

                views.setTextViewText(LUNAR[i], LunarCalendar.shortText(lunar))
                views.setTextColor(LUNAR[i], if (isSpecial) SPECIAL else LUNAR_COLOR)

                views.setInt(CELL[i], "setBackgroundResource", if (i == 0) R.drawable.today_bg else 0)
            }

            // Bấm vào widget để mở app
            val open = PendingIntent.getActivity(
                context, 0,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, open)
            return views
        }

        private fun midnightIntent(context: Context): PendingIntent =
            PendingIntent.getBroadcast(
                context, 1,
                Intent(context, LunarWidgetProvider::class.java).setAction(ACTION_MIDNIGHT),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

        /** Hẹn cập nhật lại ngay sau 0h. Không đánh thức máy, chỉ chạy khi máy đang thức. */
        fun scheduleMidnight(context: Context) {
            val am = context.getSystemService(AlarmManager::class.java) ?: return
            val next = LocalDate.now().plusDays(1)
                .atStartOfDay(ZoneId.systemDefault())
                .toInstant().toEpochMilli() + 5_000
            am.setAndAllowWhileIdle(AlarmManager.RTC, next, midnightIntent(context))
        }
    }
}
