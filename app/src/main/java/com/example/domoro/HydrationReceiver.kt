package com.example.domoro // Defines the package name for this file

// Import necessary Android and WorkManager classes
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

// BroadcastReceiver class that handles hydration reminder triggers
class HydrationReceiver : BroadcastReceiver() {

    // Called automatically when a broadcast (like an alarm) is received
    override fun onReceive(context: Context, intent: Intent?) {
        Log.d("HydrationReceiver", "Legacy receiver triggered - migrating to WorkManager") // Log message for debugging

        // Show hydration notification when triggered
        NotificationHelper.showHydrationNotification(context)

        // Create an instance of Prefs to access stored user preferences
        val prefs = Prefs(context)
        prefs.setLastReminderTime(System.currentTimeMillis()) // Save the current time as the last reminder time

        // If the user has reminders enabled in preferences
        if (prefs.isHydrationReminderEnabled()) {
            // Get the saved reminder interval in minutes
            val minutes = prefs.getHydrationReminderMinutes()

            // Schedule the next reminder using WorkManager
            scheduleWithWorkManager(context, minutes)
        }
    }

    // Companion object holds static-like methods and constants
    companion object {
        private const val HYDRATION_WORK_NAME = "hydration_reminder_work" // Unique name for the hydration work in WorkManager

        // Function to schedule periodic hydration reminders using WorkManager
        fun scheduleWithWorkManager(context: Context, minutes: Int) {
            val repeatInterval = minutes.toLong() // Convert the reminder interval to Long type

            // WorkManager does not allow intervals less than 15 minutes
            // If the interval is smaller, we adjust it to the minimum 15 minutes
            val actualInterval = if (repeatInterval < 15) {
                15L // Use minimum allowed interval
            } else {
                repeatInterval // Otherwise, use the user-selected interval
            }

            // Build a periodic work request to run HydrationWorker every 'actualInterval' minutes
            val workRequest = PeriodicWorkRequestBuilder<HydrationWorker>(
                actualInterval, // Time between each work execution
                TimeUnit.MINUTES // The time unit used (minutes)
            ).build() // Finalize the WorkRequest creation

            // Enqueue the periodic work uniquely (avoids duplicates)
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                HYDRATION_WORK_NAME, // Unique name for the work
                ExistingPeriodicWorkPolicy.UPDATE, // Replace any existing work with the same name
                workRequest // The actual work request
            )

            // Log message for debugging purposes
            Log.d("HydrationReceiver", "WorkManager scheduled every $actualInterval minutes")

            // Store the latest reminder scheduling time in preferences
            val prefs = Prefs(context)
            prefs.setLastReminderTime(System.currentTimeMillis())
        }

        // Function to cancel any scheduled hydration reminders in WorkManager
        fun cancelWithWorkManager(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(HYDRATION_WORK_NAME) // Cancel by unique name
            Log.d("HydrationReceiver", "WorkManager reminders cancelled") // Log confirmation
        }

        // Legacy method kept for backward compatibility (old alarm-based reminders)
        // Marked as deprecated to suggest using the new WorkManager method
        @Deprecated(
            "Use scheduleWithWorkManager instead",
            ReplaceWith("scheduleWithWorkManager(context, minutesFromNow)")
        )
        fun scheduleNext(context: Context, minutesFromNow: Int) {
            // Redirects to the new scheduling method
            scheduleWithWorkManager(context, minutesFromNow)
        }

        // Legacy method for cancelling reminders (old version)
        // Also marked as deprecated to encourage migration
        @Deprecated(
            "Use cancelWithWorkManager instead",
            ReplaceWith("cancelWithWorkManager(context)")
        )
        fun cancel(context: Context) {
            // Redirects to the new cancel method
            cancelWithWorkManager(context)
        }

        // Checks if a hydration reminder work is currently active
        fun isWorkScheduled(context: Context): Boolean {
            var isScheduled = false // Default value

            // Get an instance of WorkManager
            val workManager = WorkManager.getInstance(context)

            // Normally, you'd check WorkManager’s live data for running work,
            // but for simplicity, we just read the preference state
            val prefs = Prefs(context)
            isScheduled = prefs.isHydrationReminderEnabled() // True if reminders are turned on

            return isScheduled // Return the result
        }
    }
}
