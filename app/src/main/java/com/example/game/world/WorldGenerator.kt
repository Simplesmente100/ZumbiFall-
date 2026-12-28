package com.example.game.world

import com.example.game.core.BiomeType
import com.example.game.core.BuildingPlacement
import com.example.game.core.BuildingType
import com.example.game.core.CreatureEntity
import com.example.game.core.CreatureType
import com.example.game.core.NpcEntity
import com.example.game.core.NpcRole
import com.example.game.core.ResourceType
import com.example.game.core.RuinStructure
import com.example.game.core.VehicleEntity
import com.example.game.core.VehicleType
import com.example.game.core.WorldResourceNode
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * Deterministic seeded procedural world generator supporting dynamic 48x48m chunk streaming
 * across an expanded 480m x 480m navigable region (-240..+240), structured to scale cleanly
 * outward to 2km x 2km or 8km x 8km.
 */
object WorldGenerator {
    const val WORLD_HALF_EXTENT = 240f
    const val CHUNK_SIZE = 48f
    const val WATER_LEVEL = -1.25f

    data class ChunkCoord(val cx: Int, val cz: Int)

    data class GeneratedSector(
        val seed: Long,
        val resources: List<WorldResourceNode>,
        val ruins: List<RuinStructure>,
        val creatures: List<CreatureEntity>,
        val initialCampBuildings: List<BuildingPlacement>,
        val vehicles: List<VehicleEntity>,
        val npcs: List<NpcEntity>,
    )

    fun chunkCoordAt(x: Float, z: Float): ChunkCoord =
        ChunkCoord(floor(x / CHUNK_SIZE).toInt(), floor(z / CHUNK_SIZE).toInt())

    fun heightAt(x: Float, z: Float, seed: Long): Float {
        val s1 = (seed % 997L) * 0.013f
        val s2 = (seed % 541L) * 0.019f

        val h1 = sin(x * 0.026f + s1) * cos(z * 0.024f - s2) * 3.8f
        val h2 = sin((x * 0.068f - z * 0.055f) + s2) * 1.25f
        val h3 = cos((x + z) * 0.12f + s1) * 0.38f
        var h = h1 + h2 + h3

        // Northern & far-west mountain ridges
        val mtnDist = hypot(x + 115f, z - 125f)
        if (mtnDist < 95f) {
            val m = 1f - mtnDist / 95f
            h += m * m * 14f
        }

        // Flatten main highway corridor along roadCenterX(z)
        val roadDist = abs(x - roadCenterX(z, seed))
        if (roadDist < 9.0f) {
            val blend = ((roadDist - 4.2f) / 4.8f).coerceIn(0f, 1f)
            h = h * blend + 0.15f * (1f - blend)
        }

        // Flatten spawn camp clearing around (0, 6)
        val spawnDist = hypot(x, z - 6f)
        if (spawnDist < 14f) {
            val blend = ((spawnDist - 7f) / 7f).coerceIn(0f, 1f)
            h = h * blend + 0.2f * (1f - blend)
        }

        // Flatten Survivor Village clearing (-48, -10)
        val villageDist = hypot(x + 48f, z + 10f)
        if (villageDist < 18f) {
            val blend = ((villageDist - 10f) / 8f).coerceIn(0f, 1f)
            h = h * blend + 0.3f * (1f - blend)
        }

        // Flatten Military Bunker clearing (92, 82)
        val milDist = hypot(x - 92f, z - 82f)
        if (milDist < 22f) {
            val blend = ((milDist - 14f) / 8f).coerceIn(0f, 1f)
            h = h * blend + 0.4f * (1f - blend)
        }

        // Flatten Abandoned Hospital clearing (-76, 52)
        val hospDist = hypot(x + 76f, z - 52f)
        if (hospDist < 22f) {
            val blend = ((hospDist - 13f) / 9f).coerceIn(0f, 1f)
            h = h * blend + 0.35f * (1f - blend)
        }

        // Carve contaminated lake basin in the southwest quadrant
        val lakeDist = hypot(x + 36f, z + 34f)
        if (lakeDist < 26f) {
            val depth = (1f - lakeDist / 26f)
            h -= depth * depth * 3.8f
        }

        // Gentle border ridge near WORLD_HALF_EXTENT
        val edge = maxOf(abs(x), abs(z))
        if (edge > WORLD_HALF_EXTENT - 24f) {
            val rise = (edge - (WORLD_HALF_EXTENT - 24f)) / 24f
            h += rise * rise * 7.5f
        }

        return h
    }

    fun roadCenterX(z: Float, seed: Long): Float {
        val phase = (seed % 313L) * 0.02f
        return sin(z * 0.026f + phase) * 12.0f
    }

    fun biomeAt(x: Float, z: Float, seed: Long): BiomeType {
        val roadDist = abs(x - roadCenterX(z, seed))
        if (roadDist < 4.6f) return BiomeType.ROAD

        if (hypot(x + 48f, z + 10f) < 22f) return BiomeType.VILLAGE
        if (hypot(x - 92f, z - 82f) < 34f) return BiomeType.MILITARY
        if (hypot(x + 76f, z - 52f) < 28f) return BiomeType.HOSPITAL
        if (hypot(x - 14f, z + 52f) < 20f) return BiomeType.GAS_STATION
        if (hypot(x + 36f, z + 34f) < 24f) return BiomeType.LAKE
        if (hypot(x - 52f, z + 48f) < 32f) return BiomeType.RAD_ZONE
        if (hypot(x + 115f, z - 125f) < 62f) return BiomeType.MOUNTAIN
        if (x > 16f && z > 10f) return BiomeType.RUINS
        if (x < -14f && z > 14f) return BiomeType.FARM
        return BiomeType.FOREST
    }

    const val LAKE_CENTER_X = -36f
    const val LAKE_CENTER_Z = -34f
    const val FISHING_DOCK_X = -18f
    const val FISHING_DOCK_Z = -22f
    const val BUNKER_GEN_X = 87f
    const val BUNKER_GEN_Z = 82f
    const val BUNKER_VAULT_X = 95f
    const val BUNKER_VAULT_Z = 84f
    const val HOSPITAL_CENTER_X = -76f
    const val HOSPITAL_CENTER_Z = 52f
    const val HOSPITAL_CACHE_X = -72f
    const val HOSPITAL_CACHE_Z = 56f

    fun isInRadiationZone(x: Float, z: Float): Boolean =
        hypot(x - 52f, z + 48f) < 31f

    fun isNearFishingSpot(x: Float, z: Float): Boolean {
        val distLake = hypot(x - LAKE_CENTER_X, z - LAKE_CENTER_Z)
        val distDock = hypot(x - FISHING_DOCK_X, z - FISHING_DOCK_Z)
        return distDock < 5.5f || distLake in 11f..27.5f
    }

    fun isNearBunkerGenerator(x: Float, z: Float): Boolean =
        hypot(x - BUNKER_GEN_X, z - BUNKER_GEN_Z) < 4.2f

    fun isNearBunkerVault(x: Float, z: Float): Boolean =
        hypot(x - BUNKER_VAULT_X, z - BUNKER_VAULT_Z) < 4.2f

    fun isNearHospitalCache(x: Float, z: Float): Boolean =
        hypot(x - HOSPITAL_CACHE_X, z - HOSPITAL_CACHE_Z) < 4.2f

    fun generateSector(seed: Long): GeneratedSector {
        val rng = Random(seed)
        val resources = mutableListOf<WorldResourceNode>()
        val ruins = mutableListOf<RuinStructure>()
        val creatures = mutableListOf<CreatureEntity>()

        // Urban ruins, Industrial Rad Zone, Abandoned Farm, Military Bunker, Gas Station, Village walls
        val ruinSpecs = listOf(
            // Urban ruins (SE)
            floatArrayOf(26f, 22f, 8f, 9f, 7f, 0.0f, 0f),
            floatArrayOf(40f, 18f, 10f, 13f, 8f, 0.15f, 0f),
            floatArrayOf(30f, 40f, 9f, 7f, 9f, -0.1f, 0f),
            floatArrayOf(48f, 36f, 11f, 11f, 8f, 0.25f, 0f),
            floatArrayOf(22f, 54f, 7f, 6f, 6f, 0.05f, 0f),
            // Industrial radiation zone silos/plants (NE)
            floatArrayOf(48f, -40f, 6f, 14f, 6f, 0f, 1f),
            floatArrayOf(60f, -52f, 9f, 9f, 6f, 0.4f, 1f),
            floatArrayOf(40f, -58f, 5f, 12f, 5f, 0.2f, 1f),
            // Farm barn & silo (NW)
            floatArrayOf(-32f, 28f, 10f, 5.5f, 7f, 0.12f, 0f),
            floatArrayOf(-44f, 22f, 4f, 8.5f, 4f, 0f, 0f),
            // Gas station (N highway)
            floatArrayOf(18f, -52f, 9f, 4.2f, 6f, 0.05f, 0f),
            // Military Base / Bunker (far SE)
            floatArrayOf(92f, 76f, 14f, 6.2f, 8f, 0f, 2f),
            floatArrayOf(108f, 88f, 7f, 10f, 7f, 0.1f, 2f),
            floatArrayOf(78f, 94f, 10f, 5.5f, 6f, -0.15f, 2f),
            // Abandoned Hospital complex (SW/W)
            floatArrayOf(-76f, 45f, 15f, 8.8f, 9f, 0.08f, 1f),
            floatArrayOf(-88f, 56f, 6f, 6.2f, 10f, -0.05f, 0f),
            // Survivor Village shelters (W)
            floatArrayOf(-56f, -14f, 6f, 4.0f, 5f, 0.2f, 0f),
            floatArrayOf(-42f, -2f, 5f, 3.8f, 4.5f, -0.1f, 0f),
            // Roadside ruin
            floatArrayOf(-16f, -12f, 6f, 4.2f, 5f, -0.2f, 0f),
        )
        ruinSpecs.forEachIndexed { idx, s ->
            val rx = s[0]; val rz = s[1]
            ruins.add(
                RuinStructure(
                    id = "ruin_$idx",
                    x = rx,
                    z = rz,
                    y = heightAt(rx, rz, seed),
                    width = s[2],
                    height = s[3],
                    depth = s[4],
                    rotationY = s[5],
                    isRadioactive = s[6] == 1f,
                    isMilitary = s[6] == 2f,
                )
            )
        }

        val initialCamp = listOf(
            BuildingPlacement("starter_campfire", BuildingType.CAMPFIRE, 3.2f, heightAt(3.2f, 2.8f, seed), 2.8f, 0f, BuildingType.CAMPFIRE.maxHp),
            BuildingPlacement("starter_tent", BuildingType.TENT, 6.2f, heightAt(6.2f, 3.6f, seed), 3.6f, -0.6f, BuildingType.TENT.maxHp),
        )

        // Starter drivable vehicles positioned on highway & gas station
        val vehicles = listOf(
            VehicleEntity("veh_pickup_1", VehicleType.PICKUP, -4.2f, heightAt(-4.2f, 14f, seed), 14f, 0.25f),
            VehicleEntity("veh_moto_1", VehicleType.MOTORCYCLE, 12f, heightAt(12f, -44f, seed), -44f, 1.4f),
            VehicleEntity("veh_pickup_mil", VehicleType.PICKUP, 84f, heightAt(84f, 84f, seed), 84f, 2.1f),
        )

        // Independent friendly NPCs in Survivor Village and near Military Gate
        val npcs = listOf(
            NpcEntity("npc_trader", "Elena (Comerciante)", NpcRole.TRADER, -48f, heightAt(-48f, -10f, seed), -10f, 0.9f, "Bem-vindo à Vila. Temos água limpa, pílulas e projetos."),
            NpcEntity("npc_mechanic", "Rafael (Mecânico)", NpcRole.MECHANIC, -44f, heightAt(-44f, -15f, seed), -15f, 0.2f, "Precisa de peças para a picape ou previsão do rádio?"),
        )

        // Guaranteed starter resources right around spawn camp for immediate playability
        val guaranteed = listOf(
            Pair(ResourceType.TREE, Pair(-4.5f, 1.5f)),
            Pair(ResourceType.ROCK, Pair(-3.8f, 9.5f)),
            Pair(ResourceType.SCRAP, Pair(4.5f, 11.2f)),
            Pair(ResourceType.BERRY_BUSH, Pair(-6.2f, 6.2f)),
            Pair(ResourceType.SUPPLY_CRATE, Pair(8.5f, 7.5f)),
            Pair(ResourceType.WATER_BARREL, Pair(-1.5f, -1.8f)),
            Pair(ResourceType.HERB_PATCH, Pair(-7.0f, 3.0f)),
            Pair(ResourceType.FUEL_DRUM, Pair(9.5f, -4.0f)),
            Pair(ResourceType.TECH_CACHE, Pair(86f, 70f)),
            Pair(ResourceType.TECH_CACHE, Pair(46f, -46f)),
            Pair(ResourceType.TECH_CACHE, Pair(11.0f, 14.0f)),
        )
        guaranteed.forEachIndexed { idx, (type, pos) ->
            resources.add(
                WorldResourceNode(
                    id = "res_start_$idx",
                    type = type,
                    x = pos.first,
                    z = pos.second,
                    y = heightAt(pos.first, pos.second, seed),
                    scale = 1.0f,
                    rotationY = rng.nextFloat() * 6.283f,
                    hp = type.maxHp,
                )
            )
        }

        // Rich deterministic biome resource scatter across expanded 480x480m map
        var resIdx = 0
        for (i in 0 until 460) {
            val rx = (rng.nextFloat() * 2f - 1f) * (WORLD_HALF_EXTENT - 14f)
            val rz = (rng.nextFloat() * 2f - 1f) * (WORLD_HALF_EXTENT - 14f)
            val y = heightAt(rx, rz, seed)
            if (y < WATER_LEVEL + 0.15f) continue
            if (hypot(rx - 2f, rz - 5f) < 12f) continue
            if (hypot(rx + 48f, rz + 10f) < 11f) continue
            val biome = biomeAt(rx, rz, seed)
            if (biome == BiomeType.ROAD) continue
            if (ruins.any { abs(rx - it.x) < it.width * 0.65f + 1.4f && abs(rz - it.z) < it.depth * 0.65f + 1.4f }) continue

            val type = when (biome) {
                BiomeType.FOREST -> when (rng.nextInt(100)) {
                    in 0..54 -> ResourceType.TREE
                    in 55..72 -> ResourceType.ROCK
                    in 73..86 -> ResourceType.BERRY_BUSH
                    in 87..95 -> ResourceType.HERB_PATCH
                    else -> ResourceType.SCRAP
                }
                BiomeType.RUINS -> when (rng.nextInt(100)) {
                    in 0..40 -> ResourceType.SCRAP
                    in 41..62 -> ResourceType.SUPPLY_CRATE
                    in 63..76 -> ResourceType.FUEL_DRUM
                    in 77..88 -> ResourceType.WATER_BARREL
                    else -> ResourceType.TECH_CACHE
                }
                BiomeType.RAD_ZONE -> when (rng.nextInt(100)) {
                    in 0..34 -> ResourceType.FUEL_DRUM
                    in 35..62 -> ResourceType.SCRAP
                    in 63..80 -> ResourceType.SUPPLY_CRATE
                    else -> ResourceType.TECH_CACHE
                }
                BiomeType.MILITARY -> when (rng.nextInt(100)) {
                    in 0..34 -> ResourceType.SUPPLY_CRATE
                    in 35..64 -> ResourceType.TECH_CACHE
                    in 65..82 -> ResourceType.FUEL_DRUM
                    else -> ResourceType.SCRAP
                }
                BiomeType.GAS_STATION -> when (rng.nextInt(100)) {
                    in 0..52 -> ResourceType.FUEL_DRUM
                    in 53..82 -> ResourceType.SCRAP
                    else -> ResourceType.WATER_BARREL
                }
                BiomeType.MOUNTAIN -> if (rng.nextInt(100) < 70) ResourceType.ROCK else ResourceType.TREE
                BiomeType.FARM -> when (rng.nextInt(100)) {
                    in 0..32 -> ResourceType.BERRY_BUSH
                    in 33..58 -> ResourceType.HERB_PATCH
                    in 59..78 -> ResourceType.WATER_BARREL
                    else -> ResourceType.TREE
                }
                BiomeType.VILLAGE -> if (rng.nextInt(100) < 50) ResourceType.WATER_BARREL else ResourceType.SUPPLY_CRATE
                BiomeType.HOSPITAL -> when (rng.nextInt(100)) {
                    in 0..45 -> ResourceType.HERB_PATCH
                    in 46..78 -> ResourceType.SUPPLY_CRATE
                    else -> ResourceType.TECH_CACHE
                }
                BiomeType.LAKE -> if (rng.nextInt(100) < 55) ResourceType.HERB_PATCH else ResourceType.ROCK
                BiomeType.ROAD -> ResourceType.SCRAP
            }

            resources.add(
                WorldResourceNode(
                    id = "res_${resIdx++}",
                    type = type,
                    x = rx,
                    z = rz,
                    y = y,
                    scale = 0.85f + rng.nextFloat() * 0.45f,
                    rotationY = rng.nextFloat() * 6.283f,
                    hp = type.maxHp,
                )
            )
        }

        // Creatures & Wild Animals — Fallout-style calm exploration near spawn; hostiles inside dangerous zones
        val creatureSpawns = listOf(
            // Peaceful wildlife near camp, forest, and lake
            Pair(CreatureType.DEER, Pair(-18f, 28f)),
            Pair(CreatureType.DEER, Pair(-26f, -36f)),
            Pair(CreatureType.DEER, Pair(34f, -12f)),
            Pair(CreatureType.DEER, Pair(-70f, -22f)),
            Pair(CreatureType.DEER, Pair(16f, -14f)),
            // Distant outskirts wolves
            Pair(CreatureType.WOLF, Pair(-84f, 70f)),
            Pair(CreatureType.WOLF, Pair(115f, -35f)),
            // Rad Zone (NE) — dangerous irradiated threats
            Pair(CreatureType.ACID_SPITTER, Pair(46f, -46f)),
            Pair(CreatureType.RUNNER, Pair(50f, -38f)),
            Pair(CreatureType.BRUTE, Pair(56f, -50f)),
            // Abandoned Hospital (NW) — clinical threats (alongside hospital_boss)
            Pair(CreatureType.ACID_SPITTER, Pair(-68f, 46f)),
            // Military Base (SE) — high-tier garrison (alongside bunker_boss)
            Pair(CreatureType.RUNNER, Pair(82f, 76f)),
            Pair(CreatureType.BRUTE, Pair(94f, 88f)),
            Pair(CreatureType.NIGHT_ALPHA, Pair(88f, 72f)),
            // Lone distant ruin patrol
            Pair(CreatureType.INFECTED, Pair(42f, 38f)),
        )
        creatureSpawns.forEachIndexed { idx, (type, pos) ->
            creatures.add(
                CreatureEntity(
                    id = "creature_$idx",
                    type = type,
                    x = pos.first,
                    y = heightAt(pos.first, pos.second, seed),
                    z = pos.second,
                    homeX = pos.first,
                    homeZ = pos.second,
                    rotationY = rng.nextFloat() * 6.283f,
                    hp = type.maxHp,
                    patrolTargetX = pos.first + (rng.nextFloat() - 0.5f) * 12f,
                    patrolTargetZ = pos.second + (rng.nextFloat() - 0.5f) * 12f,
                )
            )
        }
        // Bunker boss guarding the vault inside the Military Base clearing
        creatures.add(
            CreatureEntity(
                id = "bunker_boss",
                type = CreatureType.BRUTE,
                x = 92f,
                y = heightAt(92f, 89f, seed),
                z = 89f,
                homeX = 92f,
                homeZ = 89f,
                rotationY = 3.14f,
                hp = 240f,
                patrolTargetX = 92f,
                patrolTargetZ = 86f,
            )
        )
        // Clinical Guardian boss guarding the Abandoned Hospital cache
        creatures.add(
            CreatureEntity(
                id = "hospital_boss",
                type = CreatureType.BRUTE,
                x = -76f,
                y = heightAt(-76f, 58f, seed),
                z = 58f,
                homeX = -76f,
                homeZ = 58f,
                rotationY = 0f,
                hp = 210f,
                patrolTargetX = -74f,
                patrolTargetZ = 54f,
            )
        )

        return GeneratedSector(
            seed = seed,
            resources = resources,
            ruins = ruins,
            creatures = creatures,
            initialCampBuildings = initialCamp,
            vehicles = vehicles,
            npcs = npcs,
        )
    }
}
