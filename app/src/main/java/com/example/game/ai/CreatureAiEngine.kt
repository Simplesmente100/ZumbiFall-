package com.example.game.ai

import com.example.game.core.CreatureEntity
import com.example.game.core.CreatureState
import com.example.game.core.CreatureType
import com.example.game.core.PlayerState
import com.example.game.world.WorldGenerator
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.random.Random

/**
 * Finite-state machine AI supporting passive wildlife (DEER),
 * nocturnal light-fearing predators (WOLF, RUNNER), and aggressive infected/brutes.
 */
object CreatureAiEngine {
    data class AiTickResult(
        val creatures: List<CreatureEntity>,
        val damageToPlayer: Float,
        val causedBleed: Boolean,
        val causedInfection: Boolean,
        val causedFracture: Boolean,
    )

    fun tickAll(
        creatures: List<CreatureEntity>,
        player: PlayerState,
        seed: Long,
        noiseX: Float?,
        noiseZ: Float?,
        noiseRadius: Float,
        lightRepelPoints: List<Pair<Float, Float>> = emptyList(),
        dt: Float,
        rng: Random,
    ): AiTickResult {
        var totalDamage = 0f
        var bleed = false
        var infected = false
        var fracture = false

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
                        hitFlash = 0f,
                        respawnTimer = 0f,
                    )
                } else {
                    c.copy(respawnTimer = nextRespawn, hitFlash = (c.hitFlash - dt * 4f).coerceAtLeast(0f))
                }
            }

            val distToPlayer = hypot(player.x - c.x, player.z - c.z)
            val distFromHome = hypot(c.x - c.homeX, c.z - c.homeZ)
            val crouchStealthMult = if (player.isCrouching) 0.58f else 1.0f
            val sight = c.type.sightRange * crouchStealthMult
            val heardNoise = noiseX != null && noiseZ != null && hypot(noiseX - c.x, noiseZ - c.z) < noiseRadius
            val nearRepelLight = c.type.fearsLight && lightRepelPoints.any { hypot(it.first - c.x, it.second - c.z) < 9.5f }
            val cooldown = (c.attackCooldown - dt).coerceAtLeast(0f)
            val flash = (c.hitFlash - dt * 4f).coerceAtLeast(0f)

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
            } else if (c.hp < c.type.maxHp * 0.2f && distToPlayer < 12f) {
                state = CreatureState.FLEE
            } else if (!c.type.isPassive && !player.isDead && distToPlayer < c.type.attackRange) {
                state = CreatureState.ATTACK
            } else if (!c.type.isPassive && !player.isDead && distToPlayer < sight && distFromHome < 42f) {
                state = CreatureState.CHASE
            } else if (!c.type.isPassive && heardNoise && noiseX != null && noiseZ != null && state != CreatureState.CHASE) {
                state = CreatureState.INVESTIGATE
                invX = noiseX
                invZ = noiseZ
                timer = 6f
            } else if (state == CreatureState.CHASE && (distToPlayer > sight * 1.55f || distFromHome > 48f || player.isDead)) {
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
                    val step = c.type.moveSpeed * 0.65f * dt
                    if (d > 0.2f) {
                        val dx = (patX - c.x) / d; val dz = (patZ - c.z) / d
                        nx += dx * step; nz += dz * step
                        rot = atan2(dx, dz)
                    }
                }
                CreatureState.INVESTIGATE -> {
                    val d = hypot(invX - c.x, invZ - c.z)
                    if (d > 1.0f) {
                        val dx = (invX - c.x) / d; val dz = (invZ - c.z) / d
                        nx += dx * c.type.moveSpeed * dt
                        nz += dz * c.type.moveSpeed * dt
                        rot = atan2(dx, dz)
                    }
                }
                CreatureState.CHASE -> {
                    if (distToPlayer > 0.2f) {
                        val dx = (player.x - c.x) / distToPlayer; val dz = (player.z - c.z) / distToPlayer
                        nx += dx * c.type.chaseSpeed * dt
                        nz += dz * c.type.chaseSpeed * dt
                        rot = atan2(dx, dz)
                    }
                }
                CreatureState.ATTACK -> {
                    if (distToPlayer > 0.1f) rot = atan2(player.x - c.x, player.z - c.z)
                    if (nextCooldown <= 0f && !player.isDead && player.drivingVehicleId == null) {
                        totalDamage += c.type.damage
                        if (rng.nextInt(100) < 28) bleed = true
                        if (rng.nextInt(100) < 16) infected = true
                        if (c.type == CreatureType.BRUTE && rng.nextInt(100) < 35) fracture = true
                        nextCooldown = 1.25f
                    }
                }
                CreatureState.FLEE -> {
                    val fx = if (nearRepelLight) lightRepelPoints.first().first else player.x
                    val fz = if (nearRepelLight) lightRepelPoints.first().second else player.z
                    val fd = hypot(c.x - fx, c.z - fz).coerceAtLeast(0.1f)
                    val dx = (c.x - fx) / fd; val dz = (c.z - fz) / fd
                    nx += dx * c.type.chaseSpeed * 0.9f * dt
                    nz += dz * c.type.chaseSpeed * 0.9f * dt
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
                rotationY = rot,
                state = state,
                patrolTargetX = patX,
                patrolTargetZ = patZ,
                investigateX = invX,
                investigateZ = invZ,
                stateTimer = timer,
                attackCooldown = nextCooldown,
                hitFlash = flash,
            )
        }

        return AiTickResult(updated, totalDamage, bleed, infected, fracture)
    }
}
