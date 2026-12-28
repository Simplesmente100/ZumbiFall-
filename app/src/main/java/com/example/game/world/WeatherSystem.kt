package com.example.game.world

import com.example.game.core.BiomeType
import com.example.game.core.WeatherType
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

object WeatherSystem {
    const val HOURS_PER_SECOND = 0.045f

    data class WeatherTickResult(
        val day: Int,
        val timeOfDayHours: Float,
        val weather: WeatherType,
        val predictedNextWeather: WeatherType,
        val weatherTimer: Float,
    )

    fun tick(
        day: Int,
        timeOfDayHours: Float,
        weather: WeatherType,
        predictedNext: WeatherType,
        weatherTimer: Float,
        dt: Float,
        rng: Random,
    ): WeatherTickResult {
        var newHours = timeOfDayHours + dt * HOURS_PER_SECOND
        var newDay = day
        if (newHours >= 24f) {
            newHours -= 24f
            newDay += 1
        }
        var newWeather = weather
        var nextPred = predictedNext
        var newTimer = weatherTimer - dt
        if (newTimer <= 0f) {
            newWeather = predictedNext
            nextPred = rollNextWeather(newHours, rng)
            newTimer = 55f + rng.nextFloat() * 55f
        }
        return WeatherTickResult(newDay, newHours, newWeather, nextPred, newTimer)
    }

    private fun rollNextWeather(hours: Float, rng: Random): WeatherType {
        val roll = rng.nextInt(100)
        val isNight = hours < 6f || hours > 19.5f
        return when {
            roll < 32 -> WeatherType.CLEAR
            roll < 50 -> WeatherType.OVERCAST
            roll < 66 -> WeatherType.RAIN
            roll < 76 -> WeatherType.STORM
            roll < 85 -> WeatherType.THUNDERSTORM
            roll < 93 -> WeatherType.RAD_STORM
            isNight || roll >= 93 -> WeatherType.EXTREME_COLD
            else -> WeatherType.CLEAR
        }
    }

    fun ambientTemperatureC(biome: BiomeType, weather: WeatherType, hours: Float): Float {
        val diurnalCurve = sin(((hours - 9f) / 24f) * 2f * PI.toFloat()) * 5.5f
        return biome.baseTempC + diurnalCurve + weather.tempDeltaC
    }

    fun sunIntensity(hours: Float): Float {
        val angle = ((hours - 6f) / 12f) * PI.toFloat()
        return if (hours in 5.5f..18.5f) {
            (sin(angle.coerceIn(0f, PI.toFloat())) * 0.88f + 0.12f).coerceIn(0.12f, 1.0f)
        } else {
            0.14f
        }
    }

    fun formatClock(hours: Float): String {
        val totalMinutes = (hours * 60f).toInt().coerceIn(0, 1439)
        val hh = totalMinutes / 60
        val mm = totalMinutes % 60
        return "%02d:%02d".format(hh, mm)
    }
}
