package com.example.domoro

data class WaterLog(
    val id: String = java.util.UUID.randomUUID().toString(),
    val amountMl: Int,
    val timestamp: Long = System.currentTimeMillis()
)
