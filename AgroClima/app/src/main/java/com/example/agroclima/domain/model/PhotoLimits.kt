package com.example.agroclima.domain.model

object PhotoLimits {
    const val MAX_PER_OWNER = 20
    const val MAX_PER_SELECTION = 5

    fun selectableCount(currentCount: Int): Int =
        (MAX_PER_OWNER - currentCount).coerceIn(0, MAX_PER_SELECTION)

    fun canAdd(currentCount: Int, additionalCount: Int): Boolean =
        currentCount >= 0 &&
            additionalCount >= 0 &&
            currentCount + additionalCount <= MAX_PER_OWNER
}
