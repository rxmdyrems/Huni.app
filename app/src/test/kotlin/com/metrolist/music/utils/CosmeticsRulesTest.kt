package com.metrolist.music.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CosmeticsRulesTest {
    private val hat = CosmeticCatalog.hats.first()
    private val glasses = CosmeticCatalog.glasses.first()
    private val frame = CosmeticCatalog.frames.first()
    private val background = CosmeticCatalog.backgrounds.first()
    private val streak = CosmeticCatalog.streakFrames.first()

    @Test
    fun `catalog has unique ids and three price tiers`() {
        assertEquals(CosmeticCatalog.all.size, CosmeticCatalog.byId.size)
        val paid = CosmeticCatalog.all.filterNot { it.isStreakReward }
        assertEquals(setOf(50, 120, 250), paid.map { it.price }.toSet())
        assertEquals(10, CosmeticCatalog.hats.size)
        assertEquals(6, CosmeticCatalog.glasses.size)
        assertEquals(6, CosmeticCatalog.frames.size)
        assertEquals(18, CosmeticCatalog.backgrounds.size)
        assertEquals(listOf(3, 7, 14, 30, 100), CosmeticCatalog.streakFrames.map { it.streakDays })
    }

    @Test
    fun `first hat background and frame use the free pick once per category`() {
        for (item in listOf(hat, frame, background)) {
            val plan = CosmeticRules.plan(item, emptySet(), emptySet(), emptySet(), points = 0)
            assertEquals(PurchaseAction.FREE_PICK, plan.action)
            assertEquals(0, plan.price)
        }
        val used = setOf(CosmeticCategory.HAT, CosmeticCategory.FRAME, CosmeticCategory.BACKGROUND)
        val secondHat = CosmeticCatalog.hats[1]
        val paid = CosmeticRules.plan(secondHat, emptySet(), used, emptySet(), points = secondHat.price)
        assertEquals(PurchaseAction.BUY, paid.action)
        assertEquals(secondHat.price, paid.price)
    }

    @Test
    fun `glasses always cost points`() {
        val plan = CosmeticRules.plan(glasses, emptySet(), emptySet(), emptySet(), points = glasses.price)
        assertEquals(PurchaseAction.BUY, plan.action)
        assertEquals(glasses.price, plan.price)
        val poor = CosmeticRules.plan(glasses, emptySet(), emptySet(), emptySet(), points = 0)
        assertEquals(PurchaseAction.NOT_ENOUGH_POINTS, poor.action)
        assertEquals(glasses.price, poor.shortfall)
    }

    @Test
    fun `owned cosmetics are never charged twice`() {
        for (item in listOf(hat, glasses, frame, background)) {
            val plan = CosmeticRules.plan(item, setOf(item.id), emptySet(), emptySet(), points = 999)
            assertEquals(PurchaseAction.ALREADY_OWNED, plan.action)
            assertEquals(0, plan.price)
        }
        val claimed = CosmeticRules.plan(streak, setOf(streak.id), emptySet(), setOf("streak_3"), points = 0)
        assertEquals(PurchaseAction.ALREADY_OWNED, claimed.action)
    }

    @Test
    fun `streak frames are claim-only and match the medal`() {
        val locked = CosmeticRules.plan(streak, emptySet(), emptySet(), emptySet(), points = 999)
        assertEquals(PurchaseAction.LOCKED_STREAK, locked.action)
        val otherMedal = CosmeticRules.plan(streak, emptySet(), emptySet(), setOf("streak_7"), points = 0)
        assertEquals(PurchaseAction.LOCKED_STREAK, otherMedal.action)
        val unlocked = CosmeticRules.plan(streak, emptySet(), emptySet(), setOf("streak_3"), points = 0)
        assertEquals(PurchaseAction.CLAIM_STREAK, unlocked.action)
        assertEquals(0, unlocked.price)
    }

    @Test
    fun `prices follow the approved tiers`() {
        fun priceOf(id: String) = CosmeticCatalog.byId.getValue(id).price
        assertEquals(50, priceOf("hat_street_beanie"))
        assertEquals(50, priceOf("hat_snapback"))
        assertEquals(120, priceOf("hat_arcane_wizard"))
        assertEquals(250, priceOf("hat_royal_crown"))
        assertEquals(50, priceOf("glasses_round"))
        assertEquals(120, priceOf("glasses_cyber_visor"))
        assertEquals(250, priceOf("glasses_monocle"))
        assertEquals(50, priceOf("frame_frostbite"))
        assertEquals(120, priceOf("frame_inferno"))
        assertEquals(250, priceOf("frame_golden_wing"))
        assertEquals(50, priceOf("bg_sky"))
        assertEquals(120, priceOf("bg_mountains"))
        assertEquals(250, priceOf("bg_confetti"))
    }

    @Test
    fun `every frame has a glow and free pick list follows used categories`() {
        for (item in CosmeticCatalog.frames + CosmeticCatalog.streakFrames) {
            assertTrue(item.id, item.glowColor != null)
            assertTrue(item.id, item.glowLevel >= 1)
        }
        assertEquals(2, CosmeticCatalog.byId.getValue("streak_30").glowLevel)
        assertEquals(3, CosmeticCatalog.byId.getValue("streak_100").glowLevel)
        assertEquals(
            listOf(CosmeticCategory.HAT, CosmeticCategory.FRAME, CosmeticCategory.BACKGROUND),
            CosmeticCatalog.unusedFreePickCategories(emptySet()),
        )
        assertEquals(
            listOf(CosmeticCategory.FRAME, CosmeticCategory.BACKGROUND),
            CosmeticCatalog.unusedFreePickCategories(setOf(CosmeticCategory.HAT)),
        )
        assertTrue(CosmeticCatalog.unusedFreePickCategories(setOf(CosmeticCategory.HAT, CosmeticCategory.FRAME, CosmeticCategory.BACKGROUND)).isEmpty())
        assertFalse(CosmeticCatalog.hatById.getValue("hat_gamer_headset").hidesTuft)
        assertTrue(CosmeticCatalog.hats.filterNot { it.id == "hat_gamer_headset" }.all { it.hidesTuft })
    }

    @Test
    fun `custom background ids are free-form and never a catalog item`() {
        assertTrue(CustomBackground.isCustomId("custom"))
        val id = CustomBackground.id(42L)
        assertTrue(CustomBackground.isCustomId(id))
        assertEquals(42L, CustomBackground.revision(id))
        assertFalse(CustomBackground.isCustomId("bg_sky"))
    }
}
