package com.lavita03.lendtrack.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.lavita03.lendtrack.MainActivity
import com.lavita03.lendtrack.R
import com.lavita03.lendtrack.data.LoanDatabase
import com.lavita03.lendtrack.data.todayEpochDay
import java.util.concurrent.TimeUnit

/**
 * Dijalankan WorkManager sekali sehari (tetap jalan walau aplikasi ditutup).
 * Mengecek pinjaman yang terlambat atau jatuh tempo hari ini/besok, lalu menampilkan notifikasi.
 */
class ReminderWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val today = todayEpochDay()
        val active = LoanDatabase.get(applicationContext).loanDao().getActive()

        val overdue = active.filter { it.dueDate < today }
        val dueSoon = active.filter { it.dueDate == today || it.dueDate == today + 1 }

        if (overdue.isEmpty() && dueSoon.isEmpty()) return Result.success()

        val text = buildString {
            if (overdue.isNotEmpty()) {
                append("${overdue.size} terlambat: ${overdue.joinToString { it.itemName }}. ")
            }
            if (dueSoon.isNotEmpty()) {
                append("${dueSoon.size} jatuh tempo hari ini/besok: ${dueSoon.joinToString { it.itemName }}.")
            }
        }
        showNotification(applicationContext, "Pengingat LendTrack", text.trim())
        return Result.success()
    }

    companion object {
        private const val CHANNEL_ID = "lendtrack_reminder"
        private const val WORK_NAME = "lendtrack_daily_reminder"

        /** Menjadwalkan pengecekan harian (dipanggil saat aplikasi dibuka). */
        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP, // jangan dobel kalau sudah terjadwal
                request
            )
        }

        /** Menjalankan pengecekan sekarang juga (tombol lonceng, untuk demo). */
        fun runNow(context: Context) {
            WorkManager.getInstance(context)
                .enqueue(OneTimeWorkRequestBuilder<ReminderWorker>().build())
        }

        private fun showNotification(context: Context, title: String, text: String) {
            // Android 13+: jangan tampilkan kalau izin notifikasi belum diberikan
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) return

            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Pengingat Pinjaman", NotificationManager.IMPORTANCE_DEFAULT)
            )

            // Saat notifikasi ditekan, buka aplikasi
            val openApp = PendingIntent.getActivity(
                context, 0,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(openApp)
                .setAutoCancel(true)
                .build()

            manager.notify(1, notification)
        }
    }
}
