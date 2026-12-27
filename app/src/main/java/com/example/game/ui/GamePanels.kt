package com.example.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.core.ActivePanel
import com.example.game.core.BuildingType
import com.example.game.core.CreatureState
import com.example.game.core.GameUiState
import com.example.game.core.GraphicsQuality
import com.example.game.core.HudPreferences
import com.example.game.core.ItemCatalog
import com.example.game.core.ItemCategory
import com.example.game.core.QuestCatalog
import com.example.game.survival.SurvivalEngine
import com.example.game.world.WeatherSystem
import com.example.game.world.WorldGenerator
import com.example.ui.theme.AshMuted
import com.example.ui.theme.AshSurfaceVariant
import com.example.ui.theme.BoneWhite
import com.example.ui.theme.HazardOchre
import com.example.ui.theme.HealthCrimson
import com.example.ui.theme.HudGlassStrong
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RadGreen
import com.example.ui.theme.RustedAmber
import com.example.ui.theme.TrenchBorder
import com.example.ui.theme.WaterTeal

@Composable
fun ActiveGamePanelHost(
    state: GameUiState,
    onClose: () -> Unit,
    onUseItem: (String) -> Unit,
    onDropItem: (String) -> Unit,
    onCraft: (String) -> Unit,
    onUnlockTech: (String) -> Unit,
    onTrade: (String) -> Unit,
    onClaimQuest: (String) -> Unit,
    onSelectBuilding: (BuildingType) -> Unit,
    onUpdateHudPrefs: (HudPreferences) -> Unit,
    onSave: () -> Unit,
    onDeleteSave: () -> Unit,
    onReturnMenu: () -> Unit,
) {
    if (state.activePanel == ActivePanel.NONE) return

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg.copy(alpha = 0.72f))
            .clickable(onClick = onClose)
            .safeDrawingPadding()
            .padding(18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            color = HudGlassStrong,
            border = BorderStroke(1.5.dp, TrenchBorder),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .fillMaxHeight(0.9f)
                .clickable(enabled = false, onClick = {}),
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                val title = when (state.activePanel) {
                    ActivePanel.INVENTORY -> "INVENTÁRIO • ${"%.1f".format(state.currentWeightKg)} / ${"%.0f".format(state.maxWeightKg)} kg"
                    ActivePanel.CRAFTING -> "CRAFTING & COZINHA"
                    ActivePanel.BUILD -> "CONSTRUÇÃO & ENERGIA (${"%.0f".format(state.powerGrid.generationKw)}/${"%.0f".format(state.powerGrid.demandKw)} kW)"
                    ActivePanel.TECH_TREE -> "ÁRVORE TECNOLÓGICA (${state.unlockedTechIds.size}/${ItemCatalog.techTree.size})"
                    ActivePanel.TRADE -> "COMÉRCIO • REP. ${state.reputation} (${ItemCatalog.reputationTitle(state.reputation)})"
                    ActivePanel.JOURNAL -> "DIÁRIO DE MISSÕES (${state.claimedQuestIds.size}/${QuestCatalog.quests.size}) • PEIXES: ${state.fishCaughtCount}"
                    ActivePanel.MAP -> "MAPA 480×480m • CHUNK (${state.currentChunkX},${state.currentChunkZ}) [${state.loadedChunkCount} ativos]"
                    ActivePanel.SETTINGS -> "CONFIGURAÇÕES & STATUS DO PROJETO"
                    ActivePanel.NONE -> ""
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(title, style = MaterialTheme.typography.headlineSmall, color = RustedAmber)
                    IconButton(onClick = onClose, modifier = Modifier.testTag("panel_close_button")) {
                        Icon(Icons.Default.Close, contentDescription = "Fechar", tint = BoneWhite)
                    }
                }
                HorizontalDivider(color = TrenchBorder)
                Spacer(Modifier.height(8.dp))

                when (state.activePanel) {
                    ActivePanel.INVENTORY -> InventoryBody(state, onUseItem, onDropItem)
                    ActivePanel.CRAFTING -> CraftingBody(state, onCraft)
                    ActivePanel.BUILD -> BuildBody(state, onSelectBuilding)
                    ActivePanel.TECH_TREE -> TechTreeBody(state, onUnlockTech)
                    ActivePanel.TRADE -> TradeBody(state, onTrade)
                    ActivePanel.JOURNAL -> JournalBody(state, onClaimQuest)
                    ActivePanel.MAP -> WorldMapBody(state)
                    ActivePanel.SETTINGS -> SettingsBody(state, onUpdateHudPrefs, onSave, onDeleteSave, onReturnMenu)
                    ActivePanel.NONE -> Unit
                }
            }
        }
    }
}

@Composable
private fun InventoryBody(state: GameUiState, onUseItem: (String) -> Unit, onDropItem: (String) -> Unit) {
    var filter by remember { mutableStateOf<ItemCategory?>(null) }
    val filtered = state.inventory.filter { slot -> filter == null || ItemCatalog.get(slot.itemId)?.category == filter }
    Column(modifier = Modifier.fillMaxSize()) {
        val pct = (state.currentWeightKg / state.maxWeightKg.coerceAtLeast(1f)).coerceIn(0f, 1f)
        Box(modifier = Modifier.fillMaxWidth().height(6.dp).background(ObsidianBg)) {
            Box(modifier = Modifier.fillMaxWidth(pct).height(6.dp).background(if (pct > 0.85f) HealthCrimson else RustedAmber))
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChipBtn("TODOS", filter == null) { filter = null }
            ItemCategory.entries.take(6).forEach { cat -> FilterChipBtn(cat.displayName.uppercase().take(6), filter == cat) { filter = cat } }
        }
        Spacer(Modifier.height(8.dp))
        if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Nenhum item nesta categoria.", color = AshMuted, style = MaterialTheme.typography.bodyMedium)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(filtered, key = { it.itemId }) { slot ->
                    val def = ItemCatalog.get(slot.itemId) ?: return@items
                    val isEquipped = state.player.equippedItemId == slot.itemId ||
                        (slot.itemId == "rad_mask" && state.player.hasRadMask) ||
                        (slot.itemId == "backpack" && state.player.hasReinforcedPack)
                    Surface(
                        color = AshSurfaceVariant.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, if (isEquipped) RustedAmber else TrenchBorder),
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("${def.name}  x${slot.quantity}", style = MaterialTheme.typography.titleMedium, color = BoneWhite)
                                    if (isEquipped) Text("EQUIPADO", style = MaterialTheme.typography.labelSmall, color = RustedAmber)
                                }
                                Text(def.description, style = MaterialTheme.typography.bodySmall, color = AshMuted)
                                Text("Peso: ${def.weightKg} kg • Dur.: ${slot.durability}%", style = MaterialTheme.typography.labelSmall, color = AshMuted)
                            }
                            if (def.category != ItemCategory.MATERIAL && def.category != ItemCategory.FUEL && def.category != ItemCategory.TECH) {
                                Button(
                                    onClick = { onUseItem(slot.itemId) },
                                    colors = ButtonDefaults.buttonColors(containerColor = RustedAmber, contentColor = ObsidianBg),
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Text(if (def.category == ItemCategory.TOOL || def.category == ItemCategory.EQUIPMENT) "EQUIPAR" else "USAR", style = MaterialTheme.typography.labelSmall)
                                }
                                Spacer(Modifier.width(6.dp))
                            }
                            IconButton(onClick = { onDropItem(slot.itemId) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Descartar", tint = HealthCrimson, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CraftingBody(state: GameUiState, onCraft: (String) -> Unit) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items(ItemCatalog.recipes, key = { it.id }) { recipe ->
            val out = ItemCatalog.get(recipe.outputItemId) ?: return@items
            val locked = recipe.requiredTechId != null && recipe.requiredTechId !in state.unlockedTechIds
            val canCraft = SurvivalEngine.canCraft(state.inventory, recipe, state.unlockedTechIds)
            Surface(
                color = AshSurfaceVariant.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, if (canCraft) RustedAmber.copy(alpha = 0.75f) else TrenchBorder),
                shape = MaterialTheme.shapes.small,
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${out.name} (x${recipe.outputQuantity})", style = MaterialTheme.typography.titleMedium, color = if (locked) AshMuted else BoneWhite)
                        Text(out.description, style = MaterialTheme.typography.bodySmall, color = AshMuted)
                        val reqText = if (locked) {
                            "Requer pesquisa na Árvore Tecnológica"
                        } else {
                            recipe.ingredients.joinToString("  •  ") { req ->
                                val owned = state.inventory.sumOf { if (it.itemId == req.itemId) it.quantity else 0 }
                                "${ItemCatalog.get(req.itemId)?.name ?: req.itemId} $owned/${req.quantity}"
                            }
                        }
                        Text(reqText, style = MaterialTheme.typography.labelSmall, color = if (canCraft) RadGreen else HazardOchre)
                    }
                    Button(
                        onClick = { onCraft(recipe.id) }, enabled = canCraft,
                        colors = ButtonDefaults.buttonColors(containerColor = RustedAmber, contentColor = ObsidianBg),
                        modifier = Modifier.height(48.dp),
                    ) { Text(if (locked) "BLOQ." else "FABRICAR", style = MaterialTheme.typography.labelSmall) }
                }
            }
        }
    }
}

@Composable
private fun TechTreeBody(state: GameUiState, onUnlockTech: (String) -> Unit) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(ItemCatalog.techTree, key = { it.id }) { node ->
            val unlocked = node.id in state.unlockedTechIds
            val canUnlock = !unlocked && node.cost.all { req ->
                state.inventory.sumOf { if (it.itemId == req.itemId) it.quantity else 0 } >= req.quantity
            }
            Surface(
                color = if (unlocked) RustedAmber.copy(alpha = 0.16f) else AshSurfaceVariant.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, if (unlocked) RadGreen else if (canUnlock) RustedAmber else TrenchBorder),
                shape = MaterialTheme.shapes.small,
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${node.name}  •  ${node.unlocksLabel}", style = MaterialTheme.typography.titleMedium, color = BoneWhite)
                        Text(node.description, style = MaterialTheme.typography.bodySmall, color = AshMuted)
                        val costStr = if (unlocked) "DESBLOQUEADO" else node.cost.joinToString("  •  ") { req ->
                            val owned = state.inventory.sumOf { if (it.itemId == req.itemId) it.quantity else 0 }
                            "${ItemCatalog.get(req.itemId)?.name ?: req.itemId} $owned/${req.quantity}"
                        }
                        Text(costStr, style = MaterialTheme.typography.labelSmall, color = if (unlocked || canUnlock) RadGreen else HazardOchre)
                    }
                    Button(
                        onClick = { onUnlockTech(node.id) },
                        enabled = canUnlock,
                        colors = ButtonDefaults.buttonColors(containerColor = RustedAmber, contentColor = ObsidianBg),
                        modifier = Modifier.height(48.dp).testTag("tech_${node.id}"),
                    ) { Text(if (unlocked) "ATIVO" else "PESQUISAR", style = MaterialTheme.typography.labelSmall) }
                }
            }
        }
    }
}

@Composable
private fun TradeBody(state: GameUiState, onTrade: (String) -> Unit) {
    val npc = state.npcs.find { it.id == state.activeNpcId }
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        npc?.let {
            Surface(color = ObsidianBg, border = BorderStroke(1.dp, TrenchBorder)) {
                Text("\"${it.greeting}\"", style = MaterialTheme.typography.bodyMedium, color = BoneWhite, modifier = Modifier.fillMaxWidth().padding(10.dp))
            }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(ItemCatalog.tradeOffers, key = { it.id }) { offer ->
                val giveName = ItemCatalog.get(offer.giveItemId)?.name ?: offer.giveItemId
                val recName = ItemCatalog.get(offer.receiveItemId)?.name ?: offer.receiveItemId
                val owned = state.inventory.sumOf { if (it.itemId == offer.giveItemId) it.quantity else 0 }
                val allowed = state.reputation >= offer.requiredReputation && owned >= offer.giveQty
                Surface(
                    color = AshSurfaceVariant.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, if (allowed) RustedAmber else TrenchBorder),
                    shape = MaterialTheme.shapes.small,
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Trocar ${offer.giveQty}× $giveName → ${offer.receiveQty}× $recName", style = MaterialTheme.typography.titleMedium, color = BoneWhite)
                            val detail = if (state.reputation < offer.requiredReputation) {
                                "Requer Reputação ${offer.requiredReputation} (atual: ${state.reputation})"
                            } else {
                                "Você possui $owned $giveName • +${offer.reputationGain} reputação"
                            }
                            Text(detail, style = MaterialTheme.typography.labelSmall, color = if (allowed) RadGreen else HazardOchre)
                        }
                        Button(
                            onClick = { onTrade(offer.id) },
                            enabled = allowed,
                            colors = ButtonDefaults.buttonColors(containerColor = RustedAmber, contentColor = ObsidianBg),
                            modifier = Modifier.height(48.dp),
                        ) { Text("TROCAR", style = MaterialTheme.typography.labelSmall) }
                    }
                }
            }
        }
    }
}

@Composable
private fun JournalBody(state: GameUiState, onClaimQuest: (String) -> Unit) {
    val views = QuestCatalog.evaluate(state)
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Biomas descobertos: ${state.visitedBiomes.size}/10  •  Peixes pescados: ${state.fishCaughtCount}  •  Criaturas abatidas: ${state.killsCount}",
            style = MaterialTheme.typography.labelSmall,
            color = WaterTeal,
        )
        LazyColumn(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            items(views, key = { it.quest.id }) { qv ->
                val q = qv.quest
                val pct = (qv.current.toFloat() / qv.target.coerceAtLeast(1)).coerceIn(0f, 1f)
                val borderCol = when {
                    qv.isClaimed -> RadGreen.copy(alpha = 0.7f)
                    qv.canClaim -> RustedAmber
                    else -> TrenchBorder
                }
                Surface(
                    color = if (qv.isClaimed) RadGreen.copy(alpha = 0.12f) else AshSurfaceVariant.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, borderCol),
                    shape = MaterialTheme.shapes.small,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(q.title, style = MaterialTheme.typography.titleMedium, color = if (qv.isClaimed) RadGreen else BoneWhite)
                            Text(q.description, style = MaterialTheme.typography.bodySmall, color = AshMuted)
                            Box(modifier = Modifier.fillMaxWidth(0.92f).height(5.dp).background(ObsidianBg)) {
                                Box(modifier = Modifier.fillMaxWidth(pct).height(5.dp).background(if (qv.isCompleted) RadGreen else RustedAmber))
                            }
                            val rewardText = q.rewards.joinToString(" • ") { r ->
                                "+${r.quantity} ${ItemCatalog.get(r.itemId)?.name ?: r.itemId}"
                            }
                            Text(
                                "${q.targetLabel}: ${qv.current}/${qv.target}  |  Recompensa: $rewardText (+${q.reputationGain} rep.)",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (qv.canClaim) RustedAmber else AshMuted,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = { onClaimQuest(q.id) },
                            enabled = qv.canClaim,
                            colors = ButtonDefaults.buttonColors(containerColor = RustedAmber, contentColor = ObsidianBg),
                            modifier = Modifier.height(48.dp).testTag("quest_claim_${q.id}"),
                        ) {
                            Text(
                                when {
                                    qv.isClaimed -> "FEITO"
                                    qv.canClaim -> "RESGATAR"
                                    else -> "EM CURSO"
                                },
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BuildBody(state: GameUiState, onSelectBuilding: (BuildingType) -> Unit) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items(BuildingType.entries) { bt ->
            val locked = bt.requiredTechId != null && bt.requiredTechId !in state.unlockedTechIds
            val canBuild = !locked && bt.cost.all { req ->
                state.inventory.sumOf { if (it.itemId == req.itemId) it.quantity else 0 } >= req.quantity
            }
            val effect = when {
                bt.providesShelter -> "Abrigo contra frio, chuva e reduz radiação em 65%."
                bt.providesWarmth -> "Aquece e regenera HP próximo ao fogo."
                bt.producesWater -> "Coleta água purificada automaticamente."
                bt.isFarmPlot -> "Produz frutas e ervas continuamente, inclusive offline."
                bt.isAnimalPen -> "Cria galinhas que produzem Ovos Frescos (+2), inclusive offline."
                bt == BuildingType.GENERATOR -> "Gera +20 kW consumindo combustível."
                bt == BuildingType.SOLAR_PANEL -> "Gera até +12 kW de dia sem combustível."
                bt == BuildingType.BATTERY -> "Armazena 100 kWh para uso noturno."
                bt == BuildingType.FLOODLIGHT -> "Consome 6 kW; ilumina e repele predadores noturnos."
                else -> "Barreira defensiva contra criaturas."
            }
            Surface(
                color = AshSurfaceVariant.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, if (canBuild) RustedAmber.copy(alpha = 0.75f) else TrenchBorder),
                shape = MaterialTheme.shapes.small,
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(bt.displayName, style = MaterialTheme.typography.titleMedium, color = if (locked) AshMuted else BoneWhite)
                        Text(effect, style = MaterialTheme.typography.bodySmall, color = AshMuted)
                        val costStr = if (locked) "Requer pesquisa na Árvore Tecnológica" else bt.cost.joinToString("  •  ") { req ->
                            val owned = state.inventory.sumOf { if (it.itemId == req.itemId) it.quantity else 0 }
                            "${ItemCatalog.get(req.itemId)?.name ?: req.itemId} $owned/${req.quantity}"
                        }
                        Text(costStr, style = MaterialTheme.typography.labelSmall, color = if (canBuild) RadGreen else HazardOchre)
                    }
                    Button(
                        onClick = { onSelectBuilding(bt) }, enabled = canBuild,
                        colors = ButtonDefaults.buttonColors(containerColor = RustedAmber, contentColor = ObsidianBg),
                        modifier = Modifier.height(48.dp),
                    ) { Text(if (locked) "BLOQ." else "POSICIONAR", style = MaterialTheme.typography.labelSmall) }
                }
            }
        }
    }
}

@Composable
private fun WorldMapBody(state: GameUiState) {
    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(color = ObsidianBg, border = BorderStroke(1.dp, TrenchBorder), modifier = Modifier.weight(1f).fillMaxHeight()) {
            Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                val scale = minOf(size.width, size.height) / (WorldGenerator.WORLD_HALF_EXTENT * 2f)
                val cx = size.width * 0.5f; val cz = size.height * 0.5f
                fun mp(wx: Float, wz: Float) = Offset(cx + wx * scale, cz + wz * scale)

                for (g in -5..5) {
                    val off = g * 48f * scale
                    drawLine(TrenchBorder.copy(alpha = 0.35f), Offset(cx + off, 0f), Offset(cx + off, size.height))
                    drawLine(TrenchBorder.copy(alpha = 0.35f), Offset(0f, cz + off), Offset(size.width, cz + off))
                }
                drawCircle(WaterTeal.copy(alpha = 0.35f), 24f * scale, mp(-36f, -34f))
                drawCircle(RadGreen.copy(alpha = 0.25f), 32f * scale, mp(52f, -48f))
                drawCircle(RadGreen.copy(alpha = 0.65f), 32f * scale, mp(52f, -48f), style = Stroke(2f))
                drawCircle(HazardOchre.copy(alpha = 0.22f), 34f * scale, mp(92f, 82f))
                drawCircle(WaterTeal.copy(alpha = 0.25f), 22f * scale, mp(-48f, -10f))

                state.ruins.forEach { drawCircle(AshMuted, 3.8f, mp(it.x, it.z)) }
                state.buildings.forEach { drawCircle(RustedAmber, 4.5f, mp(it.x, it.z)) }
                state.vehicles.forEach { drawCircle(Color(0xFF56B4E9), 5f, mp(it.x, it.z)) }
                state.npcs.forEach { drawCircle(RadGreen, 5f, mp(it.x, it.z)) }
                drawCircle(WaterTeal, 5.5f, mp(WorldGenerator.FISHING_DOCK_X, WorldGenerator.FISHING_DOCK_Z))
                state.questWaypoint?.let { (wx, wz) ->
                    drawCircle(RustedAmber, 11f, mp(wx, wz), style = Stroke(3f))
                    drawLine(RustedAmber.copy(alpha = 0.45f), mp(state.player.x, state.player.z), mp(wx, wz), strokeWidth = 2f)
                }
                state.activeEvent?.let { drawCircle(HazardOchre, 8.5f, mp(it.x, it.z), style = Stroke(2.5f)) }
                state.creatures.filter { it.state != CreatureState.DEAD }.forEach {
                    drawCircle(if (it.type.isPassive) Color(0xFFD9C3A3) else HealthCrimson, 3.2f, mp(it.x, it.z))
                }
                drawCircle(BoneWhite, 6f, mp(state.player.x, state.player.z))
            }
        }
        Column(modifier = Modifier.width(218.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("TELEMETRIA & RÁDIO", style = MaterialTheme.typography.titleMedium, color = RustedAmber)
            Text("X ${state.player.x.toInt()} • Z ${state.player.z.toInt()} (${state.currentBiome.displayName})", style = MaterialTheme.typography.labelSmall, color = BoneWhite)
            Text("Clima: ${state.weather.displayName} (${WeatherSystem.formatClock(state.timeOfDayHours)})", style = MaterialTheme.typography.labelSmall, color = AshMuted)
            Text("Previsão rádio: ${state.predictedNextWeather.displayName} (~${state.weatherEtaSec.toInt()}s)", style = MaterialTheme.typography.labelSmall, color = WaterTeal)
            Text("Energia base: ${"%.0f".format(state.powerGrid.generationKw)}/${"%.0f".format(state.powerGrid.demandKw)} kW • Bat.: ${state.powerGrid.batteryCharge.toInt()}", style = MaterialTheme.typography.labelSmall, color = if (state.powerGrid.gridPowered) RadGreen else AshMuted)
            Spacer(Modifier.height(4.dp))
            Text("LEGENDA", style = MaterialTheme.typography.titleMedium, color = RustedAmber)
            LegendRow(BoneWhite, "Sobrevivente")
            LegendRow(RustedAmber, "Base / Objetivo da Missão")
            LegendRow(Color(0xFF56B4E9), "Veículos (Picape / Moto)")
            LegendRow(RadGreen, "NPCs / Zona Radioativa (NE)")
            LegendRow(HazardOchre, "Base Militar (SE) / Evento")
            LegendRow(WaterTeal, "Cais de Pesca / Lago / Vila")
            LegendRow(HealthCrimson, "Criaturas & Predadores")
        }
    }
}

@Composable
private fun LegendRow(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(modifier = Modifier.size(9.dp).background(color))
        Text(label, style = MaterialTheme.typography.bodySmall, color = BoneWhite)
    }
}

@Composable
private fun SettingsBody(
    state: GameUiState,
    onUpdateHudPrefs: (HudPreferences) -> Unit,
    onSave: () -> Unit,
    onDeleteSave: () -> Unit,
    onReturnMenu: () -> Unit,
) {
    val prefs = state.hudPrefs
    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("CONTROLES & HUD", style = MaterialTheme.typography.titleMedium, color = RustedAmber)
            SliderSetting("Tamanho dos controles: ${(prefs.controlScale * 100).toInt()}%", prefs.controlScale, 0.75f..1.35f) { onUpdateHudPrefs(prefs.copy(controlScale = it)) }
            SliderSetting("Opacidade do HUD: ${(prefs.hudOpacity * 100).toInt()}%", prefs.hudOpacity, 0.50f..1.0f) { onUpdateHudPrefs(prefs.copy(hudOpacity = it)) }
            SliderSetting("Sensibilidade da câmera: ${"%.1f".format(prefs.cameraSensitivity)}x", prefs.cameraSensitivity, 0.5f..2.0f) { onUpdateHudPrefs(prefs.copy(cameraSensitivity = it)) }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChipBtn(if (prefs.audioEnabled) "SOM: ON" else "SOM: OFF", prefs.audioEnabled) {
                    onUpdateHudPrefs(prefs.copy(audioEnabled = !prefs.audioEnabled))
                }
                FilterChipBtn(if (prefs.hapticsEnabled) "VIBRA: ON" else "VIBRA: OFF", prefs.hapticsEnabled) {
                    onUpdateHudPrefs(prefs.copy(hapticsEnabled = !prefs.hapticsEnabled))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                GraphicsQuality.entries.forEach { q ->
                    FilterChipBtn(q.displayName.uppercase().take(10), prefs.graphicsQuality == q) {
                        onUpdateHudPrefs(prefs.copy(graphicsQuality = q))
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onSave, colors = ButtonDefaults.buttonColors(containerColor = RustedAmber, contentColor = ObsidianBg), modifier = Modifier.height(48.dp)) {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(6.dp))
                    Text("SALVAR", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(onClick = onReturnMenu, border = BorderStroke(1.dp, TrenchBorder), modifier = Modifier.height(48.dp)) {
                    Text("MENU", color = BoneWhite, style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(onClick = onDeleteSave, border = BorderStroke(1.dp, HealthCrimson.copy(alpha = 0.7f)), modifier = Modifier.height(48.dp)) {
                    Text("APAGAR", color = HealthCrimson, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("TELEMETRIA & ARQUITETURA", style = MaterialTheme.typography.titleMedium, color = RustedAmber)
            StatusLine("FPS estimado / Chunks ativos", "${state.fpsEstimate} FPS • ${state.loadedChunkCount} chunks", RadGreen)
            StatusLine("Áudio procedural & contador Geiger", if (prefs.audioEnabled) "ATIVO" else "MUDO", if (prefs.audioEnabled) RadGreen else AshMuted)
            StatusLine("Protocolo multiplayer 20Hz / Anti-cheat", "CONTRATO PRONTO", WaterTeal)
            StatusLine("Schema SQL PostgreSQL (server/schema.sql)", "PRONTO", WaterTeal)
            StatusLine("Pesca, horta, galinheiro & culinária", "OPERACIONAL", RadGreen)
            StatusLine("Diário de missões & waypoints", "${state.claimedQuestIds.size}/${QuestCatalog.quests.size}", RadGreen)
            StatusLine("Rede elétrica, solar, bateria & veículos", "OPERACIONAL", RadGreen)
            StatusLine("Persistência local Room + sim. offline", "OPERACIONAL", RadGreen)
            StatusLine("Servidor dedicado externo (PvP/Co-op)", "DEPLOY PENDENTE", HazardOchre)
            StatusLine("Unity 6 LTS / URP / C#", "INDISPONÍVEL AQUI", HazardOchre)
        }
    }
}

@Composable
private fun SliderSetting(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = BoneWhite)
        Slider(value = value, onValueChange = onChange, valueRange = range, colors = SliderDefaults.colors(thumbColor = RustedAmber, activeTrackColor = RustedAmber, inactiveTrackColor = TrenchBorder))
    }
}

@Composable
private fun StatusLine(item: String, status: String, color: Color) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(item, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp), color = BoneWhite, modifier = Modifier.weight(1f))
        Text(status, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = color)
    }
}

@Composable
private fun FilterChipBtn(label: String, active: Boolean, onClick: () -> Unit) {
    Surface(
        color = if (active) RustedAmber.copy(alpha = 0.30f) else ObsidianBg,
        border = BorderStroke(1.dp, if (active) RustedAmber else TrenchBorder),
        shape = MaterialTheme.shapes.extraSmall,
        modifier = Modifier.height(48.dp).clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = if (active) RustedAmber else AshMuted)
        }
    }
}
