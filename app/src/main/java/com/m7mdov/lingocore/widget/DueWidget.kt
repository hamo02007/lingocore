package com.m7mdov.lingocore.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.m7mdov.lingocore.MainActivity
import com.m7mdov.lingocore.R

/** Native RemoteViews widget (zero WebView): due FSRS reviews + graceful weekly momentum. */
class DueWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        WidgetUpdater.render(context, manager, ids)
    }
}

object WidgetUpdater {
    private const val PREFS = "lingocore_widget"

    fun push(context: Context, due: Int, activeDays: Int, lang: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putInt("due", due).putInt("days", activeDays).putString("lang", lang).apply()
        val mgr = AppWidgetManager.getInstance(context)
        val ids = mgr.getAppWidgetIds(ComponentName(context, DueWidgetProvider::class.java))
        if (ids.isNotEmpty()) render(context, mgr, ids)
    }

    fun render(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val due = p.getInt("due", 0)
        val days = p.getInt("days", 0)
        val lang = if (p.getString("lang", "en") == "de") "Deutsch" else "English"
        val intent = Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pi = PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        for (id in ids) {
            val rv = RemoteViews(context.packageName, R.layout.widget_due)
            rv.setTextViewText(R.id.widget_title, "${context.getString(R.string.app_name)} • $lang")
            rv.setTextViewText(R.id.widget_due, context.getString(R.string.widget_due_fmt, due))
            rv.setTextViewText(R.id.widget_momentum, context.getString(R.string.widget_days_fmt, days))
            rv.setOnClickPendingIntent(R.id.widget_root, pi)
            rv.setOnClickPendingIntent(R.id.widget_btn, pi)
            manager.updateAppWidget(id, rv)
        }
    }
}
