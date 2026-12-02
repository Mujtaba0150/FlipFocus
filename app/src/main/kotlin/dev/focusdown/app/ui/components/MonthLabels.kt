package dev.focusdown.app.ui.components

/**
 * The month names to show over a strip of week columns, and the column each goes in. Used by
 * the Stats screen's consistency grid and the Grid widget.
 *
 * [starts] are the columns where a month starts, with its short name ("Sept"), [step] the
 * distance from one column to the next and [width] the whole strip's width; [measure] gives a
 * text's width, in the same units. Every month is named the same way: in three letters
 * ("Sep"), which is all it takes to tell the months apart, when each one ends [spacing] before
 * the next month starts (or inside the strip, for the last); otherwise all by their first
 * letter ("S"), each in its month's first column. A month is left out only when not even its
 * letter fits, or when it's the few days the strip starts with and its name would crowd the
 * next month's.
 */
internal fun fitMonthLabels(
    starts: List<Pair<Int, String>>,
    step: Float,
    width: Float,
    spacing: Float,
    measure: (text: String) -> Float,
): List<Pair<Int, String>> {
    fun fits(i: Int, text: String): Boolean {
        val left = starts[i].first * step
        val end = starts.getOrNull(i + 1)?.let { (next, _) -> next * step - spacing } ?: width
        return left + measure(text) <= end
    }
    val threeLetters = starts.map { (column, name) -> column to monthNameForms(name).first() }
    val tooClose = threeLetters.indices.filterNot { fits(it, threeLetters[it].second) }
    if (tooClose.isEmpty()) return threeLetters
    // Only the strip's first month, a few days at the start, is too close: it gives way to
    // the next month, as before, rather than cutting every name to a letter.
    if (tooClose == listOf(0) && starts[0].first == 0) return threeLetters.drop(1)
    return starts.mapIndexedNotNull { i, (column, name) ->
        val letter = monthNameForms(name).last()
        if (fits(i, letter)) column to letter else null
    }
}

/** The forms a month's name can take: three letters ("Sep"), or just its first ("S"). */
internal fun monthNameForms(name: String): List<String> {
    val trimmed = name.trimEnd('.')
    return listOf(trimmed.take(3), trimmed.take(1).uppercase()).distinct()
}
