package com.studymate.ai.model

/** Priorities are stored as Int in Room so they survive database upgrades easily. */
object TaskPriority {
    const val LOW = 0
    const val MEDIUM = 1
    const val HIGH = 2
}
