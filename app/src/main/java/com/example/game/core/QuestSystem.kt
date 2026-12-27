package com.example.game.core

data class QuestReward(
    val itemId: String,
    val quantity: Int,
)

data class SurvivalQuest(
    val id: String,
    val title: String,
    val description: String,
    val targetLabel: String,
    val rewards: List<QuestReward>,
    val reputationGain: Int,
    val waypointX: Float? = null,
    val waypointZ: Float? = null,
)

data class QuestProgressView(
    val quest: SurvivalQuest,
    val current: Int,
    val target: Int,
    val isCompleted: Boolean,
    val isClaimed: Boolean,
) {
    val canClaim: Boolean get() = isCompleted && !isClaimed
}

object QuestCatalog {
    val quests: List<SurvivalQuest> = listOf(
        SurvivalQuest(
            id = "q_gather_resources",
            title = "Primeiro Refúgio",
            description = "Colete madeira, sucata, pedras ou suprimentos ao redor do acampamento inicial.",
            targetLabel = "Recursos coletados",
            rewards = listOf(QuestReward("canned_food", 1), QuestReward("clean_water", 1)),
            reputationGain = 10,
            waypointX = 4.5f,
            waypointZ = 11.2f,
        ),
        SurvivalQuest(
            id = "q_build_food_station",
            title = "Autossuficiência",
            description = "Construa uma Horta Modular ou um Galinheiro para produzir alimento mesmo offline.",
            targetLabel = "Horta ou Galinheiro",
            rewards = listOf(QuestReward("berries", 3), QuestReward("herb", 2)),
            reputationGain = 12,
        ),
        SurvivalQuest(
            id = "q_catch_fish",
            title = "Pescador do Lago",
            description = "Vá até o cais do Lago Contaminado (SO) e pesque um peixe (vara recomendada).",
            targetLabel = "Peixes pescados",
            rewards = listOf(QuestReward("bandage", 2), QuestReward("clean_water", 1)),
            reputationGain = 10,
            waypointX = -18f,
            waypointZ = -22f,
        ),
        SurvivalQuest(
            id = "q_visit_village",
            title = "Contato Humano",
            description = "Alcance a Vila dos Sobreviventes (O) para conhecer Elena e Rafael.",
            targetLabel = "Visitar a Vila",
            rewards = listOf(QuestReward("antirad", 1), QuestReward("scrap", 4)),
            reputationGain = 15,
            waypointX = -48f,
            waypointZ = -10f,
        ),
        SurvivalQuest(
            id = "q_research_tech",
            title = "Renascimento Técnico",
            description = "Desbloqueie qualquer projeto na Árvore Tecnológica usando componentes ou projetos.",
            targetLabel = "Tecnologias pesquisadas",
            rewards = listOf(QuestReward("fuel", 2), QuestReward("radio_chip", 1)),
            reputationGain = 15,
            waypointX = 46f,
            waypointZ = -46f,
        ),
        SurvivalQuest(
            id = "q_bunker_expedition",
            title = "Segredo do Bunker",
            description = "Elimine 3 criaturas ou explore a Base Militar (SE) para recuperar tecnologia rara.",
            targetLabel = "Criaturas abatidas",
            rewards = listOf(QuestReward("medkit", 1), QuestReward("blueprint", 1)),
            reputationGain = 25,
            waypointX = 92f,
            waypointZ = 82f,
        ),
    )

    fun evaluate(state: GameUiState): List<QuestProgressView> = quests.map { q ->
        val (cur, target) = when (q.id) {
            "q_gather_resources" -> state.resourcesGatheredCount to 8
            "q_build_food_station" -> state.buildings.count { it.type.isFarmPlot || it.type.isAnimalPen } to 1
            "q_catch_fish" -> state.fishCaughtCount to 1
            "q_visit_village" -> (if (BiomeType.VILLAGE in state.visitedBiomes) 1 else 0) to 1
            "q_research_tech" -> state.unlockedTechIds.size to 1
            "q_bunker_expedition" -> {
                val bunkerVisited = BiomeType.MILITARY in state.visitedBiomes
                (if (bunkerVisited) maxOf(state.killsCount, 3) else state.killsCount) to 3
            }
            else -> 0 to 1
        }
        val clamped = cur.coerceAtMost(target)
        val completed = cur >= target
        QuestProgressView(
            quest = q,
            current = clamped,
            target = target,
            isCompleted = completed,
            isClaimed = q.id in state.claimedQuestIds,
        )
    }

    fun nextWaypoint(state: GameUiState): Pair<Float, Float>? {
        val views = evaluate(state)
        val next = views.firstOrNull { !it.isClaimed && it.quest.waypointX != null && it.quest.waypointZ != null }
            ?: return null
        return next.quest.waypointX!! to next.quest.waypointZ!!
    }
}
