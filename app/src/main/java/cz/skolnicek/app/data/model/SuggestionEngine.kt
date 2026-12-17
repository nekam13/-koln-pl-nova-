package cz.skolnicek.app.data.model

data class Suggestions(
    val preferred: List<String> = emptyList(),
    val others: List<String> = emptyList(),
) {
    val isEmpty: Boolean get() = preferred.isEmpty() && others.isEmpty()
}

/**
 * Našeptávač staví na datech z Room: nejdřív nabídne učitele a učebny
 * používané u zvoleného předmětu, potom ostatní. Pořadí určuje četnost
 * ve výchozím rozvrhu i v uložených suplováních.
 */
object SuggestionEngine {

    fun teachers(state: AppState, subjectId: String?): Suggestions =
        build(state, subjectId, teacher = true)

    fun rooms(state: AppState, subjectId: String?): Suggestions =
        build(state, subjectId, teacher = false)

    private fun build(state: AppState, subjectId: String?, teacher: Boolean): Suggestions {
        val preferred = mutableMapOf<String, Int>()
        val all = mutableMapOf<String, Int>()

        fun add(value: String?, preferredMatch: Boolean) {
            val text = value?.trim().orEmpty()
            if (text.isBlank()) return
            all[text] = (all[text] ?: 0) + 1
            if (preferredMatch) preferred[text] = (preferred[text] ?: 0) + 1
        }

        state.schedule.forEach { lesson ->
            val value = if (teacher) lesson.teacher else lesson.room
            add(value, subjectId != null && lesson.subjectId == subjectId)
        }
        state.exceptions.forEach { exception ->
            exception.lessons.forEach { change ->
                val source = change.sourceId?.let { id -> state.schedule.firstOrNull { it.id == id } }
                val changedSubject = change.subjectId ?: source?.subjectId
                val value = if (teacher) change.teacher else change.room
                add(value, subjectId != null && changedSubject == subjectId)
            }
        }

        val preferredSorted = preferred.entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key.lowercase() })
            .map { it.key }
        val othersSorted = all.entries
            .filter { it.key !in preferred }
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key.lowercase() })
            .map { it.key }
        return Suggestions(preferredSorted, othersSorted)
    }
}
