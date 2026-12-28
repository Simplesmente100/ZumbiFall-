package com.example.game.core

enum class GameMode(val displayName: String, val isPlayableLocally: Boolean) {
    SOLO("Solo — Último Sobrevivente", true),
    COMPETITIVE("Competitivo — Lei da Sobrevivência", false),
    COOPERATIVE("Cooperativo — Nova Esperança", false),
}

enum class BiomeType(val displayName: String, val baseTempC: Float, val baseRadRate: Float) {
    FOREST("Floresta Devastada", 18f, 0.02f),
    RUINS("Ruínas Urbanas", 19f, 0.25f),
    RAD_ZONE("Zona Radioativa", 21f, 3.2f),
    LAKE("Lago Contaminado", 15f, 0.55f),
    FARM("Fazenda Abandonada", 20f, 0.08f),
    ROAD("Rodovia do Colapso", 20f, 0.12f),
    MILITARY("Base Militar / Bunker", 17f, 0.85f),
    HOSPITAL("Hospital Abandonado", 18f, 0.72f),
    GAS_STATION("Posto de Combustível", 20f, 0.30f),
    VILLAGE("Vila dos Sobreviventes", 19f, 0.01f),
    MOUNTAIN("Montanhas Áridas", 11f, 0.10f),
}

enum class WeatherType(
    val displayName: String,
    val tempDeltaC: Float,
    val radBonus: Float,
    val rainIntensity: Float,
    val fogDensity: Float,
    val hasLightning: Boolean = false,
) {
    CLEAR("Céu Limpo", 0f, 0f, 0f, 0.009f),
    OVERCAST("Nublado", -2f, 0.05f, 0f, 0.014f),
    RAIN("Chuva", -5f, 0.15f, 0.65f, 0.020f),
    STORM("Tempestade", -8f, 0.35f, 1.0f, 0.026f),
    THUNDERSTORM("Tempestade Elétrica", -9f, 0.45f, 1.0f, 0.029f, hasLightning = true),
    RAD_STORM("Tempestade Radioativa", -4f, 4.5f, 0.8f, 0.032f),
    EXTREME_COLD("Frio Intenso", -14f, 0f, 0.15f, 0.022f),
}

enum class ItemCategory(val displayName: String) {
    MATERIAL("Materiais"),
    FOOD("Alimentos"),
    WATER("Água"),
    MEDICAL("Medicina"),
    TOOL("Ferramentas"),
    EQUIPMENT("Equipamentos"),
    FUEL("Energia"),
    TECH("Tecnologia"),
}

enum class ItemRarity {
    COMMON, UNCOMMON, RARE
}

data class ItemDef(
    val id: String,
    val name: String,
    val category: ItemCategory,
    val weightKg: Float,
    val maxDurability: Int = 100,
    val rarity: ItemRarity = ItemRarity.COMMON,
    val description: String = "",
    val healthRestore: Float = 0f,
    val hungerRestore: Float = 0f,
    val thirstRestore: Float = 0f,
    val radiationReduce: Float = 0f,
    val sleepRestore: Float = 0f,
    val curesBleed: Boolean = false,
    val curesInfection: Boolean = false,
    val curesPoison: Boolean = false,
    val curesFracture: Boolean = false,
    val meleeDamage: Float = 0f,
    val harvestBonus: Float = 1f,
    val carryBonusKg: Float = 0f,
    val radMitigation: Float = 0f,
    val rangedDamage: Float = 0f,
    val ammoItemId: String? = null,
    val projectileSpeed: Float = 0f,
)

data class InventorySlot(
    val itemId: String,
    val quantity: Int,
    val durability: Int = 100,
)

data class RecipeIngredient(
    val itemId: String,
    val quantity: Int,
)

data class CraftingRecipe(
    val id: String,
    val outputItemId: String,
    val outputQuantity: Int = 1,
    val ingredients: List<RecipeIngredient>,
    val category: ItemCategory,
    val requiredTechId: String? = null,
    val requiresWorkbench: Boolean = false,
)

data class TechNode(
    val id: String,
    val name: String,
    val description: String,
    val cost: List<RecipeIngredient>,
    val unlocksLabel: String,
)

enum class ResourceType(
    val displayName: String,
    val yieldItemId: String,
    val yieldMin: Int,
    val yieldMax: Int,
    val maxHp: Float,
    val radius: Float,
) {
    TREE("Árvore Seca", "wood", 2, 4, 40f, 0.85f),
    ROCK("Rocha", "stone", 2, 3, 50f, 0.9f),
    SCRAP("Pilha de Sucata", "scrap", 2, 4, 35f, 1.0f),
    BERRY_BUSH("Arbusto de Frutas", "berries", 2, 3, 18f, 0.75f),
    SUPPLY_CRATE("Caixa Militar", "canned_food", 1, 2, 22f, 0.85f),
    WATER_BARREL("Tambor d'Água", "dirty_water", 1, 2, 20f, 0.75f),
    HERB_PATCH("Erva Medicinal", "herb", 1, 2, 14f, 0.65f),
    FUEL_DRUM("Galão de Combustível", "fuel", 1, 2, 25f, 0.75f),
    TECH_CACHE("Terminal / Projeto", "blueprint", 1, 1, 20f, 0.9f),
}

data class WorldResourceNode(
    val id: String,
    val type: ResourceType,
    val x: Float,
    val z: Float,
    val y: Float,
    val scale: Float,
    val rotationY: Float,
    val hp: Float,
    val depletedAtGameTime: Float? = null,
)

data class RuinStructure(
    val id: String,
    val x: Float,
    val z: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val depth: Float,
    val rotationY: Float,
    val isRadioactive: Boolean = false,
    val isMilitary: Boolean = false,
)

enum class BuildingType(
    val displayName: String,
    val cost: List<RecipeIngredient>,
    val width: Float,
    val height: Float,
    val depth: Float,
    val maxHp: Float,
    val providesShelter: Boolean = false,
    val providesWarmth: Boolean = false,
    val producesWater: Boolean = false,
    val isFarmPlot: Boolean = false,
    val isAnimalPen: Boolean = false,
    val isStorage: Boolean = false,
    val isWorkbench: Boolean = false,
    val isBed: Boolean = false,
    val isTrap: Boolean = false,
    val powerOutputKw: Float = 0f,
    val powerDemandKw: Float = 0f,
    val isBattery: Boolean = false,
    val providesLight: Boolean = false,
    val requiredTechId: String? = null,
) {
    TENT("Barraca de Abrigo", listOf(RecipeIngredient("wood", 4), RecipeIngredient("scrap", 2)), 2.6f, 1.9f, 2.6f, 120f, providesShelter = true),
    BED("Cama Improvisada", listOf(RecipeIngredient("wood", 4), RecipeIngredient("herb", 2)), 2.0f, 0.75f, 1.2f, 95f, providesShelter = true, isBed = true),
    WALL("Parede de Madeira", listOf(RecipeIngredient("wood", 3)), 3.2f, 2.3f, 0.35f, 180f),
    SPIKE_TRAP("Armadilha de Espetos", listOf(RecipeIngredient("wood", 3), RecipeIngredient("scrap", 2)), 2.2f, 0.65f, 2.2f, 120f, isTrap = true),
    CAMPFIRE("Fogueira", listOf(RecipeIngredient("wood", 3), RecipeIngredient("stone", 2)), 1.0f, 0.4f, 1.0f, 80f, providesWarmth = true, providesLight = true),
    WATER_COLLECTOR("Reservatório", listOf(RecipeIngredient("wood", 2), RecipeIngredient("scrap", 3)), 1.3f, 1.4f, 1.3f, 110f, producesWater = true),
    FARM_PLOT("Horta Modular", listOf(RecipeIngredient("wood", 2), RecipeIngredient("berries", 1)), 2.0f, 0.25f, 2.0f, 90f, isFarmPlot = true),
    COOP("Galinheiro", listOf(RecipeIngredient("wood", 4), RecipeIngredient("scrap", 2), RecipeIngredient("berries", 1)), 2.4f, 1.4f, 2.0f, 110f, isAnimalPen = true),
    STORAGE_CHEST("Baú de Armazenamento", listOf(RecipeIngredient("wood", 4), RecipeIngredient("scrap", 1)), 1.3f, 0.85f, 0.9f, 130f, isStorage = true),
    WORKBENCH("Bancada de Trabalho", listOf(RecipeIngredient("wood", 5), RecipeIngredient("scrap", 3), RecipeIngredient("stone", 2)), 2.0f, 1.1f, 1.0f, 150f, isWorkbench = true),
    GENERATOR("Gerador a Combustível", listOf(RecipeIngredient("scrap", 5), RecipeIngredient("fuel", 1)), 1.4f, 1.1f, 1.1f, 150f, powerOutputKw = 20f),
    SOLAR_PANEL("Painel Solar", listOf(RecipeIngredient("scrap", 4), RecipeIngredient("radio_chip", 1)), 2.0f, 1.5f, 1.2f, 110f, powerOutputKw = 12f, requiredTechId = "tech_solar"),
    BATTERY("Bateria Industrial", listOf(RecipeIngredient("scrap", 4), RecipeIngredient("radio_chip", 1)), 1.1f, 1.3f, 1.0f, 140f, isBattery = true, requiredTechId = "tech_battery"),
    FLOODLIGHT("Torre de Holofote", listOf(RecipeIngredient("wood", 2), RecipeIngredient("scrap", 3)), 1.0f, 3.0f, 1.0f, 110f, powerDemandKw = 6f, providesLight = true, requiredTechId = "tech_floodlight");

    companion object {
        fun wallUpgradeCost(currentLevel: Int): List<RecipeIngredient>? = when (currentLevel) {
            1 -> listOf(RecipeIngredient("stone", 4), RecipeIngredient("wood", 1))
            2 -> listOf(RecipeIngredient("scrap", 5), RecipeIngredient("stone", 2))
            else -> null
        }

        fun wallMaxHpForLevel(level: Int): Float = when (level) {
            1 -> 180f
            2 -> 340f
            3 -> 560f
            else -> 180f
        }

        fun wallLabelForLevel(level: Int): String = when (level) {
            1 -> "Muro de Madeira (Nv.1)"
            2 -> "Muro de Pedra (Nv.2)"
            3 -> "Muro de Aço (Nv.3)"
            else -> "Muro"
        }
    }
}

data class BuildingPlacement(
    val id: String,
    val type: BuildingType,
    val x: Float,
    val y: Float,
    val z: Float,
    val rotationY: Float,
    val hp: Float,
    val level: Int = 1,
    val plantedAtEpochSec: Long = 0L,
    val cropProgress: Float = 0f,
    val waterStored: Float = 0f,
    val fuelSeconds: Float = 0f,
    val energyStored: Float = 0f,
)

data class PowerGridState(
    val generationKw: Float = 0f,
    val demandKw: Float = 0f,
    val batteryCharge: Float = 0f,
    val batteryCapacity: Float = 0f,
    val gridPowered: Boolean = false,
    val activeGeneratorCount: Int = 0,
    val activeSolarCount: Int = 0,
)

enum class VehicleType(
    val displayName: String,
    val maxSpeed: Float,
    val reverseSpeed: Float,
    val turnRateRad: Float,
    val maxFuel: Float,
    val fuelBurnPerSec: Float,
    val maxHp: Float,
    val length: Float,
    val width: Float,
) {
    PICKUP("Picape Sobrevivente", 16.5f, 6.5f, 1.65f, 100f, 1.35f, 220f, 4.2f, 2.0f),
    MOTORCYCLE("Moto de Trilha", 21.0f, 5.0f, 2.35f, 65f, 0.95f, 120f, 2.3f, 0.95f),
}

data class VehicleEntity(
    val id: String,
    val type: VehicleType,
    val x: Float,
    val y: Float,
    val z: Float,
    val rotationY: Float,
    val speed: Float = 0f,
    val fuel: Float = type.maxFuel * 0.65f,
    val hp: Float = type.maxHp,
)

enum class NpcRole(val displayName: String) {
    TRADER("Comerciante"),
    MECHANIC("Mecânico"),
}

data class NpcEntity(
    val id: String,
    val name: String,
    val role: NpcRole,
    val x: Float,
    val y: Float,
    val z: Float,
    val rotationY: Float,
    val greeting: String,
)

data class TradeOffer(
    val id: String,
    val giveItemId: String,
    val giveQty: Int,
    val receiveItemId: String,
    val receiveQty: Int,
    val reputationGain: Int = 5,
    val requiredReputation: Int = 0,
)

enum class CreatureType(
    val displayName: String,
    val maxHp: Float,
    val moveSpeed: Float,
    val chaseSpeed: Float,
    val damage: Float,
    val sightRange: Float,
    val attackRange: Float,
    val isPassive: Boolean = false,
    val fearsLight: Boolean = false,
    val isRanged: Boolean = false,
    val lootItemId: String = "scrap",
) {
    INFECTED("Infectado", 65f, 1.7f, 4.1f, 11f, 16f, 1.7f, lootItemId = "scrap"),
    RUNNER("Corredor Mutante", 48f, 2.4f, 5.5f, 9f, 19f, 1.6f, fearsLight = true, lootItemId = "radio_chip"),
    BRUTE("Colosso", 125f, 1.3f, 3.0f, 20f, 13f, 2.0f, lootItemId = "blueprint"),
    ACID_SPITTER("Cuspidor Ácido", 58f, 1.6f, 3.4f, 12f, 22f, 12.5f, isRanged = true, lootItemId = "antirad"),
    NIGHT_ALPHA("Alfa Noturno", 92f, 2.8f, 6.2f, 16f, 23f, 1.8f, fearsLight = true, lootItemId = "radio_chip"),
    WOLF("Lobo Mutante", 55f, 2.6f, 5.8f, 12f, 20f, 1.6f, fearsLight = true, lootItemId = "raw_meat"),
    DEER("Veado Silvestre", 38f, 2.0f, 6.2f, 0f, 15f, 0f, isPassive = true, lootItemId = "raw_meat"),
}

enum class CreatureState {
    PATROL, SUSPICIOUS, INVESTIGATE, CHASE, ATTACK, FLEE, DEAD
}

enum class StealthStatus(val label: String) {
    HIDDEN("OCULTO"),
    CAUTION("CUIDADO"),
    DANGER("PERIGO"),
}

data class CreatureEntity(
    val id: String,
    val type: CreatureType,
    val x: Float,
    val y: Float,
    val z: Float,
    val homeX: Float,
    val homeZ: Float,
    val rotationY: Float,
    val hp: Float,
    val state: CreatureState = CreatureState.PATROL,
    val patrolTargetX: Float = homeX,
    val patrolTargetZ: Float = homeZ,
    val investigateX: Float = homeX,
    val investigateZ: Float = homeZ,
    val stateTimer: Float = 0f,
    val attackCooldown: Float = 0f,
    val hitFlash: Float = 0f,
    val respawnTimer: Float = 0f,
    val suspicion: Float = 0f,
)

data class PlayerStats(
    val health: Float = 100f,
    val hunger: Float = 92f,
    val thirst: Float = 88f,
    val stamina: Float = 100f,
    val sleep: Float = 90f,
    val bodyTempC: Float = 36.6f,
    val radiation: Float = 0f,
    val isBleeding: Boolean = false,
    val isInfected: Boolean = false,
    val isPoisoned: Boolean = false,
    val isFractured: Boolean = false,
    val isSheltered: Boolean = false,
    val nearWarmth: Boolean = false,
)

data class PlayerState(
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = 6f,
    val velocityY: Float = 0f,
    val rotationY: Float = 0f,
    val isGrounded: Boolean = true,
    val isCrouching: Boolean = false,
    val isSprinting: Boolean = false,
    val isMoving: Boolean = false,
    val walkCycle: Float = 0f,
    val attackAnimTimer: Float = 0f,
    val dodgeTimer: Float = 0f,
    val dodgeCooldown: Float = 0f,
    val dodgeDirX: Float = 0f,
    val dodgeDirZ: Float = 1f,
    val stats: PlayerStats = PlayerStats(),
    val equippedItemId: String? = null,
    val hasRadMask: Boolean = false,
    val hasReinforcedPack: Boolean = false,
    val drivingVehicleId: String? = null,
    val isDead: Boolean = false,
)

data class WorldEvent(
    val id: String,
    val title: String,
    val description: String,
    val x: Float,
    val z: Float,
    val timeRemaining: Float,
)

enum class GraphicsQuality(
    val displayName: String,
    val chunkRadius: Int,
    val resourceCullDist: Float,
    val rainScale: Float,
) {
    ECO_30FPS("Econômico (30 FPS)", 1, 56f, 0.45f),
    BALANCED("Balanceado", 2, 78f, 0.75f),
    HIGH_60FPS("Alto (60 FPS)", 2, 102f, 1.0f),
}

enum class HudAccentTheme(val displayName: String) {
    AMBER("Âmbar"),
    PHOSPHOR_GREEN("Verde Fósforo"),
}

data class HudPreferences(
    val controlScale: Float = 1.0f,
    val hudOpacity: Float = 0.88f,
    val cameraSensitivity: Float = 1.0f,
    val invertCameraY: Boolean = false,
    val audioEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.BALANCED,
    val accentTheme: HudAccentTheme = HudAccentTheme.AMBER,
)

data class WorldSnapshot(
    val seed: Long,
    val mode: GameMode,
    val gameDay: Int,
    val timeOfDayHours: Float,
    val weather: WeatherType,
    val weatherTimer: Float,
    val player: PlayerState,
    val inventory: List<InventorySlot>,
    val depletedNodeIds: Map<String, Float>,
    val buildings: List<BuildingPlacement>,
    val vehicles: List<VehicleEntity> = emptyList(),
    val unlockedTechIds: Set<String> = emptySet(),
    val claimedQuestIds: Set<String> = emptySet(),
    val visitedBiomes: Set<BiomeType> = emptySet(),
    val fishCaughtCount: Int = 0,
    val storage: List<InventorySlot> = emptyList(),
    val bunkerState: BunkerState = BunkerState(),
    val hospitalState: HospitalState = HospitalState(),
    val weeklyProgress: WeeklyProgress = WeeklyProgress(),
    val slotId: String = "solo_slot_1",
    val isHardcore: Boolean = false,
    val reputation: Int = 10,
    val savedAtEpochSec: Long,
    val killsCount: Int,
    val resourcesGatheredCount: Int,
)

data class BunkerState(
    val generatorPowered: Boolean = false,
    val vaultOpened: Boolean = false,
    val bossDefeated: Boolean = false,
)

data class HospitalState(
    val bossDefeated: Boolean = false,
    val cacheLooted: Boolean = false,
)

data class ProjectileEntity(
    val id: String,
    val x: Float,
    val y: Float,
    val z: Float,
    val vx: Float,
    val vy: Float,
    val vz: Float,
    val damage: Float,
    val isBullet: Boolean,
    val isEnemy: Boolean = false,
    val isAcid: Boolean = false,
    val ttl: Float = 2.0f,
)

enum class ParticleKind {
    WOOD, STONE, BLOOD, WATER, SPARK
}

data class WorldParticle(
    val x: Float,
    val y: Float,
    val z: Float,
    val vx: Float,
    val vy: Float,
    val vz: Float,
    val kind: ParticleKind,
    val ttl: Float,
    val maxTtl: Float,
)

data class SaveSlotSummary(
    val slotId: String,
    val label: String,
    val exists: Boolean = false,
    val summary: String = "Vazio",
    val isHardcore: Boolean = false,
)

data class InteractionPrompt(
    val targetId: String,
    val label: String,
    val detail: String,
    val targetX: Float = 0f,
    val targetY: Float = 0f,
    val targetZ: Float = 0f,
    val isEnemy: Boolean = false,
    val isHarvest: Boolean = false,
    val isBuilding: Boolean = false,
    val isVehicle: Boolean = false,
    val isNpc: Boolean = false,
    val isFishing: Boolean = false,
    val isBunker: Boolean = false,
    val isHospital: Boolean = false,
)

enum class ActivePanel {
    NONE, INVENTORY, CRAFTING, BUILD, STORAGE, TECH_TREE, TRADE, JOURNAL, MAP, CLOUD_RANKING, SETTINGS
}

data class GameUiState(
    val isInGame: Boolean = false,
    val hasSavedWorld: Boolean = false,
    val savedWorldSummary: String = "",
    val seed: Long = 204901L,
    val mode: GameMode = GameMode.SOLO,
    val gameDay: Int = 1,
    val timeOfDayHours: Float = 16.5f,
    val weather: WeatherType = WeatherType.CLEAR,
    val predictedNextWeather: WeatherType = WeatherType.OVERCAST,
    val weatherEtaSec: Float = 60f,
    val ambientTempC: Float = 19f,
    val ambientRadRate: Float = 0.05f,
    val currentBiome: BiomeType = BiomeType.ROAD,
    val currentChunkX: Int = 0,
    val currentChunkZ: Int = 0,
    val loadedChunkCount: Int = 0,
    val player: PlayerState = PlayerState(),
    val inventory: List<InventorySlot> = emptyList(),
    val currentWeightKg: Float = 0f,
    val maxWeightKg: Float = 25f,
    val resourceNodes: List<WorldResourceNode> = emptyList(),
    val ruins: List<RuinStructure> = emptyList(),
    val buildings: List<BuildingPlacement> = emptyList(),
    val powerGrid: PowerGridState = PowerGridState(),
    val vehicles: List<VehicleEntity> = emptyList(),
    val npcs: List<NpcEntity> = emptyList(),
    val activeNpcId: String? = null,
    val reputation: Int = 10,
    val unlockedTechIds: Set<String> = emptySet(),
    val claimedQuestIds: Set<String> = emptySet(),
    val visitedBiomes: Set<BiomeType> = emptySet(),
    val fishCaughtCount: Int = 0,
    val hasClaimableQuest: Boolean = false,
    val questWaypoint: Pair<Float, Float>? = null,
    val storage: List<InventorySlot> = emptyList(),
    val bunkerState: BunkerState = BunkerState(),
    val hospitalState: HospitalState = HospitalState(),
    val weeklyProgress: WeeklyProgress = WeeklyProgress(),
    val hasClaimableWeekly: Boolean = false,
    val lightningFlash: Float = 0f,
    val projectiles: List<ProjectileEntity> = emptyList(),
    val particles: List<WorldParticle> = emptyList(),
    val nightSiegeActive: Boolean = false,
    val activeSlotId: String = "solo_slot_1",
    val isHardcore: Boolean = false,
    val savedSlots: List<SaveSlotSummary> = listOf(
        SaveSlotSummary("solo_slot_1", "Slot 1"),
        SaveSlotSummary("solo_slot_2", "Slot 2"),
        SaveSlotSummary("solo_slot_3", "Slot 3"),
    ),
    val tutorialDismissed: Boolean = false,
    val creatures: List<CreatureEntity> = emptyList(),
    val activeEvent: WorldEvent? = null,
    val prompt: InteractionPrompt? = null,
    val activePanel: ActivePanel = ActivePanel.NONE,
    val buildModeType: BuildingType? = null,
    val buildPreviewX: Float = 0f,
    val buildPreviewY: Float = 0f,
    val buildPreviewZ: Float = 0f,
    val buildPreviewRotY: Float = 0f,
    val buildPreviewValid: Boolean = false,
    val cameraYawDeg: Float = 0f,
    val statusBanner: String? = null,
    val damageFlash: Float = 0f,
    val hudPrefs: HudPreferences = HudPreferences(),
    val killsCount: Int = 0,
    val resourcesGatheredCount: Int = 0,
    val isSaving: Boolean = false,
    val fpsEstimate: Int = 60,
    val geigerAlert: Boolean = false,
    val stealthStatus: StealthStatus = StealthStatus.HIDDEN,
)
