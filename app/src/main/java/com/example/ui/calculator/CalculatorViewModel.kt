// Copyright (c) Fʟɪɴᴛㅤ⊘. All rights reserved.
package com.example.ui.calculator

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.CalculationHistoryEntity
import com.example.data.HistoryRepository
import com.example.domain.AngleMode
import com.example.domain.CalcError
import com.example.domain.CalculatorEngine
import com.example.domain.EvalResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CalculatorUiState(
    val expression: String = "",
    val lastExpression: String? = null,
    val previewResult: String? = null,
    val error: CalcError? = null,
    val isScientific: Boolean = false,
    val angleMode: AngleMode = AngleMode.DEG,
    val isSecondFunction: Boolean = false,
    val justEvaluated: Boolean = false,
    val isHistoryDrawerOpen: Boolean = false,
    val isWideHistoryVisible: Boolean = true,
    val showClearHistoryDialog: Boolean = false,
    val history: List<CalculationHistoryEntity> = emptyList(),
    val darkThemeOverride: Boolean? = null,
) {
    val displayExpression: String
        get() = CalculatorEngine.formatExpressionForDisplay(expression)

    val displayLastExpression: String?
        get() = lastExpression?.let { CalculatorEngine.formatExpressionForDisplay(it) }

    val unclosedParenCount: Int
        get() {
            var count = 0
            for (ch in expression) {
                if (ch == '(') count++
                else if (ch == ')' && count > 0) count--
            }
            return count
        }
}

sealed interface CalculatorUiEvent {
    data class ResultInserted(val displayValue: String) : CalculatorUiEvent
    data object EquationLoaded : CalculatorUiEvent
    data class CopyToClipboard(val text: String) : CalculatorUiEvent
    data object SaveError : CalculatorUiEvent
}

private data class InternalCalcState(
    val expression: String = "",
    val lastExpression: String? = null,
    val previewResult: String? = null,
    val error: CalcError? = null,
    val isScientific: Boolean = false,
    val angleMode: AngleMode = AngleMode.DEG,
    val isSecondFunction: Boolean = false,
    val justEvaluated: Boolean = false,
    val isHistoryDrawerOpen: Boolean = false,
    val isWideHistoryVisible: Boolean = true,
    val showClearHistoryDialog: Boolean = false,
    val darkThemeOverride: Boolean? = null,
)

class CalculatorViewModel(
    private val historyRepository: HistoryRepository,
) : ViewModel() {

    private val internalState = MutableStateFlow(InternalCalcState())

    private val _events = MutableSharedFlow<CalculatorUiEvent>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    val uiState: StateFlow<CalculatorUiState> = combine(
        internalState,
        historyRepository.historyFlow.catch { emit(emptyList()) },
    ) { state, history ->
        CalculatorUiState(
            expression = state.expression,
            lastExpression = state.lastExpression,
            previewResult = state.previewResult,
            error = state.error,
            isScientific = state.isScientific,
            angleMode = state.angleMode,
            isSecondFunction = state.isSecondFunction,
            justEvaluated = state.justEvaluated,
            isHistoryDrawerOpen = state.isHistoryDrawerOpen,
            isWideHistoryVisible = state.isWideHistoryVisible,
            showClearHistoryDialog = state.showClearHistoryDialog,
            history = history,
            darkThemeOverride = state.darkThemeOverride,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CalculatorUiState(),
    )

    fun setScientificMode(scientific: Boolean) {
        internalState.update { it.copy(isScientific = scientific) }
    }

    fun toggleAngleMode() {
        internalState.update { state ->
            val nextMode = if (state.angleMode == AngleMode.DEG) AngleMode.RAD else AngleMode.DEG
            val nextPreview = if (state.justEvaluated) {
                null
            } else {
                CalculatorEngine.evaluatePreview(state.expression, nextMode)
            }
            state.copy(
                angleMode = nextMode,
                previewResult = nextPreview,
                error = null,
            )
        }
    }

    fun toggleSecondFunction() {
        internalState.update { it.copy(isSecondFunction = !it.isSecondFunction) }
    }

    fun setHistoryDrawerOpen(open: Boolean) {
        internalState.update { it.copy(isHistoryDrawerOpen = open) }
    }

    fun toggleWideHistoryPanel() {
        internalState.update { it.copy(isWideHistoryVisible = !it.isWideHistoryVisible) }
    }

    fun requestClearHistory() {
        internalState.update { it.copy(showClearHistoryDialog = true) }
    }

    fun dismissClearHistoryDialog() {
        internalState.update { it.copy(showClearHistoryDialog = false) }
    }

    fun confirmClearHistory() {
        internalState.update { it.copy(showClearHistoryDialog = false) }
        viewModelScope.launch {
            runSafeStorageAction { historyRepository.clearHistory() }
        }
    }

    fun deleteHistoryEntry(id: Long) {
        viewModelScope.launch {
            runSafeStorageAction { historyRepository.deleteEntry(id) }
        }
    }

    fun toggleTheme(currentlyDark: Boolean) {
        internalState.update { it.copy(darkThemeOverride = !currentlyDark) }
    }

    fun onDigit(digit: String) {
        internalState.update { state ->
            val base = if (state.justEvaluated) "" else state.expression
            // Prevent multiple leading zeros like "00"
            val updated = if (digit == "0" && isStandaloneZero(base)) {
                base
            } else if (isStandaloneZero(base) && digit != "0") {
                base.dropLast(1) + digit
            } else {
                base + digit
            }
            state.withUpdatedExpression(updated, justEvaluated = false)
        }
    }

    fun onDecimalPoint() {
        internalState.update { state ->
            val base = if (state.justEvaluated) "" else state.expression
            val lastNumberSegment = extractCurrentNumberSegment(base)
            if (lastNumberSegment.contains('.')) {
                return@update state
            }
            val needsLeadingZero = base.isEmpty() || !base.last().isDigit()
            val updated = if (needsLeadingZero) "${base}0." else "$base."
            state.withUpdatedExpression(updated, justEvaluated = false)
        }
    }

    fun onOperator(op: String) {
        internalState.update { state ->
            val expr = state.expression
            if (expr.isEmpty()) {
                // Allow starting with unary minus
                if (op == "−") {
                    return@update state.withUpdatedExpression("−", justEvaluated = false)
                }
                return@update state
            }

            // If ending with '(', allow unary minus inside parens
            if (expr.last() == '(') {
                if (op == "−") {
                    return@update state.withUpdatedExpression("$expr−", justEvaluated = false)
                }
                return@update state
            }

            val updated = if (isBinaryOperator(expr.last())) {
                // Replace consecutive binary operator cleanly (except allow ^− or ×− for negative rhs)
                if (op == "−" && expr.last() in charArrayOf('×', '÷', '^')) {
                    "$expr−"
                } else {
                    val trimmed = if (expr.length >= 2 && expr.last() == '−' && isBinaryOperator(expr[expr.length - 2])) {
                        expr.dropLast(2)
                    } else {
                        expr.dropLast(1)
                    }
                    if (trimmed.isEmpty()) return@update state
                    trimmed + op
                }
            } else {
                expr + op
            }
            state.withUpdatedExpression(updated, justEvaluated = false)
        }
    }

    fun onPostfix(symbol: String) {
        internalState.update { state ->
            val expr = state.expression
            if (expr.isEmpty()) return@update state
            val last = expr.last()
            val canAttach = last.isDigit() || last == ')' || last == 'π' || last == 'e' ||
                last == '!' || last == '²' || last == '³' || last == '%'
            if (!canAttach) return@update state
            state.withUpdatedExpression(expr + symbol, justEvaluated = false)
        }
    }

    fun onFunction(functionToken: String) {
        internalState.update { state ->
            val base = if (state.justEvaluated) "" else state.expression
            val updated = base + functionToken
            state.withUpdatedExpression(updated, justEvaluated = false)
        }
    }

    fun onConstant(constant: String) {
        internalState.update { state ->
            val base = if (state.justEvaluated) "" else state.expression
            state.withUpdatedExpression(base + constant, justEvaluated = false)
        }
    }

    fun onReciprocal() {
        internalState.update { state ->
            val expr = state.expression
            if (expr.isEmpty()) {
                return@update state.withUpdatedExpression("1÷(", justEvaluated = false)
            }
            if (state.justEvaluated) {
                val wrapped = if (expr.startsWith("-") || expr.startsWith("−")) "($expr)" else expr
                return@update state.withUpdatedExpression("1÷$wrapped", justEvaluated = false)
            }
            state.withUpdatedExpression("${expr}1÷(", justEvaluated = false)
        }
    }

    fun onOpenParen() {
        internalState.update { state ->
            val base = if (state.justEvaluated) "" else state.expression
            state.withUpdatedExpression("$base(", justEvaluated = false)
        }
    }

    fun onCloseParen() {
        internalState.update { state ->
            if (state.justEvaluated) return@update state
            val openCount = state.expression.count { it == '(' } - state.expression.count { it == ')' }
            if (openCount <= 0) return@update state
            val last = state.expression.lastOrNull() ?: return@update state
            if (isBinaryOperator(last) || last == '(') return@update state
            state.withUpdatedExpression(state.expression + ")", justEvaluated = false)
        }
    }

    fun onToggleSign() {
        internalState.update { state ->
            val expr = state.expression
            if (expr.isEmpty()) {
                return@update state.withUpdatedExpression("−", justEvaluated = false)
            }
            val updated = if (expr.startsWith("−")) {
                expr.removePrefix("−")
            } else if (expr.startsWith("-")) {
                expr.removePrefix("-")
            } else if (CalculatorEngine.isTrivialNumber(expr)) {
                "−$expr"
            } else if (state.justEvaluated) {
                "−$expr"
            } else {
                // Wrap trailing expression or negate current number segment
                val segment = extractCurrentNumberSegment(expr)
                if (segment.isNotEmpty() && segment.length < expr.length) {
                    val prefix = expr.dropLast(segment.length)
                    if (prefix.endsWith("(−")) {
                        prefix.dropLast(2) + segment
                    } else {
                        "$prefix(−$segment)"
                    }
                } else {
                    "−($expr)"
                }
            }
            state.withUpdatedExpression(updated, justEvaluated = false)
        }
    }

    fun onClear() {
        internalState.update { state ->
            state.copy(
                expression = "",
                lastExpression = null,
                previewResult = null,
                error = null,
                justEvaluated = false,
            )
        }
    }

    fun onBackspace() {
        internalState.update { state ->
            if (state.error != null) {
                return@update state.copy(error = null)
            }
            val expr = state.expression
            if (expr.isEmpty()) return@update state
            if (state.justEvaluated) {
                return@update state.copy(
                    expression = "",
                    previewResult = null,
                    error = null,
                    justEvaluated = false,
                )
            }
            val updated = dropLastToken(expr)
            state.withUpdatedExpression(updated, justEvaluated = false)
        }
    }

    fun onEquals() {
        val snapshot = internalState.value
        val expr = snapshot.expression.trim()
        if (expr.isEmpty()) return
        if (snapshot.justEvaluated) return
        if (CalculatorEngine.isTrivialNumber(expr)) {
            return
        }

        val result = CalculatorEngine.evaluate(expr, snapshot.angleMode)
        when (result) {
            is EvalResult.Success -> {
                val formattedLast = result.normalizedExpression
                val reusableValue = result.rawResult.replace('-', '−')
                internalState.update { state ->
                    state.copy(
                        expression = reusableValue,
                        lastExpression = "$formattedLast =",
                        previewResult = null,
                        error = null,
                        justEvaluated = true,
                    )
                }
                viewModelScope.launch {
                    runSafeStorageAction {
                        historyRepository.saveCalculation(
                            expression = formattedLast,
                            rawResult = result.rawResult,
                            displayResult = result.displayResult,
                            angleMode = snapshot.angleMode.name,
                            usedTrig = result.usedTrig,
                        )
                    }
                }
            }
            is EvalResult.Failure -> {
                internalState.update { state ->
                    state.copy(
                        error = result.error,
                        previewResult = null,
                        justEvaluated = false,
                    )
                }
            }
        }
    }

    fun onLastExpressionTap() {
        internalState.update { state ->
            val rawLast = state.lastExpression?.removeSuffix("=")?.trim() ?: return@update state
            if (rawLast.isEmpty()) return@update state
            state.withUpdatedExpression(rawLast, justEvaluated = false)
        }
    }

    fun onCopyCurrentResult() {
        val state = internalState.value
        val textToCopy = when {
            state.justEvaluated && state.expression.isNotEmpty() -> {
                CalculatorEngine.formatExpressionForDisplay(state.expression).replace('−', '-')
            }
            !state.previewResult.isNullOrBlank() -> {
                state.previewResult
            }
            state.expression.isNotEmpty() -> {
                CalculatorEngine.formatExpressionForDisplay(state.expression).replace('−', '-')
            }
            else -> return
        }
        _events.tryEmit(CalculatorUiEvent.CopyToClipboard(textToCopy))
    }

    fun reuseHistoryResult(entry: CalculationHistoryEntity) {
        val raw = entry.rawResult.trim()
        if (!CalculatorEngine.isSafeNumericToken(raw)) return
        val cleanRaw = raw.replace('-', '−')
        val isNegative = cleanRaw.startsWith("−")
        internalState.update { state ->
            val updated = if (state.expression.isEmpty() || state.justEvaluated) {
                cleanRaw
            } else {
                val last = state.expression.last()
                val formattedValue = if (isNegative) "($cleanRaw)" else cleanRaw
                val candidate = when {
                    isBinaryOperator(last) || last == '(' -> state.expression + formattedValue
                    else -> "${state.expression}×$formattedValue"
                }
                if (candidate.length > CalculatorEngine.MAX_EXPRESSION_LENGTH) {
                    return@update state.copy(error = CalcError.OVERFLOW)
                }
                candidate
            }
            state.withUpdatedExpression(updated, justEvaluated = false).copy(
                isHistoryDrawerOpen = false,
            )
        }
        _events.tryEmit(CalculatorUiEvent.ResultInserted(entry.displayResult))
    }

    fun loadHistoryEquation(entry: CalculationHistoryEntity) {
        val expr = entry.expression.trim()
        if (!CalculatorEngine.isSafeExpression(expr)) return
        internalState.update { state ->
            val savedMode = runCatching { AngleMode.valueOf(entry.angleMode) }
                .getOrDefault(state.angleMode)
            val nextMode = if (entry.usedTrig) savedMode else state.angleMode
            val nextPreview = CalculatorEngine.evaluatePreview(expr, nextMode)
            state.copy(
                expression = expr,
                lastExpression = null,
                angleMode = nextMode,
                isScientific = state.isScientific || entry.usedTrig || containsScientificToken(expr),
                previewResult = nextPreview,
                error = null,
                justEvaluated = false,
                isHistoryDrawerOpen = false,
            )
        }
        _events.tryEmit(CalculatorUiEvent.EquationLoaded)
    }

    private suspend fun runSafeStorageAction(block: suspend () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            _events.tryEmit(CalculatorUiEvent.SaveError)
        }
    }

    private fun InternalCalcState.withUpdatedExpression(
        newExpression: String,
        justEvaluated: Boolean,
    ): InternalCalcState {
        if (newExpression.length > CalculatorEngine.MAX_EXPRESSION_LENGTH) {
            return copy(error = CalcError.OVERFLOW)
        }
        return copy(
            expression = newExpression,
            previewResult = CalculatorEngine.evaluatePreview(newExpression, angleMode),
            error = null,
            justEvaluated = justEvaluated,
        )
    }

    private fun isBinaryOperator(ch: Char): Boolean =
        ch == '+' || ch == '-' || ch == '−' || ch == '×' || ch == '÷' || ch == '^'

    private fun isStandaloneZero(expr: String): Boolean {
        if (expr == "0") return true
        if (expr.length >= 2 && expr.last() == '0') {
            val prev = expr[expr.length - 2]
            return isBinaryOperator(prev) || prev == '('
        }
        return false
    }

    private fun extractCurrentNumberSegment(expr: String): String {
        var i = expr.length - 1
        while (i >= 0 && (expr[i].isDigit() || expr[i] == '.')) {
            i--
        }
        return expr.substring(i + 1)
    }

    private fun dropLastToken(expr: String): String {
        val multiCharTokens = listOf(
            "sin⁻¹(",
            "cos⁻¹(",
            "tan⁻¹(",
            "sin(",
            "cos(",
            "tan(",
            "log(",
            "abs(",
            "exp(",
            "ln(",
            "³√(",
            "√(",
            "10^(",
            "e^(",
        )
        for (token in multiCharTokens) {
            if (expr.endsWith(token)) {
                return expr.dropLast(token.length)
            }
        }
        return expr.dropLast(1)
    }

    private fun containsScientificToken(expr: String): Boolean {
        return listOf("sin", "cos", "tan", "ln", "log", "√", "^", "π", "e", "!", "abs", "²", "³", "(", ")")
            .any { expr.contains(it) }
    }

    class Factory(
        private val repository: HistoryRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(CalculatorViewModel::class.java)) {
                "Unknown ViewModel class: ${modelClass.name}"
            }
            return CalculatorViewModel(repository) as T
        }
    }
}
