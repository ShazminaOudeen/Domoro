package com.example.domoro // Defines the package where this file belongs

import android.app.NotificationChannel // Import for creating notification channels (Android 8+)
import android.app.NotificationManager // Manages all notifications
import android.app.PendingIntent // Allows notifications to launch activities when tapped
import android.content.Context // Gives access to application-level resources
import android.content.Intent // Used to open MainActivity when notification is tapped
import android.media.RingtoneManager // Used to get the default notification sound
import android.os.Build // Used to check Android version
import android.util.Log // For debug logging
import androidx.core.app.NotificationCompat // Provides backward-compatible notification building

// Singleton object so we can easily call methods like NotificationHelper.showHydrationNotification()
object NotificationHelper {
    // Notification channel constants
    private const val CHANNEL_ID = "hydration_channel" // Unique ID for this notification channel
    private const val CHANNEL_NAME = "Hydration Reminders" // Channel name shown in system settings
    private const val CHANNEL_DESC = "Reminds you to drink water" // Description shown in settings

    // Unique ID for hydration notification so it can be updated or canceled later
    const val NOTIF_ID_HYDRATION = 1001

    // Function to create a notification channel (required for Android 8 and above)
    fun createChannel(context: Context) {
        // Only create a channel if device is running Android 8 (Oreo) or higher
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val importance = NotificationManager.IMPORTANCE_HIGH // Set importance so it pops up with sound
            // Create the actual notification channel object
            val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, importance).apply {
                description = CHANNEL_DESC // Set channel description
                enableVibration(true) // Enable vibration for notifications
                enableLights(true) // Enable notification lights (if supported)
                // Set the default notification sound
                setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION), null)
            }
            // Get NotificationManager system service to register the channel
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel) // Register the channel with the system
            Log.d("NotificationHelper", "Notification channel created") // Debug log
        }
    }

    // Function to display a hydration reminder notification
    fun showHydrationNotification(context: Context) {
        Log.d("NotificationHelper", "Attempting to show notification") // Debug log

        createChannel(context) // Make sure notification channel exists before sending the notification

        // Create an intent that opens MainActivity when the user taps the notification
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP // Avoid reopening multiple activities
            putExtra("nav_to", "hydration") // Pass extra data to navigate to hydration page (optional)
        }

        // Wrap the intent in a PendingIntent (required by notifications)
        val pending = PendingIntent.getActivity(
            context, // Context from which to get the activity
            0, // Request code
            intent, // Intent to launch MainActivity
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT // Security and update flags
        )

        // Build the actual notification
        val notification = NotificationCompat.Builder(context, CHANNEL_ID) // Use our hydration channel
            .setContentTitle("💧 Time to Hydrate!") // Notification title
            .setContentText("Stay hydrated! Drink a glass of water.") // Notification message
            .setSmallIcon(R.drawable.ic_water_drop) // Small icon displayed in the status bar
            .setAutoCancel(true) // Automatically dismiss notification when tapped
            .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)) // Set sound for alert
            .setContentIntent(pending) // Launch the pending intent when tapped
            .setPriority(NotificationCompat.PRIORITY_HIGH) // Show as a high-priority notification (like messages)
            .setVibrate(longArrayOf(1000, 1000, 1000, 1000)) // Custom vibration pattern
            .build() // Build the final notification object

        // Get NotificationManager to send (display) the notification
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIF_ID_HYDRATION, notification) // Send the notification to the system tray

        Log.d("NotificationHelper", "Notification should be displayed") // Log confirmation
    }
}
