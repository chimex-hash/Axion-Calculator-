package com.axion.precisioncalc.domain

import java.util.Locale
import kotlin.math.abs
import kotlin.math.sqrt

enum class GpaScale(val maxPoints: Double, val label: String) {
    FIVE_POINT(5.0, "5.0 Scale"),
    FOUR_POINT(4.0, "4.0 Scale")
}

data class CourseEntry(
    val id: String,
    val code: String,
    val units: String,
    val grade: String
)

data class GpaSummary(
    val totalUnits: Double,
    val totalQualityPoints: Double,
    val gpa: Double,
    val formattedGpa: String,
    val formattedUnits: String,
    val formattedQualityPoints: String
)

data class QuadraticSolution(
    val isValid: Boolean,
    val errorMessage: String? = null,
    val discriminantLabel: String = "",
    val natureLabel: String = "",
    val rootsHeadline: String = "",
    val steps: List<String> = emptyList()
)

data class StatisticsSolution(
    val isValid: Boolean,
    val errorMessage: String? = null,
    val count: Int = 0,
    val sum: String = "0",
    val mean: String = "0",
    val median: String = "0",
    val populationStdDev: String = "0",
    val sampleStdDev: String = "0",
    val steps: List<String> = emptyList()
)

object StudentHubEngine {
    fun gradesForScale(scale: GpaScale): List<String> = when (scale) {
        GpaScale.FIVE_POINT -> listOf("A", "B", "C", "D", "E", "F")
        GpaScale.FOUR_POINT -> listOf("A", "B", "C", "D", "F")
    }

    fun gradePoints(grade: String, scale: GpaScale): Double {
        val g = grade.trim().uppercase(Locale.US)
        return when (scale) {
            GpaScale.FIVE_POINT -> when (g) {
                "A" -> 5.0
                "B" -> 4.0
                "C" -> 3.0
                "D" -> 2.0
                "E" -> 1.0
                else -> 0.0
            }
            GpaScale.FOUR_POINT -> when (g) {
                "A" -> 4.0
                "B" -> 3.0
                "C" -> 2.0
                "D" -> 1.0
                else -> 0.0
            }
        }
    }

    fun normalizeGradeForScale(grade: String, scale: GpaScale): String {
        val g = grade.trim().uppercase(Locale.US)
        return if (scale == GpaScale.FOUR_POINT && g == "E") "F"
        else if (g in gradesForScale(scale)) g
        else "A"
    }

    fun defaultStarterCourses(): List<CourseEntry> = listOf(
        CourseEntry(id = "course-1", code = "MTH 101", units = "3", grade = "A"),
        CourseEntry(id = "course-2", code = "PHY 101", units = "3", grade = "B"),
        CourseEntry(id = "course-3", code = "CSC 101", units = "2", grade = "A")
    )

    fun calculateGpa(courses: List<CourseEntry>, scale: GpaScale): GpaSummary {
        var totalUnits = 0.0
        var totalPoints = 0.0

        for (course in courses) {
            val units = course.units.trim().toDoubleOrNull() ?: 0.0
            if (units > 0.0) {
                val gp = gradePoints(course.grade, scale)
                totalUnits += units
                totalPoints += units * gp
            }
        }

        val gpa = if (totalUnits > 0.0) totalPoints / totalUnits else 0.0
        return GpaSummary(
            totalUnits = totalUnits,
            totalQualityPoints = totalPoints,
            gpa = gpa,
            formattedGpa = String.format(Locale.US, "%.2f", gpa),
            formattedUnits = formatCompact(totalUnits),
            formattedQualityPoints = formatCompact(totalPoints)
        )
    }

    fun solveQuadratic(aStr: String, bStr: String, cStr: String): QuadraticSolution {
        val a = aStr.trim().toDoubleOrNull()
        val b = bStr.trim().toDoubleOrNull()
        val c = cStr.trim().toDoubleOrNull()

        if (a == null || b == null || c == null || !a.isFinite() || !b.isFinite() || !c.isFinite()) {
            return QuadraticSolution(
                isValid = false,
                errorMessage = "Enter valid numeric coefficients for a, b, and c."
            )
        }

        val eps = 1e-12
        if (abs(a) < eps) {
            if (abs(b) < eps) {
                return if (abs(c) < eps) {
                    QuadraticSolution(
                        isValid = true,
                        discriminantLabel = "Linear degenerate (a = 0, b = 0)",
                        natureLabel = "Identity (0 = 0)",
                        rootsHeadline = "Infinite solutions",
                        steps = listOf(
                            "1. Since a = 0 and b = 0, the equation simplifies to c = 0.",
                            "2. With c = 0, every real value of x satisfies 0 = 0."
                        )
                    )
                } else {
                    QuadraticSolution(
                        isValid = true,
                        discriminantLabel = "Linear degenerate (a = 0, b = 0)",
                        natureLabel = "Contradiction (${formatCompact(c)} = 0)",
                        rootsHeadline = "No solution",
                        steps = listOf(
                            "1. Since a = 0 and b = 0, the equation reduces to ${formatCompact(c)} = 0.",
                            "2. Because ${formatCompact(c)} ≠ 0, there are no solutions."
                        )
                    )
                }
            }
            val root = cleanZero(-c / b)
            return QuadraticSolution(
                isValid = true,
                discriminantLabel = "Linear mode (a = 0)",
                natureLabel = "Single linear root",
                rootsHeadline = "x = ${formatCompact(root)}",
                steps = listOf(
                    "1. Since a = 0, solve the linear equation ${formatCompact(b)}x + (${formatCompact(c)}) = 0.",
                    "2. Isolate x: x = -(${formatCompact(c)}) / ${formatCompact(b)}.",
                    "3. Solution: x = ${formatCompact(root)}."
                )
            )
        }

        val bSq = b * b
        val fourAc = 4.0 * a * c
        val delta = cleanZero(bSq - fourAc)
        val twoA = 2.0 * a

        val eqLine = "1. Standard form: ${formatCompact(a)}x² + (${formatCompact(b)})x + (${formatCompact(c)}) = 0."
        val discStep = "2. Discriminant Δ = b² - 4ac = (${formatCompact(b)})² - 4(${formatCompact(a)})(${formatCompact(c)}) = ${formatCompact(bSq)} - (${formatCompact(fourAc)}) = ${formatCompact(delta)}."

        return when {
            delta > eps -> {
                val sqrtDelta = sqrt(delta)
                val x1 = cleanZero((-b + sqrtDelta) / twoA)
                val x2 = cleanZero((-b - sqrtDelta) / twoA)
                QuadraticSolution(
                    isValid = true,
                    discriminantLabel = "Δ = ${formatCompact(delta)}",
                    natureLabel = "Two distinct real roots (Δ > 0)",
                    rootsHeadline = "x₁ = ${formatCompact(x1)},  x₂ = ${formatCompact(x2)}",
                    steps = listOf(
                        eqLine,
                        discStep,
                        "3. Since Δ > 0, apply x = (-b ± √Δ) / (2a) with √Δ = ${formatCompact(sqrtDelta)} and 2a = ${formatCompact(twoA)}.",
                        "4. x₁ = (${formatCompact(-b)} + ${formatCompact(sqrtDelta)}) / ${formatCompact(twoA)} = ${formatCompact(x1)}.",
                        "5. x₂ = (${formatCompact(-b)} - ${formatCompact(sqrtDelta)}) / ${formatCompact(twoA)} = ${formatCompact(x2)}."
                    )
                )
            }
            abs(delta) <= eps -> {
                val x = cleanZero(-b / twoA)
                QuadraticSolution(
                    isValid = true,
                    discriminantLabel = "Δ = 0",
                    natureLabel = "One repeated real root (Δ = 0)",
                    rootsHeadline = "x = ${formatCompact(x)}",
                    steps = listOf(
                        eqLine,
                        discStep,
                        "3. Since Δ = 0, both roots coincide at x = -b / (2a).",
                        "4. x = ${formatCompact(-b)} / ${formatCompact(twoA)} = ${formatCompact(x)}."
                    )
                )
            }
            else -> {
                val realPart = cleanZero(-b / twoA)
                val imagPart = cleanZero(sqrt(abs(delta)) / abs(twoA))
                val realStr = formatCompact(realPart)
                val imagStr = formatCompact(imagPart)
                val headline = if (abs(realPart) < eps) {
                    "x₁ = ${imagStr}i,  x₂ = -${imagStr}i"
                } else {
                    "x₁ = $realStr + ${imagStr}i,  x₂ = $realStr - ${imagStr}i"
                }
                QuadraticSolution(
                    isValid = true,
                    discriminantLabel = "Δ = ${formatCompact(delta)}",
                    natureLabel = "Two complex conjugate roots (Δ < 0)",
                    rootsHeadline = headline,
                    steps = listOf(
                        eqLine,
                        discStep,
                        "3. Since Δ < 0, √Δ = √(${formatCompact(abs(delta))})i = ${formatCompact(sqrt(abs(delta)))}i.",
                        "4. Real part: -b / (2a) = ${formatCompact(-b)} / ${formatCompact(twoA)} = $realStr.",
                        "5. Imaginary part: √|Δ| / |2a| = ${formatCompact(sqrt(abs(delta)))} / ${formatCompact(abs(twoA))} = $imagStr.",
                        "6. Complex roots: $headline."
                    )
                )
            }
        }
    }

    fun solveStatistics(rawInput: String): StatisticsSolution {
        val parts = rawInput.split(',', ';', '\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        if (parts.isEmpty()) {
            return StatisticsSolution(
                isValid = false,
                errorMessage = "Enter comma-separated numbers (e.g., 12, 15, 18, 22)."
            )
        }

        val values = mutableListOf<Double>()
        for (p in parts) {
            val num = p.toDoubleOrNull()
            if (num == null || !num.isFinite()) {
                return StatisticsSolution(
                    isValid = false,
                    errorMessage = "Invalid number near \"$p\". Use comma-separated values."
                )
            }
            values.add(num)
        }

        val n = values.size
        val sum = values.sum()
        val mean = sum / n
        val sorted = values.sorted()
        val median = if (n % 2 == 1) {
            sorted[n / 2]
        } else {
            (sorted[n / 2 - 1] + sorted[n / 2]) / 2.0
        }

        var sumSqDiff = 0.0
        for (v in values) {
            val diff = v - mean
            sumSqDiff += diff * diff
        }
        val popVar = sumSqDiff / n
        val popSd = sqrt(popVar)
        val sampleSd = if (n > 1) sqrt(sumSqDiff / (n - 1)) else 0.0

        val sortedPreview = sorted.joinToString(", ") { formatCompact(it) }
        val medianStep = if (n % 2 == 1) {
            "4. Median (middle of sorted [$sortedPreview]): ${formatCompact(median)}."
        } else {
            val left = sorted[n / 2 - 1]
            val right = sorted[n / 2]
            "4. Median (avg of middle pair ${formatCompact(left)} & ${formatCompact(right)} in [$sortedPreview]): ${formatCompact(median)}."
        }

        val steps = mutableListOf(
            "1. Count: n = $n values.",
            "2. Sum: Σx = ${formatCompact(sum)}.",
            "3. Mean: x̄ = ${formatCompact(sum)} / $n = ${formatCompact(mean)}.",
            medianStep,
            "5. Sum of squared deviations: Σ(xᵢ - x̄)² = ${formatCompact(sumSqDiff)}.",
            "6. Population Std Dev (σ): √(${formatCompact(sumSqDiff)} / $n) = √${formatCompact(popVar)} = ${formatCompact(popSd)}."
        )
        if (n > 1) {
            steps.add("7. Sample Std Dev (s): √(${formatCompact(sumSqDiff)} / ${n - 1}) = ${formatCompact(sampleSd)}.")
        }

        return StatisticsSolution(
            isValid = true,
            count = n,
            sum = formatCompact(sum),
            mean = formatCompact(mean),
            median = formatCompact(median),
            populationStdDev = formatCompact(popSd),
            sampleStdDev = formatCompact(sampleSd),
            steps = steps
        )
    }

    private fun cleanZero(v: Double): Double = if (abs(v) < 1e-12) 0.0 else v

    fun formatCompact(value: Double): String {
        val cleaned = cleanZero(value)
        if (cleaned == cleaned.toLong().toDouble() && abs(cleaned) < 1e14) {
            return cleaned.toLong().toString()
        }
        return String.format(Locale.US, "%.6f", cleaned)
            .trimEnd('0')
            .trimEnd('.')
    }
}
