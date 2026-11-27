package com.axion.precisioncalc

import com.axion.precisioncalc.domain.AngleMode
import com.axion.precisioncalc.domain.EvalResult
import com.axion.precisioncalc.domain.ScientificEngine
import com.axion.precisioncalc.domain.UnitCategoryId
import com.axion.precisioncalc.domain.UnitConverterEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScientificEngineTest {
    @Test
    fun bigDecimalAdditionHasNoFloatingPointError() {
        val res = ScientificEngine.evaluate("0.1+0.2", AngleMode.DEG)
        assertTrue(res is EvalResult.Success)
        assertEquals("0.3", (res as EvalResult.Success).formatted)
    }

    @Test
    fun implicitMultiplicationAndAutoCloseWork() {
        val res = ScientificEngine.evaluate("3sin(30", AngleMode.DEG)
        assertTrue(res is EvalResult.Success)
        assertEquals("1.5", (res as EvalResult.Success).formatted)
    }

    @Test
    fun unitConverterStorageIsExact() {
        assertEquals("1", UnitConverterEngine.convert("1024", UnitCategoryId.STORAGE, "mib", "gib"))
        assertEquals("212", UnitConverterEngine.convert("100", UnitCategoryId.TEMPERATURE, "c", "f"))
    }

    @Test
    fun thousandSeparatorFormattingPreservesDecimalsAndExponents() {
        assertEquals("1,250,000.75", ScientificEngine.formatNumberForDisplay("1250000.75"))
        assertEquals("1,250,000.123456", ScientificEngine.formatNumberForDisplay("1250000.123456"))
        assertEquals("1.25E12", ScientificEngine.formatNumberForDisplay("1.25E12"))
        assertEquals("12,500e-1000", ScientificEngine.formatNumberForDisplay("12500e-1000"))
        assertEquals("12,500.", ScientificEngine.formatNumberForDisplay("12500."))
        assertEquals("15,000 + 2,500", ScientificEngine.formatExpressionForDisplay("15000+2500"))
        assertEquals("-1,250,000 + 3sin(15,000)", ScientificEngine.formatExpressionForDisplay("-1250000+3sin(15000)"))
    }

    @Test
    fun cursorMappingAndEditingRespectCommasAndAtomicTokens() {
        val mapped = ScientificEngine.formatExpressionWithMapping("15000+2500")
        assertEquals("15,000 + 2,500", mapped.formatted)
        assertEquals(2, mapped.rawToDisplay[2]) // right after "15", before ","
        assertEquals(9, mapped.rawToDisplay[6]) // right after "+ ", before "2"
        assertEquals(2, mapped.displayToRaw[2])
        assertEquals(6, mapped.displayToRaw[8])

        val inserted = ScientificEngine.insertAtCursor("15000+2500", 2, "9", false, false)
        assertEquals("159000+2500", inserted.first)
        assertEquals(3, inserted.second)

        val deleted = ScientificEngine.backspaceAtCursor("15000+2500", 2)
        assertEquals("1000+2500", deleted.first)
        assertEquals(1, deleted.second)

        assertEquals(1, ScientificEngine.moveCursorLeft("2sin(30)", 5))
        assertEquals(5, ScientificEngine.moveCursorRight("2sin(30)", 1))
        val fnDeleted = ScientificEngine.backspaceAtCursor("2sin(30)", 5)
        assertEquals("230)", fnDeleted.first)
        assertEquals(1, fnDeleted.second)
    }

    @Test
    fun consecutiveOperatorReplacesPreviousOperator() {
        var pair = ScientificEngine.insertAtCursor("5×", 2, "×", false, true)
        assertEquals("5×", pair.first)
        assertEquals(2, pair.second)

        pair = ScientificEngine.insertAtCursor("5×", 2, "+", false, true)
        assertEquals("5+", pair.first)
        assertEquals(2, pair.second)

        pair = ScientificEngine.insertAtCursor("5+", 2, "÷", false, true)
        assertEquals("5÷", pair.first)
        assertEquals(2, pair.second)

        pair = ScientificEngine.insertAtCursor("5÷", 2, "-", false, true)
        assertEquals("5-", pair.first)
        assertEquals(2, pair.second)

        // Mid-expression right before existing '+' replaces it rather than stacking
        pair = ScientificEngine.insertAtCursor("5+3", 1, "×", false, true)
        assertEquals("5×3", pair.first)
        assertEquals(2, pair.second)

        // Unary '-' allowed at start or after '(', while leading '×' is ignored
        assertEquals("" to 0, ScientificEngine.insertAtCursor("", 0, "×", false, true))
        assertEquals("-" to 1, ScientificEngine.insertAtCursor("", 0, "-", false, true))
        assertEquals("-" to 1, ScientificEngine.insertAtCursor("-", 1, "×", false, true))
        assertEquals("sin(-" to 5, ScientificEngine.insertAtCursor("sin(", 4, "-", false, true))
    }
}
