package com.example

import com.example.game.ai.CreatureAiEngine
import com.example.game.core.BiomeType
import com.example.game.core.BuildingPlacement
import com.example.game.core.BuildingType
import com.example.game.core.CreatureEntity
import com.example.game.core.CreatureState
import com.example.game.core.CreatureType
import com.example.game.core.GameMode
import com.example.game.core.GameUiState
import com.example.game.core.InventorySlot
import com.example.game.core.ItemCatalog
import com.example.game.core.PlayerState
import com.example.game.core.PlayerStats
import com.example.game.core.QuestCatalog
import com.example.game.core.VehicleEntity
import com.example.game.core.VehicleType
import com.example.game.core.WeatherType
import com.example.game.core.WorldSnapshot
import com.example.game.electricity.PowerGridSystem
import com.example.game.persistence.WorldSnapshotCodec
import com.example.game.survival.SurvivalEngine
import com.example.game.vehicles.VehicleSystem
import com.example.game.world.WeatherSystem
import com.example.game.world.WorldGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AfterfallSystemsTest {

    @Test
    fun `world generation is deterministic for the same seed and chunks align`() {
        val a = WorldGenerator.generateSector(204901L)
        val b = WorldGenerator.generateSector(204901L)
        val c = WorldGenerator.generateSector(999111L)

        assertEquals(a.resources.size, b.resources.size)
        assertEquals(a.vehicles.size, b.vehicles.size)
        assertEquals(a.npcs.size, b.npcs.size)
        assertEquals(WorldGenerator.heightAt(12.5f, -8.3f, 204901L), WorldGenerator.heightAt(12.5f, -8.3f, 204901L), 0.0001f)
        assertTrue(WorldGenerator.heightAt(12.5f, -8.3f, 204901L) != WorldGenerator.heightAt(12.5f, -8.3f, c.seed))
        assertEquals(WorldGenerator.ChunkCoord(0, 0), WorldGenerator.chunkCoordAt(10f, 10f))
        assertEquals(WorldGenerator.ChunkCoord(-1, -1), WorldGenerator.chunkCoordAt(-1f, -1f))
    }

    @Test
    fun `survival engine drains needs, mitigates radiation, and splint cures fracture`() {
        val start = PlayerState(x = 52f, z = -48f, isMoving = true, isSprinting = true)
        val unmasked = SurvivalEngine.tick(start, BiomeType.RAD_ZONE, WeatherType.RAD_STORM, 20f, emptyList(), 5f)
        val masked = SurvivalEngine.tick(start.copy(hasRadMask = true), BiomeType.RAD_ZONE, WeatherType.RAD_STORM, 20f, emptyList(), 5f)

        assertTrue(unmasked.stats.hunger < start.stats.hunger)
        assertTrue(masked.stats.radiation < unmasked.stats.radiation)

        val fractured = PlayerState(stats = PlayerStats(isFractured = true, health = 60f))
        val (cured, consumed) = SurvivalEngine.consumeItem(fractured, "splint")
        assertTrue(consumed)
        assertFalse(cured.stats.isFractured)
    }

    @Test
    fun `shelter and campfire protect player warmth and regenerate health`() {
        val camp = listOf(
            BuildingPlacement("t1", BuildingType.TENT, 0f, 0f, 0f, 0f, 100f),
            BuildingPlacement("f1", BuildingType.CAMPFIRE, 1.5f, 0f, 0f, 0f, 100f),
        )
        val coldPlayer = PlayerState(x = 0.5f, z = 0.5f, stats = PlayerStats(health = 70f, hunger = 80f, thirst = 80f, bodyTempC = 35.5f))
        val updated = SurvivalEngine.tick(coldPlayer, BiomeType.FOREST, WeatherType.EXTREME_COLD, -6f, camp, 4f)
        assertTrue(updated.stats.isSheltered)
        assertTrue(updated.stats.nearWarmth)
        assertTrue(updated.stats.health > coldPlayer.stats.health)
    }

    @Test
    fun `crafting respects tech tree locks`() {
        val inv = listOf(InventorySlot("bandage", 2), InventorySlot("antirad", 1))
        val medkitRecipe = ItemCatalog.recipes.first { it.id == "craft_medkit" }

        assertFalse(SurvivalEngine.canCraft(inv, medkitRecipe, emptySet()))
        assertTrue(SurvivalEngine.canCraft(inv, medkitRecipe, setOf("tech_medkit_adv")))
        val (nextInv, ok) = SurvivalEngine.craft(inv, medkitRecipe, setOf("tech_medkit_adv"))
        assertTrue(ok)
        assertEquals(1, nextInv.first { it.itemId == "medkit" }.quantity)
    }

    @Test
    fun `power grid charges battery by solar day and sustains floodlight at night`() {
        val buildings = listOf(
            BuildingPlacement("s1", BuildingType.SOLAR_PANEL, 0f, 0f, 0f, 0f, 100f),
            BuildingPlacement("b1", BuildingType.BATTERY, 2f, 0f, 0f, 0f, 100f, energyStored = 20f),
            BuildingPlacement("l1", BuildingType.FLOODLIGHT, 4f, 0f, 0f, 0f, 100f),
        )
        val noon = PowerGridSystem.tick(buildings, 12f, 2f)
        assertTrue(noon.gridState.gridPowered)
        assertTrue(noon.gridState.batteryCharge > 20f)

        val night = PowerGridSystem.tick(noon.buildings, 2f, 2f)
        assertTrue(night.gridState.gridPowered)
        assertTrue(night.gridState.batteryCharge < noon.gridState.batteryCharge)
    }

    @Test
    fun `vehicle system drives, consumes fuel, repairs and refuels`() {
        val pickup = VehicleEntity("v1", VehicleType.PICKUP, 0f, 0f, 14f, 0f, fuel = 50f, hp = 80f)
        val driven = VehicleSystem.tickDrive(pickup, 1f, 0.2f, 204901L, 0.5f) { _, _ -> false }
        assertTrue(driven.vehicle.z > pickup.z)
        assertTrue(driven.vehicle.fuel < pickup.fuel)

        val refueled = VehicleSystem.refuel(driven.vehicle, 30f)
        assertTrue(refueled.fuel > driven.vehicle.fuel)
        val repaired = VehicleSystem.repair(refueled, 40f)
        assertTrue(repaired.hp > pickup.hp)
    }

    @Test
    fun `creature AI supports passive deer flee and floodlight predator repulsion`() {
        val infected = CreatureEntity("c1", CreatureType.INFECTED, 10f, 0f, 0f, 10f, 0f, 0f, CreatureType.INFECTED.maxHp)
        val deer = CreatureEntity("d1", CreatureType.DEER, 10f, 0f, 0f, 10f, 0f, 0f, CreatureType.DEER.maxHp)
        val wolf = CreatureEntity("w1", CreatureType.WOLF, 10f, 0f, 0f, 10f, 0f, 0f, CreatureType.WOLF.maxHp)

        val farPlayer = PlayerState(x = 40f, z = 0f)
        val invRes = CreatureAiEngine.tickAll(listOf(infected), farPlayer, 204901L, 12f, 0f, 15f, emptyList(), 0.2f, Random(1))
        assertEquals(CreatureState.INVESTIGATE, invRes.creatures.first().state)

        val nearPlayer = PlayerState(x = 15f, z = 0f)
        val deerRes = CreatureAiEngine.tickAll(listOf(deer), nearPlayer, 204901L, null, null, 0f, emptyList(), 0.2f, Random(1))
        assertEquals(CreatureState.FLEE, deerRes.creatures.first().state)

        val wolfRepel = CreatureAiEngine.tickAll(listOf(wolf), nearPlayer, 204901L, null, null, 0f, listOf(12f to 0f), 0.2f, Random(1))
        assertEquals(CreatureState.FLEE, wolfRepel.creatures.first().state)
    }

    @Test
    fun `extended world snapshot encodes and decodes vehicles, tech and reputation`() {
        val snap = WorldSnapshot(
            seed = 777123L,
            mode = GameMode.SOLO,
            gameDay = 5,
            timeOfDayHours = 21.5f,
            weather = WeatherType.RAIN,
            weatherTimer = 42.5f,
            player = PlayerState(x = 14.2f, y = 1.5f, z = -9.8f, hasRadMask = true, equippedItemId = "spear", stats = PlayerStats(isFractured = true)),
            inventory = listOf(InventorySlot("wood", 12), InventorySlot("blueprint", 1)),
            depletedNodeIds = mapOf("res_1" to 15.0f),
            buildings = listOf(BuildingPlacement("g1", BuildingType.GENERATOR, 2f, 0f, 3f, 0.5f, 150f, fuelSeconds = 110f)),
            vehicles = listOf(VehicleEntity("v1", VehicleType.MOTORCYCLE, 8f, 0f, 12f, 1.1f, fuel = 42f, hp = 95f)),
            unlockedTechIds = setOf("tech_solar", "tech_battery"),
            reputation = 34,
            savedAtEpochSec = 1700000000L,
            killsCount = 7,
            resourcesGatheredCount = 41,
        )
        val decoded = WorldSnapshotCodec.decode(WorldSnapshotCodec.encode(snap))

        assertEquals(snap.reputation, decoded.reputation)
        assertEquals(snap.unlockedTechIds, decoded.unlockedTechIds)
        assertEquals(1, decoded.vehicles.size)
        assertEquals(VehicleType.MOTORCYCLE, decoded.vehicles.first().type)
        assertEquals(110f, decoded.buildings.first().fuelSeconds, 0.01f)
        assertTrue(decoded.player.stats.isFractured)
        assertEquals("21:30", WeatherSystem.formatClock(decoded.timeOfDayHours))
    }

    @Test
    fun `multiplayer anti-cheat validates speed, stale sequence, bounds and range`() {
        val prev = com.example.game.multiplayer.NetPlayerTransform("p1", 0f, 0f, 0f, 0f, 10L)
        val valid = com.example.game.multiplayer.NetPlayerTransform("p1", 0.4f, 0f, 0f, 0f, 11L)
        val speedHack = com.example.game.multiplayer.NetPlayerTransform("p1", 12f, 0f, 0f, 0f, 12L)
        val stale = com.example.game.multiplayer.NetPlayerTransform("p1", 0.1f, 0f, 0f, 0f, 9L)
        val oob = com.example.game.multiplayer.NetPlayerTransform("p1", 999f, 0f, 0f, 0f, 13L)

        assertTrue(com.example.game.multiplayer.AntiCheatValidator.validateMovement(prev, valid, 0.05f).accepted)
        assertEquals("speed_exceeded", com.example.game.multiplayer.AntiCheatValidator.validateMovement(prev, speedHack, 0.05f).reason)
        assertEquals("stale_sequence", com.example.game.multiplayer.AntiCheatValidator.validateMovement(prev, stale, 0.05f).reason)
        assertEquals("out_of_bounds", com.example.game.multiplayer.AntiCheatValidator.validateMovement(prev, oob, 50f).reason)
        assertTrue(com.example.game.multiplayer.AntiCheatValidator.validateInteractionRange(0f, 0f, 3.2f, 1.0f).accepted)
        assertFalse(com.example.game.multiplayer.AntiCheatValidator.validateInteractionRange(0f, 0f, 8.0f, 0f).accepted)
    }

    @Test
    fun `multiplayer interest manager filters by chunk radius and packet codec roundtrips`() {
        val viewer = com.example.game.multiplayer.NetPlayerTransform("v", 0f, 0f, 0f, 0f, 1L)
        val near = com.example.game.multiplayer.NetPlayerTransform("n", 30f, 0f, 20f, 0.5f, 2L)
        val far = com.example.game.multiplayer.NetPlayerTransform("f", 210f, 0f, -180f, 0f, 3L)

        val visible = com.example.game.multiplayer.InterestManager.filterVisible(viewer.x, viewer.z, listOf(near, far))
        assertEquals(1, visible.size)
        assertEquals("n", visible.first().playerId)

        val decoded = com.example.game.multiplayer.PacketCodec.decodeTransform(com.example.game.multiplayer.PacketCodec.encodeTransform(near))
        assertEquals(near.playerId, decoded.playerId)
        assertEquals(near.sequence, decoded.sequence)
        assertEquals(near.x, decoded.x, 0.01f)
    }

    @Test
    fun `fishing spot detection and fish or egg cooking recipes work`() {
        assertTrue(WorldGenerator.isNearFishingSpot(WorldGenerator.FISHING_DOCK_X, WorldGenerator.FISHING_DOCK_Z))
        assertFalse(WorldGenerator.isNearFishingSpot(0f, 6f))

        val rodRecipe = ItemCatalog.recipes.first { it.id == "craft_fishing_rod" }
        val fishRecipe = ItemCatalog.recipes.first { it.id == "craft_cooked_fish" }
        val eggRecipe = ItemCatalog.recipes.first { it.id == "craft_boiled_egg" }

        val inv = listOf(InventorySlot("wood", 5), InventorySlot("scrap", 2), InventorySlot("raw_fish", 1), InventorySlot("egg", 2))
        val (afterRod, okRod) = SurvivalEngine.craft(inv, rodRecipe)
        assertTrue(okRod)
        assertTrue(afterRod.any { it.itemId == "fishing_rod" })
        assertTrue(SurvivalEngine.craft(afterRod, fishRecipe).second)
        assertTrue(SurvivalEngine.craft(afterRod, eggRecipe).second)
    }

    @Test
    fun `quest catalog evaluates milestones and snapshot persists quests, coop, fish and biomes`() {
        val state = GameUiState(
            resourcesGatheredCount = 10,
            fishCaughtCount = 2,
            buildings = listOf(BuildingPlacement("coop1", BuildingType.COOP, 0f, 0f, 0f, 0f, 110f, cropProgress = 0.7f)),
            visitedBiomes = setOf(BiomeType.ROAD, BiomeType.VILLAGE),
            claimedQuestIds = setOf("q_gather_resources"),
        )
        val evaluated = QuestCatalog.evaluate(state).associateBy { it.quest.id }
        assertTrue(evaluated.getValue("q_gather_resources").isClaimed)
        assertTrue(evaluated.getValue("q_build_food_station").canClaim)
        assertTrue(evaluated.getValue("q_catch_fish").canClaim)
        assertTrue(evaluated.getValue("q_visit_village").canClaim)
        assertFalse(evaluated.getValue("q_research_tech").isCompleted)
        assertTrue(QuestCatalog.nextWaypoint(state) != null)

        val snap = WorldSnapshot(
            seed = 204901L,
            mode = GameMode.SOLO,
            gameDay = 2,
            timeOfDayHours = 12f,
            weather = WeatherType.CLEAR,
            weatherTimer = 30f,
            player = PlayerState(),
            inventory = listOf(InventorySlot("raw_fish", 2), InventorySlot("egg", 3)),
            depletedNodeIds = emptyMap(),
            buildings = state.buildings,
            claimedQuestIds = state.claimedQuestIds,
            visitedBiomes = state.visitedBiomes,
            fishCaughtCount = state.fishCaughtCount,
            savedAtEpochSec = 1700000000L,
            killsCount = 0,
            resourcesGatheredCount = 10,
        )
        val decoded = WorldSnapshotCodec.decode(WorldSnapshotCodec.encode(snap))
        assertEquals(snap.claimedQuestIds, decoded.claimedQuestIds)
        assertEquals(snap.visitedBiomes, decoded.visitedBiomes)
        assertEquals(2, decoded.fishCaughtCount)
        assertEquals(BuildingType.COOP, decoded.buildings.first().type)
        assertEquals(0.7f, decoded.buildings.first().cropProgress, 0.01f)
    }
}
