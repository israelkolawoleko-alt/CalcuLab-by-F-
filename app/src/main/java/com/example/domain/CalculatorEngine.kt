// Copyright (c) Fʟɪɴᴛㅤ⊘. All rights reserved.
package com.example.domain

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

enum class AngleMode {
    DEG,
    RAD,
}

enum class CalcError {
    DIVIDE_BY_ZERO,
    DOMAIN,
    SYNTAX,
    OVERFLOW,
    UNDEFINED,
}

sealed class EvalResult {
    data class Success(
        val value: Double,
        val rawResult: String,
        val displayResult: String,
        val usedTrig: Boolean,
        val normalizedExpression: String,
    ) : EvalResult()

    data class Failure(val error: CalcError) : EvalResult()
}

private class CalcEvaluationException(val error: CalcError) : Exception()

private sealed class Token {
    data class Number(val value: Double) : Token()
    data class Constant(val symbol: String, val value: Double) : Token()
    data class Function(val name: String) : Token()
    data class Operator(val symbol: Char) : Token()
    data class Postfix(val symbol: Char) : Token()
    data object LeftParen : Token()
    data object RightParen : Token()
}

object CalculatorEngine {

    const val MAX_EXPRESSION_LENGTH = 200
    private const val MAX_TOKENS = 256
    private const val MAX_PAREN_DEPTH = 32
    private const val MAX_RECURSION_DEPTH = 48
    private const val ZERO_TOLERANCE = 1e-12
    private const val MAX_FACTORIAL = 170
    private val PRECISION_CONTEXT = MathContext(10, RoundingMode.HALF_UP)
    private val SAFE_NUMERIC_REGEX = Regex("^[-−]?\\d+(\\.\\d+)?([eE][+−-]?\\d+)?$")
    private const val ALLOWED_EXPRESSION_CHARS = "0123456789.,+-−×*÷/^()%!²³√πeEsincotaglqrbpx⁻¹ "

    fun isSafeExpression(expression: String): Boolean {
        if (expression.isBlank() || expression.length > MAX_EXPRESSION_LENGTH) return false
        return expression.all { it in ALLOWED_EXPRESSION_CHARS }
    }

    fun isSafeNumericToken(value: String): Boolean {
        if (value.isBlank() || value.length > 64) return false
        return SAFE_NUMERIC_REGEX.matches(value)
    }

    fun evaluate(expression: String, angleMode: AngleMode): EvalResult {
        val trimmed = expression.trim()
        if (trimmed.isEmpty()) return EvalResult.Failure(CalcError.SYNTAX)
        if (trimmed.length > MAX_EXPRESSION_LENGTH) return EvalResult.Failure(CalcError.OVERFLOW)
        if (!isSafeExpression(trimmed)) return EvalResult.Failure(CalcError.SYNTAX)

        val balanced = autoCloseParentheses(trimmed) ?: return EvalResult.Failure(CalcError.SYNTAX)

        return try {
            val rawTokens = tokenize(balanced)
            if (rawTokens.isEmpty()) return EvalResult.Failure(CalcError.SYNTAX)
            val tokens = insertImplicitMultiplication(rawTokens)
            val parser = Parser(tokens, angleMode)
            val value = parser.parse()
            if (!value.isFinite()) {
                return if (value.isInfinite()) {
                    EvalResult.Failure(CalcError.OVERFLOW)
                } else {
                    EvalResult.Failure(CalcError.DOMAIN)
                }
            }
            val cleaned = cleanNearZero(value)
            val raw = formatRaw(cleaned)
            val display = formatDisplay(cleaned)
            EvalResult.Success(
                value = cleaned,
                rawResult = raw,
                displayResult = display,
                usedTrig = parser.usedTrig,
                normalizedExpression = balanced,
            )
        } catch (e: CalcEvaluationException) {
            EvalResult.Failure(e.error)
        } catch (_: ArithmeticException) {
            EvalResult.Failure(CalcError.OVERFLOW)
        } catch (_: StackOverflowError) {
            EvalResult.Failure(CalcError.SYNTAX)
        } catch (_: Exception) {
            EvalResult.Failure(CalcError.SYNTAX)
        }
    }

    /**
     * Evaluates an incomplete expression for the live preview bar.
     * Returns null when incomplete, a single literal, or invalid.
     */
    fun evaluatePreview(expression: String, angleMode: AngleMode): String? {
        val trimmed = expression.trim()
        if (trimmed.isEmpty() || trimmed.length > MAX_EXPRESSION_LENGTH) return null
        if (isTrivialNumber(trimmed)) return null

        val last = trimmed.last()
        if (last in charArrayOf('+', '-', '−', '×', '*', '÷', '/', '^', '(')) return null

        val result = evaluate(trimmed, angleMode)
        return when (result) {
            is EvalResult.Success -> result.displayResult
            is EvalResult.Failure -> null
        }
    }

    fun isTrivialNumber(expression: String): Boolean {
        val s = expression.replace('−', '-').replace(",", "")
        return s.matches(Regex("^-?\\d*(\\.\\d+)?([eE][+-]?\\d+)?$"))
    }

    fun autoCloseParentheses(expression: String): String? {
        var balance = 0
        for (ch in expression) {
            when (ch) {
                '(' -> {
                    balance++
                    if (balance > MAX_PAREN_DEPTH) return null
                }
                ')' -> if (balance > 0) balance--
            }
        }
        return if (balance > 0) {
            if (expression.length + balance > MAX_EXPRESSION_LENGTH + MAX_PAREN_DEPTH) null
            else expression + ")".repeat(balance)
        } else {
            expression
        }
    }

    fun formatDisplay(value: Double): String {
        val cleaned = cleanNearZero(value)
        if (cleaned == 0.0) return "0"

        val absVal = abs(cleaned)
        if (absVal >= 1e12 || absVal < 1e-8) {
            val bd = BigDecimal.valueOf(cleaned).round(PRECISION_CONTEXT).stripTrailingZeros()
            return bd.toString().replace('E', 'E')
        }

        val bd = BigDecimal.valueOf(cleaned).round(PRECISION_CONTEXT).stripTrailingZeros()
        val plain = bd.toPlainString()
        return addThousandsSeparators(plain)
    }

    fun formatRaw(value: Double): String {
        val cleaned = cleanNearZero(value)
        if (cleaned == 0.0) return "0"
        val absVal = abs(cleaned)
        val bd = BigDecimal.valueOf(cleaned).round(PRECISION_CONTEXT).stripTrailingZeros()
        return if (absVal >= 1e12 || absVal < 1e-8) {
            bd.toString()
        } else {
            bd.toPlainString()
        }
    }

    /**
     * Formats an expression string for display by adding grouping commas to long numeric literals.
     */
    fun formatExpressionForDisplay(expression: String): String {
        val result = StringBuilder(expression.length + 8)
        var i = 0
        while (i < expression.length) {
            val ch = expression[i]
            if (ch.isDigit() || ch == '.') {
                val start = i
                var hasDot = false
                while (i < expression.length) {
                    val c = expression[i]
                    if (c.isDigit()) {
                        i++
                    } else if (c == '.' && !hasDot) {
                        hasDot = true
                        i++
                    } else if (c == 'E' && i + 1 < expression.length) {
                        // Scientific notation literal; keep verbatim
                        i++
                        if (i < expression.length && (expression[i] == '+' || expression[i] == '-')) {
                            i++
                        }
                        while (i < expression.length && expression[i].isDigit()) {
                            i++
                        }
                        result.append(expression, start, i)
                        break
                    } else {
                        break
                    }
                }
                if (i <= expression.length && (start until i).none { expression[it] == 'E' }) {
                    result.append(addThousandsSeparators(expression.substring(start, i)))
                }
            } else {
                result.append(ch)
                i++
            }
        }
        return result.toString()
    }

    private fun addThousandsSeparators(numStr: String): String {
        val negative = numStr.startsWith("-") || numStr.startsWith("−")
        val body = if (negative) numStr.substring(1) else numStr
        val dotIndex = body.indexOf('.')
        val intPart = if (dotIndex >= 0) body.substring(0, dotIndex) else body
        val fracPart = if (dotIndex >= 0) body.substring(dotIndex) else ""

        if (intPart.length <= 3) return numStr

        val sb = StringBuilder(numStr.length + intPart.length / 3)
        if (negative) sb.append(numStr[0])
        for (idx in intPart.indices) {
            if (idx > 0 && (intPart.length - idx) % 3 == 0) {
                sb.append(',')
            }
            sb.append(intPart[idx])
        }
        sb.append(fracPart)
        return sb.toString()
    }

    private fun cleanNearZero(value: Double): Double {
        if (value == 0.0 || value == -0.0) return 0.0
        return value
    }

    private fun snapTrigResult(value: Double): Double {
        if (abs(value) < ZERO_TOLERANCE) return 0.0
        val nearestInt = round(value)
        if (abs(value - nearestInt) < ZERO_TOLERANCE && abs(nearestInt) <= 10.0) {
            return if (nearestInt == -0.0) 0.0 else nearestInt
        }
        return value
    }

    private fun tokenize(input: String): List<Token> {
        val tokens = mutableListOf<Token>()
        var i = 0
        val n = input.length

        while (i < n) {
            if (tokens.size >= MAX_TOKENS) {
                throw CalcEvaluationException(CalcError.OVERFLOW)
            }
            val ch = input[i]
            when {
                ch.isWhitespace() || ch == ',' -> {
                    i++
                }
                ch.isDigit() || ch == '.' -> {
                    val start = i
                    var dotSeen = false
                    while (i < n) {
                        val c = input[i]
                        if (c.isDigit()) {
                            i++
                        } else if (c == '.' && !dotSeen) {
                            dotSeen = true
                            i++
                        } else {
                            break
                        }
                    }
                    // Handle scientific notation like 1.5E+10 or 2E-5
                    if (i < n && input[i] == 'E') {
                        val ePos = i
                        i++
                        if (i < n && (input[i] == '+' || input[i] == '-' || input[i] == '−')) {
                            i++
                        }
                        val expStart = i
                        while (i < n && input[i].isDigit()) {
                            i++
                        }
                        if (i == expStart) {
                            // Not a valid exponent literal; rewind
                            i = ePos
                        }
                    }
                    val numStr = input.substring(start, i).replace('−', '-')
                    if (numStr == ".") throw CalcEvaluationException(CalcError.SYNTAX)
                    val value = numStr.toDoubleOrNull()
                        ?: throw CalcEvaluationException(CalcError.SYNTAX)
                    tokens.add(Token.Number(value))
                }
                ch == 'π' -> {
                    tokens.add(Token.Constant("π", PI))
                    i++
                }
                ch == '√' -> {
                    tokens.add(Token.Function("sqrt"))
                    i++
                }
                ch == '³' && i + 1 < n && input[i + 1] == '√' -> {
                    tokens.add(Token.Function("cbrt"))
                    i += 2
                }
                ch == '²' -> {
                    tokens.add(Token.Postfix('²'))
                    i++
                }
                ch == '³' -> {
                    tokens.add(Token.Postfix('³'))
                    i++
                }
                ch == '!' -> {
                    tokens.add(Token.Postfix('!'))
                    i++
                }
                ch == '%' -> {
                    tokens.add(Token.Postfix('%'))
                    i++
                }
                ch == '(' -> {
                    tokens.add(Token.LeftParen)
                    i++
                }
                ch == ')' -> {
                    tokens.add(Token.RightParen)
                    i++
                }
                ch == '+' -> {
                    tokens.add(Token.Operator('+'))
                    i++
                }
                ch == '-' || ch == '−' -> {
                    tokens.add(Token.Operator('-'))
                    i++
                }
                ch == '×' || ch == '*' -> {
                    tokens.add(Token.Operator('*'))
                    i++
                }
                ch == '÷' || ch == '/' -> {
                    tokens.add(Token.Operator('/'))
                    i++
                }
                ch == '^' -> {
                    tokens.add(Token.Operator('^'))
                    i++
                }
                ch.isLetter() -> {
                    val funcMatch = matchFunction(input, i)
                    if (funcMatch != null) {
                        tokens.add(Token.Function(funcMatch.first))
                        i += funcMatch.second
                    } else if (ch == 'e') {
                        tokens.add(Token.Constant("e", Math.E))
                        i++
                    } else {
                        throw CalcEvaluationException(CalcError.SYNTAX)
                    }
                }
                else -> throw CalcEvaluationException(CalcError.SYNTAX)
            }
        }
        return tokens
    }

    private fun matchFunction(input: String, start: Int): Pair<String, Int>? {
        val candidates = listOf(
            "sin⁻¹" to "asin",
            "cos⁻¹" to "acos",
            "tan⁻¹" to "atan",
            "asin" to "asin",
            "acos" to "acos",
            "atan" to "atan",
            "sqrt" to "sqrt",
            "cbrt" to "cbrt",
            "sin" to "sin",
            "cos" to "cos",
            "tan" to "tan",
            "log" to "log",
            "abs" to "abs",
            "exp" to "exp",
            "ln" to "ln",
        )
        for ((tokenText, canonical) in candidates) {
            if (input.startsWith(tokenText, startIndex = start)) {
                return canonical to tokenText.length
            }
        }
        return null
    }

    private fun insertImplicitMultiplication(tokens: List<Token>): List<Token> {
        val result = mutableListOf<Token>()
        for (i in tokens.indices) {
            val current = tokens[i]
            if (i > 0) {
                val prev = tokens[i - 1]
                val prevCanMultiply = prev is Token.Number ||
                    prev is Token.Constant ||
                    prev is Token.RightParen ||
                    prev is Token.Postfix
                val currCanMultiply = current is Token.LeftParen ||
                    current is Token.Function ||
                    current is Token.Constant ||
                    (current is Token.Number && prev !is Token.Number)
                if (prevCanMultiply && currCanMultiply) {
                    result.add(Token.Operator('*'))
                }
            }
            result.add(current)
        }
        return result
    }

    private class Parser(
        private val tokens: List<Token>,
        private val angleMode: AngleMode,
    ) {
        private var pos = 0
        private var depth = 0
        var usedTrig: Boolean = false
            private set

        private inline fun <T> withDepth(block: () -> T): T {
            depth++
            if (depth > MAX_RECURSION_DEPTH) {
                throw CalcEvaluationException(CalcError.SYNTAX)
            }
            return try {
                block()
            } finally {
                depth--
            }
        }

        fun parse(): Double {
            val value = parseExpression()
            if (pos != tokens.size) {
                throw CalcEvaluationException(CalcError.SYNTAX)
            }
            return value
        }

        // Expression := Term (('+' | '-') Term)*
        private fun parseExpression(): Double = withDepth {
            var left = parseTerm()
            while (pos < tokens.size) {
                val tok = tokens[pos]
                if (tok is Token.Operator && (tok.symbol == '+' || tok.symbol == '-')) {
                    pos++
                    val termStartPos = pos
                    val right = parseTerm()
                    val isDirectPercent = termStartPos < pos &&
                        isSimplePercentTerm(termStartPos, pos)
                    left = if (isDirectPercent) {
                        // Intuitive calculator percent: 100 + 10% = 110, 100 - 20% = 80
                        if (tok.symbol == '+') left + left * right else left - left * right
                    } else {
                        if (tok.symbol == '+') left + right else left - right
                    }
                } else {
                    break
                }
            }
            return left
        }

        private fun isSimplePercentTerm(start: Int, end: Int): Boolean {
            if (end - start != 2) return false
            val first = tokens[start]
            val second = tokens[start + 1]
            return first is Token.Number && second is Token.Postfix && second.symbol == '%'
        }

        // Term := Unary (('*' | '/') Unary)*
        private fun parseTerm(): Double {
            var left = parseUnary()
            while (pos < tokens.size) {
                val tok = tokens[pos]
                if (tok is Token.Operator && (tok.symbol == '*' || tok.symbol == '/')) {
                    pos++
                    val right = parseUnary()
                    left = if (tok.symbol == '*') {
                        left * right
                    } else {
                        if (abs(right) == 0.0) {
                            throw CalcEvaluationException(CalcError.DIVIDE_BY_ZERO)
                        }
                        left / right
                    }
                } else {
                    break
                }
            }
            return left
        }

        // Unary := ('+' | '-') Unary | Power
        private fun parseUnary(): Double = withDepth {
            if (pos < tokens.size) {
                val tok = tokens[pos]
                if (tok is Token.Operator && tok.symbol == '+') {
                    pos++
                    return@withDepth parseUnary()
                }
                if (tok is Token.Operator && tok.symbol == '-') {
                    pos++
                    return@withDepth -parseUnary()
                }
            }
            parsePower()
        }

        // Power := Postfix ('^' Unary)?
        private fun parsePower(): Double {
            var base = parsePostfix()
            if (pos < tokens.size) {
                val tok = tokens[pos]
                if (tok is Token.Operator && tok.symbol == '^') {
                    pos++
                    val exponent = parseUnary()
                    if (base == 0.0 && exponent < 0.0) {
                        throw CalcEvaluationException(CalcError.DIVIDE_BY_ZERO)
                    }
                    if (base < 0.0 && exponent != floor(exponent)) {
                        throw CalcEvaluationException(CalcError.DOMAIN)
                    }
                    base = base.pow(exponent)
                    if (!base.isFinite()) {
                        throw CalcEvaluationException(
                            if (base.isInfinite()) CalcError.OVERFLOW else CalcError.DOMAIN
                        )
                    }
                }
            }
            return base
        }

        // Postfix := Primary ('!' | '%' | '²' | '³')*
        private fun parsePostfix(): Double {
            var value = parsePrimary()
            while (pos < tokens.size) {
                val tok = tokens[pos]
                if (tok is Token.Postfix) {
                    pos++
                    value = when (tok.symbol) {
                        '!' -> factorial(value)
                        '%' -> value / 100.0
                        '²' -> value * value
                        '³' -> value * value * value
                        else -> throw CalcEvaluationException(CalcError.SYNTAX)
                    }
                    if (!value.isFinite()) {
                        throw CalcEvaluationException(CalcError.OVERFLOW)
                    }
                } else {
                    break
                }
            }
            return value
        }

        private fun parsePrimary(): Double {
            if (pos >= tokens.size) {
                throw CalcEvaluationException(CalcError.SYNTAX)
            }
            return when (val tok = tokens[pos++]) {
                is Token.Number -> tok.value
                is Token.Constant -> tok.value
                is Token.LeftParen -> {
                    val value = parseExpression()
                    if (pos >= tokens.size || tokens[pos] !is Token.RightParen) {
                        throw CalcEvaluationException(CalcError.SYNTAX)
                    }
                    pos++
                    value
                }
                is Token.Function -> {
                    val arg = if (pos < tokens.size && tokens[pos] is Token.LeftParen) {
                        pos++
                        val inside = parseExpression()
                        if (pos >= tokens.size || tokens[pos] !is Token.RightParen) {
                            throw CalcEvaluationException(CalcError.SYNTAX)
                        }
                        pos++
                        inside
                    } else {
                        parseUnary()
                    }
                    applyFunction(tok.name, arg)
                }
                else -> throw CalcEvaluationException(CalcError.SYNTAX)
            }
        }

        private fun applyFunction(name: String, arg: Double): Double {
            return when (name) {
                "sin" -> {
                    usedTrig = true
                    val rad = toRadiansIfNeeded(arg)
                    snapTrigResult(sin(rad))
                }
                "cos" -> {
                    usedTrig = true
                    val rad = toRadiansIfNeeded(arg)
                    snapTrigResult(cos(rad))
                }
                "tan" -> {
                    usedTrig = true
                    val rad = toRadiansIfNeeded(arg)
                    val c = cos(rad)
                    if (abs(c) < ZERO_TOLERANCE) {
                        throw CalcEvaluationException(CalcError.UNDEFINED)
                    }
                    snapTrigResult(tan(rad))
                }
                "asin" -> {
                    usedTrig = true
                    val clamped = clampUnitInterval(arg)
                    fromRadiansIfNeeded(asin(clamped))
                }
                "acos" -> {
                    usedTrig = true
                    val clamped = clampUnitInterval(arg)
                    fromRadiansIfNeeded(acos(clamped))
                }
                "atan" -> {
                    usedTrig = true
                    fromRadiansIfNeeded(atan(arg))
                }
                "sqrt" -> {
                    if (arg < -ZERO_TOLERANCE) {
                        throw CalcEvaluationException(CalcError.DOMAIN)
                    }
                    sqrt(maxOf(0.0, arg))
                }
                "cbrt" -> cbrt(arg)
                "ln" -> {
                    if (arg <= 0.0) {
                        throw CalcEvaluationException(CalcError.DOMAIN)
                    }
                    ln(arg)
                }
                "log" -> {
                    if (arg <= 0.0) {
                        throw CalcEvaluationException(CalcError.DOMAIN)
                    }
                    log10(arg)
                }
                "exp" -> {
                    val v = exp(arg)
                    if (!v.isFinite()) throw CalcEvaluationException(CalcError.OVERFLOW)
                    v
                }
                "abs" -> abs(arg)
                else -> throw CalcEvaluationException(CalcError.SYNTAX)
            }
        }

        private fun clampUnitInterval(arg: Double): Double {
            if (arg < -1.0 - ZERO_TOLERANCE || arg > 1.0 + ZERO_TOLERANCE) {
                throw CalcEvaluationException(CalcError.DOMAIN)
            }
            return arg.coerceIn(-1.0, 1.0)
        }

        private fun toRadiansIfNeeded(angle: Double): Double =
            if (angleMode == AngleMode.DEG) angle * PI / 180.0 else angle

        private fun fromRadiansIfNeeded(radians: Double): Double =
            if (angleMode == AngleMode.DEG) radians * 180.0 / PI else radians

        private fun factorial(value: Double): Double {
            val rounded = round(value)
            if (abs(value - rounded) > ZERO_TOLERANCE || rounded < 0.0) {
                throw CalcEvaluationException(CalcError.DOMAIN)
            }
            val n = rounded.toInt()
            if (n > MAX_FACTORIAL) {
                throw CalcEvaluationException(CalcError.OVERFLOW)
            }
            var acc = 1.0
            for (k in 2..n) {
                acc *= k
            }
            return acc
        }
    }
}
