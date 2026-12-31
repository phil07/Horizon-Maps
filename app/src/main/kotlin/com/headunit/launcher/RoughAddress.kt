package com.headunit.launcher

/** A saved address the maps only know about where it is, marked "Approximate" (worked out from the numbers next to it). */
internal object RoughAddress {
    private fun marks() = listOf(L.t("Approximate"), "Approximate")
    private fun hasNumber(s: String) = SearchQuery.parse(s)?.house != null
    private fun rest(p: Place) = p.sub.split(", ").filter { it.isNotBlank() && it !in marks() }.joinToString(", ")

    /** The address itself, in the place's name or, once it has a name of its own, in the line under it; null for a place that is known exactly. */
    fun of(p: Place): String? = if (p.sub.split(", ").none { it in marks() }) null
        else if (hasNumber(p.name)) listOf(p.name, rest(p)).filter { it.isNotBlank() }.joinToString(", ") else rest(p).takeIf { hasNumber(it.substringBefore(',')) }

    /** [p] at its exact place [at]: no longer marked. */
    fun exact(p: Place, at: LL): Place = p.copy(sub = rest(p), pos = at, pinPos = at)
}
