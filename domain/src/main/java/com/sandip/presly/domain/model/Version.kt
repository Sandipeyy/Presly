package com.sandip.presly.domain.model

import java.math.BigInteger
import com.sandip.presly.domain.model.release.Release

/**
 * Compares numeric release versions and optional SemVer prerelease identifiers.
 * Build metadata is ignored and missing numeric components are treated as zero.
 * Invalid or absent values safely compare as 0.0.0.
 */
class Version private constructor(
    private val numbers: List<BigInteger>,
    private val prerelease: List<String>?,
) : Comparable<Version> {

    constructor(numbers: List<String>) : this(
        numbers.map { it.toBigIntegerOrNull() ?: BigInteger.ZERO },
        null,
    )

    private constructor(parsed: Pair<List<BigInteger>, List<String>?>) :
        this(parsed.first, parsed.second)

    constructor(value: String?) : this(parse(value))

    override fun toString(): String = buildString {
        append(numbers.joinToString("."))
        prerelease?.takeIf { it.isNotEmpty() }?.let {
            append("-")
            append(it.joinToString("."))
        }
    }.ifEmpty { "0.0.0" }

    override fun compareTo(other: Version): Int {
        val count = maxOf(numbers.size, other.numbers.size)
        for (index in 0 until count) {
            val left = numbers.getOrElse(index) { BigInteger.ZERO }
            val right = other.numbers.getOrElse(index) { BigInteger.ZERO }
            val comparison = left.compareTo(right)
            if (comparison != 0) return comparison
        }

        if (prerelease == null) return if (other.prerelease == null) 0 else 1
        if (other.prerelease == null) return -1

        val sharedCount = minOf(prerelease.size, other.prerelease.size)
        for (index in 0 until sharedCount) {
            val left = prerelease[index]
            val right = other.prerelease[index]
            if (left == right) continue

            val leftNumber = left.toBigIntegerOrNull()
            val rightNumber = right.toBigIntegerOrNull()
            val result = when {
                leftNumber != null && rightNumber != null -> leftNumber.compareTo(rightNumber)
                leftNumber != null -> -1
                rightNumber != null -> 1
                else -> left.compareTo(right)
            }
            if (result != 0) return result
        }
        return prerelease.size.compareTo(other.prerelease.size)
    }

    fun whetherNeedUpdate(current: Version): Boolean = this > current

    companion object {
        private val versionPattern = Regex(
            """^[vV]?([0-9]+(?:\.[0-9]+)*)(?:-([0-9A-Za-z-]+(?:\.[0-9A-Za-z-]+)*))?(?:\+[0-9A-Za-z-]+(?:\.[0-9A-Za-z-]+)*)?$"""
        )

        private fun parse(value: String?): Pair<List<BigInteger>, List<String>?> {
            val match = value?.trim()?.takeIf { it.isNotEmpty() }
                ?.let(versionPattern::matchEntire)
                ?: return listOf(BigInteger.ZERO, BigInteger.ZERO, BigInteger.ZERO) to null

            val components = match.groupValues[1]
                .split(".")
                .map { it.toBigIntegerOrNull() ?: BigInteger.ZERO }
            val preRelease = match.groups[2]?.value?.split(".")?.takeIf { it.isNotEmpty() }
            return components to preRelease
        }
    }
}

fun String?.toVersion(): Version = Version(this)

fun Release.toVersion(): Version = Version(tagName)
