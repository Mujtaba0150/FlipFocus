package dev.focusdown.app.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class MonthLabelsTest {

    // Every letter 5 units wide.
    private val measure = { text: String -> text.length * 5f }

    @Test
    fun `every month gets three letters when they all fit`() {
        // Months 4 columns (24 units) apart: 15 for three letters plus 2 spacing fits.
        val starts = listOf(0 to "Dec", 4 to "Jan", 9 to "Sept", 13 to "Oct")
        val labels = fitMonthLabels(starts, step = 6f, width = 200f, spacing = 2f, measure = measure)
        assertEquals(listOf(0 to "Dec", 4 to "Jan", 9 to "Sep", 13 to "Oct"), labels)
    }

    @Test
    fun `a crowded first month gives way to the next instead`() {
        val starts = listOf(0 to "Nov", 2 to "Dec", 6 to "Jan")
        val labels = fitMonthLabels(starts, step = 6f, width = 200f, spacing = 2f, measure = measure)
        assertEquals(listOf(2 to "Dec", 6 to "Jan"), labels)
    }

    @Test
    fun `if one month can't have three letters, every month gets one`() {
        val starts = listOf(0 to "Dec", 4 to "Jan", 6 to "Feb")
        val labels = fitMonthLabels(starts, step = 6f, width = 200f, spacing = 0f, measure = measure)
        assertEquals(listOf(0 to "D", 4 to "J", 6 to "F"), labels)
    }

    @Test
    fun `a month is left out only when not even its letter fits`() {
        // January has one 4-unit column; a letter is 5.
        val starts = listOf(0 to "Dec", 4 to "Jan", 5 to "Feb", 9 to "Mar")
        val labels = fitMonthLabels(starts, step = 4f, width = 200f, spacing = 0f, measure = measure)
        assertEquals(listOf(0 to "D", 5 to "F", 9 to "M"), labels)
    }

    @Test
    fun `the last month must fit inside the strip`() {
        val starts = listOf(0 to "Oct", 30 to "Nov")
        val labels = fitMonthLabels(starts, step = 6f, width = 188f, spacing = 2f, measure = measure)
        assertEquals(listOf(0 to "O", 30 to "N"), labels)
    }

    @Test
    fun `name forms`() {
        assertEquals(listOf("Sep", "S"), monthNameForms("Sept"))
        assertEquals(listOf("Jan", "J"), monthNameForms("Jan"))
        assertEquals(listOf("jan", "J"), monthNameForms("janv."))
    }
}
