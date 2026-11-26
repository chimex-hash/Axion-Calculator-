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
}
