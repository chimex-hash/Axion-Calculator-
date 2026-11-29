package com.axion.precisioncalc.domain

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.round

data class BillBreakdown(
    val originalPrice: Double,
    val discountSaved: Double,
    val taxAdded: Double,
    val finalTotal: Double,
    val perPersonShare: Double,
    val splitCount: Int,
    val formattedOriginalPrice: String,
    val formattedDiscountSaved: String,
    val formattedTaxAdded: String,
    val formattedFinalTotal: String,
    val formattedPerPersonShare: String
)

data class ExpenseItem(
    val id: String,
    val label: String,
    val amount: String
)

data class ExpenseSummary(
    val itemCount: Int,
    val grandTotal: Double,
    val formattedGrandTotal: String
)

object EverydayMoneyEngine {
    val discountPresets = listOf("10", "15", "25", "50")
    val taxPresets = listOf("0", "7.5", "10", "15")

    fun defaultStarterExpenses(): List<ExpenseItem> = listOf(
        ExpenseItem(id = "exp-1", label = "Transport", amount = "1500"),
        ExpenseItem(id = "exp-2", label = "Books", amount = "4500")
    )

    fun calculateBill(
        baseAmountStr: String,
        discountPctStr: String,
        taxPctStr: String,
        splitBetweenStr: String
    ): BillBreakdown {
        val base = parseMoneyNumber(baseAmountStr).coerceAtLeast(0.0)
        val discountPct = parseMoneyNumber(discountPctStr).coerceIn(0.0, 100.0)
        val taxPct = parseMoneyNumber(taxPctStr).coerceAtLeast(0.0)
        val splitCount = (splitBetweenStr.trim().toIntOrNull() ?: 1).coerceAtLeast(1)

        val discountSaved = base * (discountPct / 100.0)
        val discountedSubtotal = max(0.0, base - discountSaved)
        val taxAdded = discountedSubtotal * (taxPct / 100.0)
        val finalTotal = discountedSubtotal + taxAdded
        val perPersonShare = finalTotal / splitCount

        return BillBreakdown(
            originalPrice = base,
            discountSaved = discountSaved,
            taxAdded = taxAdded,
            finalTotal = finalTotal,
            perPersonShare = perPersonShare,
            splitCount = splitCount,
            formattedOriginalPrice = formatFixedCurrency(base),
            formattedDiscountSaved = formatFixedCurrency(discountSaved),
            formattedTaxAdded = formatFixedCurrency(taxAdded),
            formattedFinalTotal = formatFixedCurrency(finalTotal),
            formattedPerPersonShare = formatFixedCurrency(perPersonShare)
        )
    }

    fun summarizeExpenses(items: List<ExpenseItem>): ExpenseSummary {
        var total = 0.0
        for (item in items) {
            val v = parseMoneyNumber(item.amount)
            if (v > 0.0) total += v
        }
        return ExpenseSummary(
            itemCount = items.size,
            grandTotal = total,
            formattedGrandTotal = formatFlexibleCurrency(total)
        )
    }

    fun formatExpenseSummary(items: List<ExpenseItem>): String {
        val summary = summarizeExpenses(items)
        val lines = mutableListOf("Axion Expense Summary")
        if (items.isEmpty()) {
            lines.add("(No expense items)")
        } else {
            for (item in items) {
                val label = item.label.trim().ifEmpty { "Item" }
                val amountVal = parseMoneyNumber(item.amount).coerceAtLeast(0.0)
                lines.add("- $label: ${formatFlexibleCurrency(amountVal)}")
            }
        }
        val noun = if (summary.itemCount == 1) "item" else "items"
        lines.add("Grand Total (${summary.itemCount} $noun): ${summary.formattedGrandTotal}")
        return lines.joinToString("\n")
    }

    fun parseMoneyNumber(raw: String): Double {
        val cleaned = raw.replace(",", "").trim()
        val parsed = cleaned.toDoubleOrNull() ?: return 0.0
        return if (parsed.isFinite()) parsed else 0.0
    }

    fun formatFixedCurrency(value: Double): String {
        val clean = if (abs(value) < 0.00001) 0.0 else value
        val symbols = DecimalFormatSymbols(Locale.US)
        val df = DecimalFormat("#,##0.00", symbols)
        return df.format(clean)
    }

    fun formatFlexibleCurrency(value: Double): String {
        val clean = if (abs(value) < 0.00001) 0.0 else value
        val symbols = DecimalFormatSymbols(Locale.US)
        val rounded = round(clean)
        return if (abs(clean - rounded) < 1e-9) {
            DecimalFormat("#,##0", symbols).format(rounded)
        } else {
            DecimalFormat("#,##0.00", symbols).format(clean)
        }
    }
}
