package com.example.game.survival

import com.example.game.core.BiomeType
import com.example.game.core.BuildingPlacement
import com.example.game.core.CraftingRecipe
import com.example.game.core.InventorySlot
import com.example.game.core.ItemCatalog
import com.example.game.core.PlayerState
import com.example.game.core.WeatherType
import kotlin.math.hypot

object SurvivalEngine {
    fun tick(
        player: PlayerState,
        biome: BiomeType,
        weather: WeatherType,
        ambientTempC: Float,
        buildings: List<BuildingPlacement>,
        dt: Float,
    ): PlayerState {
        if (player.isDead) return player
        val s = player.stats

        val sheltered = buildings.any {
            it.type.providesShelter && hypot(player.x - it.x, player.z - it.z) < 3.4f
        }
        val warm = buildings.any {
            it.type.providesWarmth && hypot(player.x - it.x, player.z - it.z) < 5.5f
        }

        val exertion = if (player.drivingVehicleId != null) {
            0.65f
        } else if (player.isSprinting && player.isMoving) {
            1.75f
        } else if (player.isMoving) {
            1.15f
        } else {
            0.75f
        }
        val newHunger = (s.hunger - 0.14f * exertion * dt).coerceIn(0f, 100f)
        val newThirst = (s.thirst - 0.21f * exertion * dt).coerceIn(0f, 100f)
        val newSleep = if (sheltered && !player.isMoving) {
            (s.sleep + 0.9f * dt).coerceIn(0f, 100f)
        } else {
            (s.sleep - 0.08f * exertion * dt).coerceIn(0f, 100f)
        }

        val recoveryFactor = ((newHunger / 100f) * 0.45f + (newThirst / 100f) * 0.45f + (newSleep / 100f) * 0.1f)
            .coerceIn(0.25f, 1f)
        val newStamina = if (player.isSprinting && player.isMoving && player.drivingVehicleId == null) {
            (s.stamina - 16f * dt).coerceIn(0f, 100f)
        } else {
            (s.stamina + 14f * recoveryFactor * dt).coerceIn(0f, 100f)
        }

        val effectiveAmbient = ambientTempC + (if (sheltered) 6f else 0f) + (if (warm) 14f else 0f)
        val targetBodyTemp = when {
            effectiveAmbient < 4f -> 36.6f - (4f - effectiveAmbient) * 0.28f
            effectiveAmbient > 32f -> 36.6f + (effectiveAmbient - 32f) * 0.22f
            else -> 36.6f
        }.coerceIn(31f, 40.5f)
        val newBodyTemp = s.bodyTempC + (targetBodyTemp - s.bodyTempC) * (0.12f * dt).coerceAtMost(1f)

        val rawRad = biome.baseRadRate + weather.radBonus
        val shelterFactor = if (sheltered) 0.35f else 1.0f
        val maskFactor = if (player.hasRadMask) (1f - (ItemCatalog.get("rad_mask")?.radMitigation ?: 0.7f)) else 1.0f
        val netRad = rawRad * shelterFactor * maskFactor
        val newRadiation = if (netRad > 0.12f) {
            (s.radiation + netRad * 0.45f * dt).coerceIn(0f, 100f)
        } else {
            (s.radiation - 0.15f * dt).coerceIn(0f, 100f)
        }

        var hpDelta = 0f
        if (newHunger <= 0f) hpDelta -= 1.8f
        if (newThirst <= 0f) hpDelta -= 2.4f
        if (newBodyTemp < 34.0f) hpDelta -= 1.6f
        if (newBodyTemp > 38.8f) hpDelta -= 1.3f
        if (newRadiation >= 40f) hpDelta -= (newRadiation - 35f) * 0.045f
        if (s.isBleeding) hpDelta -= 1.6f
        if (s.isInfected) hpDelta -= 1.0f
        if (s.isPoisoned) hpDelta -= 1.2f

        if (hpDelta == 0f && newHunger > 55f && newThirst > 55f && newRadiation < 15f && warm) {
            hpDelta = 1.2f
        } else if (hpDelta == 0f && newHunger > 65f && newThirst > 65f && newRadiation < 10f) {
            hpDelta = 0.45f
        }

        val newHp = (s.health + hpDelta * dt).coerceIn(0f, 100f)
        val dead = newHp <= 0f
        val stillSprinting = player.isSprinting && newStamina > 2f && !s.isFractured

        return player.copy(
            isSprinting = stillSprinting,
            isDead = dead,
            stats = s.copy(
                health = newHp,
                hunger = newHunger,
                thirst = newThirst,
                stamina = newStamina,
                sleep = newSleep,
                bodyTempC = newBodyTemp,
                radiation = newRadiation,
                isSheltered = sheltered,
                nearWarmth = warm,
            ),
        )
    }

    fun consumeItem(player: PlayerState, itemId: String): Pair<PlayerState, Boolean> {
        val def = ItemCatalog.get(itemId) ?: return player to false
        val s = player.stats
        return when {
            def.healthRestore > 0f || def.hungerRestore > 0f || def.thirstRestore > 0f ||
                def.radiationReduce != 0f || def.curesBleed || def.curesInfection || def.curesPoison || def.curesFracture -> {
                val poisonTriggered = (itemId == "dirty_water" || itemId == "raw_meat" || itemId == "raw_fish") && ((player.x.toInt() + s.thirst.toInt()) % 3 == 0)
                val nextStats = s.copy(
                    health = (s.health + def.healthRestore).coerceIn(0f, 100f),
                    hunger = (s.hunger + def.hungerRestore).coerceIn(0f, 100f),
                    thirst = (s.thirst + def.thirstRestore).coerceIn(0f, 100f),
                    radiation = (s.radiation - def.radiationReduce).coerceIn(0f, 100f),
                    sleep = (s.sleep + def.sleepRestore).coerceIn(0f, 100f),
                    isBleeding = if (def.curesBleed) false else s.isBleeding,
                    isInfected = if (def.curesInfection) false else s.isInfected,
                    isPoisoned = if (def.curesPoison) false else (s.isPoisoned || poisonTriggered),
                    isFractured = if (def.curesFracture) false else s.isFractured,
                )
                player.copy(stats = nextStats) to true
            }
            itemId == "rad_mask" -> player.copy(hasRadMask = true) to false
            itemId == "backpack" -> player.copy(hasReinforcedPack = true) to false
            def.meleeDamage > 0f -> player.copy(equippedItemId = itemId) to false
            else -> player to false
        }
    }

    fun canCraft(
        inventory: List<InventorySlot>,
        recipe: CraftingRecipe,
        unlockedTech: Set<String> = emptySet(),
        hasWorkbench: Boolean = true,
    ): Boolean {
        if (recipe.requiredTechId != null && recipe.requiredTechId !in unlockedTech) return false
        if (recipe.requiresWorkbench && !hasWorkbench) return false
        return recipe.ingredients.all { req ->
            inventory.sumOf { if (it.itemId == req.itemId) it.quantity else 0 } >= req.quantity
        }
    }

    fun addItem(inventory: List<InventorySlot>, itemId: String, quantity: Int): List<InventorySlot> {
        if (quantity <= 0) return inventory
        val mutable = inventory.toMutableList()
        val idx = mutable.indexOfFirst { it.itemId == itemId }
        val maxDur = ItemCatalog.get(itemId)?.maxDurability ?: 100
        if (idx >= 0) {
            val cur = mutable[idx]
            mutable[idx] = cur.copy(quantity = cur.quantity + quantity)
        } else {
            mutable.add(InventorySlot(itemId = itemId, quantity = quantity, durability = maxDur))
        }
        return mutable
    }

    fun removeItem(inventory: List<InventorySlot>, itemId: String, quantity: Int): List<InventorySlot> {
        var remaining = quantity
        val out = mutableListOf<InventorySlot>()
        for (slot in inventory) {
            if (slot.itemId == itemId && remaining > 0) {
                val take = minOf(slot.quantity, remaining)
                remaining -= take
                val left = slot.quantity - take
                if (left > 0) out.add(slot.copy(quantity = left))
            } else {
                out.add(slot)
            }
        }
        return out
    }

    fun degradeItem(inventory: List<InventorySlot>, itemId: String, amount: Int = 2): List<InventorySlot> {
        val idx = inventory.indexOfFirst { it.itemId == itemId }
        if (idx < 0) return inventory
        val mutable = inventory.toMutableList()
        val cur = mutable[idx]
        val nextDur = (cur.durability - amount).coerceAtLeast(1)
        mutable[idx] = cur.copy(durability = nextDur)
        return mutable
    }

    fun repairItemWithScrap(inventory: List<InventorySlot>, itemId: String): Pair<List<InventorySlot>, Boolean> {
        val idx = inventory.indexOfFirst { it.itemId == itemId }
        if (idx < 0) return inventory to false
        val maxDur = ItemCatalog.get(itemId)?.maxDurability ?: 100
        if (inventory[idx].durability >= maxDur) return inventory to false
        val scrapCount = inventory.sumOf { if (it.itemId == "scrap") it.quantity else 0 }
        if (scrapCount < 1) return inventory to false
        val afterScrap = removeItem(inventory, "scrap", 1).toMutableList()
        val newIdx = afterScrap.indexOfFirst { it.itemId == itemId }
        if (newIdx >= 0) afterScrap[newIdx] = afterScrap[newIdx].copy(durability = maxDur)
        return afterScrap to true
    }

    fun craft(
        inventory: List<InventorySlot>,
        recipe: CraftingRecipe,
        unlockedTech: Set<String> = emptySet(),
        hasWorkbench: Boolean = true,
    ): Pair<List<InventorySlot>, Boolean> {
        if (!canCraft(inventory, recipe, unlockedTech, hasWorkbench)) return inventory to false
        var updated = inventory
        recipe.ingredients.forEach { req -> updated = removeItem(updated, req.itemId, req.quantity) }
        updated = addItem(updated, recipe.outputItemId, recipe.outputQuantity)
        return updated to true
    }

    fun maxWeightKg(player: PlayerState): Float =
        25f + if (player.hasReinforcedPack) (ItemCatalog.get("backpack")?.carryBonusKg ?: 18f) else 0f

    data class RestResult(
        val allowed: Boolean,
        val reason: String,
        val player: PlayerState,
        val newDay: Int,
        val newTimeHours: Float,
    )

    fun restInBed(
        player: PlayerState,
        gameDay: Int,
        timeOfDayHours: Float,
        nightSiegeActive: Boolean,
        ambientRadRate: Float,
    ): RestResult {
        if (nightSiegeActive) {
            return RestResult(false, "Cerco Noturno ativo! Defenda a base antes de dormir.", player, gameDay, timeOfDayHours)
        }
        if (ambientRadRate >= 1.2f) {
            return RestResult(false, "Radiação alta demais para descansar com segurança.", player, gameDay, timeOfDayHours)
        }
        val isNightOrEvening = timeOfDayHours >= 18f || timeOfDayHours < 5.5f
        val nextDay = if (timeOfDayHours >= 18f) gameDay + 1 else gameDay
        val nextTime = if (isNightOrEvening) 6.0f else (timeOfDayHours + 4f).coerceAtMost(18.5f)
        val s = player.stats
        val restedStats = s.copy(
            sleep = (s.sleep + 68f).coerceIn(0f, 100f),
            health = (s.health + 24f).coerceIn(0f, 100f),
            stamina = 100f,
            hunger = (s.hunger - 12f).coerceIn(0f, 100f),
            thirst = (s.thirst - 14f).coerceIn(0f, 100f),
        )
        return RestResult(
            allowed = true,
            reason = if (isNightOrEvening) "Você descansou até o amanhecer (06:00)." else "Cochilo reparador concluído (+4h).",
            player = player.copy(stats = restedStats),
            newDay = nextDay,
            newTimeHours = nextTime,
        )
    }

    data class WallUpgradeResult(
        val success: Boolean,
        val buildings: List<BuildingPlacement>,
        val inventory: List<InventorySlot>,
        val message: String,
    )

    fun upgradeWall(
        buildings: List<BuildingPlacement>,
        wallId: String,
        inventory: List<InventorySlot>,
    ): WallUpgradeResult {
        val idx = buildings.indexOfFirst { it.id == wallId && it.type == com.example.game.core.BuildingType.WALL }
        if (idx < 0) return WallUpgradeResult(false, buildings, inventory, "Muro não encontrado.")
        val wall = buildings[idx]
        val cost = com.example.game.core.BuildingType.wallUpgradeCost(wall.level)
            ?: return WallUpgradeResult(false, buildings, inventory, "Muro já está no nível máximo (Aço Nv.3).")
        val hasMaterials = cost.all { req -> inventory.sumOf { if (it.itemId == req.itemId) it.quantity else 0 } >= req.quantity }
        if (!hasMaterials) {
            val need = cost.joinToString(", ") { "${it.quantity}x ${ItemCatalog.get(it.itemId)?.name ?: it.itemId}" }
            return WallUpgradeResult(false, buildings, inventory, "Faltam materiais: $need.")
        }
        var nextInv = inventory
        cost.forEach { req -> nextInv = removeItem(nextInv, req.itemId, req.quantity) }
        val nextLevel = wall.level + 1
        val nextHp = com.example.game.core.BuildingType.wallMaxHpForLevel(nextLevel)
        val updated = buildings.toMutableList()
        updated[idx] = wall.copy(level = nextLevel, hp = nextHp)
        val label = com.example.game.core.BuildingType.wallLabelForLevel(nextLevel)
        return WallUpgradeResult(true, updated, nextInv, "Evoluído para $label!")
    }
}
