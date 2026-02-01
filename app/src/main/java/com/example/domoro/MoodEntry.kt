package com.example.domoro

import java.util.*

data class MoodEntry(
    val id: String = UUID.randomUUID().toString(),
    val mood: MoodType,
    val timestamp: Long = System.currentTimeMillis(),
    val note: String = "" // Added optional note field
)