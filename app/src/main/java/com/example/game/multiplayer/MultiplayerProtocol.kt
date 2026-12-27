package com.example.game.multiplayer

import com.example.game.core.GameMode
import com.example.game.world.WorldGenerator
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.hypot

/**
 * Authoritative multiplayer protocol definitions aligned with a 20 Hz, 20-player dedicated server.
 * Note: live network rooms require deploying the external ASP.NET Core + PostgreSQL + Redis backend
 * documented in docs/MULTIPLAYER_BACKEND.md and server/schema.sql.
 */
object MultiplayerConfig {
    const val MAX_PLAYERS_PER_SERVER = 20
    const val TARGET_TICK_RATE_HZ = 20
    const val FIXED_TICK_DT = 1f / TARGET_TICK_RATE_HZ
    const val MAX_ALLOWED_PLAYER_SPEED_MPS = 9.0f
    const val MAX_ALLOWED_VEHICLE_SPEED_MPS = 23.0f
    const val MAX_INTERACT_RANGE_M = 4.5f
    const val INTEREST_CHUNK_RADIUS = 2
}

enum class PacketType {
    JOIN_REQUEST,
    JOIN_ACCEPTED,
    PLAYER_INPUT,
    WORLD_SNAPSHOT,
    BUILD_REQUEST,
    COMBAT_EVENT,
    HEARTBEAT,
    REJECTED,
}

data class NetPlayerTransform(
    val playerId: String,
    val x: Float,
    val y: Float,
    val z: Float,
    val rotationY: Float,
    val sequence: Long,
    val inVehicle: Boolean = false,
)

data class AuthoritativeValidationResult(
    val accepted: Boolean,
    val reason: String? = null,
)

object AntiCheatValidator {
    fun validateMovement(
        previous: NetPlayerTransform,
        next: NetPlayerTransform,
        dtSec: Float,
    ): AuthoritativeValidationResult {
        if (next.sequence <= previous.sequence) {
            return AuthoritativeValidationResult(false, "stale_sequence")
        }
        if (abs(next.x) > WorldGenerator.WORLD_HALF_EXTENT || abs(next.z) > WorldGenerator.WORLD_HALF_EXTENT) {
            return AuthoritativeValidationResult(false, "out_of_bounds")
        }
        val clampedDt = dtSec.coerceAtLeast(0.01f)
        val dist = hypot(next.x - previous.x, next.z - previous.z)
        val maxSpeed = if (next.inVehicle) {
            MultiplayerConfig.MAX_ALLOWED_VEHICLE_SPEED_MPS
        } else {
            MultiplayerConfig.MAX_ALLOWED_PLAYER_SPEED_MPS
        }
        val allowedDist = maxSpeed * clampedDt * 1.25f + 0.35f // jitter grace margin
        if (dist > allowedDist) {
            return AuthoritativeValidationResult(false, "speed_exceeded")
        }
        return AuthoritativeValidationResult(true)
    }

    fun validateInteractionRange(
        playerX: Float,
        playerZ: Float,
        targetX: Float,
        targetZ: Float,
    ): AuthoritativeValidationResult {
        val dist = hypot(targetX - playerX, targetZ - playerZ)
        return if (dist <= MultiplayerConfig.MAX_INTERACT_RANGE_M) {
            AuthoritativeValidationResult(true)
        } else {
            AuthoritativeValidationResult(false, "out_of_range")
        }
    }
}

object InterestManager {
    fun isVisibleToPlayer(
        viewerX: Float,
        viewerZ: Float,
        entityX: Float,
        entityZ: Float,
        chunkRadius: Int = MultiplayerConfig.INTEREST_CHUNK_RADIUS,
    ): Boolean {
        val vc = WorldGenerator.chunkCoordAt(viewerX, viewerZ)
        val ec = WorldGenerator.chunkCoordAt(entityX, entityZ)
        return abs(vc.cx - ec.cx) <= chunkRadius && abs(vc.cz - ec.cz) <= chunkRadius
    }

    fun filterVisible(
        viewerX: Float,
        viewerZ: Float,
        entities: List<NetPlayerTransform>,
    ): List<NetPlayerTransform> = entities.filter { isVisibleToPlayer(viewerX, viewerZ, it.x, it.z) }
}

object PacketCodec {
    fun encodeJoinRequest(playerId: String, mode: GameMode, protocolVersion: Int = 1): String =
        JSONObject()
            .put("type", PacketType.JOIN_REQUEST.name)
            .put("playerId", playerId)
            .put("mode", mode.name)
            .put("protocolVersion", protocolVersion)
            .toString()

    fun encodeTransform(transform: NetPlayerTransform): String =
        JSONObject()
            .put("type", PacketType.PLAYER_INPUT.name)
            .put("playerId", transform.playerId)
            .put("x", transform.x.toDouble())
            .put("y", transform.y.toDouble())
            .put("z", transform.z.toDouble())
            .put("rotY", transform.rotationY.toDouble())
            .put("seq", transform.sequence)
            .put("inVehicle", transform.inVehicle)
            .toString()

    fun decodeTransform(json: String): NetPlayerTransform {
        val o = JSONObject(json)
        return NetPlayerTransform(
            playerId = o.getString("playerId"),
            x = o.getDouble("x").toFloat(),
            y = o.getDouble("y").toFloat(),
            z = o.getDouble("z").toFloat(),
            rotationY = o.getDouble("rotY").toFloat(),
            sequence = o.getLong("seq"),
            inVehicle = o.optBoolean("inVehicle", false),
        )
    }
}
