// WorkManager: Не менее 1 фоновой задачи. WorkManager — для обновления сохранённых рецептов.

package com.example.recipebook.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.concurrent.TimeUnit

const val PERIODIC_NAME = "refresh_favorites_periodic"
const val NOW_NAME = "refresh_favorites_now"

interface RefreshScheduler {
    fun schedulePeriodic(minutes: Int, wifiOnly: Boolean, replace: Boolean)
    fun refreshNow()
    fun nowState(): Flow<WorkInfo.State?>
    fun periodicInfo(): Flow<WorkInfo?>
}

class WorkManagerScheduler(context: Context) : RefreshScheduler {

    private val manager = WorkManager.getInstance(context)

    override fun schedulePeriodic(minutes: Int, wifiOnly: Boolean, replace: Boolean) {
        val request = PeriodicWorkRequestBuilder<RefreshWorker>(minutes.toLong(), TimeUnit.MINUTES)
            .setConstraints(constraints(wifiOnly))
            .build()
        val policy = if (replace) {
            ExistingPeriodicWorkPolicy.UPDATE
        } else {
            ExistingPeriodicWorkPolicy.KEEP
        }
        manager.enqueueUniquePeriodicWork(PERIODIC_NAME, policy, request)
    }

    override fun refreshNow() {
        val request = OneTimeWorkRequestBuilder<RefreshWorker>()
            .setConstraints(constraints(false))
            .build()
        manager.enqueueUniqueWork(NOW_NAME, ExistingWorkPolicy.REPLACE, request)
    }

    override fun nowState(): Flow<WorkInfo.State?> =
        manager.getWorkInfosForUniqueWorkFlow(NOW_NAME).map { list -> list.firstOrNull()?.state }

    override fun periodicInfo(): Flow<WorkInfo?> =
        manager.getWorkInfosForUniqueWorkFlow(PERIODIC_NAME).map { list -> list.firstOrNull() }

    private fun constraints(wifiOnly: Boolean) = Constraints.Builder()
        .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
        .build()
}
