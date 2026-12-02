package io.github.me7aben.knack.intro

/**
 * Which points of an intro the learner has opened. The practice can start once every one of [ids]
 * has been seen; [selected] is the one whose explanation is showing.
 */
data class IntroTour(
    val ids: List<String>,
    val seen: Set<String> = emptySet(),
    val selected: String? = null,
) {
    val seenCount: Int get() = ids.count { it in seen }

    val allSeen: Boolean get() = ids.all { it in seen }

    /** [id] opened: it shows and counts as seen. Unknown ids change nothing. */
    fun open(id: String): IntroTour = if (id in ids) copy(seen = seen + id, selected = id) else this

    /** Whether opening [id] would be the first time. */
    fun isNew(id: String): Boolean = id in ids && id !in seen

    /** The number shown on [id]'s marker, from 1. */
    fun numberOf(id: String): Int = ids.indexOf(id) + 1
}
