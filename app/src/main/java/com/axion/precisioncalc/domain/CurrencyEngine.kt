package com.axion.precisioncalc.domain

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

data class CurrencyInfo(
    val code: String,
    val name: String,
    val symbol: String
)

object CurrencyEngine {
    private val MC = MathContext(18, RoundingMode.HALF_UP)

    val currencies = listOf(
        CurrencyInfo("NGN", "Nigerian Naira", "₦"),
        CurrencyInfo("USD", "US Dollar", "$"),
        CurrencyInfo("GBP", "British Pound", "£"),
        CurrencyInfo("EUR", "Euro", "€"),
        CurrencyInfo("CAD", "Canadian Dollar", "C$"),
        CurrencyInfo("GHS", "Ghanaian Cedi", "₵"),
        CurrencyInfo("KES", "Kenyan Shilling", "KSh"),
        CurrencyInfo("ZAR", "South African Rand", "R"),
        CurrencyInfo("JPY", "Japanese Yen", "¥"),
        CurrencyInfo("CNY", "Chinese Yuan", "¥"),
        CurrencyInfo("AED", "UAE Dirham", "د.إ"),
        CurrencyInfo("INR", "Indian Rupee", "₹"),
        CurrencyInfo("CHF", "Swiss Franc", "CHF"),
        CurrencyInfo("AUD", "Australian Dollar", "A$"),
        CurrencyInfo("BRL", "Brazilian Real", "R$"),
        CurrencyInfo("MXN", "Mexican Peso", "MX$"),
        CurrencyInfo("SGD", "Singapore Dollar", "S$"),
        CurrencyInfo("HKD", "Hong Kong Dollar", "HK$"),
        CurrencyInfo("KRW", "South Korean Won", "₩"),
        CurrencyInfo("SAR", "Saudi Riyal", "﷼"),
        CurrencyInfo("EGP", "Egyptian Pound", "E£"),
        CurrencyInfo("MAD", "Moroccan Dirham", "MAD"),
        CurrencyInfo("XOF", "West African CFA Franc", "CFA"),
        CurrencyInfo("SEK", "Swedish Krona", "kr")
    )

    val defaultUsdRates: Map<String, Double> = mapOf(
        "USD" to 1.0,
        "NGN" to 1620.5,
        "EUR" to 0.9412,
        "GBP" to 0.7934,
        "CAD" to 1.402,
        "GHS" to 15.85,
        "KES" to 129.4,
        "ZAR" to 18.12,
        "JPY" to 154.25,
        "CNY" to 7.24,
        "AED" to 3.6725,
        "INR" to 84.42,
        "CHF" to 0.884,
        "AUD" to 1.538,
        "BRL" to 5.79,
        "MXN" to 20.34,
        "SGD" to 1.342,
        "HKD" to 7.78,
        "KRW" to 1396.5,
        "SAR" to 3.75,
        "EGP" to 49.55,
        "MAD" to 9.95,
        "XOF" to 617.3,
        "SEK" to 10.94
    )

    fun convert(
        amountStr: String,
        fromCode: String,
        toCode: String,
        ratesVsUsd: Map<String, Double>,
        customRateEnabled: Boolean,
        customRateStr: String
    ): Pair<String, String> {
        val amount = amountStr.replace(",", "").trim().toBigDecimalOrNull() ?: BigDecimal.ZERO
        if (customRateEnabled) {
            val rate = customRateStr.replace(",", "").trim().toBigDecimalOrNull() ?: BigDecimal.ZERO
            val result = amount.multiply(rate, MC)
            return formatCurrency(result) to formatRate(rate)
        }
        val fromRate = BigDecimal.valueOf(ratesVsUsd[fromCode] ?: defaultUsdRates[fromCode] ?: 1.0)
        val toRate = BigDecimal.valueOf(ratesVsUsd[toCode] ?: defaultUsdRates[toCode] ?: 1.0)
        val pairRate = toRate.divide(fromRate, MC)
        val result = amount.multiply(pairRate, MC)
        return formatCurrency(result) to formatRate(pairRate)
    }

    fun formatPairRateSummary(
        fromCode: String,
        toCode: String,
        ratesVsUsd: Map<String, Double>
    ): String {
        val fromRate = BigDecimal.valueOf(ratesVsUsd[fromCode] ?: defaultUsdRates[fromCode] ?: 1.0)
        val toRate = BigDecimal.valueOf(ratesVsUsd[toCode] ?: defaultUsdRates[toCode] ?: 1.0)
        val pairRate = toRate.divide(fromRate, MC)
        val pattern = if (pairRate >= BigDecimal.ONE) "#,##0.00" else "#,##0.00##"
        val symbols = java.text.DecimalFormatSymbols(java.util.Locale.US)
        val formatter = java.text.DecimalFormat(pattern, symbols)
        return "1 $fromCode = ${formatter.format(pairRate)} $toCode"
    }

    private fun formatCurrency(value: BigDecimal): String {
        if (value.compareTo(BigDecimal.ZERO) == 0) return "0"
        return value.setScale(4, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
    }

    private fun formatRate(value: BigDecimal): String {
        if (value.compareTo(BigDecimal.ZERO) == 0) return "0"
        return value.round(MathContext(6, RoundingMode.HALF_UP)).stripTrailingZeros().toPlainString()
    }
}
