package com.example.domoro

enum class MoodType(val displayName: String, val emoji: String, val value: Int, val colorRes: Int) {
    HAPPY("Happy", "😊", 4, R.color.mood_happy),
    EXCITED("Excited", "🤩", 5, R.color.mood_excited),
    NEUTRAL("Neutral", "😐", 3, R.color.mood_neutral),
    SAD("Sad", "😢", 2, R.color.mood_sad),
    ANGRY("Angry", "😠", 1, R.color.mood_angry);



    companion object {
        fun fromName(name: String): MoodType? = values().find { it.name == name || it.displayName == name }
    }
}
