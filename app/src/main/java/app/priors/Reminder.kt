package app.priors

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

/** One notification a day at a chosen time. Each run posts and schedules the next one. */
object Reminder {
    private const val WORK = "priors-daily-reminder"
    const val CHANNEL = "daily"

    fun schedule(ctx: Context, hour: Int, minute: Int) {
        val now = LocalDateTime.now()
        var next = now.toLocalDate().atTime(LocalTime.of(hour, minute))
        if (!next.isAfter(now.plusMinutes(1))) next = next.plusDays(1)
        val delay = Duration.between(now, next).toMillis()
        val req = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf("h" to hour, "m" to minute))
            .build()
        WorkManager.getInstance(ctx).enqueueUniqueWork(WORK, ExistingWorkPolicy.REPLACE, req)
    }

    fun cancel(ctx: Context) {
        WorkManager.getInstance(ctx).cancelUniqueWork(WORK)
    }

    fun ensureChannel(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL) == null) {
            val ch = NotificationChannel(CHANNEL, "Daily question", NotificationManager.IMPORTANCE_DEFAULT)
            ch.description = "A reminder with the day's question"
            nm.createNotificationChannel(ch)
        }
    }

    fun canPost(ctx: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
}

class ReminderWorker(ctx: Context, params: WorkerParameters) : Worker(ctx, params) {
    override fun doWork(): Result {
        val ctx = applicationContext
        val h = inputData.getInt("h", 19)
        val m = inputData.getInt("m", 30)
        try {
            if (Reminder.canPost(ctx)) {
                Reminder.ensureChannel(ctx)
                val teaser = ReminderText.today(ctx)
                val open = Intent(ctx, MainActivity::class.java).putExtra("route", "today")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                val pi = PendingIntent.getActivity(ctx, 3, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
                val n = NotificationCompat.Builder(ctx, Reminder.CHANNEL)
                    .setSmallIcon(R.drawable.ic_notify)
                    .setContentTitle(teaser.first)
                    .setContentText(teaser.second)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(teaser.second))
                    .setContentIntent(pi)
                    .setAutoCancel(true)
                    .build()
                NotificationManagerCompat.from(ctx).notify(1, n)
            }
            PrincipleWidget.refresh(ctx)
        } catch (e: SecurityException) {
            // Permission withdrawn: skip today's notification.
        } finally {
            Reminder.schedule(ctx, h, m)
        }
        return Result.success()
    }
}
