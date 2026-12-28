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
import com.example.game.core.StealthStatus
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
        val invRes = CreatureAiEngine.tickAll(listOf(infected), farPlayer, 204901L, 12f, 0f, 15f, emptyList(), emptyList(), 0.2f, Random(1))
        assertEquals(CreatureState.INVESTIGATE, invRes.creatures.first().state)

        val nearPlayer = PlayerState(x = 15f, z = 0f)
        val deerRes = CreatureAiEngine.tickAll(listOf(deer), nearPlayer, 204901L, null, null, 0f, emptyList(), emptyList(), 0.2f, Random(1))
        assertEquals(CreatureState.FLEE, deerRes.creatures.first().state)

        val wolfRepel = CreatureAiEngine.tickAll(listOf(wolf), nearPlayer, 204901L, null, null, 0f, listOf(12f to 0f), emptyList(), 0.2f, Random(1))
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

    @Test
    fun `ranged weapons, workbench lock, durability wear and scrap repair work`() {
        val bow = ItemCatalog.get("bow")!!
        val pistol = ItemCatalog.get("pistol")!!
        assertEquals("arrow", bow.ammoItemId)
        assertTrue(bow.rangedDamage > 0f)
        assertEquals("ammo", pistol.ammoItemId)
        assertTrue(pistol.rangedDamage > bow.rangedDamage)

        val pistolRecipe = ItemCatalog.recipes.first { it.id == "craft_pistol" }
        val inv = listOf(InventorySlot("scrap", 10), InventorySlot("radio_chip", 2), InventorySlot("axe", 1, durability = 100))
        assertFalse(SurvivalEngine.canCraft(inv, pistolRecipe, hasWorkbench = false))
        assertTrue(SurvivalEngine.canCraft(inv, pistolRecipe, hasWorkbench = true))

        val worn = SurvivalEngine.degradeItem(inv, "axe", 35)
        assertEquals(65, worn.first { it.itemId == "axe" }.durability)
        val (repaired, ok) = SurvivalEngine.repairItemWithScrap(worn, "axe")
        assertTrue(ok)
        assertEquals(100, repaired.first { it.itemId == "axe" }.durability)
        assertEquals(9, repaired.first { it.itemId == "scrap" }.quantity)
    }

    @Test
    fun `military bunker landmarks, boss spawn and extended snapshot persist storage and hardcore`() {
        val sector = WorldGenerator.generateSector(204901L)
        val boss = sector.creatures.first { it.id == "bunker_boss" }
        assertEquals(240f, boss.hp, 0.01f)
        assertTrue(WorldGenerator.isNearBunkerGenerator(WorldGenerator.BUNKER_GEN_X, WorldGenerator.BUNKER_GEN_Z))
        assertTrue(WorldGenerator.isNearBunkerVault(WorldGenerator.BUNKER_VAULT_X, WorldGenerator.BUNKER_VAULT_Z))
        assertFalse(WorldGenerator.isNearBunkerVault(0f, 6f))

        val snap = WorldSnapshot(
            seed = 204901L,
            mode = GameMode.SOLO,
            gameDay = 4,
            timeOfDayHours = 22.0f,
            weather = WeatherType.STORM,
            weatherTimer = 18f,
            player = PlayerState(),
            inventory = listOf(InventorySlot("bow", 1), InventorySlot("arrow", 8)),
            depletedNodeIds = emptyMap(),
            buildings = listOf(
                BuildingPlacement("chest1", BuildingType.STORAGE_CHEST, 2f, 0f, 2f, 0f, 130f),
                BuildingPlacement("wb1", BuildingType.WORKBENCH, 5f, 0f, 2f, 0f, 150f),
            ),
            storage = listOf(InventorySlot("wood", 25), InventorySlot("ammo", 12)),
            bunkerState = com.example.game.core.BunkerState(generatorPowered = true, vaultOpened = true, bossDefeated = true),
            slotId = "solo_slot_2",
            isHardcore = true,
            savedAtEpochSec = 1700000000L,
            killsCount = 9,
            resourcesGatheredCount = 50,
        )
        val decoded = WorldSnapshotCodec.decode(WorldSnapshotCodec.encode(snap))
        assertEquals("solo_slot_2", decoded.slotId)
        assertTrue(decoded.isHardcore)
        assertTrue(decoded.bunkerState.generatorPowered)
        assertTrue(decoded.bunkerState.vaultOpened)
        assertTrue(decoded.bunkerState.bossDefeated)
        assertEquals(2, decoded.storage.size)
        assertEquals(25, decoded.storage.first { it.itemId == "wood" }.quantity)
        assertTrue(decoded.buildings.any { it.type == BuildingType.STORAGE_CHEST })
        assertTrue(decoded.buildings.any { it.type == BuildingType.WORKBENCH })
    }

    @Test
    fun `bed resting advances night to dawn and blocks during siege or high radiation`() {
        val tired = PlayerState(stats = PlayerStats(health = 60f, sleep = 20f, hunger = 80f, thirst = 80f))
        val siegeBlocked = SurvivalEngine.restInBed(tired, gameDay = 2, timeOfDayHours = 22.0f, nightSiegeActive = true, ambientRadRate = 0.0f)
        assertFalse(siegeBlocked.allowed)

        val radBlocked = SurvivalEngine.restInBed(tired, gameDay = 2, timeOfDayHours = 22.0f, nightSiegeActive = false, ambientRadRate = 1.5f)
        assertFalse(radBlocked.allowed)

        val rested = SurvivalEngine.restInBed(tired, gameDay = 2, timeOfDayHours = 22.5f, nightSiegeActive = false, ambientRadRate = 0.1f)
        assertTrue(rested.allowed)
        assertEquals(3, rested.newDay)
        assertEquals(6.0f, rested.newTimeHours, 0.01f)
        assertTrue(rested.player.stats.sleep > tired.stats.sleep)
        assertTrue(rested.player.stats.health > tired.stats.health)
        assertTrue(rested.player.stats.hunger < tired.stats.hunger)
    }

    @Test
    fun `wall upgrade progresses from level 1 to 2 to 3 and caps at max`() {
        val wall = BuildingPlacement("w1", BuildingType.WALL, 0f, 0f, 0f, 0f, hp = BuildingType.wallMaxHpForLevel(1), level = 1)
        val inv = listOf(InventorySlot("stone", 20), InventorySlot("scrap", 20), InventorySlot("wood", 20))

        val up2 = SurvivalEngine.upgradeWall(listOf(wall), "w1", inv)
        assertTrue(up2.success)
        assertEquals(2, up2.buildings.first().level)
        assertTrue(up2.buildings.first().hp > wall.hp)

        val up3 = SurvivalEngine.upgradeWall(up2.buildings, "w1", up2.inventory)
        assertTrue(up3.success)
        assertEquals(3, up3.buildings.first().level)
        assertTrue(up3.buildings.first().hp > up2.buildings.first().hp)

        val capped = SurvivalEngine.upgradeWall(up3.buildings, "w1", up3.inventory)
        assertFalse(capped.success)
    }

    @Test
    fun `spike traps damage hostiles, acid spitter fires projectiles, and dodge grants iframes`() {
        val trap = BuildingPlacement("tr1", BuildingType.SPIKE_TRAP, 0f, 0f, 0f, 0f, hp = 120f)
        val zombie = CreatureEntity("z1", CreatureType.INFECTED, 0.5f, 0f, 0f, 0.5f, 0f, 0f, CreatureType.INFECTED.maxHp)
        val dodgingPlayer = PlayerState(x = 1.0f, z = 0f, dodgeTimer = 0.2f)

        val trapRes = CreatureAiEngine.tickAll(listOf(zombie), dodgingPlayer, 204901L, null, null, 0f, emptyList(), listOf(trap), 0.5f, Random(7))
        assertTrue(trapRes.trapHits > 0)
        assertTrue(trapRes.creatures.first().hp < CreatureType.INFECTED.maxHp)
        assertTrue(trapRes.updatedBuildings.first().hp < trap.hp)
        assertEquals(0f, trapRes.damageToPlayer, 0.001f)

        val spitter = CreatureEntity(
            id = "sp1",
            type = CreatureType.ACID_SPITTER,
            x = 8f, y = 0f, z = 0f,
            homeX = 8f, homeZ = 0f,
            rotationY = 0f,
            hp = CreatureType.ACID_SPITTER.maxHp,
            state = CreatureState.CHASE,
            suspicion = 1f,
            attackCooldown = 0f,
        )
        val targetPlayer = PlayerState(x = 0f, z = 0f)
        val spitRes = CreatureAiEngine.tickAll(listOf(spitter), targetPlayer, 204901L, null, null, 0f, emptyList(), emptyList(), 0.2f, Random(3))
        assertTrue(spitRes.spawnedProjectiles.any { it.isEnemy && it.isAcid })
    }

    @Test
    fun `weekly challenges rotate deterministically, normalize by week, and persist with hospital state`() {
        val weekA = "2026-W52"
        val ch1 = com.example.game.core.WeeklyChallenges.challengesForWeek(weekA)
        val ch2 = com.example.game.core.WeeklyChallenges.challengesForWeek(weekA)
        assertEquals(3, ch1.size)
        assertEquals(ch1.map { it.id }, ch2.map { it.id })

        val oldProgress = com.example.game.core.WeeklyProgress(
            weekKey = "2026-W51",
            weeklyKills = 9,
            weeklyBuilds = 4,
            startDay = 1,
            claimedChallengeIds = setOf("wk_kill_6"),
            unlockedBadges = setOf(com.example.game.core.BadgeDef.CLINIC_HERO.id),
            weeklyScore = 150,
        )
        val normalized = com.example.game.core.WeeklyChallenges.normalizeForWeek(oldProgress, weekA, currentDay = 4)
        assertEquals(weekA, normalized.weekKey)
        assertEquals(0, normalized.weeklyKills)
        assertEquals(0, normalized.weeklyScore)
        assertTrue(com.example.game.core.BadgeDef.CLINIC_HERO.id in normalized.unlockedBadges)

        val sector = WorldGenerator.generateSector(204901L)
        val hospitalBoss = sector.creatures.first { it.id == "hospital_boss" }
        assertEquals(210f, hospitalBoss.hp, 0.01f)
        assertTrue(WorldGenerator.isNearHospitalCache(WorldGenerator.HOSPITAL_CACHE_X, WorldGenerator.HOSPITAL_CACHE_Z))

        val snap = WorldSnapshot(
            seed = 204901L,
            mode = GameMode.SOLO,
            gameDay = 4,
            timeOfDayHours = 10f,
            weather = WeatherType.THUNDERSTORM,
            weatherTimer = 25f,
            player = PlayerState(),
            inventory = emptyList(),
            depletedNodeIds = emptyMap(),
            buildings = listOf(BuildingPlacement("w1", BuildingType.WALL, 0f, 0f, 0f, 0f, 260f, level = 3)),
            hospitalState = com.example.game.core.HospitalState(bossDefeated = true, cacheLooted = true),
            weeklyProgress = oldProgress.copy(weekKey = weekA),
            savedAtEpochSec = 1700000000L,
            killsCount = 12,
            resourcesGatheredCount = 30,
        )
        val decoded = WorldSnapshotCodec.decode(WorldSnapshotCodec.encode(snap))
        assertEquals(3, decoded.buildings.first().level)
        assertEquals(WeatherType.THUNDERSTORM, decoded.weather)
        assertTrue(decoded.hospitalState.bossDefeated)
        assertTrue(decoded.hospitalState.cacheLooted)
        assertEquals(weekA, decoded.weeklyProgress.weekKey)
        assertEquals(150, decoded.weeklyProgress.weeklyScore)
        assertTrue(com.example.game.core.BadgeDef.CLINIC_HERO.id in decoded.weeklyProgress.unlockedBadges)
    }

    @Test
    fun `calm exploration keeps spawn area free of hostile creatures`() {
        val sector = WorldGenerator.generateSector(204901L)
        val nearHostiles = sector.creatures.filter { c ->
            !c.type.isPassive && kotlin.math.hypot(c.x - 0f, c.z - 6f) < 30f
        }
        assertTrue("Expected zero hostiles within 30m of spawn, found: ${nearHostiles.map { it.type }}", nearHostiles.isEmpty())
        assertTrue("Expected peaceful deer in world", sector.creatures.any { it.type == CreatureType.DEER })
    }

    @Test
    fun `vision cone keeps player HIDDEN behind creature and raises suspicion to CAUTION then DANGER in front`() {
        // Creature facing +Z (rotationY = 0f) at origin
        val guard = CreatureEntity("g1", CreatureType.INFECTED, 0f, 0f, 0f, 0f, 0f, 0f, CreatureType.INFECTED.maxHp)

        // Player standing silently behind creature (-Z, dist = 8m > 3.5m proximity threshold)
        val behindPlayer = PlayerState(x = 0f, z = -8f, isCrouching = true)
        val behindRes = CreatureAiEngine.tickAll(listOf(guard), behindPlayer, 204901L, null, null, 0f, emptyList(), emptyList(), 0.5f, Random(1))
        assertEquals(CreatureState.PATROL, behindRes.creatures.first().state)
        assertEquals(StealthStatus.HIDDEN, behindRes.stealthStatus)
        assertEquals(0f, behindRes.creatures.first().suspicion, 0.001f)

        // Player walks directly in front of creature (+Z, dist = 7m) -> SUSPICIOUS / CAUTION
        val frontPlayer = PlayerState(x = 0f, z = 7f, isCrouching = false)
        val cautionRes = CreatureAiEngine.tickAll(listOf(guard), frontPlayer, 204901L, null, null, 0f, emptyList(), emptyList(), 0.45f, Random(1))
        assertEquals(CreatureState.SUSPICIOUS, cautionRes.creatures.first().state)
        assertEquals(StealthStatus.CAUTION, cautionRes.stealthStatus)
        assertTrue(cautionRes.creatures.first().suspicion in 0.15f..0.99f)

        // Continued exposure pushes suspicion to 1.0 -> CHASE / DANGER
        var cur = cautionRes.creatures
        var latestStatus = cautionRes.stealthStatus
        repeat(4) {
            val next = CreatureAiEngine.tickAll(cur, frontPlayer, 204901L, null, null, 0f, emptyList(), emptyList(), 0.45f, Random(1))
            cur = next.creatures
            latestStatus = next.stealthStatus
        }
        assertEquals(CreatureState.CHASE, cur.first().state)
        assertEquals(StealthStatus.DANGER, latestStatus)
    }
}
