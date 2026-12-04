package com.zenn889.putar.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SessionQueueTest {
    private val a = Track(1, "a", "A", "", 60_000, null)
    private val b = Track(2, "b", "B", "", 60_000, null)
    private val c = Track(3, "c", "C", "", 60_000, null)

    @Test
    fun keepsPositionOnSameTrackWhenEarlierTrackIsUnavailable() {
        val restored = restoreSessionQueue(listOf("a", "b", "c"), 1, 15_000, mapOf("b" to b, "c" to c))

        assertEquals(RestoredSessionQueue(listOf(b, c), 0, 15_000), restored)
    }

    @Test
    fun usesNextTrackFromBeginningWhenSavedTrackIsUnavailable() {
        val restored = restoreSessionQueue(listOf("a", "b", "c"), 1, 15_000, mapOf("a" to a, "c" to c))

        assertEquals(RestoredSessionQueue(listOf(a, c), 1, 0), restored)
    }

    @Test
    fun usesLastRemainingTrackFromBeginningWhenNoneFollowSavedTrack() {
        val restored = restoreSessionQueue(listOf("a", "b", "c"), 2, 15_000, mapOf("a" to a, "b" to b))

        assertEquals(RestoredSessionQueue(listOf(a, b), 1, 0), restored)
    }

    @Test
    fun resumesTheSavedOccurrenceOfARepeatedTrack() {
        val restored = restoreSessionQueue(listOf("a", "b", "b"), 2, 15_000, mapOf("b" to b))

        assertEquals(RestoredSessionQueue(listOf(b, b), 1, 15_000), restored)
    }

    @Test
    fun returnsNoQueueWhenAllTracksAreUnavailable() {
        assertNull(restoreSessionQueue(listOf("a", "b"), 1, 15_000, emptyMap()))
    }
}
