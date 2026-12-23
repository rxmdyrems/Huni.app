package com.metrolist.music.utils

import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RewardsRulesTest {
    @Test
    fun `first qualifying day starts streak at one`() {
        val now = Instant.parse("2026-01-01T09:00:00Z").toEpochMilli()
        val result = RewardRules.advanceStreak(0, 0, null, now, "UTC")
        assertEquals(1, result.currentStreak)
        assertEquals(1, result.bestStreak)
        assertTrue(result.advancedToNewDay)
    }

    @Test
    fun `next local day increments streak after minimum elapsed time`() {
        val yesterday = Instant.parse("2026-01-01T09:00:00Z").toEpochMilli()
        val today = Instant.parse("2026-01-02T09:00:00Z").toEpochMilli()
        val result = RewardRules.advanceStreak(4, 6, yesterday, today, "UTC")
        assertEquals(5, result.currentStreak)
        assertEquals(6, result.bestStreak)
        assertTrue(result.advancedToNewDay)
    }

    @Test
    fun `repeated qualifying event on the same local date does not extend streak`() {
        val first = Instant.parse("2026-01-01T00:00:00Z").toEpochMilli()
        val laterSameDay = Instant.parse("2026-01-01T22:30:00Z").toEpochMilli()
        val result = RewardRules.advanceStreak(3, 5, first, laterSameDay, "UTC")
        assertEquals(3, result.currentStreak)
        assertEquals(first, result.lastQualifiedAtMillis)
        assertFalse(result.advancedToNewDay)
    }

    @Test
    fun `timezone shift alone cannot manufacture a second streak day`() {
        val first = Instant.parse("2026-01-01T23:00:00Z").toEpochMilli()
        val shifted = Instant.parse("2026-01-02T01:00:00Z").toEpochMilli()
        val result = RewardRules.advanceStreak(1, 1, first, shifted, "Pacific/Kiritimati")
        assertEquals(1, result.currentStreak)
        assertEquals(first, result.lastQualifiedAtMillis)
        assertFalse(result.advancedToNewDay)
    }

    @Test
    fun `missed local day resets current streak but preserves best`() {
        val last = Instant.parse("2026-01-01T09:00:00Z").toEpochMilli()
        val now = Instant.parse("2026-01-04T09:00:00Z").toEpochMilli()
        val result = RewardRules.advanceStreak(7, 10, last, now, "UTC")
        assertEquals(1, result.currentStreak)
        assertEquals(10, result.bestStreak)
        assertTrue(result.advancedToNewDay)
    }

    @Test
    fun `daily listening dedup key is stable within UTC day and changes next day`() {
        val first = Instant.parse("2026-01-01T01:00:00Z").toEpochMilli()
        val later = Instant.parse("2026-01-01T21:00:00Z").toEpochMilli()
        val nextDay = Instant.parse("2026-01-02T01:00:00Z").toEpochMilli()
        assertEquals(RewardRules.listenEventKey("song/id", first), RewardRules.listenEventKey("song/id", later))
        assertNotEquals(RewardRules.listenEventKey("song/id", first), RewardRules.listenEventKey("song/id", nextDay))
    }

    @Test
    fun `policy includes all requested streak milestones and a meaningful listen minimum`() {
        assertEquals(listOf(1, 3, 7, 14, 30, 60, 100, 365), RewardPolicy.streakMilestones)
        assertTrue(RewardPolicy.MIN_LISTENING_DURATION_MS >= 30_000L)
        assertEquals(8, RewardPolicy.streakPoints.size)
    }
}
