package com.example.domoro

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
// Importing necessary Android and Kotlin libraries
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.domoro.databinding.FragmentHydrationBinding
import java.util.concurrent.TimeUnit
import kotlin.math.min

// Fragment class to manage the hydration (water tracking) feature
class HydrationFragment : Fragment() {

    // ViewBinding object to access layout views safely
    private var _binding: FragmentHydrationBinding? = null
    private val binding get() = _binding!!

    // Preferences helper class instance to store and retrieve data
    private lateinit var prefs: Prefs

    // Adapter for RecyclerView to show water logs
    private lateinit var adapter: WaterLogAdapter

    // User’s daily water intake goal in milliliters
    private val dailyGoal = 2000

    // Possible reminder intervals (in minutes)
    private val intervals = listOf(15, 30, 60, 120, 240, 1440) // 1440 = 1 day

    // Labels for displaying interval options in Spinner
    private val intervalLabels = intervals.map {
        when (it) {
            15 -> "15 minutes (testing)"
            1440 -> "1 day"
            else -> "$it minutes"
        }
    }

    // Companion object for constants used in this fragment
    private companion object {
        const val HYDRATION_WORK_NAME = "hydration_reminder_work" // Unique name for WorkManager
        const val TAG = "HydrationFragment" // Tag for logging
    }

    // Called when the fragment’s view is created
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentHydrationBinding.inflate(inflater, container, false) // Inflate layout
        return binding.root // Return the root view
    }

    // Called when the view hierarchy has been created
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        prefs = Prefs(requireContext()) // Initialize preferences

        // Create notification channel for hydration reminders
        NotificationHelper.createChannel(requireContext())

        // Test notification manually when button is pressed
        binding.btnTestNotification.setOnClickListener {
            Log.d(TAG, "Manual notification test triggered")
            NotificationHelper.showHydrationNotification(requireContext())
            Toast.makeText(requireContext(), "Test notification sent!", Toast.LENGTH_SHORT).show()
        }

        // Setup UI, RecyclerView, reminder controls, and progress
        setupUI()
        setupRecyclerView()
        setupReminderControls()
        updateProgress()
        updateNextReminderText()

        Log.d(TAG, "HydrationFragment initialized")
    }

    // Setup button actions and display daily goal
    private fun setupUI() {
        binding.btn250ml.setOnClickListener { addWater(250) } // Adds 250ml water
        binding.btn500ml.setOnClickListener { addWater(500) } // Adds 500ml water
        binding.btnCustom.setOnClickListener { showCustomInputDialog() } // Opens custom input
        binding.tvGoal.text = "Daily Goal: ${dailyGoal}ml" // Show daily goal text

        // Make test button visible for manual testing
        binding.btnTestNotification.visibility = View.VISIBLE
    }

    // Setup RecyclerView for displaying past water logs
    private fun setupRecyclerView() {
        adapter = WaterLogAdapter(prefs.loadWaterLogs().reversed()) // Load and reverse logs
        binding.rvLogs.layoutManager = LinearLayoutManager(requireContext()) // Vertical list
        binding.rvLogs.adapter = adapter // Set adapter
    }

    // Setup reminder switch and interval spinner
    private fun setupReminderControls() {
        val spinnerAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, intervalLabels)
        binding.spinnerInterval.adapter = spinnerAdapter // Assign adapter to Spinner

        // Restore saved reminder interval
        val savedMinutes = prefs.getHydrationReminderMinutes()
        val index = intervals.indexOf(savedMinutes).coerceAtLeast(0)
        binding.spinnerInterval.setSelection(index)

        // Restore switch state (on/off)
        binding.switchRemind.isChecked = prefs.isHydrationReminderEnabled()

        // Handle switch changes (turn reminders on/off)
        binding.switchRemind.setOnCheckedChangeListener { _, isChecked ->
            Log.d(TAG, "Reminder switch changed to: $isChecked")
            prefs.setHydrationReminderEnabled(isChecked)
            if (isChecked) {
                val minutes = intervals[binding.spinnerInterval.selectedItemPosition]
                prefs.setHydrationReminderMinutes(minutes)
                scheduleWorkManagerReminder(minutes) // Schedule reminder
                showToast("Reminders enabled - every ${if (minutes == 15) "15 minutes" else "$minutes minutes"}")
            } else {
                cancelWorkManagerReminder() // Cancel existing reminders
                showToast("Reminders disabled")
            }
            updateNextReminderText() // Update display
        }

        // Handle new interval selection
        binding.spinnerInterval.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                val minutes = intervals[position]
                Log.d(TAG, "Interval selected: $minutes minutes")
                prefs.setHydrationReminderMinutes(minutes)
                if (prefs.isHydrationReminderEnabled()) {
                    scheduleWorkManagerReminder(minutes)
                    showToast("Interval updated to ${if (minutes == 15) "15 minutes" else "$minutes minutes"}")
                }
                updateNextReminderText()
            }
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
        }
    }

    // Schedules periodic reminders using WorkManager
    private fun scheduleWorkManagerReminder(minutes: Int) {
        try {
            Log.d(TAG, "Scheduling WorkManager reminder for $minutes minutes")

            val repeatInterval = minutes.toLong().coerceAtLeast(15) // Minimum 15 minutes

            val workRequest = PeriodicWorkRequestBuilder<HydrationWorker>(
                repeatInterval,
                TimeUnit.MINUTES
            )
                .addTag(HYDRATION_WORK_NAME)
                .build()

            // Enqueue unique periodic work to avoid duplicates
            WorkManager.getInstance(requireContext()).enqueueUniquePeriodicWork(
                HYDRATION_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                workRequest
            )

            // Save the time when reminder was last scheduled
            prefs.setLastReminderTime(System.currentTimeMillis())
            Log.d(TAG, "WorkManager scheduled successfully for $repeatInterval minutes")

        } catch (e: Exception) {
            Log.e(TAG, "Error scheduling WorkManager: ${e.message}")
            showToast("Error scheduling reminders")
        }
    }

    // Cancel any existing reminders
    private fun cancelWorkManagerReminder() {
        try {
            WorkManager.getInstance(requireContext()).cancelUniqueWork(HYDRATION_WORK_NAME)
            Log.d(TAG, "WorkManager reminders cancelled")
        } catch (e: Exception) {
            Log.e(TAG, "Error cancelling WorkManager: ${e.message}")
        }
    }

    // Add a water intake log entry
    private fun addWater(amount: Int) {
        val log = WaterLog(amountMl = amount)
        prefs.addWaterLog(log) // Save log
        adapter.update(prefs.loadWaterLogs().reversed()) // Refresh list
        updateProgress() // Update progress bar
        showToast("Added ${amount}ml")

        val totalToday = getTotalWaterToday()
        if (totalToday >= dailyGoal) {
            showToast("🎉 Congratulations! You reached your daily goal!")
        }
    }

    // Show custom water input dialog (implementation kept separate)
    private fun showCustomInputDialog() {
        // ... keep your existing implementation
    }

    // Get total water consumed today (from 12:00 AM to 11:59 PM)
    private fun getTotalWaterToday(): Int {
        val today = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val startOfDay = today.timeInMillis
        val endOfDay = startOfDay + 24 * 60 * 60 * 1000 - 1

        // Sum of all logs within today's range
        return prefs.loadWaterLogs()
            .filter { it.timestamp in startOfDay..endOfDay }
            .sumOf { it.amountMl }
    }

    // Update progress bar, percentage, and total text
    private fun updateProgress() {
        val totalToday = getTotalWaterToday()
        val progress = min(100, (totalToday * 100 / dailyGoal))

        binding.progressBar.progress = progress
        binding.tvProgress.text = "$totalToday/$dailyGoal ml"
        binding.tvPercentage.text = "$progress%"
        updateGlassesVisualization(totalToday)
    }

    // Update glass icons (full/empty) based on water intake
    private fun updateGlassesVisualization(totalToday: Int) {
        val glasses = totalToday / 250 // Each glass = 250ml
        val glassViews = listOf(
            binding.glass1, binding.glass2, binding.glass3, binding.glass4,
            binding.glass5, binding.glass6, binding.glass7, binding.glass8
        )

        // Fill up glasses based on progress
        glassViews.forEachIndexed { index, imageView ->
            if (index < glasses) {
                imageView.setImageResource(R.drawable.ic_glass_full)
            } else {
                imageView.setImageResource(R.drawable.ic_glass_empty)
            }
        }
    }

    // Display next reminder time
    private fun updateNextReminderText() {
        if (!prefs.isHydrationReminderEnabled()) {
            binding.tvNext.text = "Next reminder: Off"
            return
        }

        val lastReminder = prefs.getLastReminderTime()
        val intervalMinutes = prefs.getHydrationReminderMinutes()
        val nextReminderTime = if (lastReminder > 0) lastReminder + intervalMinutes * 60 * 1000
        else System.currentTimeMillis() + intervalMinutes * 60 * 1000

        val timeUntilNext = nextReminderTime - System.currentTimeMillis()
        if (timeUntilNext <= 0) {
            binding.tvNext.text = "Next reminder: Due now!"
        } else {
            val minutes = TimeUnit.MILLISECONDS.toMinutes(timeUntilNext)
            val seconds = TimeUnit.MILLISECONDS.toSeconds(timeUntilNext) % 60
            binding.tvNext.text = "Next reminder in: ${minutes}m ${seconds}s"
        }
    }

    // Utility method to show a short toast message
    private fun showToast(message: String) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
    }

    // Refresh data when fragment becomes visible again
    override fun onResume() {
        super.onResume()
        updateProgress()
        updateNextReminderText()
    }

    // Clean up view binding reference
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
