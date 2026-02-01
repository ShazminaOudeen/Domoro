package com.example.domoro // declares the package this file belongs to

import android.content.Context // import Context class used to access application resources
import androidx.work.CoroutineWorker // import CoroutineWorker to run suspending work with WorkManager
import androidx.work.WorkerParameters // import WorkerParameters which provides runtime params to the worker
import android.util.Log // import Log for logging debug/error messages

class HydrationWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) { // declare HydrationWorker class that extends CoroutineWorker and forwards context & params to the parent

    override suspend fun doWork(): Result { // override the suspending doWork method which WorkManager calls to execute the task
        Log.d("HydrationWorker", "WorkManager triggered hydration reminder") // log that the worker has been triggered for debugging

        try { // start try block to attempt the notification and preference update
            // Show notification
            NotificationHelper.showHydrationNotification(applicationContext) // call helper to display the hydration notification using the worker's applicationContext

            // Update last reminder time
            val prefs = Prefs(applicationContext) // create Prefs instance to access app preferences using the worker's applicationContext
            prefs.setLastReminderTime(System.currentTimeMillis()) // save the current system time as the last reminder time in preferences

            Log.d("HydrationWorker", "Notification sent successfully") // log success message for debugging
            return Result.success() // report success to WorkManager so it knows this run completed successfully
        } catch (e: Exception) { // catch any exception that happened during notification or prefs update
            Log.e("HydrationWorker", "Error sending notification: ${e.message}") // log the error message and stack info for debugging
            return Result.failure() // report failure to WorkManager so it can handle retry/backoff according to its policy
        }
    }

}
