package com.metrolist.music.utils

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.core.edit
import com.metrolist.music.R
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Base64
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flowOf
import timber.log.Timber

private val RewardPointsKey = intPreferencesKey("huni_reward_points_v1")
private val ListeningPointsKey = intPreferencesKey("huni_reward_listening_points_v1")
private val DownloadPointsKey = intPreferencesKey("huni_reward_download_points_v1")
private val StreakPointsKey = intPreferencesKey("huni_reward_streak_points_v1")
private val CurrentStreakKey = intPreferencesKey("huni_reward_current_streak_v1")
private val BestStreakKey = intPreferencesKey("huni_reward_best_streak_v1")
private val LastQualifiedListenMillisKey = longPreferencesKey("huni_reward_last_qualified_listen_ms_v1")
private val QualifiedListenEventKeys = stringSetPreferencesKey("huni_reward_listen_dedup_v1")
private val DownloadRewardedSongIds = stringSetPreferencesKey("huni_reward_download_dedup_v1")
private val PendingDownloadSongIds = stringSetPreferencesKey("huni_reward_download_pending_v1")
private val PaidStreakMilestones = stringSetPreferencesKey("huni_reward_paid_streak_milestones_v1")
private val UnlockedTrophyIds = stringSetPreferencesKey("huni_reward_unlocked_trophies_v1")
private val AcknowledgedTrophyIds = stringSetPreferencesKey("huni_reward_acknowledged_trophies_v1")
private val AcknowledgmentMigratedKey = booleanPreferencesKey("huni_reward_acknowledgments_migrated_v1")
private val RoadmapIntroSeenKey = booleanPreferencesKey("huni_reward_roadmap_intro_v1")
private val RecentRewardHistoryKey = stringPreferencesKey("huni_reward_recent_history_v1")
private val CosmeticOwnedIdsKey = stringSetPreferencesKey("huni_cosmetic_owned_v1")
private val CosmeticFreePicksKey = stringSetPreferencesKey("huni_cosmetic_free_picks_v1")
private val CosmeticHatKey = stringPreferencesKey("huni_cosmetic_hat_v1")
private val CosmeticGlassesKey = stringPreferencesKey("huni_cosmetic_glasses_v1")
private val CosmeticFrameKey = stringPreferencesKey("huni_cosmetic_frame_v1")
private val CosmeticBackgroundKey = stringPreferencesKey("huni_cosmetic_background_v1")

private fun cosmeticEquipKey(category: CosmeticCategory): Preferences.Key<String> = when (category) {
    CosmeticCategory.HAT -> CosmeticHatKey
    CosmeticCategory.GLASSES -> CosmeticGlassesKey
    CosmeticCategory.FRAME, CosmeticCategory.STREAK_FRAME -> CosmeticFrameKey
    CosmeticCategory.BACKGROUND -> CosmeticBackgroundKey
}

/** Reward values are intentionally centralized so the balance can be tuned without changing UI logic. */
object RewardPolicy {
    const val MIN_LISTENING_DURATION_MS = 30_000L
    const val POINTS_PER_LISTENED_TRACK_PER_UTC_DAY = 2
    const val POINTS_PER_SUCCESSFUL_DOWNLOAD = 10
    const val MIN_HOURS_BETWEEN_STREAK_DAYS = 20L
    const val RECENT_HISTORY_LIMIT = 100
    const val LISTEN_DEDUP_RETENTION_DAYS = 370L

    val streakMilestones: List<Int> = listOf(1, 3, 7, 14, 30, 60, 100, 365)
    val streakPoints: Map<Int, Int> = mapOf(
        1 to 5,
        3 to 10,
        7 to 20,
        14 to 35,
        30 to 75,
        60 to 150,
        100 to 250,
        365 to 750,
    )
}

enum class RewardCategory { LISTENING, DOWNLOAD, STREAK, TROPHY, COSMETIC }

data class CosmeticsSnapshot(
    val ownedIds: Set<String> = emptySet(),
    val freePicksUsed: Set<CosmeticCategory> = emptySet(),
    val equippedHat: String? = null,
    val equippedGlasses: String? = null,
    val equippedFrame: String? = null,
    val equippedBackground: String? = null,
    val isLoaded: Boolean = false,
)

sealed interface CosmeticActionResult {
    data class Purchased(val pricePaid: Int, val usedFreePick: Boolean) : CosmeticActionResult
    data object Claimed : CosmeticActionResult
    data object Equipped : CosmeticActionResult
    data class NotEnoughPoints(val shortfall: Int) : CosmeticActionResult
    data object Locked : CosmeticActionResult
    data object Failed : CosmeticActionResult
}

data class RewardHistoryEntry(
    val eventKey: String,
    val category: RewardCategory,
    val points: Int,
    val createdAtMillis: Long,
    val label: String,
    val trophyId: String? = null,
)

data class RewardsSnapshot(
    val points: Int = 0,
    val listeningPoints: Int = 0,
    val downloadPoints: Int = 0,
    val streakPoints: Int = 0,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val unlockedTrophies: Set<String> = emptySet(),
    val pendingTrophies: List<String> = emptyList(),
    val recentHistory: List<RewardHistoryEntry> = emptyList(),
    val roadmapIntroSeen: Boolean = false,
    val isLoaded: Boolean = false,
)

data class RewardAwardResult(
    val pointsAwarded: Int = 0,
    val newlyUnlockedTrophies: List<String> = emptyList(),
)

data class StreakProgress(
    val currentStreak: Int,
    val bestStreak: Int,
    val lastQualifiedAtMillis: Long,
    val advancedToNewDay: Boolean,
)

/** Pure date/streak rules, separated from persistence so boundary cases can be unit-tested. */
object RewardRules {
    fun advanceStreak(
        currentStreak: Int,
        bestStreak: Int,
        lastQualifiedAtMillis: Long?,
        nowMillis: Long,
        zoneId: String,
    ): StreakProgress {
        val zone = runCatching { ZoneId.of(zoneId) }.getOrDefault(ZoneOffset.UTC)
        val last = lastQualifiedAtMillis
        if (last == null || last <= 0L) {
            return StreakProgress(1, maxOf(bestStreak, 1), nowMillis, true)
        }
        val elapsedMillis = nowMillis - last
        if (elapsedMillis <= 0L || Duration.ofMillis(elapsedMillis).toHours() < RewardPolicy.MIN_HOURS_BETWEEN_STREAK_DAYS) {
            return StreakProgress(currentStreak, bestStreak, last, false)
        }
        val previousLocalDate = Instant.ofEpochMilli(last).atZone(zone).toLocalDate()
        val currentLocalDate = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        if (!currentLocalDate.isAfter(previousLocalDate)) {
            return StreakProgress(currentStreak, bestStreak, last, false)
        }
        val nextStreak = if (currentLocalDate == previousLocalDate.plusDays(1)) currentStreak + 1 else 1
        return StreakProgress(nextStreak, maxOf(bestStreak, nextStreak), nowMillis, true)
    }

    fun listenEventKey(songId: String, nowMillis: Long): String {
        val utcDate = Instant.ofEpochMilli(nowMillis).atZone(ZoneOffset.UTC).toLocalDate()
        return "$utcDate|${encode(songId)}"
    }

    fun encodedSongId(songId: String): String = encode(songId)

    /**
     * Unlocks that must be marked as already seen during the one-time acknowledgment migration.
     * Old medals from before acknowledgments existed never replay. A new user's first unlock must
     * never be passed here because the migration now runs before any new unlock is written.
     */
    fun trophiesToAcknowledgeOnMigration(unlocked: Set<String>, alreadyMigrated: Boolean): Set<String> =
        if (alreadyMigrated) emptySet() else unlocked

    private fun encode(value: String): String =
        Base64.getUrlEncoder().withoutPadding().encodeToString(value.toByteArray(Charsets.UTF_8))
}

data class TrophyDefinition(
    val id: String,
    val titleRes: Int,
    val requirementRes: Int,
    val drawableRes: Int,
    val streakDays: Int? = null,
)

object HuniTrophies {
    val all: List<TrophyDefinition> = listOf(
        TrophyDefinition("first_listen", R.string.trophy_first_listen, R.string.trophy_requirement_first_listen, R.drawable.trophy_first_listen),
        TrophyDefinition("streak_3", R.string.trophy_3_day, R.string.trophy_requirement_3_day, R.drawable.trophy_3_day, 3),
        TrophyDefinition("streak_7", R.string.trophy_7_day, R.string.trophy_requirement_7_day, R.drawable.trophy_7_day, 7),
        TrophyDefinition("streak_14", R.string.trophy_14_day, R.string.trophy_requirement_14_day, R.drawable.trophy_14_day, 14),
        TrophyDefinition("streak_30", R.string.trophy_30_day, R.string.trophy_requirement_30_day, R.drawable.trophy_30_day, 30),
        TrophyDefinition("streak_60", R.string.trophy_60_day, R.string.trophy_requirement_60_day, R.drawable.trophy_60_day, 60),
        TrophyDefinition("streak_100", R.string.trophy_100_day, R.string.trophy_requirement_100_day, R.drawable.trophy_100_day, 100),
        TrophyDefinition("streak_365", R.string.trophy_365_day, R.string.trophy_requirement_365_day, R.drawable.trophy_365_day, 365),
    )

    fun forStreak(days: Int): TrophyDefinition? = all.firstOrNull { it.streakDays == days }
    fun nextForStreak(days: Int): TrophyDefinition? = all.firstOrNull { it.streakDays != null && it.streakDays > days }
}

@Singleton
class RewardsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    val snapshot: Flow<RewardsSnapshot> = context.dataStore.data
        .catch { error ->
            Timber.e(error, "Could not read local rewards; showing an empty snapshot")
            emit(androidx.datastore.preferences.core.emptyPreferences())
        }
        .map(::toSnapshot)
        .distinctUntilChanged()

    val cosmetics: Flow<CosmeticsSnapshot> = context.dataStore.data
        .catch { error ->
            Timber.e(error, "Could not read local cosmetics; showing defaults")
            emit(androidx.datastore.preferences.core.emptyPreferences())
        }
        .map(::toCosmeticsSnapshot)
        .distinctUntilChanged()

    /**
     * Buys (or claims, for streak frames) and equips an item in one atomic DataStore edit.
     * An owned item is only equipped, so points are never charged twice.
     */
    suspend fun buyOrClaimCosmetic(itemId: String, nowMillis: Long = System.currentTimeMillis()): CosmeticActionResult {
        val item = CosmeticCatalog.byId[itemId] ?: return CosmeticActionResult.Failed
        var result: CosmeticActionResult? = null
        val saved = context.safeDataStoreEdit { preferences ->
            val owned = preferences[CosmeticOwnedIdsKey].orEmpty()
            if (item.id in owned) {
                preferences[cosmeticEquipKey(item.category)] = item.id
                result = CosmeticActionResult.Equipped
                return@safeDataStoreEdit
            }
            val freePicks = preferences[CosmeticFreePicksKey].orEmpty().mapNotNull { name ->
                runCatching { CosmeticCategory.valueOf(name) }.getOrNull()
            }.toSet()
            val plan = CosmeticRules.plan(
                item = item,
                ownedIds = owned,
                freePicksUsed = freePicks,
                unlockedTrophies = preferences[UnlockedTrophyIds].orEmpty(),
                points = preferences[RewardPointsKey] ?: 0,
            )
            when (plan.action) {
                PurchaseAction.ALREADY_OWNED -> {
                    preferences[cosmeticEquipKey(item.category)] = item.id
                    result = CosmeticActionResult.Equipped
                }
                PurchaseAction.CLAIM_STREAK -> {
                    preferences[CosmeticOwnedIdsKey] = owned + item.id
                    preferences[cosmeticEquipKey(item.category)] = item.id
                    addHistory(
                        preferences,
                        RewardHistoryEntry(
                            eventKey = "cosmetic:${item.id}",
                            category = RewardCategory.COSMETIC,
                            points = 0,
                            createdAtMillis = nowMillis,
                            label = "Claimed streak frame: ${item.name}",
                        ),
                    )
                    result = CosmeticActionResult.Claimed
                }
                PurchaseAction.LOCKED_STREAK -> result = CosmeticActionResult.Locked
                PurchaseAction.NOT_ENOUGH_POINTS -> result = CosmeticActionResult.NotEnoughPoints(plan.shortfall)
                PurchaseAction.FREE_PICK, PurchaseAction.BUY -> {
                    val usedFreePick = plan.action == PurchaseAction.FREE_PICK
                    preferences[CosmeticOwnedIdsKey] = owned + item.id
                    if (usedFreePick) {
                        preferences[CosmeticFreePicksKey] = freePicks.map { it.name }.toSet() + item.category.name
                    } else {
                        preferences[RewardPointsKey] = safePointAdd(preferences[RewardPointsKey] ?: 0, -plan.price)
                    }
                    preferences[cosmeticEquipKey(item.category)] = item.id
                    addHistory(
                        preferences,
                        RewardHistoryEntry(
                            eventKey = "cosmetic:${item.id}",
                            category = RewardCategory.COSMETIC,
                            points = -plan.price,
                            createdAtMillis = nowMillis,
                            label = if (usedFreePick) "Picked ${item.name} (free pick)" else "Bought ${item.name}",
                        ),
                    )
                    result = CosmeticActionResult.Purchased(plan.price, usedFreePick)
                }
                PurchaseAction.UNKNOWN -> result = CosmeticActionResult.Failed
            }
        }
        if (!saved) return CosmeticActionResult.Failed
        return result ?: CosmeticActionResult.Failed
    }

    suspend fun equipCosmetic(itemId: String): Boolean {
        val item = CosmeticCatalog.byId[itemId] ?: return false
        return context.safeDataStoreEdit { preferences ->
            if (itemId in preferences[CosmeticOwnedIdsKey].orEmpty()) {
                preferences[cosmeticEquipKey(item.category)] = itemId
            }
        }
    }

    suspend fun unequipCosmetic(category: CosmeticCategory): Boolean =
        context.safeDataStoreEdit { preferences ->
            preferences[cosmeticEquipKey(category)] = ""
        }

    suspend fun equipCustomBackground(revision: Long): Boolean =
        context.safeDataStoreEdit { preferences ->
            preferences[CosmeticBackgroundKey] = CustomBackground.id(revision)
        }

    /** Called only after Media3 reports enough actually played time for one item. */
    suspend fun recordListening(
        songId: String,
        songTitle: String,
        playedDurationMillis: Long,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: String = ZoneId.systemDefault().id,
    ): RewardAwardResult {
        if (songId.isBlank() || playedDurationMillis < RewardPolicy.MIN_LISTENING_DURATION_MS) return RewardAwardResult()
        var awarded = RewardAwardResult()
        val saved = context.safeDataStoreEdit { preferences ->
            // Migrate old unlocks before this session can add a new one. A fresh install therefore
            // never has its first medal marked as acknowledged.
            migrateAcknowledgments(preferences)
            val unlockedNow = mutableListOf<String>()
            var pointsEarned = 0
            val activityKeys = preferences[QualifiedListenEventKeys].orEmpty()
                .filterTo(mutableSetOf()) { key ->
                    val date = runCatching { LocalDate.parse(key.substringBefore('|')) }.getOrNull()
                    date != null && !date.isBefore(Instant.ofEpochMilli(nowMillis).atZone(ZoneOffset.UTC).toLocalDate().minusDays(RewardPolicy.LISTEN_DEDUP_RETENTION_DAYS))
                }
            val activityKey = RewardRules.listenEventKey(songId, nowMillis)
            if (activityKeys.add(activityKey)) {
                preferences[QualifiedListenEventKeys] = activityKeys
                pointsEarned += RewardPolicy.POINTS_PER_LISTENED_TRACK_PER_UTC_DAY
                addPoints(
                    preferences,
                    RewardPolicy.POINTS_PER_LISTENED_TRACK_PER_UTC_DAY,
                    RewardCategory.LISTENING,
                    nowMillis,
                    "Listened to ${songTitle.ifBlank { "a song" }}",
                    activityKey,
                )
                if (unlockTrophy(preferences, "first_listen", nowMillis, unlockedNow)) {
                    // The first-listen trophy has no points value; its unlock is still recorded in history.
                }
            } else {
                preferences[QualifiedListenEventKeys] = activityKeys
            }

            val progress = RewardRules.advanceStreak(
                currentStreak = preferences[CurrentStreakKey] ?: 0,
                bestStreak = preferences[BestStreakKey] ?: 0,
                lastQualifiedAtMillis = preferences[LastQualifiedListenMillisKey],
                nowMillis = nowMillis,
                zoneId = zoneId,
            )
            if (progress.advancedToNewDay) {
                preferences[CurrentStreakKey] = progress.currentStreak
                preferences[BestStreakKey] = progress.bestStreak
                preferences[LastQualifiedListenMillisKey] = progress.lastQualifiedAtMillis
                val milestoneKey = progress.currentStreak.toString()
                val paid = preferences[PaidStreakMilestones].orEmpty().toMutableSet()
                if (progress.currentStreak in RewardPolicy.streakMilestones && paid.add(milestoneKey)) {
                    preferences[PaidStreakMilestones] = paid
                    val bonus = RewardPolicy.streakPoints[progress.currentStreak] ?: 0
                    if (bonus > 0) {
                        pointsEarned += bonus
                        addPoints(
                            preferences,
                            bonus,
                            RewardCategory.STREAK,
                            nowMillis,
                            "${progress.currentStreak}-day listening streak reward",
                            "streak:${progress.currentStreak}",
                        )
                    }
                    HuniTrophies.forStreak(progress.currentStreak)?.let { trophy ->
                        unlockTrophy(preferences, trophy.id, nowMillis, unlockedNow)
                    }
                }
            }
            awarded = RewardAwardResult(pointsEarned, unlockedNow.distinct())
        }
        return if (saved) awarded else RewardAwardResult()
    }

    /** Mark a newly queued job so restored, already-completed downloads from earlier releases earn nothing. */
    suspend fun markDownloadPending(songId: String): Boolean {
        if (songId.isBlank()) return false
        val id = RewardRules.encodedSongId(songId)
        return context.safeDataStoreEdit { preferences ->
            preferences[PendingDownloadSongIds] = preferences[PendingDownloadSongIds].orEmpty() + id
        }
    }

    suspend fun clearPendingDownload(songId: String) {
        if (songId.isBlank()) return
        context.safeDataStoreEdit { preferences ->
            preferences[PendingDownloadSongIds] = preferences[PendingDownloadSongIds].orEmpty() - RewardRules.encodedSongId(songId)
        }
    }

    /** Award only once, and only for a download explicitly queued by this app version. */
    suspend fun recordSuccessfulDownload(songId: String, songTitle: String, nowMillis: Long = System.currentTimeMillis()): RewardAwardResult {
        if (songId.isBlank()) return RewardAwardResult()
        val id = RewardRules.encodedSongId(songId)
        var awarded = RewardAwardResult()
        val saved = context.safeDataStoreEdit { preferences ->
            val pending = preferences[PendingDownloadSongIds].orEmpty().toMutableSet()
            if (id !in pending) return@safeDataStoreEdit
            pending.remove(id)
            preferences[PendingDownloadSongIds] = pending
            val rewarded = preferences[DownloadRewardedSongIds].orEmpty().toMutableSet()
            if (rewarded.add(id)) {
                preferences[DownloadRewardedSongIds] = rewarded
                addPoints(
                    preferences,
                    RewardPolicy.POINTS_PER_SUCCESSFUL_DOWNLOAD,
                    RewardCategory.DOWNLOAD,
                    nowMillis,
                    "Downloaded ${songTitle.ifBlank { "a song" }} for offline listening",
                    "download:$id",
                )
                awarded = RewardAwardResult(RewardPolicy.POINTS_PER_SUCCESSFUL_DOWNLOAD)
            }
        }
        return if (saved) awarded else RewardAwardResult()
    }

    /**
     * One-time migration from v0.9.31 and earlier: unlocks saved before acknowledgments existed
     * are marked as already acknowledged, so they never replay as new after the upgrade.
     */
    suspend fun initializeAcknowledgments() {
        context.safeDataStoreEdit { preferences ->
            migrateAcknowledgments(preferences)
        }
    }

    private fun migrateAcknowledgments(preferences: androidx.datastore.preferences.core.MutablePreferences) {
        val alreadyMigrated = preferences[AcknowledgmentMigratedKey] == true
        val toAcknowledge = RewardRules.trophiesToAcknowledgeOnMigration(
            unlocked = preferences[UnlockedTrophyIds].orEmpty(),
            alreadyMigrated = alreadyMigrated,
        )
        if (toAcknowledge.isNotEmpty()) {
            preferences[AcknowledgedTrophyIds] = preferences[AcknowledgedTrophyIds].orEmpty() + toAcknowledge
        }
        if (!alreadyMigrated) {
            preferences[AcknowledgmentMigratedKey] = true
        }
    }

    /** Persist that the one-time v0.9.32 roadmap introduction was shown. */
    suspend fun acknowledgeRoadmapIntro() {
        context.safeDataStoreEdit { preferences ->
            preferences[RoadmapIntroSeenKey] = true
        }
    }

    /** Persist that an unlock celebration was shown so it never plays again. */
    suspend fun acknowledgeTrophy(trophyId: String) {
        if (trophyId.isBlank()) return
        context.safeDataStoreEdit { preferences ->
            preferences[AcknowledgedTrophyIds] = preferences[AcknowledgedTrophyIds].orEmpty() + trophyId
        }
    }

    private fun unlockTrophy(
        preferences: androidx.datastore.preferences.core.MutablePreferences,
        trophyId: String,
        nowMillis: Long,
        newlyUnlocked: MutableList<String>,
    ): Boolean {
        val unlocked = preferences[UnlockedTrophyIds].orEmpty().toMutableSet()
        if (!unlocked.add(trophyId)) return false
        preferences[UnlockedTrophyIds] = unlocked
        val titleRes = HuniTrophies.all.firstOrNull { it.id == trophyId }?.titleRes
        val label = titleRes?.let(context::getString) ?: "Trophy unlocked"
        addHistory(
            preferences,
            RewardHistoryEntry("trophy:$trophyId", RewardCategory.TROPHY, 0, nowMillis, "Unlocked: $label", trophyId),
        )
        newlyUnlocked += trophyId
        return true
    }

    private fun addPoints(
        preferences: androidx.datastore.preferences.core.MutablePreferences,
        amount: Int,
        category: RewardCategory,
        nowMillis: Long,
        label: String,
        eventKey: String,
    ) {
        if (amount <= 0) return
        preferences[RewardPointsKey] = safePointAdd(preferences[RewardPointsKey] ?: 0, amount)
        when (category) {
            RewardCategory.LISTENING -> preferences[ListeningPointsKey] = safePointAdd(preferences[ListeningPointsKey] ?: 0, amount)
            RewardCategory.DOWNLOAD -> preferences[DownloadPointsKey] = safePointAdd(preferences[DownloadPointsKey] ?: 0, amount)
            RewardCategory.STREAK -> preferences[StreakPointsKey] = safePointAdd(preferences[StreakPointsKey] ?: 0, amount)
            RewardCategory.TROPHY, RewardCategory.COSMETIC -> Unit
        }
        addHistory(preferences, RewardHistoryEntry(eventKey, category, amount, nowMillis, label))
    }

    private fun addHistory(
        preferences: androidx.datastore.preferences.core.MutablePreferences,
        entry: RewardHistoryEntry,
    ) {
        val history = decodeHistory(preferences[RecentRewardHistoryKey].orEmpty())
            .filterNot { it.eventKey == entry.eventKey }
            .toMutableList()
        history.add(0, entry)
        preferences[RecentRewardHistoryKey] = encodeHistory(history.take(RewardPolicy.RECENT_HISTORY_LIMIT))
    }

    private fun toCosmeticsSnapshot(preferences: Preferences): CosmeticsSnapshot {
        val owned = preferences[CosmeticOwnedIdsKey].orEmpty()
        val freePicks = preferences[CosmeticFreePicksKey].orEmpty().mapNotNull { name ->
            runCatching { CosmeticCategory.valueOf(name) }.getOrNull()
        }.toSet()
        val background = preferences[CosmeticBackgroundKey]?.ifBlank { null }
        return CosmeticsSnapshot(
            ownedIds = owned,
            freePicksUsed = freePicks,
            equippedHat = preferences[CosmeticHatKey]?.ifBlank { null }?.takeIf { it in owned },
            equippedGlasses = preferences[CosmeticGlassesKey]?.ifBlank { null }?.takeIf { it in owned },
            equippedFrame = preferences[CosmeticFrameKey]?.ifBlank { null }?.takeIf { it in owned },
            equippedBackground = background?.takeIf { CustomBackground.isCustomId(it) || it in owned },
            isLoaded = true,
        )
    }

    private fun toSnapshot(preferences: Preferences): RewardsSnapshot {
        val unlocked = preferences[UnlockedTrophyIds].orEmpty()
        val acknowledged = preferences[AcknowledgedTrophyIds].orEmpty()
        val acknowledgmentsReady = preferences[AcknowledgmentMigratedKey] == true
        return RewardsSnapshot(
            points = preferences[RewardPointsKey] ?: 0,
            listeningPoints = preferences[ListeningPointsKey] ?: 0,
            downloadPoints = preferences[DownloadPointsKey] ?: 0,
            streakPoints = preferences[StreakPointsKey] ?: 0,
            currentStreak = preferences[CurrentStreakKey] ?: 0,
            bestStreak = preferences[BestStreakKey] ?: 0,
            unlockedTrophies = unlocked,
            pendingTrophies = if (acknowledgmentsReady) {
                HuniTrophies.all.map { it.id }.filter { it in unlocked && it !in acknowledged }
            } else {
                emptyList()
            },
            recentHistory = decodeHistory(preferences[RecentRewardHistoryKey].orEmpty()),
            roadmapIntroSeen = preferences[RoadmapIntroSeenKey] == true,
            isLoaded = true,
        )
    }

    private fun safePointAdd(current: Int, amount: Int): Int = (current.toLong() + amount).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()

    private fun encodeHistory(entries: List<RewardHistoryEntry>): String = entries.joinToString("\n") { entry ->
        listOf(
            encode(entry.eventKey),
            entry.category.name,
            entry.points.toString(),
            entry.createdAtMillis.toString(),
            encode(entry.label),
            entry.trophyId.orEmpty(),
        ).joinToString("|")
    }

    private fun decodeHistory(value: String): List<RewardHistoryEntry> = value.lineSequence().mapNotNull { line ->
        val fields = line.split('|')
        if (fields.size != 6) return@mapNotNull null
        runCatching {
            RewardHistoryEntry(
                eventKey = decode(fields[0]),
                category = RewardCategory.valueOf(fields[1]),
                points = fields[2].toInt(),
                createdAtMillis = fields[3].toLong(),
                label = decode(fields[4]),
                trophyId = fields[5].ifBlank { null },
            )
        }.getOrNull()
    }.take(RewardPolicy.RECENT_HISTORY_LIMIT).toList()

    private fun encode(value: String): String = Base64.getUrlEncoder().withoutPadding().encodeToString(value.toByteArray(Charsets.UTF_8))
    private fun decode(value: String): String = String(Base64.getUrlDecoder().decode(value), Charsets.UTF_8)
}

fun nextRewardTrophy(snapshot: RewardsSnapshot): TrophyDefinition? =
    if ("first_listen" !in snapshot.unlockedTrophies) {
        HuniTrophies.all.first()
    } else {
        HuniTrophies.nextForStreak(snapshot.currentStreak)
    }

fun rewardTrophyBonus(trophy: TrophyDefinition): Int =
    trophy.streakDays?.let { RewardPolicy.streakPoints[it] } ?: 0

fun rewardTrophyProgress(snapshot: RewardsSnapshot, trophy: TrophyDefinition): Float =
    when {
        trophy.id == "first_listen" -> if (trophy.id in snapshot.unlockedTrophies) 1f else 0f
        trophy.streakDays == null -> 1f
        else -> (snapshot.currentStreak.toFloat() / trophy.streakDays).coerceIn(0f, 1f)
    }

/** UI state of one milestone on the roadmap. Reward rules and thresholds stay in RewardPolicy. */
enum class RoadmapMilestoneState { UNLOCKED, CURRENT, LOCKED }

fun roadmapMilestoneState(snapshot: RewardsSnapshot, trophy: TrophyDefinition): RoadmapMilestoneState =
    when {
        trophy.id in snapshot.unlockedTrophies -> RoadmapMilestoneState.UNLOCKED
        nextRewardTrophy(snapshot)?.id == trophy.id -> RoadmapMilestoneState.CURRENT
        else -> RoadmapMilestoneState.LOCKED
    }

/** Milestone index to center when the roadmap opens. Null means every medal is complete. */
fun roadmapInitialIndex(snapshot: RewardsSnapshot): Int? =
    nextRewardTrophy(snapshot)?.let { next ->
        HuniTrophies.all.indexOfFirst { it.id == next.id }.takeIf { it >= 0 }
    }

const val RECENT_REWARDS_PREVIEW_COUNT = 2

/** Collapsed Recent Rewards shows the latest two entries; expanded shows the full history. */
fun recentRewardsForDisplay(history: List<RewardHistoryEntry>, expanded: Boolean): List<RewardHistoryEntry> =
    if (expanded) history else history.take(RECENT_REWARDS_PREVIEW_COUNT)
