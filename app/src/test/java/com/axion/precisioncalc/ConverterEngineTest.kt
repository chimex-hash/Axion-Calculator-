package com.axion.precisioncalc.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ConverterEngineTest {
    @Test
    fun convertsAllUnitsSimultaneouslyWithCommaFormatting() {
        val rows = UnitConverterEngine.convertAll("1", UnitCategoryId.STORAGE, "gb")
        val byId = rows.associateBy { it.unit.id }
        assertEquals("1,000", byId["mb"]?.formattedValue)
        assertEquals("1,000,000", byId["kb"]?.formattedValue)
        assertEquals("1,000,000,000", byId["b"]?.formattedValue)
        assertEquals("8,000,000,000", byId["bit"]?.formattedValue)
        assertTrue(byId["mib"]?.formattedValue?.startsWith("953.67") == true)
        assertTrue(byId["gb"]?.isBaseUnit == true)
    }

    @Test
    fun convertsOfflineCurrenciesWithRequiredCodesPresent() {
        val codes = CurrencyEngine.currencies.map { it.code }.toSet()
        val required = listOf("NGN", "USD", "GBP", "EUR", "CAD", "GHS", "KES", "ZAR", "JPY", "CNY")
        for (c in required) {
            assertTrue("Missing currency $c", c in codes)
        }
        val (res, _) = CurrencyEngine.convert(
            amountStr = "100",
            fromCode = "USD",
            toCode = "NGN",
            ratesVsUsd = CurrencyEngine.defaultUsdRates,
            customRateEnabled = false,
            customRateStr = ""
        )
        assertEquals("162050", res)
    }
}
