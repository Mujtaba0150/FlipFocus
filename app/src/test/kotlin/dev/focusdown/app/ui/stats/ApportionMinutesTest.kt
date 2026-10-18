package dev.focusdown.app.ui.stats

import org.junit.Assert.assertEquals
import org.junit.Test

class ApportionMinutesTest {

    @Test
    fun `parts add up to the rounded total`() {
        // 1h 30m 50s + 44m 40s + 44m 30s + 30m 20s = 3h 30m 20s → 210 minutes.
        val parts = apportionMinutes(listOf(5450L, 2680L, 2670L, 1820L))
        assertEquals(210L, parts.sum())
        assertEquals(listOf(91L, 45L, 44L, 30L), parts)
    }

    @Test
    fun `exact minutes are left alone`() {
        assertEquals(listOf(60L, 30L), apportionMinutes(listOf(3600L, 1800L)))
        assertEquals(emptyList<Long>(), apportionMinutes(emptyList()))
    }
}
