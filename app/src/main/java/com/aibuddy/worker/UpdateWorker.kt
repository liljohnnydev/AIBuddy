package com.aibuddy.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.aibuddy.util.UpdateManager
import com.aibuddy.util.UpdateResult

class UpdateWorker(appContext: Context, workerParams: WorkerParameters) :
    CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val current = applicationContext.packageManager
            .getPackageInfo(applicationContext.packageName, 0).versionName ?: return Result.failure()
        return when (val update = UpdateManager.checkForUpdate(current)) {
            is UpdateResult.NewVersion -> {
                if (UpdateManager.startDownload(applicationContext, update.info)) Result.success()
                else Result.retry()
            }
            is UpdateResult.UpToDate -> Result.success()
            is UpdateResult.Error -> Result.retry()
        }
    }
}
