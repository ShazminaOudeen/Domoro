package com.example.domoro

import java.util.UUID

data class Habit(
    val id: String = UUID.randomUUID().toString(),
    var name: String,
    var category: String,
    var startDateMillis: Long,
    var endDateEnabled: Boolean = false,
    var endDateMillis: Long? = null,
    var frequency: Frequency = Frequency.DAILY,
    var evaluation: EvaluationType = EvaluationType.YES_NO,
    var numericTarget: Int? = null // new field for numeric target
) {
    enum class Frequency { DAILY, WEEKLY, MONTHLY }
    enum class EvaluationType { YES_NO, NUMERIC }
}
