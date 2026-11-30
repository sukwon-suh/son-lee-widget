package com.sukwon.sonleewidget.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.glance.appwidget.updateAll
import com.sukwon.sonleewidget.data.FeedRepository
import com.sukwon.sonleewidget.widget.SonLeeGlanceWidget

class RefreshWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            FeedRepository.refreshAndStore(applicationContext)
            SonLeeGlanceWidget().updateAll(applicationContext)
            Result.success()
        } catch (t: Throwable) {
            if (runAttemptCount < 2) Result.retry() else Result.failure()
        }
    }
}
