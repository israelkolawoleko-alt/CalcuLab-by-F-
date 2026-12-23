// Copyright (c) Fʟɪɴᴛㅤ⊘. All rights reserved.
package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "calculation_history")
data class CalculationHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val expression: String,
    val rawResult: String,
    val displayResult: String,
    val angleMode: String,
    val usedTrig: Boolean,
    val timestamp: Long = System.currentTimeMillis(),
)
