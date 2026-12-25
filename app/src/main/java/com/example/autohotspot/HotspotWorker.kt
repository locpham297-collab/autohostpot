package com.example.autohotspot

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters

class HotspotWorker(c: Context, params: WorkerParameters) : Worker(c, params) {
    override fun doWork(): Result = when {
        Hotspot.start(applicationContext).first -> Result.success()
        runAttemptCount < 5 -> Result.retry()
        else -> Result.failure()
    }
}
