package com.example.mediqo.data.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.mediqo.R
import com.example.mediqo.domain.repository.ExpiryRepository
import com.example.mediqo.domain.repository.LowStockRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class ExpiryAndStockCheckWorker @AssistedInject constructor(
    @Assisted private val context: Context,
    @Assisted params: WorkerParameters,
    private val expiryRepository: ExpiryRepository,
    private val lowStockRepository: LowStockRepository
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return runCatching {
            val expiryAlerts = expiryRepository.runExpiryScanAndGenerateAlerts()
            val stockAlerts = lowStockRepository.runLowStockScanAndGenerateAlerts()
            val totalNew = expiryAlerts + stockAlerts
            if (totalNew > 0) {
                showSummaryNotification(expiryAlerts, stockAlerts)
            }
            Result.success()
        }.getOrElse { Result.retry() }
    }

    private fun showSummaryNotification(expiryCount: Int, lowStockCount: Int) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "mediqo_alerts_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                context.getString(R.string.notification_channel_alerts),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notification_channel_alerts_desc)
            }
            manager.createNotificationChannel(channel)
        }
        val text = "Detected $expiryCount expiry alert(s) and $lowStockCount low-stock alert(s)."
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("MEDIQO Inventory Monitor")
            .setContentText(text)
            .setAutoCancel(true)
            .build()
        runCatching { manager.notify(1001, notification) }
    }
}
