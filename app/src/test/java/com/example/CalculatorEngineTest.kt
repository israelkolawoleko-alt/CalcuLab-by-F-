// Copyright (c) Fʟɪɴᴛㅤ⊘. All rights reserved.
package com.example

import com.example.domain.AngleMode
import com.example.domain.CalcError
import com.example.domain.CalculatorEngine
import com.example.domain.EvalResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculatorEngineTest {

    private fun evalOk(expr: String, mode: AngleMode = AngleMode.DEG): EvalResult.Success {
        val result = CalculatorEngine.evaluate(expr, mode)
        assertTrue("Expected success for '$expr' ($mode), got $result", result is EvalResult.Success)
        return result as EvalResult.Success
    }

    private fun evalErr(expr: String, expected: CalcError, mode: AngleMode = AngleMode.DEG) {
        val result = CalculatorEngine.evaluate(expr, mode)
        assertEquals("Unexpected result for '$expr' ($mode)", EvalResult.Failure(expected), result)
    }

    @Test
    fun basicArithmeticAndPrecedence() {
        assertEquals("14", evalOk("2+3×4").displayResult)
        assertEquals("20", evalOk("(2+3)×4").displayResult)
        assertEquals("0.3", evalOk("0.1+0.2").displayResult)
        assertEquals("1,234,567", evalOk("1234560+7").displayResult)
    }

    @Test
    fun percentBehavior() {
        assertEquals("0.5", evalOk("50%").displayResult)
        assertEquals("30", evalOk("200×15%").displayResult)
        assertEquals("110", evalOk("100+10%").displayResult)
        assertEquals("80", evalOk("100−20%").displayResult)
    }

    @Test
    fun trigonometryDegAndRad() {
        val sin30 = evalOk("sin(30)", AngleMode.DEG)
        assertEquals("0.5", sin30.displayResult)
        assertTrue(sin30.usedTrig)

        assertEquals("0", evalOk("sin(180)", AngleMode.DEG).displayResult)
        assertEquals("0", evalOk("cos(90)", AngleMode.DEG).displayResult)
        assertEquals("1", evalOk("tan(45)", AngleMode.DEG).displayResult)
        evalErr("tan(90)", CalcError.UNDEFINED, AngleMode.DEG)

        assertEquals("0", evalOk("sin(π)", AngleMode.RAD).displayResult)
        assertEquals("1", evalOk("cos(0)", AngleMode.RAD).displayResult)
        assertEquals("30", evalOk("sin⁻¹(0.5)", AngleMode.DEG).displayResult)
        assertEquals("60", evalOk("cos⁻¹(0.5)", AngleMode.DEG).displayResult)
        assertEquals("45", evalOk("tan⁻¹(1)", AngleMode.DEG).displayResult)
        evalErr("sin⁻¹(2)", CalcError.DOMAIN, AngleMode.DEG)
    }

    @Test
    fun rootsLogsAndExponents() {
        val sqrtRes = evalOk("√(81)")
        assertEquals("9", sqrtRes.displayResult)
        assertFalse(sqrtRes.usedTrig)

        assertEquals("3", evalOk("³√(27)").displayResult)
        assertEquals("1", evalOk("ln(e)").displayResult)
        assertEquals("3", evalOk("log(1000)").displayResult)
        assertEquals("512", evalOk("2^3^2").displayResult)
        assertEquals("0.125", evalOk("2^−3").displayResult)
        assertEquals("-4", evalOk("−2^2").displayResult)
        assertEquals("4", evalOk("(−2)^2").displayResult)
        assertEquals("25", evalOk("5²").displayResult)
        assertEquals("27", evalOk("3³").displayResult)
        assertEquals("1E-14", evalOk("10^−14").rawResult)

        evalErr("√(−4)", CalcError.DOMAIN)
        evalErr("ln(0)", CalcError.DOMAIN)
        evalErr("log(−5)", CalcError.DOMAIN)
    }

    @Test
    fun implicitMultiplicationAndAutoClose() {
        assertEquals("1", evalOk("2sin(30").displayResult)
        assertEquals("sin(30)", evalOk("sin(30").normalizedExpression)
        assertEquals("14", evalOk("2(3+4)").displayResult)
        assertEquals("6", evalOk("(2)(3)").displayResult)
        assertEquals("120", evalOk("5!").displayResult)
        assertEquals("1", evalOk("0!").displayResult)
        evalErr("1÷0", CalcError.DIVIDE_BY_ZERO)
        evalErr("171!", CalcError.OVERFLOW)
        evalErr("(−1)!", CalcError.DOMAIN)
    }

    @Test
    fun previewIgnoresIncompleteOrSingleNumbers() {
        assertNull(CalculatorEngine.evaluatePreview("", AngleMode.DEG))
        assertNull(CalculatorEngine.evaluatePreview("42", AngleMode.DEG))
        assertNull(CalculatorEngine.evaluatePreview("12+", AngleMode.DEG))
        assertEquals("9", CalculatorEngine.evaluatePreview("3×3", AngleMode.DEG))
    }

    @Test
    fun rejectsOversizedDeeplyNestedAndInvalidInputs() {
        val longExpr = "1+".repeat(120) + "1"
        evalErr(longExpr, CalcError.OVERFLOW)

        val deepParens = "(".repeat(40) + "1" + ")".repeat(40)
        evalErr(deepParens, CalcError.SYNTAX)

        evalErr("1+alert(1)", CalcError.SYNTAX)
        evalErr("DROP TABLE history;", CalcError.SYNTAX)

        assertTrue(CalculatorEngine.isSafeNumericToken("-1.25E+10"))
        assertTrue(CalculatorEngine.isSafeNumericToken("0.5"))
        assertFalse(CalculatorEngine.isSafeNumericToken("1; DROP TABLE"))
        assertFalse(CalculatorEngine.isSafeExpression("sin(30); rm -rf"))
        assertTrue(CalculatorEngine.isSafeExpression("sqrt(16)"))
    }
}
