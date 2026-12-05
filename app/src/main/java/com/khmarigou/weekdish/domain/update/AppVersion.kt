package com.khmarigou.weekdish.domain.update

/**
 * Version number compared part by part as numbers, so that 1.10 comes after 1.9. Reads the version name of the
 * app ("1.2.1", "1.2.1-debug") as well as a release tag ("v1.2.1"); missing parts count as 0 (1.2 == 1.2.0).
 */
class AppVersion private constructor(private val parts: List<Int>) : Comparable<AppVersion> {

    override fun compareTo(other: AppVersion): Int {
        for (index in 0 until maxOf(parts.size, other.parts.size)) {
            val difference = parts.getOrElse(index) { 0 } - other.parts.getOrElse(index) { 0 }
            if (difference != 0) return difference
        }
        return 0
    }

    override fun equals(other: Any?): Boolean = other is AppVersion && compareTo(other) == 0

    override fun hashCode(): Int = parts.dropLastWhile { it == 0 }.hashCode()

    override fun toString(): String = parts.joinToString(".")

    companion object {
        /** Null when [text] is not a version number. */
        fun parse(text: String): AppVersion? {
            val core = text.trim().removePrefix("v").removePrefix("V").substringBefore('-').substringBefore('+')
            if (core.isEmpty()) return null
            val parts = core.split('.').map { part -> part.toIntOrNull()?.takeIf { it >= 0 } ?: return null }
            return AppVersion(parts)
        }
    }
}
