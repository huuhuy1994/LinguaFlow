package com.linguaflow.app.core.notify

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.linguaflow.app.R
import com.linguaflow.app.core.data.CurriculumRepository
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.ui.main.MainActivity
import java.util.Calendar
import java.util.concurrent.TimeUnit

class StreakReminderWorker(appContext: Context, params: WorkerParameters) : Worker(appContext, params) {

    override fun doWork(): Result {
        CurriculumRepository.init(applicationContext)
        ProfileManager.init(applicationContext)
        if (!ProfileManager.reminderEnabled) return Result.success()

        val profile = ProfileManager.getActiveProfile()
        val minsToday = ProfileManager.getTodayMinutes(profile)
        if (minsToday >= profile.goalMinutes) return Result.success()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(applicationContext, android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            if (!granted) return Result.success()
        }

        val nm = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(NotificationChannel(CHANNEL_ID, "Nhắc bé học tiếng Anh", NotificationManager.IMPORTANCE_DEFAULT))
        }

        val wod = CurriculumRepository.getWordOfDay()
        val openIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(applicationContext, 101, openIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        val title = "🤖 Robot Lingua đang đợi ${profile.name}!"
        val body = "Từ hôm nay: ${wod.en} (${wod.vi}). Chỉ còn ${profile.goalMinutes - minsToday} phút để nhận sao vàng ⭐!"

        val notif = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        nm.notify(NOTIF_ID, notif)
        return Result.success()
    }

    companion object {
        private const val CHANNEL_ID = "linguaflow_streak_channel"
        private const val NOTIF_ID = 7001
        private const val WORK_NAME = "linguaflow_daily_streak_reminder"

        fun schedule(context: Context) {
            if (!ProfileManager.reminderEnabled) {
                WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
                return
            }
            val now = Calendar.getInstance()
            val target = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, ProfileManager.reminderHour)
                set(Calendar.MINUTE, ProfileManager.reminderMinute)
                set(Calendar.SECOND, 0)
                if (before(now)) add(Calendar.DAY_OF_YEAR, 1)
            }
            val delayMs = (target.timeInMillis - now.timeInMillis).coerceAtLeast(60_000L)
            val req = PeriodicWorkRequestBuilder<StreakReminderWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, req)
        }
    }
}
