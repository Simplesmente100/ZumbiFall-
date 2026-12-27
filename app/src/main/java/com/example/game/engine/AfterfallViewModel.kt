package com.example.game.engine

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.game.ai.CreatureAiEngine
import com.example.game.audio.AfterfallAudioEngine
import com.example.game.core.ActivePanel
import com.example.game.core.BuildingPlacement
import com.example.game.core.BuildingType
import com.example.game.core.CreatureState
import com.example.game.core.GameMode
import com.example.game.core.GameUiState
import com.example.game.core.HudPreferences
import com.example.game.core.InteractionPrompt
import com.example.game.core.InventorySlot
import com.example.game.core.ItemCatalog
import com.example.game.core.NpcEntity
import com.example.game.core.PlayerState
import com.example.game.core.PlayerStats
import com.example.game.core.QuestCatalog
import com.example.game.core.ResourceType
import com.example.game.core.VehicleEntity
import com.example.game.core.WeatherType
import com.example.game.core.WorldEvent
import com.example.game.core.WorldResourceNode
import com.example.game.core.WorldSnapshot
import com.example.game.electricity.PowerGridSystem
import com.example.game.persistence.AfterfallDatabase
import com.example.game.persistence.AfterfallRepository
import com.example.game.survival.SurvivalEngine
import com.example.game.vehicles.VehicleSystem
import com.example.game.world.WeatherSystem
import com.example.game.world.WorldGenerator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

class AfterfallViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AfterfallDatabase.getInstance(application)
    private val repository = AfterfallRepository(db.worldSaveDao())
    private val audio = AfterfallAudioEngine(application)
    private val lock = Any()
    private val rng = Random(System.currentTimeMillis())

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    @Volatile private var liveState: GameUiState = _uiState.value
    @Volatile private var moveInputX = 0f
    @Volatile private var moveInputY = 0f

    private var weatherTimer = 65f
    private var autoSaveTimer = 0f
    private var eventTimer = 42f
    private var bannerTimer = 0f
    private var gameClockSec = 0f
    private var noiseX: Float? = null
    private var noiseZ: Float? = null
    private var noiseRadius = 0f
    private var noiseTimer = 0f
    private var uiPushAccum = 0f

    init {
        viewModelScope.launch {
            repository.savedWorldSummary.collect { entity ->
                synchronized(lock) {
                    val summary = if (entity != null) {
                        "Dia ${entity.gameDay} • ${WeatherSystem.formatClock(entity.timeOfDayHours)} • Semente ${entity.seed}"
                    } else ""
                    updateState(liveState.copy(hasSavedWorld = entity != null, savedWorldSummary = summary), forcePush = true)
                }
            }
        }
    }

    fun snapshotForRenderer(): GameUiState = liveState

    fun onLoadedChunksChanged(count: Int) {
        synchronized(lock) {
            if (liveState.loadedChunkCount != count) {
                updateState(liveState.copy(loadedChunkCount = count), forcePush = false)
            }
        }
    }

    fun onFpsUpdated(fps: Int) {
        synchronized(lock) {
            updateState(liveState.copy(fpsEstimate = fps), forcePush = false)
        }
    }

    fun setJoystickInput(x: Float, y: Float) {
        moveInputX = x.coerceIn(-1f, 1f)
        moveInputY = y.coerceIn(-1f, 1f)
    }

    fun onCameraDrag(deltaPx: Float) {
        synchronized(lock) {
            val sens = 0.28f * liveState.hudPrefs.cameraSensitivity
            updateState(liveState.copy(cameraYawDeg = (liveState.cameraYawDeg - deltaPx * sens) % 360f), forcePush = false)
        }
    }

    fun startNewWorld(seedInput: String, mode: GameMode = GameMode.SOLO) {
        if (!mode.isPlayableLocally) return
        val seed = seedInput.trim().toLongOrNull() ?: if (seedInput.isBlank()) {
            204901L + (System.currentTimeMillis() % 89999L)
        } else {
            seedInput.hashCode().toLong().let { if (it < 0) -it else it }
        }
        val generated = WorldGenerator.generateSector(seed)
        val spawnY = WorldGenerator.heightAt(0f, 6f, seed)
        val starterInv = listOf(
            InventorySlot("canned_food", 2),
            InventorySlot("clean_water", 2),
            InventorySlot("bandage", 2),
            InventorySlot("wood", 6),
            InventorySlot("stone", 3),
            InventorySlot("scrap", 5),
            InventorySlot("fuel", 1),
            InventorySlot("axe", 1),
        )
        val player = PlayerState(x = 0f, y = spawnY, z = 6f, rotationY = 0f, equippedItemId = "axe", stats = PlayerStats())
        val cc = WorldGenerator.chunkCoordAt(player.x, player.z)
        val spawnBiome = WorldGenerator.biomeAt(0f, 6f, seed)
        synchronized(lock) {
            weatherTimer = 70f; eventTimer = 40f; bannerTimer = 4.8f; gameClockSec = 0f
            updateState(
                liveState.copy(
                    isInGame = true, seed = seed, mode = mode, gameDay = 1, timeOfDayHours = 16.5f,
                    weather = WeatherType.CLEAR, predictedNextWeather = WeatherType.OVERCAST, weatherEtaSec = 70f,
                    currentBiome = spawnBiome,
                    currentChunkX = cc.cx, currentChunkZ = cc.cz,
                    player = player, inventory = starterInv,
                    currentWeightKg = ItemCatalog.totalWeight(starterInv),
                    maxWeightKg = SurvivalEngine.maxWeightKg(player),
                    resourceNodes = generated.resources, ruins = generated.ruins,
                    buildings = generated.initialCampBuildings, vehicles = generated.vehicles,
                    npcs = generated.npcs, creatures = generated.creatures,
                    unlockedTechIds = emptySet(), claimedQuestIds = emptySet(),
                    visitedBiomes = setOf(spawnBiome), fishCaughtCount = 0, reputation = 10,
                    activeEvent = null, activePanel = ActivePanel.NONE, buildModeType = null,
                    killsCount = 0, resourcesGatheredCount = 0,
                    statusBanner = "Setor 480×480m gerado (semente $seed). Confira o Diário de Missões!",
                ),
                forcePush = true,
            )
        }
        saveWorld()
    }

    fun continueSavedWorld() {
        viewModelScope.launch {
            val loaded = repository.loadWorld() ?: return@launch
            val generated = WorldGenerator.generateSector(loaded.seed)
            val restoredNodes = generated.resources.map { node ->
                val dep = loaded.depletedNodeIds[node.id]
                if (dep != null) node.copy(depletedAtGameTime = dep) else node
            }
            val playerGround = WorldGenerator.heightAt(loaded.player.x, loaded.player.z, loaded.seed)
            val player = loaded.player.copy(y = playerGround, isGrounded = true, drivingVehicleId = null)
            val cc = WorldGenerator.chunkCoordAt(player.x, player.z)
            val restoredBiome = WorldGenerator.biomeAt(player.x, player.z, loaded.seed)
            synchronized(lock) {
                weatherTimer = loaded.weatherTimer; bannerTimer = 4.0f
                updateState(
                    liveState.copy(
                        isInGame = true, seed = loaded.seed, mode = loaded.mode,
                        gameDay = loaded.gameDay, timeOfDayHours = loaded.timeOfDayHours, weather = loaded.weather,
                        currentBiome = restoredBiome,
                        currentChunkX = cc.cx, currentChunkZ = cc.cz,
                        player = player, inventory = loaded.inventory,
                        currentWeightKg = ItemCatalog.totalWeight(loaded.inventory),
                        maxWeightKg = SurvivalEngine.maxWeightKg(player),
                        resourceNodes = restoredNodes, ruins = generated.ruins,
                        buildings = if (loaded.buildings.isEmpty()) generated.initialCampBuildings else loaded.buildings,
                        vehicles = if (loaded.vehicles.isEmpty()) generated.vehicles else loaded.vehicles,
                        npcs = generated.npcs, creatures = generated.creatures,
                        unlockedTechIds = loaded.unlockedTechIds,
                        claimedQuestIds = loaded.claimedQuestIds,
                        visitedBiomes = loaded.visitedBiomes + restoredBiome,
                        fishCaughtCount = loaded.fishCaughtCount,
                        reputation = loaded.reputation,
                        activePanel = ActivePanel.NONE, buildModeType = null,
                        killsCount = loaded.killsCount, resourcesGatheredCount = loaded.resourcesGatheredCount,
                        statusBanner = "Progresso restaurado — Dia ${loaded.gameDay}.",
                    ),
                    forcePush = true,
                )
            }
        }
    }

    fun returnToMenu() {
        saveWorld()
        synchronized(lock) {
            moveInputX = 0f; moveInputY = 0f
            updateState(liveState.copy(isInGame = false, activePanel = ActivePanel.NONE, buildModeType = null), forcePush = true)
        }
    }

    fun saveWorld() {
        val state = liveState
        if (!state.isInGame) return
        val depleted = state.resourceNodes.filter { it.depletedAtGameTime != null }.associate { it.id to (it.depletedAtGameTime ?: 0f) }
        val snap = WorldSnapshot(
            seed = state.seed, mode = state.mode, gameDay = state.gameDay,
            timeOfDayHours = state.timeOfDayHours, weather = state.weather, weatherTimer = weatherTimer,
            player = state.player, inventory = state.inventory, depletedNodeIds = depleted,
            buildings = state.buildings, vehicles = state.vehicles,
            unlockedTechIds = state.unlockedTechIds,
            claimedQuestIds = state.claimedQuestIds,
            visitedBiomes = state.visitedBiomes,
            fishCaughtCount = state.fishCaughtCount,
            reputation = state.reputation,
            savedAtEpochSec = System.currentTimeMillis() / 1000L,
            killsCount = state.killsCount, resourcesGatheredCount = state.resourcesGatheredCount,
        )
        viewModelScope.launch {
            synchronized(lock) { updateState(liveState.copy(isSaving = true), forcePush = true) }
            repository.saveWorld(snap)
            audio.playSaveConfirm()
            synchronized(lock) {
                bannerTimer = 2.5f
                updateState(liveState.copy(isSaving = false, statusBanner = "Mundo salvo localmente."), forcePush = true)
            }
        }
    }

    fun deleteSaveAndReset() {
        viewModelScope.launch {
            repository.deleteSave()
            synchronized(lock) {
                updateState(liveState.copy(hasSavedWorld = false, savedWorldSummary = "", statusBanner = "Salvamento removido."), forcePush = true)
            }
        }
    }

    fun togglePanel(panel: ActivePanel) {
        synchronized(lock) {
            val next = if (liveState.activePanel == panel) ActivePanel.NONE else panel
            updateState(liveState.copy(activePanel = next), forcePush = true)
        }
    }

    fun closePanels() {
        synchronized(lock) { updateState(liveState.copy(activePanel = ActivePanel.NONE), forcePush = true) }
    }

    fun toggleCrouch() {
        synchronized(lock) {
            val p = liveState.player
            if (p.drivingVehicleId != null) return
            updateState(liveState.copy(player = p.copy(isCrouching = !p.isCrouching, isSprinting = false)), forcePush = true)
        }
    }

    fun toggleSprint() {
        synchronized(lock) {
            val p = liveState.player
            if (p.drivingVehicleId != null || p.stats.isFractured) return
            val nextSprint = !p.isSprinting && p.stats.stamina > 10f
            updateState(liveState.copy(player = p.copy(isSprinting = nextSprint, isCrouching = if (nextSprint) false else p.isCrouching)), forcePush = true)
        }
    }

    fun jump() {
        synchronized(lock) {
            val p = liveState.player
            if (p.drivingVehicleId != null) { exitVehicle(); return }
            if (p.isGrounded && !p.isDead && p.stats.stamina >= 8f) {
                emitNoise(p.x, p.z, 12f)
                updateState(
                    liveState.copy(player = p.copy(velocityY = 6.8f, isGrounded = false, isCrouching = false, stats = p.stats.copy(stamina = (p.stats.stamina - 8f).coerceAtLeast(0f)))),
                    forcePush = true,
                )
            }
        }
    }

    fun exitVehicle() {
        synchronized(lock) {
            val p = liveState.player
            val vid = p.drivingVehicleId ?: return
            val veh = liveState.vehicles.find { it.id == vid }
            val exitX = (veh?.x ?: p.x) + cos(veh?.rotationY ?: 0f) * 2.1f
            val exitZ = (veh?.z ?: p.z) - sin(veh?.rotationY ?: 0f) * 2.1f
            val exitY = WorldGenerator.heightAt(exitX, exitZ, liveState.seed)
            updateState(
                liveState.copy(
                    player = p.copy(x = exitX, y = exitY, z = exitZ, drivingVehicleId = null, isGrounded = true),
                    statusBanner = "Saiu de ${veh?.type?.displayName ?: "veículo"}.",
                ),
                forcePush = true,
            )
            bannerTimer = 2.0f
        }
    }

    fun respawnPlayer() {
        synchronized(lock) {
            val y = WorldGenerator.heightAt(0f, 6f, liveState.seed)
            updateState(
                liveState.copy(
                    player = liveState.player.copy(
                        x = 0f, y = y, z = 6f, velocityY = 0f, isGrounded = true, drivingVehicleId = null, isDead = false,
                        stats = PlayerStats(health = 75f, hunger = 65f, thirst = 65f, stamina = 100f, sleep = 80f, radiation = 0f),
                    ),
                    statusBanner = "Você retornou ao acampamento inicial.",
                ),
                forcePush = true,
            )
            bannerTimer = 3.5f
        }
        saveWorld()
    }

    fun useOrEquipItem(itemId: String) {
        synchronized(lock) {
            val state = liveState
            if (state.inventory.none { it.itemId == itemId && it.quantity > 0 }) return
            val (nextPlayer, shouldConsume) = SurvivalEngine.consumeItem(state.player, itemId)
            val nextInv = if (shouldConsume) SurvivalEngine.removeItem(state.inventory, itemId, 1) else state.inventory
            val def = ItemCatalog.get(itemId)
            bannerTimer = 2.5f
            updateState(
                state.copy(
                    player = nextPlayer, inventory = nextInv,
                    currentWeightKg = ItemCatalog.totalWeight(nextInv),
                    maxWeightKg = SurvivalEngine.maxWeightKg(nextPlayer),
                    statusBanner = if (shouldConsume) "Usou: ${def?.name ?: itemId}" else "Equipou: ${def?.name ?: itemId}",
                ),
                forcePush = true,
            )
        }
    }

    fun dropItem(itemId: String) {
        synchronized(lock) {
            val nextInv = SurvivalEngine.removeItem(liveState.inventory, itemId, 1)
            val nextEquipped = if (liveState.player.equippedItemId == itemId && nextInv.none { it.itemId == itemId }) null else liveState.player.equippedItemId
            updateState(liveState.copy(inventory = nextInv, player = liveState.player.copy(equippedItemId = nextEquipped), currentWeightKg = ItemCatalog.totalWeight(nextInv)), forcePush = true)
        }
    }

    fun craftRecipe(recipeId: String) {
        synchronized(lock) {
            val recipe = ItemCatalog.recipes.find { it.id == recipeId } ?: return
            val (nextInv, ok) = SurvivalEngine.craft(liveState.inventory, recipe, liveState.unlockedTechIds)
            if (!ok) {
                bannerTimer = 2.5f
                updateState(liveState.copy(statusBanner = "Faltam materiais ou tecnologia."), forcePush = true)
                return
            }
            val outName = ItemCatalog.get(recipe.outputItemId)?.name ?: recipe.outputItemId
            audio.playCraftSuccess()
            var nextPlayer = liveState.player
            if (recipe.outputItemId == "rad_mask") nextPlayer = nextPlayer.copy(hasRadMask = true)
            if (recipe.outputItemId == "backpack") nextPlayer = nextPlayer.copy(hasReinforcedPack = true)
            bannerTimer = 3.0f
            updateState(
                liveState.copy(
                    inventory = nextInv, player = nextPlayer,
                    currentWeightKg = ItemCatalog.totalWeight(nextInv),
                    maxWeightKg = SurvivalEngine.maxWeightKg(nextPlayer),
                    statusBanner = "Fabricado: $outName (x${recipe.outputQuantity})",
                ),
                forcePush = true,
            )
        }
    }

    fun unlockTech(techId: String) {
        synchronized(lock) {
            val node = ItemCatalog.techTree.find { it.id == techId } ?: return
            if (techId in liveState.unlockedTechIds) return
            val canUnlock = node.cost.all { req ->
                liveState.inventory.sumOf { if (it.itemId == req.itemId) it.quantity else 0 } >= req.quantity
            }
            if (!canUnlock) {
                bannerTimer = 2.6f
                updateState(liveState.copy(statusBanner = "Recursos insuficientes para pesquisa."), forcePush = true)
                return
            }
            var nextInv = liveState.inventory
            node.cost.forEach { nextInv = SurvivalEngine.removeItem(nextInv, it.itemId, it.quantity) }
            bannerTimer = 3.2f
            updateState(
                liveState.copy(
                    inventory = nextInv,
                    currentWeightKg = ItemCatalog.totalWeight(nextInv),
                    unlockedTechIds = liveState.unlockedTechIds + techId,
                    statusBanner = "Pesquisa concluída: ${node.name}!",
                ),
                forcePush = true,
            )
        }
        saveWorld()
    }

    fun executeTrade(offerId: String) {
        synchronized(lock) {
            val offer = ItemCatalog.tradeOffers.find { it.id == offerId } ?: return
            if (liveState.reputation < offer.requiredReputation) return
            val owned = liveState.inventory.sumOf { if (it.itemId == offer.giveItemId) it.quantity else 0 }
            if (owned < offer.giveQty) {
                bannerTimer = 2.4f
                updateState(liveState.copy(statusBanner = "Itens insuficientes para troca."), forcePush = true)
                return
            }
            var nextInv = SurvivalEngine.removeItem(liveState.inventory, offer.giveItemId, offer.giveQty)
            nextInv = SurvivalEngine.addItem(nextInv, offer.receiveItemId, offer.receiveQty)
            val recName = ItemCatalog.get(offer.receiveItemId)?.name ?: offer.receiveItemId
            bannerTimer = 3.0f
            updateState(
                liveState.copy(
                    inventory = nextInv,
                    currentWeightKg = ItemCatalog.totalWeight(nextInv),
                    reputation = (liveState.reputation + offer.reputationGain).coerceAtMost(100),
                    statusBanner = "Troca realizada: +${offer.receiveQty} $recName (+${offer.reputationGain} rep.)",
                ),
                forcePush = true,
            )
        }
    }

    fun claimQuest(questId: String) {
        synchronized(lock) {
            val view = QuestCatalog.evaluate(liveState).find { it.quest.id == questId } ?: return
            if (!view.canClaim) return
            var nextInv = liveState.inventory
            view.quest.rewards.forEach { r -> nextInv = SurvivalEngine.addItem(nextInv, r.itemId, r.quantity) }
            audio.playSaveConfirm()
            bannerTimer = 3.6f
            val rewardSummary = view.quest.rewards.joinToString(", ") {
                "+${it.quantity} ${ItemCatalog.get(it.itemId)?.name ?: it.itemId}"
            }
            updateState(
                liveState.copy(
                    inventory = nextInv,
                    currentWeightKg = ItemCatalog.totalWeight(nextInv),
                    claimedQuestIds = liveState.claimedQuestIds + questId,
                    reputation = (liveState.reputation + view.quest.reputationGain).coerceAtMost(100),
                    statusBanner = "Missão concluída: ${view.quest.title}! ($rewardSummary)",
                ),
                forcePush = true,
            )
        }
        saveWorld()
    }

    fun enterBuildMode(type: BuildingType) {
        synchronized(lock) {
            val state = liveState
            if (type.requiredTechId != null && type.requiredTechId !in state.unlockedTechIds) {
                bannerTimer = 2.8f
                updateState(state.copy(statusBanner = "Pesquise na Árvore Tecnológica primeiro."), forcePush = true)
                return
            }
            val hasMaterials = type.cost.all { req ->
                state.inventory.sumOf { if (it.itemId == req.itemId) it.quantity else 0 } >= req.quantity
            }
            if (!hasMaterials) {
                bannerTimer = 2.8f
                updateState(state.copy(statusBanner = "Faltam recursos para ${type.displayName}."), forcePush = true)
                return
            }
            updateState(state.copy(activePanel = ActivePanel.NONE, buildModeType = type, buildPreviewRotY = state.player.rotationY), forcePush = true)
        }
    }

    fun rotateBuildPreview() {
        synchronized(lock) { updateState(liveState.copy(buildPreviewRotY = liveState.buildPreviewRotY + 0.785398f), forcePush = true) }
    }

    fun cancelBuildMode() {
        synchronized(lock) { updateState(liveState.copy(buildModeType = null), forcePush = true) }
    }

    fun confirmBuildPlacement() {
        synchronized(lock) {
            val state = liveState
            val bt = state.buildModeType ?: return
            if (!state.buildPreviewValid) {
                bannerTimer = 2.2f
                updateState(state.copy(statusBanner = "Local inválido para construção."), forcePush = true)
                return
            }
            var nextInv = state.inventory
            bt.cost.forEach { nextInv = SurvivalEngine.removeItem(nextInv, it.itemId, it.quantity) }
            val newB = BuildingPlacement(
                id = "bld_${System.currentTimeMillis()}", type = bt,
                x = state.buildPreviewX, y = state.buildPreviewY, z = state.buildPreviewZ,
                rotationY = state.buildPreviewRotY, hp = bt.maxHp,
                plantedAtEpochSec = System.currentTimeMillis() / 1000L,
                cropProgress = 0.05f,
                fuelSeconds = if (bt == BuildingType.GENERATOR) 140f else 0f,
                energyStored = if (bt == BuildingType.BATTERY) 35f else 0f,
            )
            emitNoise(newB.x, newB.z, 18f)
            audio.playBuildPlaced()
            bannerTimer = 3.0f
            updateState(
                state.copy(
                    inventory = nextInv, currentWeightKg = ItemCatalog.totalWeight(nextInv),
                    buildings = state.buildings + newB, buildModeType = null,
                    statusBanner = "${bt.displayName} construída!",
                ),
                forcePush = true,
            )
        }
        saveWorld()
    }

    fun performAttackOrHarvest() {
        synchronized(lock) {
            val state = liveState
            if (!state.isInGame || state.player.isDead) return
            if (state.player.drivingVehicleId != null) { exitVehicle(); return }
            val p = state.player
            val meleeDmg = p.equippedItemId?.let { ItemCatalog.get(it)?.meleeDamage }?.takeIf { it > 0f } ?: 14f
            emitNoise(p.x, p.z, 16f)

            val targetIdx = state.creatures.indexOfFirst {
                it.state != CreatureState.DEAD && hypot(it.x - p.x, it.z - p.z) < 3.6f
            }
            if (targetIdx >= 0) {
                audio.playMeleeHit()
                val c = state.creatures[targetIdx]
                val nextHp = (c.hp - meleeDmg).coerceAtLeast(0f)
                val list = state.creatures.toMutableList()
                var nextInv = state.inventory
                var nextKills = state.killsCount
                val msg = if (nextHp <= 0f) {
                    list[targetIdx] = c.copy(hp = 0f, state = CreatureState.DEAD, respawnTimer = 95f, hitFlash = 1f)
                    nextInv = SurvivalEngine.addItem(nextInv, c.type.lootItemId, 1)
                    if (!c.type.isPassive) nextInv = SurvivalEngine.addItem(nextInv, "scrap", 1)
                    nextKills += 1
                    val lootName = ItemCatalog.get(c.type.lootItemId)?.name ?: c.type.lootItemId
                    "${c.type.displayName} abatido! (+$lootName)"
                } else {
                    val pd = hypot(c.x - p.x, c.z - p.z).coerceAtLeast(0.1f)
                    list[targetIdx] = c.copy(hp = nextHp, x = c.x + ((c.x - p.x) / pd) * 0.7f, z = c.z + ((c.z - p.z) / pd) * 0.7f, hitFlash = 1f)
                    "${c.type.displayName}: -${meleeDmg.toInt()} HP"
                }
                bannerTimer = 2.4f
                updateState(
                    state.copy(player = p.copy(attackAnimTimer = 0.28f), creatures = list, inventory = nextInv, currentWeightKg = ItemCatalog.totalWeight(nextInv), killsCount = nextKills, statusBanner = msg),
                    forcePush = true,
                )
                return
            }
            interact()
            updateState(liveState.copy(player = liveState.player.copy(attackAnimTimer = 0.25f)), forcePush = true)
        }
    }

    fun interact() {
        synchronized(lock) {
            val state = liveState
            if (!state.isInGame || state.player.isDead) return
            val p = state.player

            // 1. Exit vehicle if driving
            if (p.drivingVehicleId != null) { exitVehicle(); return }

            // 2. Friendly NPC -> Open Trade panel
            val npc = state.npcs.firstOrNull { hypot(it.x - p.x, it.z - p.z) < 4.0f }
            if (npc != null) {
                updateState(state.copy(activePanel = ActivePanel.TRADE, activeNpcId = npc.id), forcePush = true)
                return
            }

            // 3. Nearby Vehicle -> Enter (or repair if holding repair_kit and damaged heavily)
            val vehIdx = state.vehicles.indexOfFirst { hypot(it.x - p.x, it.z - p.z) < 3.9f }
            if (vehIdx >= 0) {
                val veh = state.vehicles[vehIdx]
                val list = state.vehicles.toMutableList()
                val hasFuelItem = state.inventory.any { it.itemId == "fuel" && it.quantity > 0 }
                val hasRepairKit = state.inventory.any { it.itemId == "repair_kit" && it.quantity > 0 }
                if (veh.fuel < 8f && hasFuelItem) {
                    list[vehIdx] = VehicleSystem.refuel(veh)
                    val nextInv = SurvivalEngine.removeItem(state.inventory, "fuel", 1)
                    bannerTimer = 2.5f
                    updateState(state.copy(vehicles = list, inventory = nextInv, currentWeightKg = ItemCatalog.totalWeight(nextInv), statusBanner = "${veh.type.displayName} reabastecida!"), forcePush = true)
                    return
                }
                if (veh.hp < 40f && hasRepairKit) {
                    list[vehIdx] = VehicleSystem.repair(veh)
                    val nextInv = SurvivalEngine.removeItem(state.inventory, "repair_kit", 1)
                    bannerTimer = 2.5f
                    updateState(state.copy(vehicles = list, inventory = nextInv, currentWeightKg = ItemCatalog.totalWeight(nextInv), statusBanner = "${veh.type.displayName} reparada!"), forcePush = true)
                    return
                }
                bannerTimer = 2.6f
                updateState(
                    state.copy(
                        player = p.copy(drivingVehicleId = veh.id, x = veh.x, y = veh.y, z = veh.z, rotationY = veh.rotationY, isCrouching = false, isSprinting = false),
                        statusBanner = "Dirigindo ${veh.type.displayName}. Use o joystick e PULAR para sair.",
                    ),
                    forcePush = true,
                )
                return
            }

            // 4. Interactable structures: farm plots, animal coops, water collectors, or refuelable generators
            val bIdx = state.buildings.indexOfFirst {
                ((it.type.isFarmPlot && it.cropProgress >= 0.99f) ||
                    (it.type.isAnimalPen && it.cropProgress >= 0.99f) ||
                    (it.type.producesWater && it.waterStored >= 1f) ||
                    (it.type == BuildingType.GENERATOR && it.fuelSeconds < 60f)) &&
                    hypot(it.x - p.x, it.z - p.z) < 3.6f
            }
            if (bIdx >= 0) {
                val b = state.buildings[bIdx]
                val bList = state.buildings.toMutableList()
                var nextInv = state.inventory
                var msg = ""
                when {
                    b.type.isFarmPlot -> {
                        nextInv = SurvivalEngine.addItem(nextInv, "berries", 3)
                        nextInv = SurvivalEngine.addItem(nextInv, "herb", 1)
                        bList[bIdx] = b.copy(cropProgress = 0.05f, plantedAtEpochSec = System.currentTimeMillis() / 1000L)
                        msg = "Colheita realizada! (+3 Frutas, +1 Erva)"
                    }
                    b.type.isAnimalPen -> {
                        nextInv = SurvivalEngine.addItem(nextInv, "egg", 2)
                        bList[bIdx] = b.copy(cropProgress = 0.05f, plantedAtEpochSec = System.currentTimeMillis() / 1000L)
                        msg = "Coletou +2 Ovos Frescos do Galinheiro!"
                    }
                    b.type.producesWater -> {
                        nextInv = SurvivalEngine.addItem(nextInv, "clean_water", 1)
                        bList[bIdx] = b.copy(waterStored = (b.waterStored - 1f).coerceAtLeast(0f))
                        msg = "Água purificada coletada! (+1)"
                    }
                    b.type == BuildingType.GENERATOR -> {
                        if (nextInv.any { it.itemId == "fuel" && it.quantity > 0 }) {
                            nextInv = SurvivalEngine.removeItem(nextInv, "fuel", 1)
                            bList[bIdx] = b.copy(fuelSeconds = b.fuelSeconds + 140f)
                            msg = "Gerador abastecido (+140s energia)."
                        } else {
                            msg = "Sem combustível para abastecer o gerador."
                        }
                    }
                }
                bannerTimer = 2.8f
                updateState(state.copy(buildings = bList, inventory = nextInv, currentWeightKg = ItemCatalog.totalWeight(nextInv), resourcesGatheredCount = state.resourcesGatheredCount + 1, statusBanner = msg), forcePush = true)
                return
            }

            // 5. Resource node harvesting
            val nodeIdx = state.resourceNodes.indexOfFirst {
                it.depletedAtGameTime == null && hypot(it.x - p.x, it.z - p.z) < 3.6f
            }
            if (nodeIdx >= 0) {
                val n = state.resourceNodes[nodeIdx]
                val bonus = p.equippedItemId?.let { ItemCatalog.get(it)?.harvestBonus } ?: 1f
                val nextHp = n.hp - (22f * bonus)
                val nodes = state.resourceNodes.toMutableList()
                var nextInv = state.inventory
                var gathered = state.resourcesGatheredCount
                val itemDef = ItemCatalog.get(n.type.yieldItemId)
                val msg = if (nextHp <= 0f) {
                    val qty = rng.nextInt(n.type.yieldMin, n.type.yieldMax + 1)
                    if (ItemCatalog.totalWeight(nextInv) + (itemDef?.weightKg ?: 0.5f) * qty <= state.maxWeightKg + 2f) {
                        nextInv = SurvivalEngine.addItem(nextInv, n.type.yieldItemId, qty)
                        if (n.type == ResourceType.TECH_CACHE) nextInv = SurvivalEngine.addItem(nextInv, "radio_chip", 1)
                        gathered += qty
                        nodes[nodeIdx] = n.copy(hp = 0f, depletedAtGameTime = gameClockSec)
                        if (n.type == ResourceType.TECH_CACHE) "+$qty Projeto +1 Componente!" else "+$qty ${itemDef?.name ?: n.type.yieldItemId}"
                    } else "Mochila cheia! Fabrique a Mochila Reforçada."
                } else {
                    nodes[nodeIdx] = n.copy(hp = nextHp)
                    "Coletando ${n.type.displayName} (${((nextHp / n.type.maxHp) * 100f).toInt()}%)"
                }
                emitNoise(n.x, n.z, 14f)
                audio.playHarvestHit()
                bannerTimer = 2.4f
                updateState(
                    state.copy(player = p.copy(attackAnimTimer = 0.24f), resourceNodes = nodes, inventory = nextInv, currentWeightKg = ItemCatalog.totalWeight(nextInv), resourcesGatheredCount = gathered, statusBanner = msg),
                    forcePush = true,
                )
                return
            }

            // 6. Fishing at the Contaminated Lake shore or wooden dock
            if (WorldGenerator.isNearFishingSpot(p.x, p.z)) {
                if (p.stats.stamina < 8f) {
                    bannerTimer = 2.2f
                    updateState(state.copy(statusBanner = "Energia baixa para pescar. Descanse um pouco."), forcePush = true)
                    return
                }
                val hasRod = p.equippedItemId == "fishing_rod" || state.inventory.any { it.itemId == "fishing_rod" && it.quantity > 0 }
                val caughtCount = if (hasRod) rng.nextInt(1, 3) else if (rng.nextFloat() < 0.72f) 1 else 0
                val nextStats = p.stats.copy(stamina = (p.stats.stamina - 8f).coerceAtLeast(0f))
                val nextPlayer = p.copy(stats = nextStats, attackAnimTimer = 0.26f)
                emitNoise(p.x, p.z, 10f)
                audio.playHarvestHit()
                bannerTimer = 2.6f
                if (caughtCount > 0) {
                    val nextInv = SurvivalEngine.addItem(state.inventory, "raw_fish", caughtCount)
                    val tip = if (hasRod) " (Vara de Pesca)" else " (improvisado)"
                    updateState(
                        state.copy(
                            player = nextPlayer,
                            inventory = nextInv,
                            currentWeightKg = ItemCatalog.totalWeight(nextInv),
                            fishCaughtCount = state.fishCaughtCount + caughtCount,
                            resourcesGatheredCount = state.resourcesGatheredCount + caughtCount,
                            statusBanner = "Pescou +$caughtCount Peixe Cru$tip!",
                        ),
                        forcePush = true,
                    )
                } else {
                    updateState(
                        state.copy(
                            player = nextPlayer,
                            statusBanner = "Nada mordeu a isca. Fabrique uma Vara de Pesca!",
                        ),
                        forcePush = true,
                    )
                }
            }
        }
    }

    fun updateHudPrefs(prefs: HudPreferences) {
        audio.audioEnabled = prefs.audioEnabled
        audio.hapticsEnabled = prefs.hapticsEnabled
        synchronized(lock) { updateState(liveState.copy(hudPrefs = prefs), forcePush = true) }
    }

    fun onFrameTick(dt: Float) {
        synchronized(lock) {
            val state = liveState
            if (!state.isInGame) return
            gameClockSec += dt

            if (bannerTimer > 0f) bannerTimer -= dt
            val nextBanner = if (bannerTimer <= 0f) null else state.statusBanner
            val nextFlash = (state.damageFlash - dt * 2.5f).coerceAtLeast(0f)

            if (noiseTimer > 0f) {
                noiseTimer -= dt
                if (noiseTimer <= 0f) { noiseX = null; noiseZ = null; noiseRadius = 0f }
            }

            // 1. Weather & forecast
            val wRes = WeatherSystem.tick(state.gameDay, state.timeOfDayHours, state.weather, state.predictedNextWeather, weatherTimer, dt, rng)
            weatherTimer = wRes.weatherTimer

            // 2. Player OR Vehicle Movement
            var p = state.player
            var nextVehicles = state.vehicles
            var dmgFlash = nextFlash
            val activeVehId = p.drivingVehicleId

            if (activeVehId != null) {
                val vIdx = nextVehicles.indexOfFirst { it.id == activeVehId }
                if (vIdx >= 0) {
                    val driveRes = VehicleSystem.tickDrive(nextVehicles[vIdx], moveInputY, moveInputX, state.seed, dt) { x, z -> isBlocked(x, z, state) }
                    val list = nextVehicles.toMutableList()
                    list[vIdx] = driveRes.vehicle
                    nextVehicles = list
                    p = p.copy(x = driveRes.vehicle.x, y = driveRes.vehicle.y, z = driveRes.vehicle.z, rotationY = driveRes.vehicle.rotationY, isMoving = abs(driveRes.vehicle.speed) > 0.3f)
                    if (abs(driveRes.vehicle.speed) > 1.5f) emitNoise(p.x, p.z, 24f)
                    if (driveRes.hitObstacle) dmgFlash = 0.55f
                }
            } else {
                val yawRad = Math.toRadians(state.cameraYawDeg.toDouble()).toFloat()
                val forwardX = sin(yawRad); val forwardZ = cos(yawRad)
                val rightX = -cos(yawRad); val rightZ = sin(yawRad)
                val moveLen = hypot(moveInputX, moveInputY)
                val moving = !p.isDead && moveLen > 0.12f
                var nx = p.x; var nz = p.z; var rotY = p.rotationY

                if (moving) {
                    val wx = forwardX * moveInputY + rightX * moveInputX
                    val wz = forwardZ * moveInputY + rightZ * moveInputX
                    val wlen = hypot(wx, wz).coerceAtLeast(0.001f)
                    val dirX = wx / wlen; val dirZ = wz / wlen
                    val fractureMult = if (p.stats.isFractured) 0.62f else 1.0f
                    val speed = (when { p.isCrouching -> 3.0f; p.isSprinting -> 7.6f; else -> 5.0f }) * fractureMult * moveLen.coerceAtMost(1f)
                    val candX = (p.x + dirX * speed * dt).coerceIn(-WorldGenerator.WORLD_HALF_EXTENT + 6f, WorldGenerator.WORLD_HALF_EXTENT - 6f)
                    val candZ = (p.z + dirZ * speed * dt).coerceIn(-WorldGenerator.WORLD_HALF_EXTENT + 6f, WorldGenerator.WORLD_HALF_EXTENT - 6f)
                    if (!isBlocked(candX, candZ, state)) { nx = candX; nz = candZ }
                    else if (!isBlocked(candX, p.z, state)) nx = candX
                    else if (!isBlocked(p.x, candZ, state)) nz = candZ
                    rotY = atan2(dirX, dirZ)
                    if (p.isSprinting) emitNoise(nx, nz, 14f)
                }

                val groundY = maxOf(WorldGenerator.heightAt(nx, nz, state.seed), WorldGenerator.WATER_LEVEL - 0.1f)
                var ny = p.y + p.velocityY * dt
                var velY = p.velocityY - 17.5f * dt
                var grounded = false
                if (ny <= groundY) { ny = groundY; velY = 0f; grounded = true }

                p = p.copy(
                    x = nx, y = ny, z = nz, velocityY = velY, rotationY = rotY, isGrounded = grounded,
                    isMoving = moving, walkCycle = if (moving) p.walkCycle + dt * (if (p.isSprinting) 13f else 8.5f) else 0f,
                    attackAnimTimer = (p.attackAnimTimer - dt).coerceAtLeast(0f),
                )
            }

            // 3. Camp Power Grid + Passive Farming / Animal Pens / Water Collectors
            val pwrRes = PowerGridSystem.tick(state.buildings, wRes.timeOfDayHours, dt)
            val nextBuildings = pwrRes.buildings.map { b ->
                when {
                    b.type.isFarmPlot -> b.copy(cropProgress = (b.cropProgress + (dt / 120f) * (if (wRes.weather.rainIntensity > 0.2f) 1.7f else 1f)).coerceIn(0f, 1f))
                    b.type.isAnimalPen -> b.copy(cropProgress = (b.cropProgress + (dt / 95f)).coerceIn(0f, 1f))
                    b.type.producesWater -> b.copy(waterStored = (b.waterStored + (if (wRes.weather.rainIntensity > 0.2f) dt / 24f else dt / 70f)).coerceIn(0f, 3f))
                    else -> b
                }
            }
            val lightRepelPoints = nextBuildings
                .filter { it.type == BuildingType.CAMPFIRE || (it.type == BuildingType.FLOODLIGHT && pwrRes.gridState.gridPowered) }
                .map { it.x to it.z }

            // 4. Survival Tick
            val biome = WorldGenerator.biomeAt(p.x, p.z, state.seed)
            val visitedBiomes = if (biome in state.visitedBiomes) state.visitedBiomes else state.visitedBiomes + biome
            val ambientTemp = WeatherSystem.ambientTemperatureC(biome, wRes.weather, wRes.timeOfDayHours)
            val ambientRad = biome.baseRadRate + wRes.weather.radBonus
            audio.tickGeiger(ambientRad, dt)
            p = SurvivalEngine.tick(p, biome, wRes.weather, ambientTemp, nextBuildings, dt)

            // 5. Creature & Wildlife AI
            val aiRes = CreatureAiEngine.tickAll(state.creatures, p, state.seed, noiseX, noiseZ, noiseRadius, lightRepelPoints, dt, rng)
            if (aiRes.damageToPlayer > 0f && !p.isDead) {
                audio.playPlayerHurt()
                val hp = (p.stats.health - aiRes.damageToPlayer).coerceAtLeast(0f)
                p = p.copy(
                    isDead = hp <= 0f,
                    stats = p.stats.copy(
                        health = hp,
                        isBleeding = p.stats.isBleeding || aiRes.causedBleed,
                        isInfected = p.stats.isInfected || aiRes.causedInfection,
                        isFractured = p.stats.isFractured || aiRes.causedFracture,
                    ),
                )
                dmgFlash = 0.72f
            }

            // 6. Resource Respawn & Dynamic Supply Events
            val nextResources = state.resourceNodes.map { node ->
                val dep = node.depletedAtGameTime
                if (dep != null && gameClockSec - dep > 110f) node.copy(hp = node.type.maxHp, depletedAtGameTime = null) else node
            }
            eventTimer -= dt
            var nextEvent = state.activeEvent?.let { if (it.timeRemaining - dt <= 0f) null else it.copy(timeRemaining = it.timeRemaining - dt) }
            var finalResources = nextResources
            var bannerOut = nextBanner
            if (eventTimer <= 0f && nextEvent == null) {
                eventTimer = 95f
                val ex = (rng.nextFloat() * 2f - 1f) * 80f
                val ez = (rng.nextFloat() * 2f - 1f) * 80f
                nextEvent = WorldEvent("evt_${gameClockSec.toInt()}", "Queda de Suprimentos", "Sinal de rádio detectado em (${ex.toInt()}, ${ez.toInt()}).", ex, ez, 85f)
                finalResources = nextResources + WorldResourceNode("evt_crate_${gameClockSec.toInt()}", ResourceType.SUPPLY_CRATE, ex, ez, WorldGenerator.heightAt(ex, ez, state.seed), 1.25f, 0f, 18f)
                bannerOut = "EVENTO RÁDIO: Queda de Suprimentos em (${ex.toInt()}, ${ez.toInt()})!"
                bannerTimer = 4.5f
            }

            val bt = state.buildModeType
            val previewX = p.x + sin(p.rotationY) * 4.0f
            val previewZ = p.z + cos(p.rotationY) * 4.0f
            val previewY = WorldGenerator.heightAt(previewX, previewZ, state.seed)
            val previewValid = bt != null && previewY > WorldGenerator.WATER_LEVEL + 0.1f && !isBlocked(previewX, previewZ, state) &&
                nextBuildings.none { hypot(it.x - previewX, it.z - previewZ) < 1.8f }

            val prompt = computePrompt(p, finalResources, nextBuildings, nextVehicles, state.npcs, aiRes.creatures)
            val cc = WorldGenerator.chunkCoordAt(p.x, p.z)

            autoSaveTimer += dt
            val shouldAutoSave = autoSaveTimer >= 25f
            if (shouldAutoSave) autoSaveTimer = 0f

            val updated = state.copy(
                gameDay = wRes.day, timeOfDayHours = wRes.timeOfDayHours, weather = wRes.weather,
                predictedNextWeather = wRes.predictedNextWeather, weatherEtaSec = wRes.weatherTimer.coerceAtLeast(0f),
                ambientTempC = ambientTemp, ambientRadRate = ambientRad, currentBiome = biome,
                visitedBiomes = visitedBiomes,
                currentChunkX = cc.cx, currentChunkZ = cc.cz,
                player = p, resourceNodes = finalResources, buildings = nextBuildings, powerGrid = pwrRes.gridState,
                vehicles = nextVehicles, creatures = aiRes.creatures, activeEvent = nextEvent, prompt = prompt,
                buildPreviewX = previewX, buildPreviewY = previewY, buildPreviewZ = previewZ, buildPreviewValid = previewValid,
                statusBanner = bannerOut, damageFlash = dmgFlash, geigerAlert = ambientRad >= 0.35f,
            )
            uiPushAccum += dt
            val pushUi = uiPushAccum >= 0.05f
            if (pushUi) uiPushAccum = 0f
            updateState(updated, forcePush = pushUi)
            if (shouldAutoSave) saveWorld()
        }
    }

    private fun computePrompt(
        p: PlayerState,
        nodes: List<WorldResourceNode>,
        buildings: List<BuildingPlacement>,
        vehicles: List<VehicleEntity>,
        npcs: List<NpcEntity>,
        creatures: List<com.example.game.core.CreatureEntity>,
    ): InteractionPrompt? {
        if (p.drivingVehicleId != null) {
            val v = vehicles.find { it.id == p.drivingVehicleId } ?: return null
            return InteractionPrompt(v.id, v.type.displayName, "Comb.: ${v.fuel.toInt()}L • Int.: ${v.hp.toInt()} HP — PULAR para sair", isVehicle = true)
        }
        val npc = npcs.firstOrNull { hypot(it.x - p.x, it.z - p.z) < 4.0f }
        if (npc != null) return InteractionPrompt(npc.id, npc.name, "Toque em INTERAGIR para negociar", isNpc = true)
        val veh = vehicles.firstOrNull { hypot(it.x - p.x, it.z - p.z) < 3.9f }
        if (veh != null) return InteractionPrompt(veh.id, veh.type.displayName, "Comb.: ${veh.fuel.toInt()}L — Toque para dirigir", isVehicle = true)
        val enemy = creatures.filter { it.state != CreatureState.DEAD && hypot(it.x - p.x, it.z - p.z) < 4.2f }.minByOrNull { hypot(it.x - p.x, it.z - p.z) }
        if (enemy != null) return InteractionPrompt(enemy.id, enemy.type.displayName, "${enemy.hp.toInt()} HP — Toque em ATACAR", isEnemy = true)
        val bld = buildings.filter {
            ((it.type.isFarmPlot && it.cropProgress >= 0.99f) || (it.type.isAnimalPen && it.cropProgress >= 0.99f) ||
                (it.type.producesWater && it.waterStored >= 1f) || (it.type == BuildingType.GENERATOR && it.fuelSeconds < 60f)) &&
                hypot(it.x - p.x, it.z - p.z) < 3.6f
        }.minByOrNull { hypot(it.x - p.x, it.z - p.z) }
        if (bld != null) {
            val detail = when {
                bld.type.isFarmPlot -> "Colher plantação"
                bld.type.isAnimalPen -> "Coletar ovos frescos"
                bld.type.producesWater -> "Coletar água purificada"
                else -> "Abastecer gerador (1 combustível)"
            }
            return InteractionPrompt(bld.id, bld.type.displayName, detail, isBuilding = true)
        }
        val node = nodes.filter { it.depletedAtGameTime == null && hypot(it.x - p.x, it.z - p.z) < 3.6f }.minByOrNull { hypot(it.x - p.x, it.z - p.z) }
        if (node != null) {
            val outName = ItemCatalog.get(node.type.yieldItemId)?.name ?: node.type.yieldItemId
            return InteractionPrompt(node.id, node.type.displayName, "Coletar $outName", isHarvest = true)
        }
        if (WorldGenerator.isNearFishingSpot(p.x, p.z)) {
            return InteractionPrompt("lake_fishing", "Lago Contaminado", "Toque em INTERAGIR para pescar", isFishing = true)
        }
        return null
    }

    private fun isBlocked(x: Float, z: Float, state: GameUiState): Boolean {
        for (r in state.ruins) {
            if (abs(x - r.x) < r.width * 0.5f + 0.5f && abs(z - r.z) < r.depth * 0.5f + 0.5f) return true
        }
        for (b in state.buildings) {
            if (b.type == BuildingType.WALL) {
                val dx = x - b.x; val dz = z - b.z
                val c = cos(-b.rotationY); val s = sin(-b.rotationY)
                if (abs(dx * c - dz * s) < b.type.width * 0.5f + 0.3f && abs(dx * s + dz * c) < b.type.depth * 0.5f + 0.35f) return true
            }
        }
        return false
    }

    private fun emitNoise(x: Float, z: Float, radius: Float) {
        noiseX = x; noiseZ = z; noiseRadius = radius; noiseTimer = 1.6f
    }

    private fun updateState(next: GameUiState, forcePush: Boolean) {
        if (forcePush) {
            val questViews = QuestCatalog.evaluate(next)
            val enriched = next.copy(
                hasClaimableQuest = questViews.any { it.canClaim },
                questWaypoint = QuestCatalog.nextWaypoint(next),
            )
            liveState = enriched
            _uiState.value = enriched
        } else {
            liveState = next
        }
    }
}
