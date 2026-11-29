package com.axion.precisioncalc.domain

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

enum class UnitCategoryId(val label: String) {
    LENGTH("Length"),
    MASS("Weight/Mass"),
    TEMPERATURE("Temperature"),
    STORAGE("Data Storage"),
    AREA("Area"),
    SPEED("Speed"),
    VOLUME("Volume"),
    TIME("Time"),
    ENERGY("Energy & Power")
}

data class UnitDef(
    val id: String,
    val name: String,
    val symbol: String,
    val toBaseFactor: BigDecimal
)

data class ConvertedUnitRow(
    val unit: UnitDef,
    val rawValue: String,
    val formattedValue: String,
    val isBaseUnit: Boolean
)

object UnitConverterEngine {
    private val MC = MathContext(24, RoundingMode.HALF_UP)
    private val DISPLAY_MC = MathContext(12, RoundingMode.HALF_UP)

    val unitsByCategory: Map<UnitCategoryId, List<UnitDef>> = mapOf(
        UnitCategoryId.LENGTH to listOf(
            UnitDef("mm", "Millimeter", "mm", BigDecimal("0.001")),
            UnitDef("cm", "Centimeter", "cm", BigDecimal("0.01")),
            UnitDef("m", "Meter", "m", BigDecimal.ONE),
            UnitDef("km", "Kilometer", "km", BigDecimal("1000")),
            UnitDef("in", "Inch", "in", BigDecimal("0.0254")),
            UnitDef("ft", "Foot", "ft", BigDecimal("0.3048")),
            UnitDef("yd", "Yard", "yd", BigDecimal("0.9144")),
            UnitDef("mi", "Mile", "mi", BigDecimal("1609.344")),
            UnitDef("nmi", "Nautical Mile", "nmi", BigDecimal("1852"))
        ),
        UnitCategoryId.MASS to listOf(
            UnitDef("mg", "Milligram", "mg", BigDecimal("0.000001")),
            UnitDef("g", "Gram", "g", BigDecimal("0.001")),
            UnitDef("kg", "Kilogram", "kg", BigDecimal.ONE),
            UnitDef("t", "Metric Tonne", "t", BigDecimal("1000")),
            UnitDef("oz", "Ounce", "oz", BigDecimal("0.028349523125")),
            UnitDef("lb", "Pound", "lb", BigDecimal("0.45359237")),
            UnitDef("st", "Stone", "st", BigDecimal("6.35029318"))
        ),
        UnitCategoryId.TEMPERATURE to listOf(
            UnitDef("c", "Celsius", "°C", BigDecimal.ONE),
            UnitDef("f", "Fahrenheit", "°F", BigDecimal.ONE),
            UnitDef("k", "Kelvin", "K", BigDecimal.ONE)
        ),
        UnitCategoryId.AREA to listOf(
            UnitDef("mm2", "Square Millimeter", "mm²", BigDecimal("0.000001")),
            UnitDef("cm2", "Square Centimeter", "cm²", BigDecimal("0.0001")),
            UnitDef("m2", "Square Meter", "m²", BigDecimal.ONE),
            UnitDef("ha", "Hectare", "ha", BigDecimal("10000")),
            UnitDef("km2", "Square Kilometer", "km²", BigDecimal("1000000")),
            UnitDef("ft2", "Square Foot", "ft²", BigDecimal("0.09290304")),
            UnitDef("ac", "Acre", "ac", BigDecimal("4046.8564224")),
            UnitDef("mi2", "Square Mile", "mi²", BigDecimal("2589988.110336"))
        ),
        UnitCategoryId.VOLUME to listOf(
            UnitDef("ml", "Milliliter", "mL", BigDecimal("0.001")),
            UnitDef("l", "Liter", "L", BigDecimal.ONE),
            UnitDef("m3", "Cubic Meter", "m³", BigDecimal("1000")),
            UnitDef("tsp", "US Teaspoon", "tsp", BigDecimal("0.00492892159375")),
            UnitDef("tbsp", "US Tablespoon", "tbsp", BigDecimal("0.01478676478125")),
            UnitDef("floz", "US Fluid Ounce", "fl oz", BigDecimal("0.0295735295625")),
            UnitDef("cup", "US Cup", "cup", BigDecimal("0.2365882365")),
            UnitDef("gal", "US Gallon", "gal", BigDecimal("3.785411784"))
        ),
        UnitCategoryId.SPEED to listOf(
            UnitDef("ms", "Meters per Second", "m/s", BigDecimal.ONE),
            UnitDef("kmh", "Kilometers per Hour", "km/h", BigDecimal("0.27777777777777778")),
            UnitDef("mph", "Miles per Hour", "mph", BigDecimal("0.44704")),
            UnitDef("kn", "Knot", "kn", BigDecimal("0.51444444444444444")),
            UnitDef("mach", "Mach", "Ma", BigDecimal("340.29"))
        ),
        UnitCategoryId.TIME to listOf(
            UnitDef("ms", "Millisecond", "ms", BigDecimal("0.001")),
            UnitDef("s", "Second", "s", BigDecimal.ONE),
            UnitDef("min", "Minute", "min", BigDecimal("60")),
            UnitDef("hr", "Hour", "h", BigDecimal("3600")),
            UnitDef("day", "Day", "d", BigDecimal("86400")),
            UnitDef("wk", "Week", "wk", BigDecimal("604800")),
            UnitDef("yr", "Year (365d)", "yr", BigDecimal("31536000"))
        ),
        UnitCategoryId.STORAGE to listOf(
            UnitDef("bit", "Bit", "bit", BigDecimal("0.125")),
            UnitDef("b", "Byte", "B", BigDecimal.ONE),
            UnitDef("kb", "Kilobyte (SI)", "KB", BigDecimal("1000")),
            UnitDef("mb", "Megabyte (SI)", "MB", BigDecimal("1000000")),
            UnitDef("gb", "Gigabyte (SI)", "GB", BigDecimal("1000000000")),
            UnitDef("tb", "Terabyte (SI)", "TB", BigDecimal("1000000000000")),
            UnitDef("kib", "Kibibyte (Binary)", "KiB", BigDecimal("1024")),
            UnitDef("mib", "Mebibyte (Binary)", "MiB", BigDecimal("1048576")),
            UnitDef("gib", "Gibibyte (Binary)", "GiB", BigDecimal("1073741824")),
            UnitDef("tib", "Tebibyte (Binary)", "TiB", BigDecimal("1099511627776"))
        ),
        UnitCategoryId.ENERGY to listOf(
            UnitDef("j", "Joule", "J", BigDecimal.ONE),
            UnitDef("kj", "Kilojoule", "kJ", BigDecimal("1000")),
            UnitDef("cal", "Calorie", "cal", BigDecimal("4.184")),
            UnitDef("kcal", "Kilocalorie", "kcal", BigDecimal("4184")),
            UnitDef("wh", "Watt-hour", "Wh", BigDecimal("3600")),
            UnitDef("kwh", "Kilowatt-hour", "kWh", BigDecimal("3600000")),
            UnitDef("btu", "BTU (IT)", "BTU", BigDecimal("1055.05585262")),
            UnitDef("ev", "Electronvolt", "eV", BigDecimal("1.602176634e-19"))
        )
    )

    fun convert(valueStr: String, category: UnitCategoryId, fromId: String, toId: String): String {
        val cleaned = valueStr.replace(",", "").trim()
        if (cleaned.isEmpty() || cleaned == "-" || cleaned == ".") return "0"
        val input = cleaned.toBigDecimalOrNull() ?: return "0"
        if (fromId == toId) return format(input)

        if (category == UnitCategoryId.TEMPERATURE) {
            val celsius = when (fromId) {
                "c" -> input
                "f" -> input.subtract(BigDecimal(32), MC).multiply(BigDecimal(5), MC).divide(BigDecimal(9), MC)
                else -> input.subtract(BigDecimal("273.15"), MC)
            }
            val output = when (toId) {
                "c" -> celsius
                "f" -> celsius.multiply(BigDecimal(9), MC).divide(BigDecimal(5), MC).add(BigDecimal(32), MC)
                else -> celsius.add(BigDecimal("273.15"), MC)
            }
            return format(output)
        }

        val list = unitsByCategory[category] ?: return "0"
        val fromUnit = list.find { it.id == fromId } ?: return "0"
        val toUnit = list.find { it.id == toId } ?: return "0"
        val base = input.multiply(fromUnit.toBaseFactor, MC)
        val out = base.divide(toUnit.toBaseFactor, MC)
        return format(out)
    }

    fun convertAll(
        valueStr: String,
        category: UnitCategoryId,
        baseUnitId: String
    ): List<ConvertedUnitRow> {
        val list = unitsByCategory[category].orEmpty()
        return list.map { target ->
            val raw = convert(valueStr, category, baseUnitId, target.id)
            ConvertedUnitRow(
                unit = target,
                rawValue = raw,
                formattedValue = ScientificEngine.formatNumberForDisplay(raw),
                isBaseUnit = target.id == baseUnitId
            )
        }
    }

    private fun format(value: BigDecimal): String {
        if (value.compareTo(BigDecimal.ZERO) == 0) return "0"
        val rounded = value.round(DISPLAY_MC).stripTrailingZeros()
        val absVal = rounded.abs()
        return if (absVal >= BigDecimal("1e12") || absVal < BigDecimal("1e-8")) {
            rounded.toString()
        } else {
            rounded.toPlainString()
        }
    }
}
