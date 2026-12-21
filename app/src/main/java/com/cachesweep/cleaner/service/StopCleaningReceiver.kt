package com.cachesweep.cleaner.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.cachesweep.cleaner.CacheSweepApp

class StopCleaningReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == ACTION_STOP_CLEANING) {
            val app = context.applicationContext as? CacheSweepApp ?: return
            app.sessionController.cancelSession(returnToApp = true)
        }
    }

    companion object {
        const val ACTION_STOP_CLEANING = "com.cachesweep.cleaner.ACTION_STOP_CLEANING"
    }
}
