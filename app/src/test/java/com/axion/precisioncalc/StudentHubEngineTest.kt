package com.axion.precisioncalc.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StudentHubEngineTest {
    @Test
    fun calculatesFivePointAndFourPointGpaAccurately() {
        val courses = listOf(
            CourseEntry("1", "MTH 101", "3", "A"),
            CourseEntry("2", "PHY 101", "3", "B"),
            CourseEntry("3", "CHM 101", "2", "E")
        )
        val fivePt = StudentHubEngine.calculateGpa(courses, GpaScale.FIVE_POINT)
        assertEquals("8", fivePt.formattedUnits)
        assertEquals("29", fivePt.formattedQualityPoints) // 15 + 12 + 2
        assertEquals("3.63", fivePt.formattedGpa)

        val fourPt = StudentHubEngine.calculateGpa(courses, GpaScale.FOUR_POINT)
        assertEquals("8", fourPt.formattedUnits)
        assertEquals("21", fourPt.formattedQualityPoints) // 12 + 9 + 0
        assertEquals("2.63", fourPt.formattedGpa)
    }

    @Test
    fun solvesQuadraticRealRepeatedAndComplexRootsWithSteps() {
        val distinct = StudentHubEngine.solveQuadratic("1", "-5", "6")
        assertTrue(distinct.isValid)
        assertTrue(distinct.discriminantLabel.contains("1"))
        assertEquals("x₁ = 3,  x₂ = 2", distinct.rootsHeadline)
        assertTrue(distinct.steps.size >= 4)

        val repeated = StudentHubEngine.solveQuadratic("1", "-4", "4")
        assertTrue(repeated.isValid)
        assertEquals("Δ = 0", repeated.discriminantLabel)
        assertEquals("x = 2", repeated.rootsHeadline)

        val complex = StudentHubEngine.solveQuadratic("1", "2", "5")
        assertTrue(complex.isValid)
        assertEquals("Δ = -16", complex.discriminantLabel)
        assertEquals("x₁ = -1 + 2i,  x₂ = -1 - 2i", complex.rootsHeadline)
    }

    @Test
    fun solvesStatisticsCountSumMeanMedianAndStdDev() {
        val stats = StudentHubEngine.solveStatistics("10, 12, 23, 23, 16, 23, 21, 16")
        assertTrue(stats.isValid)
        assertEquals(8, stats.count)
        assertEquals("144", stats.sum)
        assertEquals("18", stats.mean)
        assertEquals("18.5", stats.median)
        assertEquals("4.898979", stats.populationStdDev)
        assertTrue(stats.steps.size >= 6)

        val invalid = StudentHubEngine.solveStatistics("10, abc, 12")
        assertFalse(invalid.isValid)
    }
}
