package com.example.domoro // Defines the package name where this file belongs

import android.content.Context // Used to access app-level resources like SharedPreferences
import android.content.SharedPreferences // Android class for storing key-value data
import com.example.domoro.Habit // Imports the Habit data class from the same package
import com.google.gson.Gson // Gson is used to convert objects to JSON and back
import com.google.gson.reflect.TypeToken // Helps Gson know how to deserialize generic types (like List or Map)

// Prefs class handles saving and loading user data (habits, moods, hydration logs, etc.) in SharedPreferences
class Prefs(context: Context) {

    // Create a SharedPreferences instance named "wellness_prefs" in private mode
    private val prefs: SharedPreferences = context.getSharedPreferences("wellness_prefs", Context.MODE_PRIVATE)
    private val gson = Gson() // Gson instance used for converting objects <-> JSON strings

    companion object { // Holds all the constant keys used for saving and retrieving data
        private const val KEY_HABITS = "key_habits" // Key for storing habit list
        private const val KEY_PROGRESS = "key_progress" // Key for storing daily habit progress
        private const val KEY_MOOD_ENTRIES = "key_mood_entries" // Key for storing mood journal entries

        // --- Hydration keys ---
        private const val KEY_WATER_LOGS = "key_water_logs" // Key for storing list of water logs
        private const val KEY_HYDRATION_REMINDER_MINUTES = "key_hydration_reminder_minutes" // Key for reminder interval (in minutes)
        private const val KEY_HYDRATION_REMINDER_ENABLED = "key_hydration_reminder_enabled" // Key for whether reminders are on/off
        private const val KEY_LAST_REMINDER_TIME = "key_last_reminder_time" // Key for saving last reminder timestamp
    }

    // --- HABIT STORAGE ---
    fun saveHabits(habits: List<Habit>) {
        // Convert habit list to JSON and save it as a string in SharedPreferences
        prefs.edit().putString(KEY_HABITS, gson.toJson(habits)).apply()
    }

    fun loadHabits(): MutableList<Habit> {
        // Retrieve the saved JSON string; return empty list if nothing found
        val json = prefs.getString(KEY_HABITS, null) ?: return mutableListOf()
        // Define type for List<Habit> so Gson knows what to deserialize
        val type = object : TypeToken<List<Habit>>() {}.type
        // Convert JSON back to a MutableList<Habit>
        return gson.fromJson<List<Habit>>(json, type).toMutableList()
    }

    // --- PROGRESS STORAGE ---
    // Progress stored as Map<String (dateKey) -> Map<String (habitId) -> String (value)>>
    fun saveProgress(allProgress: Map<String, Map<String, String>>) {
        // Convert progress map to JSON and save
        prefs.edit().putString(KEY_PROGRESS, gson.toJson(allProgress)).apply()
    }

    fun loadProgress(): MutableMap<String, MutableMap<String, String>> {
        // Get saved JSON string or return empty map
        val json = prefs.getString(KEY_PROGRESS, null) ?: return mutableMapOf()
        // Define correct type for nested map
        val type = object : TypeToken<Map<String, Map<String, String>>>() {}.type
        // Deserialize JSON into map
        val parsed: Map<String, Map<String, String>> = gson.fromJson(json, type)
        // Convert inner maps to mutable maps for editing later
        return parsed.mapValues { it.value.toMutableMap() }.toMutableMap()
    }

    // --- MOOD JOURNAL STORAGE ---
    fun addMoodEntry(entry: MoodEntry) {
        // Load existing mood entries, add new one, then re-save
        val list = loadMoodEntries().toMutableList()
        list.add(entry)
        saveMoodEntries(list)
    }

    fun saveMoodEntries(list: List<MoodEntry>) {
        // Convert mood entries list to JSON and save
        prefs.edit().putString(KEY_MOOD_ENTRIES, gson.toJson(list)).apply()
    }

    fun loadMoodEntries(): MutableList<MoodEntry> {
        // Retrieve saved mood entries JSON or empty list if none
        val json = prefs.getString(KEY_MOOD_ENTRIES, null) ?: return mutableListOf()
        // Define type for List<MoodEntry>
        val type = object : TypeToken<List<MoodEntry>>() {}.type
        // Deserialize JSON into a mutable list
        return gson.fromJson<List<MoodEntry>>(json, type).toMutableList()
    }

    // --- HYDRATION TRACKING ---
    fun saveWaterLogs(logs: List<WaterLog>) {
        // Save list of water logs (like timestamps or amounts)
        prefs.edit().putString(KEY_WATER_LOGS, gson.toJson(logs)).apply()
    }

    fun loadWaterLogs(): MutableList<WaterLog> {
        // Load saved water logs JSON or return empty list if none exist
        val json = prefs.getString(KEY_WATER_LOGS, null) ?: return mutableListOf()
        // Define type for List<WaterLog>
        val type = object : TypeToken<List<WaterLog>>() {}.type
        // Deserialize JSON into mutable list
        return gson.fromJson<List<WaterLog>>(json, type).toMutableList()
    }

    fun addWaterLog(log: WaterLog) {
        // Load existing logs, add the new one to the top (newest first), then save again
        val list = loadWaterLogs().toMutableList()
        list.add(0, log) // Insert at index 0 so the latest entry appears first
        saveWaterLogs(list)
    }

    fun clearWaterLogs() {
        // Clears all saved water logs by saving an empty list
        saveWaterLogs(emptyList())
    }

    // --- HYDRATION REMINDER SETTINGS ---
    fun setHydrationReminderMinutes(minutes: Int) {
        // Save how often the reminder should appear (in minutes)
        prefs.edit().putInt(KEY_HYDRATION_REMINDER_MINUTES, minutes).apply()
    }

    fun getHydrationReminderMinutes(): Int {
        // Retrieve reminder interval or default to 60 minutes if not set
        return prefs.getInt(KEY_HYDRATION_REMINDER_MINUTES, 60)
    }

    fun setHydrationReminderEnabled(enabled: Boolean) {
        // Save whether hydration reminders are turned on or off
        prefs.edit().putBoolean(KEY_HYDRATION_REMINDER_ENABLED, enabled).apply()
    }

    fun isHydrationReminderEnabled(): Boolean {
        // Return true if reminders are enabled; false otherwise
        return prefs.getBoolean(KEY_HYDRATION_REMINDER_ENABLED, false)
    }

    fun setLastReminderTime(millis: Long) {
        // Save timestamp (in milliseconds) of the last reminder shown
        prefs.edit().putLong(KEY_LAST_REMINDER_TIME, millis).apply()
    }

    fun getLastReminderTime(): Long {
        // Retrieve last reminder time, defaulting to 0 if never set
        return prefs.getLong(KEY_LAST_REMINDER_TIME, 0L)
    }
}
