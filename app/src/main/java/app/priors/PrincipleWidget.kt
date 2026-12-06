package app.priors

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import org.json.JSONArray
import java.time.LocalDate

/** Home-screen widget: one principle a day, read from the small principles.json asset. */
class PrincipleWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val views = build(context)
        for (id in ids) manager.updateAppWidget(id, views)
    }

    companion object {
        fun build(ctx: Context): RemoteViews {
            val views = RemoteViews(ctx.packageName, R.layout.widget_principle)
            try {
                val arr = JSONArray(ctx.assets.open("principles.json").bufferedReader().use { it.readText() })
                if (arr.length() > 0) {
                    val day = LocalDate.now().toEpochDay()
                    val o = arr.getJSONObject(Math.floorMod(day, arr.length().toLong()).toInt())
                    views.setTextViewText(R.id.widget_text, o.getString("text"))
                    views.setTextViewText(R.id.widget_source, o.getString("title"))
                }
            } catch (e: Exception) {
                // Keep the layout's built-in fallback text.
            }
            val open = Intent(ctx, MainActivity::class.java).putExtra("route", "principles")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            val pi = PendingIntent.getActivity(ctx, 7, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            views.setOnClickPendingIntent(R.id.widget_root, pi)
            return views
        }

        fun refresh(ctx: Context) {
            val m = AppWidgetManager.getInstance(ctx)
            val ids = m.getAppWidgetIds(ComponentName(ctx, PrincipleWidget::class.java))
            if (ids.isNotEmpty()) m.updateAppWidget(ids, build(ctx))
        }
    }
}
