package com.example.game.vehicles

import com.example.game.core.VehicleEntity
import com.example.game.world.WorldGenerator
import kotlin.math.cos
import kotlin.math.sin

object VehicleSystem {
    data class DriveResult(
        val vehicle: VehicleEntity,
        val hitObstacle: Boolean,
    )

    fun tickDrive(
        vehicle: VehicleEntity,
        throttleInput: Float, // -1..1
        steerInput: Float,    // -1..1
        seed: Long,
        dt: Float,
        isBlocked: (Float, Float) -> Boolean,
    ): DriveResult {
        val hasFuel = vehicle.fuel > 0.1f && vehicle.hp > 5f
        val targetSpeed = if (hasFuel) {
            if (throttleInput >= 0f) throttleInput * vehicle.type.maxSpeed else throttleInput * vehicle.type.reverseSpeed
        } else {
            0f
        }
        val accelRate = if (hasFuel) 9.5f else 5.0f
        var speed = vehicle.speed + (targetSpeed - vehicle.speed) * (accelRate * dt).coerceAtMost(1f)
        if (kotlin.math.abs(speed) < 0.05f) speed = 0f

        var rotY = vehicle.rotationY
        if (kotlin.math.abs(speed) > 0.4f) {
            val dirSign = if (speed >= 0f) 1f else -1f
            rotY -= steerInput * vehicle.type.turnRateRad * dirSign * dt
        }

        val candX = (vehicle.x + sin(rotY) * speed * dt).coerceIn(-WorldGenerator.WORLD_HALF_EXTENT + 6f, WorldGenerator.WORLD_HALF_EXTENT - 6f)
        val candZ = (vehicle.z + cos(rotY) * speed * dt).coerceIn(-WorldGenerator.WORLD_HALF_EXTENT + 6f, WorldGenerator.WORLD_HALF_EXTENT - 6f)

        var nx = vehicle.x
        var nz = vehicle.z
        var hp = vehicle.hp
        var hit = false
        val groundAtCand = WorldGenerator.heightAt(candX, candZ, seed)

        if (!isBlocked(candX, candZ) && groundAtCand > WorldGenerator.WATER_LEVEL + 0.05f) {
            nx = candX
            nz = candZ
        } else {
            if (kotlin.math.abs(speed) > 4.5f) {
                hp = (hp - kotlin.math.abs(speed) * 1.4f).coerceAtLeast(0f)
                hit = true
            }
            speed = -speed * 0.25f
        }

        val fuelBurn = if (hasFuel && kotlin.math.abs(throttleInput) > 0.1f) {
            vehicle.type.fuelBurnPerSec * kotlin.math.abs(throttleInput) * dt
        } else {
            0f
        }

        return DriveResult(
            vehicle = vehicle.copy(
                x = nx,
                y = WorldGenerator.heightAt(nx, nz, seed),
                z = nz,
                rotationY = rotY,
                speed = speed,
                fuel = (vehicle.fuel - fuelBurn).coerceAtLeast(0f),
                hp = hp,
            ),
            hitObstacle = hit,
        )
    }

    fun refuel(vehicle: VehicleEntity, amount: Float = 40f): VehicleEntity =
        vehicle.copy(fuel = (vehicle.fuel + amount).coerceIn(0f, vehicle.type.maxFuel))

    fun repair(vehicle: VehicleEntity, amount: Float = 85f): VehicleEntity =
        vehicle.copy(hp = (vehicle.hp + amount).coerceIn(0f, vehicle.type.maxHp))
}
