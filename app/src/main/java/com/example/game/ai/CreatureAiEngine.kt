package com.example.game.ai

import com.example.game.core.BuildingPlacement
import com.example.game.core.CreatureEntity
import com.example.game.core.CreatureState
import com.example.game.core.CreatureType
import com.example.game.core.PlayerState
import com.example.game.core.ProjectileEntity
import com.example.game.core.StealthStatus
import com.example.game.world.WorldGenerator
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * Finite-state machine AI supporting passive wildlife (DEER),
 * nocturnal light-fearing predators (WOLF, RUNNER, NIGHT_ALPHA),
 * ranged ACID_SPITTER, Fallout-style vision cone & gradual suspicion
 * (PATROL -> SUSPICIOUS -> CHASE -> ATTACK), and SPIKE_TRAP damage.
 */
object CreatureAiEngine {
    data class AiTickResult(
        val creatures: List<CreatureEntity>,
        val damageToPlayer: Float,
        val causedBleed: Boolean,
        val causedInfection: Boolean,
        val causedFracture: Boolean,
        val spawnedProjectiles: List<ProjectileEntity> = emptyList(),
        val updatedBuildings: List<BuildingPlacement> = emptyList(),
        val trapHits: Int = 0,
        val stealthStatus: StealthStatus = StealthStatus.HIDDEN,
    )

    fun tickAll(
        creatures: List<CreatureEntity>,
        player: PlayerState,
        seed: Long,
        noiseX: Float?,
        noiseZ: Float?,
        noiseRadius: Float,
        lightRepelPoints: List<Pair<Float, Float>> = emptyList(),
        buildings: List<BuildingPlacement> = emptyList(),
        dt: Float,
        rng: Random,
    ): AiTickResult {
        var totalDamage = 0f
        var bleed = false
        var infected = false
        var fracture = false
        var trapHits = 0
        val spawnedProjectiles = mutableListOf<ProjectileEntity>()
        val mutableBuildings = buildings.toMutableList()

        val updated = creatures.map { c ->
            if (c.state == CreatureState.DEAD) {
                val nextRespawn = c.respawnTimer - dt
                return@map if (nextRespawn <= 0f) {
                    c.copy(
                        x = c.homeX,
                        z = c.homeZ,
                        y = WorldGenerator.heightAt(c.homeX, c.homeZ, seed),
                        hp = c.type.maxHp,
                        state = CreatureState.PATROL,
                        suspicion = 0f,
                        hitFlash = 0f,
                        respawnTimer = 0f,
                    )
                } else {
                    c.copy(respawnTimer = nextRespawn, hitFlash = (c.hitFlash - dt * 4f).coerceAtLeast(0f))
                }
            }

            // Check spike traps affecting hostile creatures
            var speedMult = 1.0f
            var trapDmg = 0f
            if (!c.type.isPassive) {
                for (bi in mutableBuildings.indices) {
                    val b = mutableBuildings[bi]
                    if (b.type.isTrap && b.hp > 0f && hypot(b.x - c.x, b.z - c.z) < 1.9f) {
                        speedMult = 0.42f
                        trapDmg += 14f * dt
                        mutableBuildings[bi] = b.copy(hp = (b.hp - 6.5f * dt).coerceAtLeast(0f))
                        if (rng.nextFloat() < dt * 2.5f) trapHits++
                    }
                }
            }

            val curHp = (c.hp - trapDmg).coerceAtLeast(0f)
            if (curHp <= 0f) {
                return@map c.copy(
                    hp = 0f,
                    state = CreatureState.DEAD,
                    suspicion = 0f,
                    hitFlash = 1f,
                    respawnTimer = 110f,
                )
            }

            val distToPlayer = hypot(player.x - c.x, player.z - c.z)
            val distFromHome = hypot(c.x - c.homeX, c.z - c.homeZ)
            val crouchStealthMult = if (player.isCrouching) 0.58f else 1.0f
            val sight = c.type.sightRange * crouchStealthMult
            val heardNoise = noiseX != null && noiseZ != null && hypot(noiseX - c.x, noiseZ - c.z) < noiseRadius
            val nearRepelLight = c.type.fearsLight && lightRepelPoints.any { hypot(it.first - c.x, it.second - c.z) < 9.5f }
            val cooldown = (c.attackCooldown - dt).coerceAtLeast(0f)
            val flash = if (trapDmg > 0f) 0.65f else (c.hitFlash - dt * 4f).coerceAtLeast(0f)

            // Frontal vision cone check for hostile creatures (dot > 0.42f ~ 130° cone)
            val invDist = if (distToPlayer > 0.001f) 1f / distToPlayer else 0f
            val toPlayerX = (player.x - c.x) * invDist
            val toPlayerZ = (player.z - c.z) * invDist
            val fwdX = sin(c.rotationY)
            val fwdZ = cos(c.rotationY)
            val visionDot = fwdX * toPlayerX + fwdZ * toPlayerZ
            val inVisionCone = distToPlayer < sight && (visionDot > 0.42f || distToPlayer < 3.5f)
            val trapAlert = trapDmg > 0f && distToPlayer < sight * 1.4f

            // Update gradual suspicion meter (0f = unaware, 0.15..0.99 = cautious, 1.0 = full alert)
            var suspicion = c.suspicion
            if (!c.type.isPassive && !player.isDead) {
                when {
                    trapAlert -> suspicion = 1f
                    inVisionCone -> {
                        val proximity = (1f - (distToPlayer / sight.coerceAtLeast(1f))).coerceIn(0f, 1f)
                        val crouchFillMult = if (player.isCrouching) 0.52f else 1.0f
                        val gain = (0.42f + proximity * 0.85f) * crouchFillMult * dt
                        suspicion = (suspicion + gain).coerceAtMost(1f)
                    }
                    heardNoise -> {
                        suspicion = (suspicion + 0.35f).coerceAtMost(0.75f)
                    }
                    else -> {
                        suspicion = (suspicion - 0.28f * dt).coerceAtLeast(0f)
                    }
                }
            } else {
                suspicion = (suspicion - 0.35f * dt).coerceAtLeast(0f)
            }

            var state = c.state
            var invX = c.investigateX
            var invZ = c.investigateZ
            var patX = c.patrolTargetX
            var patZ = c.patrolTargetZ
            var timer = (c.stateTimer - dt).coerceAtLeast(0f)

            if (c.type.isPassive && distToPlayer < sight) {
                state = CreatureState.FLEE
            } else if (nearRepelLight) {
                state = CreatureState.FLEE
            } else if (curHp < c.type.maxHp * 0.2f && distToPlayer < 12f && (c.type.isPassive || suspicion >= 0.4f)) {
                state = CreatureState.FLEE
            } else if (!c.type.isPassive && !player.isDead && distToPlayer < c.type.attackRange && (state == CreatureState.CHASE || suspicion >= 0.65f)) {
                state = CreatureState.ATTACK
            } else if (!c.type.isPassive && !player.isDead && suspicion >= 1f && distFromHome < 46f) {
                state = CreatureState.CHASE
                invX = player.x
                invZ = player.z
            } else if (!c.type.isPassive && heardNoise && noiseX != null && noiseZ != null && state != CreatureState.CHASE && state != CreatureState.ATTACK) {
                state = CreatureState.INVESTIGATE
                invX = noiseX
                invZ = noiseZ
                timer = 6.5f
            } else if (!c.type.isPassive && !player.isDead && inVisionCone && suspicion >= 0.15f && suspicion < 1f && state != CreatureState.CHASE) {
                state = CreatureState.SUSPICIOUS
                invX = player.x
                invZ = player.z
                timer = 4.0f
            } else if (state == CreatureState.CHASE && (distToPlayer > sight * 1.55f || distFromHome > 50f || player.isDead)) {
                state = if (suspicion > 0.15f) CreatureState.SUSPICIOUS else CreatureState.PATROL
                timer = 3.5f
            } else if (state == CreatureState.SUSPICIOUS && suspicion < 0.08f && timer <= 0f) {
                state = CreatureState.PATROL
            } else if (state == CreatureState.INVESTIGATE && timer <= 0f) {
                state = CreatureState.PATROL
            } else if (state == CreatureState.FLEE && distToPlayer > 22f && !nearRepelLight) {
                state = CreatureState.PATROL
            }

            var nx = c.x
            var nz = c.z
            var rot = c.rotationY
            var nextCooldown = cooldown

            when (state) {
                CreatureState.PATROL -> {
                    val d = hypot(patX - c.x, patZ - c.z)
                    if (d < 1.2f || timer <= 0f) {
                        patX = c.homeX + (rng.nextFloat() - 0.5f) * 16f
                        patZ = c.homeZ + (rng.nextFloat() - 0.5f) * 16f
                        timer = 4f + rng.nextFloat() * 4f
                    }
                    val step = c.type.moveSpeed * 0.58f * speedMult * dt
                    if (d > 0.2f) {
                        val dx = (patX - c.x) / d; val dz = (patZ - c.z) / d
                        nx += dx * step; nz += dz * step
                        rot = atan2(dx, dz)
                    }
                }
                CreatureState.SUSPICIOUS -> {
                    // Cautiously turn toward last seen position and creep forward slowly
                    val d = hypot(invX - c.x, invZ - c.z)
                    if (d > 0.25f) {
                        val dx = (invX - c.x) / d; val dz = (invZ - c.z) / d
                        rot = atan2(dx, dz)
                        if (d > 2.2f) {
                            nx += dx * c.type.moveSpeed * 0.45f * speedMult * dt
                            nz += dz * c.type.moveSpeed * 0.45f * speedMult * dt
                        }
                    }
                }
                CreatureState.INVESTIGATE -> {
                    val d = hypot(invX - c.x, invZ - c.z)
                    if (d > 1.0f) {
                        val dx = (invX - c.x) / d; val dz = (invZ - c.z) / d
                        nx += dx * c.type.moveSpeed * 0.85f * speedMult * dt
                        nz += dz * c.type.moveSpeed * 0.85f * speedMult * dt
                        rot = atan2(dx, dz)
                    }
                }
                CreatureState.CHASE -> {
                    if (distToPlayer > 0.2f) {
                        val dx = (player.x - c.x) / distToPlayer; val dz = (player.z - c.z) / distToPlayer
                        nx += dx * c.type.chaseSpeed * speedMult * dt
                        nz += dz * c.type.chaseSpeed * speedMult * dt
                        rot = atan2(dx, dz)
                    }
                }
                CreatureState.ATTACK -> {
                    if (distToPlayer > 0.1f) rot = atan2(player.x - c.x, player.z - c.z)
                    if (nextCooldown <= 0f && !player.isDead && player.drivingVehicleId == null) {
                        if (c.type.isRanged) {
                            val d = distToPlayer.coerceAtLeast(0.5f)
                            val dx = (player.x - c.x) / d
                            val dz = (player.z - c.z) / d
                            val speed = 15.5f
                            spawnedProjectiles.add(
                                ProjectileEntity(
                                    id = "acid_${c.id}_${System.nanoTime()}",
                                    x = c.x + dx * 0.8f,
                                    y = c.y + 1.35f,
                                    z = c.z + dz * 0.8f,
                                    vx = dx * speed,
                                    vy = 0.8f,
                                    vz = dz * speed,
                                    damage = c.type.damage,
                                    isBullet = false,
                                    isEnemy = true,
                                    isAcid = true,
                                    ttl = 1.9f,
                                )
                            )
                            nextCooldown = 2.35f
                        } else if (player.dodgeTimer <= 0f) {
                            totalDamage += c.type.damage
                            if (rng.nextInt(100) < 28) bleed = true
                            if (rng.nextInt(100) < 16) infected = true
                            if (c.type == CreatureType.BRUTE && rng.nextInt(100) < 35) fracture = true
                            nextCooldown = if (c.type == CreatureType.NIGHT_ALPHA) 0.95f else 1.25f
                        } else {
                            // Dodged cleanly!
                            nextCooldown = 1.0f
                        }
                    }
                }
                CreatureState.FLEE -> {
                    val fx = if (nearRepelLight) lightRepelPoints.first().first else player.x
                    val fz = if (nearRepelLight) lightRepelPoints.first().second else player.z
                    val fd = hypot(c.x - fx, c.z - fz).coerceAtLeast(0.1f)
                    val dx = (c.x - fx) / fd; val dz = (c.z - fz) / fd
                    nx += dx * c.type.chaseSpeed * 0.9f * speedMult * dt
                    nz += dz * c.type.chaseSpeed * 0.9f * speedMult * dt
                    rot = atan2(dx, dz)
                }
                CreatureState.DEAD -> Unit
            }

            val limit = WorldGenerator.WORLD_HALF_EXTENT - 4f
            nx = nx.coerceIn(-limit, limit)
            nz = nz.coerceIn(-limit, limit)
            c.copy(
                x = nx,
                y = WorldGenerator.heightAt(nx, nz, seed),
                z = nz,
                hp = curHp,
                rotationY = rot,
                state = state,
                suspicion = suspicion,
                patrolTargetX = patX,
                patrolTargetZ = patZ,
                investigateX = invX,
                investigateZ = invZ,
                stateTimer = timer,
                attackCooldown = nextCooldown,
                hitFlash = flash,
            )
        }

        val stealthStatus = when {
            updated.any { !it.type.isPassive && (it.state == CreatureState.CHASE || it.state == CreatureState.ATTACK) } -> StealthStatus.DANGER
            updated.any { !it.type.isPassive && (it.state == CreatureState.SUSPICIOUS || it.state == CreatureState.INVESTIGATE) } -> StealthStatus.CAUTION
            else -> StealthStatus.HIDDEN
        }

        val cleanedBuildings = mutableBuildings.filterNot { it.type.isTrap && it.hp <= 0f }
        return AiTickResult(
            creatures = updated,
            damageToPlayer = totalDamage,
            causedBleed = bleed,
            causedInfection = infected,
            causedFracture = fracture,
            spawnedProjectiles = spawnedProjectiles,
            updatedBuildings = cleanedBuildings,
            trapHits = trapHits,
            stealthStatus = stealthStatus,
        )
    }
}
