package com.example.game.electricity

import com.example.game.core.BuildingPlacement
import com.example.game.core.BuildingType
import com.example.game.core.PowerGridState
import com.example.game.world.WeatherSystem

/**
 * Simulates camp electrical power grid:
 * - Fuel Generators produce 20 kW while fuelSeconds > 0
 * - Solar Panels produce up to 12 kW scaled by sunIntensity
 * - Industrial Batteries store surplus energy (100 kWh each) and supply deficit
 * - Floodlights demand 6 kW each and illuminate/repel night predators when powered
 */
object PowerGridSystem {
    const val BATTERY_CAPACITY = 100f

    data class PowerTickResult(
        val buildings: List<BuildingPlacement>,
        val gridState: PowerGridState,
    )

    fun tick(
        buildings: List<BuildingPlacement>,
        timeOfDayHours: Float,
        dt: Float,
    ): PowerTickResult {
        val sun = WeatherSystem.sunIntensity(timeOfDayHours)
        var totalGenKw = 0f
        var totalDemandKw = 0f
        var activeGens = 0
        var activeSolar = 0
        var totalBatteryCap = 0f
        var totalBatteryCharge = 0f

        val updated = buildings.map { b ->
            when (b.type) {
                BuildingType.GENERATOR -> {
                    if (b.fuelSeconds > 0f) {
                        totalGenKw += b.type.powerOutputKw
                        activeGens += 1
                        b.copy(fuelSeconds = (b.fuelSeconds - dt).coerceAtLeast(0f))
                    } else {
                        b
                    }
                }
                BuildingType.SOLAR_PANEL -> {
                    if (sun > 0.25f) {
                        totalGenKw += b.type.powerOutputKw * sun
                        activeSolar += 1
                    }
                    b
                }
                BuildingType.BATTERY -> {
                    totalBatteryCap += BATTERY_CAPACITY
                    totalBatteryCharge += b.energyStored
                    b
                }
                else -> {
                    totalDemandKw += b.type.powerDemandKw
                    b
                }
            }
        }.toMutableList()

        val netKw = totalGenKw - totalDemandKw
        val gridPowered: Boolean
        if (netKw >= 0f) {
            gridPowered = totalGenKw > 0f || totalDemandKw == 0f
            // Charge batteries with surplus
            if (totalBatteryCap > 0f && netKw > 0f) {
                val deltaPerBat = (netKw * dt * 0.25f) / updated.count { it.type == BuildingType.BATTERY }.coerceAtLeast(1)
                totalBatteryCharge = 0f
                for (i in updated.indices) {
                    if (updated[i].type == BuildingType.BATTERY) {
                        val next = (updated[i].energyStored + deltaPerBat).coerceIn(0f, BATTERY_CAPACITY)
                        updated[i] = updated[i].copy(energyStored = next)
                        totalBatteryCharge += next
                    }
                }
            }
        } else {
            val needed = -netKw * dt * 0.25f
            if (totalBatteryCharge >= needed && needed > 0f) {
                gridPowered = true
                val drainPerBat = needed / updated.count { it.type == BuildingType.BATTERY }.coerceAtLeast(1)
                totalBatteryCharge = 0f
                for (i in updated.indices) {
                    if (updated[i].type == BuildingType.BATTERY) {
                        val next = (updated[i].energyStored - drainPerBat).coerceIn(0f, BATTERY_CAPACITY)
                        updated[i] = updated[i].copy(energyStored = next)
                        totalBatteryCharge += next
                    }
                }
            } else {
                gridPowered = false
            }
        }

        return PowerTickResult(
            buildings = updated,
            gridState = PowerGridState(
                generationKw = totalGenKw,
                demandKw = totalDemandKw,
                batteryCharge = totalBatteryCharge,
                batteryCapacity = totalBatteryCap,
                gridPowered = gridPowered,
                activeGeneratorCount = activeGens,
                activeSolarCount = activeSolar,
            ),
        )
    }
}
