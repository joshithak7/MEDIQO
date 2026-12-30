package com.example.mediqo

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.mediqo.data.local.DatabaseSeeder
import com.example.mediqo.data.worker.ExpiryAndStockCheckWorker
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import javax.inject.Inject

@HiltAndroidApp
class MediQOApplication : Application(), Configuration.Provider {

    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var databaseSeeder: DatabaseSeeder

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        // Seed synthetic pharmacy data once when database is empty.
        appScope.launch {
            databaseSeeder.seedIfEmpty()
        }
        scheduleBackgroundMonitors()
    }

    private fun scheduleBackgroundMonitors() {
        val request = PeriodicWorkRequestBuilder<ExpiryAndStockCheckWorker>(12, TimeUnit.HOURS)
            .build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "mediqo_expiry_stock_monitor",
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}
