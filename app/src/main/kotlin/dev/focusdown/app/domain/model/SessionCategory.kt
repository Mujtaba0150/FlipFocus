package dev.focusdown.app.domain.model

/**
 * What a session counted as. Users can rename/add these and can also re-categorize a
 * past session after the fact (that edit happens at the persistence layer — this is
 * just the value object passed around in memory).
 */
data class SessionCategory(
    val id: String,
    val label: String,
)

/** Built-in starting categories; entirely editable/extendable once persistence exists. */
object DefaultCategories {
    val WORK = SessionCategory(id = "work", label = "Work")
    val STUDY = SessionCategory(id = "study", label = "Study")
    val FOCUS = SessionCategory(id = "focus", label = "Focus")
    val OTHER = SessionCategory(id = "other", label = "Other")

    val all: List<SessionCategory> = listOf(WORK, STUDY, FOCUS, OTHER)
}
