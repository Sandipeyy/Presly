package com.sandip.presly.domain.model

import com.sandip.presly.domain.model.release.Release

/**
 * Compares dotted numeric version strings, including patch components.
 * Missing components are treated as zero, so 1.2 and 1.2.0 are equivalent.
 */
class Version(numbers: List<String>) {
    private val numbers = numbers.map { it.toIntOrNull() ?: 0 }

    constructor() : this(listOf("0", "0"))

    constructor(string: String?) : this(
        string
            ?.trim()
            ?.removePrefix("v")
            ?.substringBefore("-")
            ?.substringBefore("+")
            ?.split(".")
            ?.filter { it.isNotBlank() }
            ?: listOf("0", "0")
    )

    override fun toString(): String = numbers.joinToString(".").ifEmpty { "0.0" }

    operator fun compareTo(other: Version): Int {
        val componentCount = maxOf(numbers.size, other.numbers.size)
        for (index in 0 until componentCount) {
            val current = numbers.getOrElse(index) { 0 }
            val candidate = other.numbers.getOrElse(index) { 0 }
            if (current != candidate) return current.compareTo(candidate)
        }
        return 0
    }

    fun whetherNeedUpdate(current: Version): Boolean = this > current
}

fun String?.toVersion(): Version = Version(this)

fun Release.toVersion(): Version = Version(tagName)
