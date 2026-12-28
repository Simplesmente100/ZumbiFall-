package com.example.game.core

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs

enum class BadgeDef(
    val id: String,
    val title: String,
    val description: String,
    val points: Int,
) {
    SURVIVOR_WEEK("survivor_week", "Vigia Semanal", "Alcance 3 dias de sobrevivência.", 120),
    MUTANT_HUNTER("mutant_hunter", "Caçador de Mutantes", "Elimine 6 criaturas na semana.", 150),
    MASTER_BUILDER("master_builder", "Muralha Viva", "Construa ou evolua 3 estruturas.", 130),
    EXPLORER_SCOUT("explorer_scout", "Batedor do Colapso", "Explore 5 biomas diferentes.", 110),
    BUNKER_BREAKER("bunker_breaker", "Invasor do Bunker", "Abra o cofre da Base Militar.", 220),
    CLINIC_HERO("clinic_hero", "Herói do Hospital", "Derrote o Guardião Clínico.", 250),
    HARDCORE_LEGEND("hardcore_legend", "Lenda Hardcore", "Alcance o Dia 3 no modo Hardcore.", 300);

    companion object {
        val validIds: Set<String> = entries.map { it.id }.toSet()
        fun byId(id: String): BadgeDef? = entries.firstOrNull { it.id == id }
    }
}

enum class WeeklyChallengeKind {
    DAYS_SURVIVED,
    KILLS,
    BUILDS_OR_UPGRADES,
    BIOMES_VISITED,
}

data class WeeklyChallengeDef(
    val id: String,
    val title: String,
    val description: String,
    val kind: WeeklyChallengeKind,
    val target: Int,
    val rewardPoints: Int,
    val badgeId: String,
)

data class WeeklyProgress(
    val weekKey: String = WeeklyChallenges.currentWeekKey(),
    val weeklyKills: Int = 0,
    val weeklyBuilds: Int = 0,
    val startDay: Int = 1,
    val claimedChallengeIds: Set<String> = emptySet(),
    val unlockedBadges: Set<String> = emptySet(),
    val weeklyScore: Int = 0,
)

object WeeklyChallenges {
    private val pool: List<WeeklyChallengeDef> = listOf(
        WeeklyChallengeDef(
            id = "wk_survive_3",
            title = "Resistir ao Amanhecer",
            description = "Avance 2 dias (alcance o Dia 3 ou mais).",
            kind = WeeklyChallengeKind.DAYS_SURVIVED,
            target = 3,
            rewardPoints = 120,
            badgeId = BadgeDef.SURVIVOR_WEEK.id,
        ),
        WeeklyChallengeDef(
            id = "wk_kill_6",
            title = "Limpeza do Setor",
            description = "Elimine 6 criaturas ou mutantes.",
            kind = WeeklyChallengeKind.KILLS,
            target = 6,
            rewardPoints = 150,
            badgeId = BadgeDef.MUTANT_HUNTER.id,
        ),
        WeeklyChallengeDef(
            id = "wk_build_3",
            title = "Fortificar o Abrigo",
            description = "Construa ou evolua 3 estruturas na base.",
            kind = WeeklyChallengeKind.BUILDS_OR_UPGRADES,
            target = 3,
            rewardPoints = 130,
            badgeId = BadgeDef.MASTER_BUILDER.id,
        ),
        WeeklyChallengeDef(
            id = "wk_biome_5",
            title = "Cartografia Devastada",
            description = "Visite 5 biomas diferentes.",
            kind = WeeklyChallengeKind.BIOMES_VISITED,
            target = 5,
            rewardPoints = 110,
            badgeId = BadgeDef.EXPLORER_SCOUT.id,
        ),
    )

    fun currentWeekKey(epochMillis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            firstDayOfWeek = Calendar.MONDAY
            minimalDaysInFirstWeek = 4
            timeInMillis = epochMillis
        }
        val week = cal.get(Calendar.WEEK_OF_YEAR).coerceIn(1, 53)
        var year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH)
        if (month == Calendar.JANUARY && week >= 52) year -= 1
        if (month == Calendar.DECEMBER && week == 1) year += 1
        return "%04d-W%02d".format(year, week)
    }

    /**
     * Deterministic worldwide rotation from ISO UTC week key — requires zero backend server.
     */
    fun challengesForWeek(weekKey: String = currentWeekKey()): List<WeeklyChallengeDef> {
        val weekNum = weekKey.substringAfter("-W", "1").toIntOrNull() ?: 1
        val startIdx = abs(weekNum) % pool.size
        return (0 until 3).map { offset -> pool[(startIdx + offset) % pool.size] }
    }

    fun progressValue(def: WeeklyChallengeDef, state: GameUiState): Int = when (def.kind) {
        WeeklyChallengeKind.DAYS_SURVIVED -> state.gameDay
        WeeklyChallengeKind.KILLS -> state.weeklyProgress.weeklyKills
        WeeklyChallengeKind.BUILDS_OR_UPGRADES -> state.weeklyProgress.weeklyBuilds
        WeeklyChallengeKind.BIOMES_VISITED -> state.visitedBiomes.size
    }

    fun isClaimable(def: WeeklyChallengeDef, state: GameUiState): Boolean =
        def.id !in state.weeklyProgress.claimedChallengeIds && progressValue(def, state) >= def.target

    fun normalizeForWeek(progress: WeeklyProgress, currentWeek: String, currentDay: Int): WeeklyProgress =
        if (progress.weekKey == currentWeek) {
            progress
        } else {
            WeeklyProgress(
                weekKey = currentWeek,
                weeklyKills = 0,
                weeklyBuilds = 0,
                startDay = currentDay,
                claimedChallengeIds = emptySet(),
                unlockedBadges = progress.unlockedBadges,
                weeklyScore = 0,
            )
        }
}
