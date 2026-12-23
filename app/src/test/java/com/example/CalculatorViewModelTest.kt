// Copyright (c) Fʟɪɴᴛㅤ⊘. All rights reserved.
package com.example

import com.example.data.CalculationHistoryEntity
import com.example.data.HistoryRepository
import com.example.domain.AngleMode
import com.example.ui.calculator.CalculatorViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class FakeHistoryRepository : HistoryRepository {
    private val items = MutableStateFlow<List<CalculationHistoryEntity>>(emptyList())
    private var nextId = 1L

    override val historyFlow: Flow<List<CalculationHistoryEntity>> = items

    override suspend fun saveCalculation(
        expression: String,
        rawResult: String,
        displayResult: String,
        angleMode: String,
        usedTrig: Boolean,
    ) {
        val entry = CalculationHistoryEntity(
            id = nextId++,
            expression = expression,
            rawResult = rawResult,
            displayResult = displayResult,
            angleMode = angleMode,
            usedTrig = usedTrig,
        )
        items.value = listOf(entry) + items.value
    }

    override suspend fun deleteEntry(id: Long) {
        items.value = items.value.filterNot { it.id == id }
    }

    override suspend fun clearHistory() {
        items.value = emptyList()
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class CalculatorViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun evaluatesSavesAndReusesHistoryResult() = runTest {
        val repo = FakeHistoryRepository()
        val vm = CalculatorViewModel(repo)
        val collectJob = launch { vm.uiState.collect {} }

        vm.setScientificMode(true)
        vm.onFunction("sin(")
        vm.onDigit("3")
        vm.onDigit("0")
        vm.onEquals()
        advanceUntilIdle()

        val afterEquals = vm.uiState.value
        assertEquals("0.5", afterEquals.expression)
        assertTrue(afterEquals.isScientific)
        assertEquals(1, afterEquals.history.size)
        assertEquals(AngleMode.DEG.name, afterEquals.history.first().angleMode)
        assertTrue(afterEquals.history.first().usedTrig)

        // Reuse history result directly into a new calculation
        val saved = afterEquals.history.first()
        vm.onClear()
        vm.onDigit("1")
        vm.onDigit("0")
        vm.onOperator("+")
        vm.reuseHistoryResult(saved)
        advanceUntilIdle()

        assertEquals("10+0.5", vm.uiState.value.expression)
        assertEquals("10.5", vm.uiState.value.previewResult)

        // Tapping history result after a digit inserts implicit multiply
        vm.onClear()
        vm.onDigit("4")
        vm.reuseHistoryResult(saved)
        advanceUntilIdle()

        assertEquals("4×0.5", vm.uiState.value.expression)
        assertEquals("2", vm.uiState.value.previewResult)

        collectJob.cancel()
    }

    @Test
    fun togglingAngleModeRefreshesPreview() = runTest {
        val repo = FakeHistoryRepository()
        val vm = CalculatorViewModel(repo)
        val collectJob = launch { vm.uiState.collect {} }

        vm.onFunction("sin(")
        vm.onConstant("π")
        vm.onCloseParen()
        advanceUntilIdle()

        // In DEG mode, sin(π°) != 0
        val degPreview = vm.uiState.value.previewResult
        vm.toggleAngleMode()
        advanceUntilIdle()

        assertEquals(AngleMode.RAD, vm.uiState.value.angleMode)
        assertEquals("0", vm.uiState.value.previewResult)
        assertTrue(degPreview != vm.uiState.value.previewResult)

        collectJob.cancel()
    }
}
