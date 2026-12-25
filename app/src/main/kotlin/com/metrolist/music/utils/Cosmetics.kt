package com.metrolist.music.utils

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import com.metrolist.music.R
import java.io.File
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption

enum class CosmeticCategory(val title: String, val hasFreePick: Boolean) {
    HAT("Hats", true),
    GLASSES("Glasses", false),
    FRAME("Frames", true),
    BACKGROUND("Backgrounds", true),
    STREAK_FRAME("Streak frames", false),
}

/** One cosmetic in the shop. Streak frames have [streakDays]/[trophyId] and cannot be bought. */
data class CosmeticItem(
    val id: String,
    val name: String,
    val category: CosmeticCategory,
    val price: Int,
    val drawableRes: Int? = null,
    val tileKind: String? = null,
    val streakDays: Int? = null,
    val trophyId: String? = null,
    /** Glow colour for frames, as ARGB. */
    val glowColor: Long? = null,
    /** 1 = normal frame glow, 2 = Epic, 3 = Mythic. */
    val glowLevel: Int = 0,
    /** False for hats that leave the bird's tuft visible, such as headphones. */
    val hidesTuft: Boolean = true,
) {
    val isStreakReward: Boolean get() = category == CosmeticCategory.STREAK_FRAME
}

object CosmeticCatalog {
    val hats: List<CosmeticItem> = listOf(
        CosmeticItem("hat_snapback", "Snapback", CosmeticCategory.HAT, 50, R.drawable.cos_hat_snapback),
        CosmeticItem("hat_street_beanie", "Street beanie", CosmeticCategory.HAT, 50, R.drawable.cos_hat_street_beanie),
        CosmeticItem("hat_gamer_headset", "Gamer headset", CosmeticCategory.HAT, 50, R.drawable.cos_hat_gamer_headset, hidesTuft = false),
        CosmeticItem("hat_frost_santa", "Frost santa", CosmeticCategory.HAT, 50, R.drawable.cos_hat_frost_santa),
        CosmeticItem("hat_arcane_wizard", "Arcane wizard", CosmeticCategory.HAT, 120, R.drawable.cos_hat_arcane_wizard),
        CosmeticItem("hat_samurai_helm", "Samurai helm", CosmeticCategory.HAT, 120, R.drawable.cos_hat_samurai_helm),
        CosmeticItem("hat_pirate_captain", "Pirate captain", CosmeticCategory.HAT, 120, R.drawable.cos_hat_pirate_captain),
        CosmeticItem("hat_royal_crown", "Royal crown", CosmeticCategory.HAT, 250, R.drawable.cos_hat_royal_crown),
        CosmeticItem("hat_viking", "Viking", CosmeticCategory.HAT, 250, R.drawable.cos_hat_viking),
        CosmeticItem("hat_cyber_ears", "Cyber ears", CosmeticCategory.HAT, 250, R.drawable.cos_hat_cyber_ears),
    )

    val glasses: List<CosmeticItem> = listOf(
        CosmeticItem("glasses_round", "Round", CosmeticCategory.GLASSES, 50, R.drawable.cos_glasses_round),
        CosmeticItem("glasses_shades", "Shades", CosmeticCategory.GLASSES, 50, R.drawable.cos_glasses_shades),
        CosmeticItem("glasses_hearts", "Hearts", CosmeticCategory.GLASSES, 50, R.drawable.cos_glasses_hearts),
        CosmeticItem("glasses_stars", "Stars", CosmeticCategory.GLASSES, 120, R.drawable.cos_glasses_stars),
        CosmeticItem("glasses_cyber_visor", "Cyber visor", CosmeticCategory.GLASSES, 120, R.drawable.cos_glasses_cyber_visor),
        CosmeticItem("glasses_monocle", "Monocle", CosmeticCategory.GLASSES, 250, R.drawable.cos_glasses_monocle),
    )

    val frames: List<CosmeticItem> = listOf(
        CosmeticItem("frame_frostbite", "Frostbite", CosmeticCategory.FRAME, 50, R.drawable.cos_frame_frostbite, glowColor = 0xFF6FD6FF, glowLevel = 1),
        CosmeticItem("frame_neon_edge", "Neon Edge", CosmeticCategory.FRAME, 50, R.drawable.cos_frame_neon_edge, glowColor = 0xFF19D3C5, glowLevel = 1),
        CosmeticItem("frame_inferno", "Inferno", CosmeticCategory.FRAME, 120, R.drawable.cos_frame_inferno, glowColor = 0xFFFF7A1A, glowLevel = 1),
        CosmeticItem("frame_thunder", "Thunder", CosmeticCategory.FRAME, 120, R.drawable.cos_frame_thunder, glowColor = 0xFFFFD400, glowLevel = 1),
        CosmeticItem("frame_golden_wing", "Golden Wing", CosmeticCategory.FRAME, 250, R.drawable.cos_frame_golden_wing, glowColor = 0xFFF2B21B, glowLevel = 2),
        CosmeticItem("frame_shadow_blade", "Shadow Blade", CosmeticCategory.FRAME, 250, R.drawable.cos_frame_shadow_blade, glowColor = 0xFF9B4DF0, glowLevel = 2),
    )

    val backgrounds: List<CosmeticItem> = listOf(
        CosmeticItem("bg_sky", "Sky", CosmeticCategory.BACKGROUND, 50, R.drawable.cos_bg_sky),
        CosmeticItem("bg_sea", "Sea", CosmeticCategory.BACKGROUND, 50, R.drawable.cos_bg_sea),
        CosmeticItem("bg_soft_dots", "Soft dots", CosmeticCategory.BACKGROUND, 50, tileKind = "soft_dots"),
        CosmeticItem("bg_polka", "Polka", CosmeticCategory.BACKGROUND, 50, tileKind = "polka"),
        CosmeticItem("bg_pinstripes", "Pinstripes", CosmeticCategory.BACKGROUND, 50, tileKind = "pinstripes"),
        CosmeticItem("bg_ripples", "Ripples", CosmeticCategory.BACKGROUND, 50, tileKind = "ripples"),
        CosmeticItem("bg_scallops", "Scallops", CosmeticCategory.BACKGROUND, 50, tileKind = "scallops"),
        CosmeticItem("bg_mountains", "Mountains", CosmeticCategory.BACKGROUND, 120, R.drawable.cos_bg_mountains),
        CosmeticItem("bg_forest", "Forest", CosmeticCategory.BACKGROUND, 120, R.drawable.cos_bg_forest),
        CosmeticItem("bg_night_dots", "Night dots", CosmeticCategory.BACKGROUND, 120, tileKind = "night_dots"),
        CosmeticItem("bg_grid_paper", "Grid paper", CosmeticCategory.BACKGROUND, 120, tileKind = "grid_paper"),
        CosmeticItem("bg_checker", "Checker", CosmeticCategory.BACKGROUND, 120, tileKind = "checker"),
        CosmeticItem("bg_tiny_plus", "Tiny plus", CosmeticCategory.BACKGROUND, 120, tileKind = "tiny_plus"),
        CosmeticItem("bg_night", "Night", CosmeticCategory.BACKGROUND, 250, R.drawable.cos_bg_night),
        CosmeticItem("bg_sunset", "Sunset", CosmeticCategory.BACKGROUND, 250, R.drawable.cos_bg_sunset),
        CosmeticItem("bg_confetti", "Confetti", CosmeticCategory.BACKGROUND, 250, tileKind = "confetti"),
        CosmeticItem("bg_music", "Music notes", CosmeticCategory.BACKGROUND, 250, tileKind = "music"),
        CosmeticItem("bg_carbon", "Carbon", CosmeticCategory.BACKGROUND, 250, tileKind = "carbon"),
    )

    val streakFrames: List<CosmeticItem> = listOf(
        CosmeticItem("streak_3", "Bronze", CosmeticCategory.STREAK_FRAME, 0, R.drawable.cos_streak_bronze, streakDays = 3, trophyId = "streak_3", glowColor = 0xFFC9742F, glowLevel = 1),
        CosmeticItem("streak_7", "Silver", CosmeticCategory.STREAK_FRAME, 0, R.drawable.cos_streak_silver, streakDays = 7, trophyId = "streak_7", glowColor = 0xFFB9C6D8, glowLevel = 1),
        CosmeticItem("streak_14", "Gold", CosmeticCategory.STREAK_FRAME, 0, R.drawable.cos_streak_gold, streakDays = 14, trophyId = "streak_14", glowColor = 0xFFF2B21B, glowLevel = 2),
        CosmeticItem("streak_30", "Epic", CosmeticCategory.STREAK_FRAME, 0, R.drawable.cos_streak_epic, streakDays = 30, trophyId = "streak_30", glowColor = 0xFF9B4DF0, glowLevel = 2),
        CosmeticItem("streak_100", "Mythic", CosmeticCategory.STREAK_FRAME, 0, R.drawable.cos_streak_mythic, streakDays = 100, trophyId = "streak_100", glowColor = 0xFFF0324B, glowLevel = 3),
    )

    val all: List<CosmeticItem> = hats + glasses + frames + backgrounds + streakFrames
    val byId: Map<String, CosmeticItem> = all.associateBy { it.id }

    fun items(category: CosmeticCategory): List<CosmeticItem> = when (category) {
        CosmeticCategory.HAT -> hats
        CosmeticCategory.GLASSES -> glasses
        CosmeticCategory.FRAME -> frames
        CosmeticCategory.BACKGROUND -> backgrounds
        CosmeticCategory.STREAK_FRAME -> streakFrames
    }

    /** Categories that still have a free pick the user can claim. */
    fun unusedFreePickCategories(freePicksUsed: Set<CosmeticCategory>): List<CosmeticCategory> =
        CosmeticCategory.entries.filter { it.hasFreePick && it !in freePicksUsed }

    val backgroundById: Map<String, CosmeticItem> = backgrounds.associateBy { it.id }
    val frameById: Map<String, CosmeticItem> = (frames + streakFrames).associateBy { it.id }
    val hatById: Map<String, CosmeticItem> = hats.associateBy { it.id }
    val glassesById: Map<String, CosmeticItem> = glasses.associateBy { it.id }
}

/** Custom gallery background is always free and never consumes a free pick. */
object CustomBackground {
    const val PREFIX = "custom"
    fun isCustomId(id: String?): Boolean = id == PREFIX || (id?.startsWith("$PREFIX:") == true)
    fun id(revision: Long): String = "$PREFIX:$revision"
    fun revision(id: String): Long = id.substringAfterLast(':', "0").toLongOrNull() ?: 0L
    fun nextId(previous: String?): String {
        val previousRevision = previous?.takeIf(::isCustomId)?.let(::revision) ?: Long.MIN_VALUE
        return id(maxOf(System.nanoTime(), previousRevision + 1))
    }
}

enum class PurchaseAction { ALREADY_OWNED, FREE_PICK, BUY, CLAIM_STREAK, LOCKED_STREAK, NOT_ENOUGH_POINTS, UNKNOWN }

data class PurchasePlan(
    val action: PurchaseAction,
    val price: Int = 0,
    val shortfall: Int = 0,
)

/** Pure purchase rules so the price, free-pick and streak-claim logic can be unit-tested. */
object CosmeticRules {
    fun plan(
        item: CosmeticItem?,
        ownedIds: Set<String>,
        freePicksUsed: Set<CosmeticCategory>,
        unlockedTrophies: Set<String>,
        points: Int,
    ): PurchasePlan {
        if (item == null) return PurchasePlan(PurchaseAction.UNKNOWN)
        if (item.id in ownedIds) return PurchasePlan(PurchaseAction.ALREADY_OWNED)
        if (item.isStreakReward) {
            val trophy = item.trophyId
            return if (trophy != null && trophy in unlockedTrophies) {
                PurchasePlan(PurchaseAction.CLAIM_STREAK)
            } else {
                PurchasePlan(PurchaseAction.LOCKED_STREAK)
            }
        }
        if (item.category.hasFreePick && item.category !in freePicksUsed) {
            return PurchasePlan(PurchaseAction.FREE_PICK, price = 0)
        }
        val shortfall = (item.price - points).coerceAtLeast(0)
        return if (shortfall > 0) {
            PurchasePlan(PurchaseAction.NOT_ENOUGH_POINTS, price = item.price, shortfall = shortfall)
        } else {
            PurchasePlan(PurchaseAction.BUY, price = item.price)
        }
    }
}

/** Owns the single app-private custom background image, cropped to a 9:16 portrait. */
class BackgroundStore(private val filesDir: File) {
    private val profileDir = File(filesDir, "profile")
    val file: File get() = File(profileDir, BACKGROUND_FILE_NAME)

    fun exists(): Boolean = file.isFile && file.length() > 0

    /** Returns false for cancellation or an unreadable image; the previous file is kept. */
    fun replace(uri: android.net.Uri?, open: (android.net.Uri) -> InputStream?): Boolean {
        if (uri == null) return false
        val input = try { open(uri) } catch (_: Exception) { null } ?: return false
        return input.use { replaceFrom(it) }
    }

    fun replaceFrom(input: InputStream): Boolean {
        val bitmap = try { BitmapFactory.decodeStream(input) } catch (_: Exception) { null } ?: return false
        if (bitmap.width <= 0 || bitmap.height <= 0) {
            bitmap.recycle()
            return false
        }
        val targetRatio = 9f / 16f
        val sourceRatio = bitmap.width.toFloat() / bitmap.height.toFloat()
        val cropWidth: Int
        val cropHeight: Int
        if (sourceRatio > targetRatio) {
            cropHeight = bitmap.height
            cropWidth = (bitmap.height * targetRatio).toInt().coerceAtLeast(1)
        } else {
            cropWidth = bitmap.width
            cropHeight = (bitmap.width / targetRatio).toInt().coerceAtLeast(1)
        }
        val cropped = try {
            Bitmap.createBitmap(bitmap, (bitmap.width - cropWidth) / 2, (bitmap.height - cropHeight) / 2, cropWidth, cropHeight)
        } catch (_: Exception) {
            bitmap.recycle()
            return false
        }
        val scaled = if (cropped.height > MAX_HEIGHT) {
            val height = MAX_HEIGHT
            val width = (height * targetRatio).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(cropped, width, height, true)
        } else {
            cropped
        }
        val temp = File(profileDir, "$BACKGROUND_FILE_NAME.tmp")
        return try {
            if (!profileDir.exists() && !profileDir.mkdirs()) return false
            java.io.FileOutputStream(temp).use { output ->
                @Suppress("DEPRECATION")
                val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Bitmap.CompressFormat.WEBP_LOSSY
                } else {
                    Bitmap.CompressFormat.WEBP
                }
                check(scaled.compress(format, 86, output))
                output.fd.sync()
            }
            Files.move(temp.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
            true
        } catch (_: Exception) {
            temp.delete()
            false
        } finally {
            if (scaled !== cropped) scaled.recycle()
            if (cropped !== bitmap) cropped.recycle()
            bitmap.recycle()
        }
    }

    fun remove() {
        file.delete()
        File(profileDir, "$BACKGROUND_FILE_NAME.tmp").delete()
    }

    companion object {
        const val BACKGROUND_FILE_NAME = "background.webp"
        const val MAX_HEIGHT = 1600
    }
}
