// Copyright (c) Fʟɪɴᴛㅤ⊘. All rights reserved.
package com.example.data

import com.example.domain.CalculatorEngine
import kotlinx.coroutines.flow.Flow

interface HistoryRepository {
    val historyFlow: Flow<List<CalculationHistoryEntity>>
    suspend fun saveCalculation(
        expression: String,
        rawResult: String,
        displayResult: String,
        angleMode: String,
        usedTrig: Boolean,
    )
    suspend fun deleteEntry(id: Long)
    suspend fun clearHistory()
}

class CalculatorHistoryRepository(
    private val dao: CalculationHistoryDao,
) : HistoryRepository {
    override val historyFlow: Flow<List<CalculationHistoryEntity>> = dao.getAllHistory()

    override suspend fun saveCalculation(
        expression: String,
        rawResult: String,
        displayResult: String,
        angleMode: String,
        usedTrig: Boolean,
    ) {
        val cleanExpr = expression.trim()
        val cleanRaw = rawResult.trim()
        val cleanDisplay = displayResult.trim()
        if (!CalculatorEngine.isSafeExpression(cleanExpr)) return
        if (!CalculatorEngine.isSafeNumericToken(cleanRaw)) return
        if (cleanDisplay.isEmpty() || cleanDisplay.length > MAX_DISPLAY_LENGTH) return

        val safeAngleMode = if (angleMode == "RAD") "RAD" else "DEG"

        dao.insert(
            CalculationHistoryEntity(
                expression = cleanExpr,
                rawResult = cleanRaw,
                displayResult = cleanDisplay,
                angleMode = safeAngleMode,
                usedTrig = usedTrig,
            )
        )
        dao.pruneOldEntries(MAX_HISTORY_ENTRIES)
    }

    override suspend fun deleteEntry(id: Long) {
        if (id <= 0L) return
        dao.deleteById(id)
    }

    override suspend fun clearHistory() {
        dao.clearAll()
    }

    private companion object {
        const val MAX_HISTORY_ENTRIES = 200
        const val MAX_DISPLAY_LENGTH = 64
    }
}
