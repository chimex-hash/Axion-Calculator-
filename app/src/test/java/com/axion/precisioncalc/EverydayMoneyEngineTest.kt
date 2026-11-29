package com.axion.precisioncalc.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EverydayMoneyEngineTest {
    @Test
    fun calculatesBillDiscountTaxAndSplitWithCommaFormatting() {
        val breakdown = EverydayMoneyEngine.calculateBill(
            baseAmountStr = "10,000",
            discountPctStr = "15",
            taxPctStr = "7.5",
            splitBetweenStr = "4"
        )
        assertEquals("10,000.00", breakdown.formattedOriginalPrice)
        assertEquals("1,500.00", breakdown.formattedDiscountSaved)
        assertEquals("637.50", breakdown.formattedTaxAdded)
        assertEquals("9,137.50", breakdown.formattedFinalTotal)
        assertEquals("2,284.38", breakdown.formattedPerPersonShare)
        assertEquals(4, breakdown.splitCount)
    }

    @Test
    fun summarizesAndFormatsExpenseScratchpadForClipboard() {
        val items = listOf(
            ExpenseItem("1", "Transport", "1500"),
            ExpenseItem("2", "Books", "4500"),
            ExpenseItem("3", "Coffee", "250.50")
        )
        val summary = EverydayMoneyEngine.summarizeExpenses(items)
        assertEquals(3, summary.itemCount)
        assertEquals("6,250.50", summary.formattedGrandTotal)

        val text = EverydayMoneyEngine.formatExpenseSummary(items)
        assertTrue(text.contains("- Transport: 1,500"))
        assertTrue(text.contains("- Books: 4,500"))
        assertTrue(text.contains("- Coffee: 250.50"))
        assertTrue(text.contains("Grand Total (3 items): 6,250.50"))
    }
}
