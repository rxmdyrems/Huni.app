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
    fun `roadmap starts at first listen then the next streak milestone`() {
        val empty = RewardsSnapshot()
        assertEquals(0, roadmapInitialIndex(empty))
        assertEquals(RoadmapMilestoneState.CURRENT, roadmapMilestoneState(empty, HuniTrophies.all.first()))
        assertEquals(RoadmapMilestoneState.LOCKED, roadmapMilestoneState(empty, HuniTrophies.all[1]))

        val inProgress = empty.copy(unlockedTrophies = setOf("first_listen")) .copy(currentStreak = 5)
        assertEquals(2, roadmapInitialIndex(inProgress))
        assertEquals(RoadmapMilestoneState.UNLOCKED, roadmapMilestoneState(inProgress, HuniTrophies.all[0]))
        assertEquals(RoadmapMilestoneState.CURRENT, roadmapMilestoneState(inProgress, HuniTrophies.all[2]))
        assertEquals(RoadmapMilestoneState.LOCKED, roadmapMilestoneState(inProgress, HuniTrophies.all[3]))
    }

    @Test
    fun `roadmap complete state has no current milestone`() {
        val complete = RewardsSnapshot(
            unlockedTrophies = HuniTrophies.all.map { it.id }.toSet(),
            currentStreak = 365,
        )
        assertEquals(null, roadmapInitialIndex(complete))
        assertTrue(HuniTrophies.all.all { roadmapMilestoneState(complete, it) == RoadmapMilestoneState.UNLOCKED })
    }

    @Test
    fun `all eight medals map to the requested milestones`() {
        assertEquals(
            listOf("first_listen", "streak_3", "streak_7", "streak_14", "streak_30", "streak_60", "streak_100", "streak_365"),
            HuniTrophies.all.map { it.id },
        )
        assertEquals(8, HuniTrophies.all.map { it.drawableRes }.distinct().size)
        assertEquals(7, HuniTrophies.all.count { it.streakDays != null })
    }

    @Test
    fun `recent rewards preview shows two items and expands to full history`() {
        val history = (1..7).map {
            RewardHistoryEntry("k$it", RewardCategory.LISTENING, it, it.toLong(), "Entry $it")
        }
        assertEquals(2, RECENT_REWARDS_PREVIEW_COUNT)
        assertEquals(listOf("k1", "k2"), recentRewardsForDisplay(history, false).map { it.eventKey })
        assertEquals(history, recentRewardsForDisplay(history, true))
        assertEquals(1, recentRewardsForDisplay(history.take(1), false).size)
    }

    @Test
    fun `migration acknowledges old unlocks only once`() {
        val oldUnlocks = setOf("first_listen", "streak_3")
        assertEquals(oldUnlocks, RewardRules.trophiesToAcknowledgeOnMigration(oldUnlocks, alreadyMigrated = false))
        assertTrue(RewardRules.trophiesToAcknowledgeOnMigration(oldUnlocks, alreadyMigrated = true).isEmpty())
    }

    @Test
    fun `fresh install migration acknowledges nothing`() {
        assertTrue(RewardRules.trophiesToAcknowledgeOnMigration(emptySet(), alreadyMigrated = false).isEmpty())
    }

    @Test
    fun `onboarding points copy comes from the reward policy`() {
        assertEquals(2, RewardPolicy.POINTS_PER_LISTENED_TRACK_PER_UTC_DAY)
        assertEquals(10, RewardPolicy.POINTS_PER_SUCCESSFUL_DOWNLOAD)
        assertEquals(30_000L, RewardPolicy.MIN_LISTENING_DURATION_MS)
        assertEquals(8, RewardPolicy.streakMilestones.size)
        assertTrue(RewardPolicy.streakMilestones.all { it in RewardPolicy.streakPoints })
    }

    @Test
    fun `policy includes all requested streak milestones and a meaningful listen minimum`() {
        assertEquals(listOf(1, 3, 7, 14, 30, 60, 100, 365), RewardPolicy.streakMilestones)
        assertTrue(RewardPolicy.MIN_LISTENING_DURATION_MS >= 30_000L)
        assertEquals(8, RewardPolicy.streakPoints.size)
    }
}
