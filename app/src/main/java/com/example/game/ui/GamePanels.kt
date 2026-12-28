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
import com.example.game.cloud.AfterfallCloudRepository
import com.example.game.core.ActivePanel
import com.example.game.core.BuildingType
import com.example.game.core.CreatureState
import com.example.game.core.GameUiState
import com.example.game.core.GraphicsQuality
import com.example.game.core.HudAccentTheme
import com.example.game.core.HudPreferences
import com.example.game.core.ItemCatalog
import com.example.game.core.ItemCategory
import com.example.game.core.QuestCatalog
import com.example.game.core.WorldSnapshot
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
import com.example.ui.theme.PipAmber
import com.example.ui.theme.PipGreen
import com.example.ui.theme.RadGreen
import com.example.ui.theme.RustedAmber
import com.example.ui.theme.TrenchBorder
import com.example.ui.theme.WaterTeal

@Composable
fun ActiveGamePanelHost(
    state: GameUiState,
    currentUserUid: String?,
    currentUserName: String?,
    cloudRepo: AfterfallCloudRepository?,
    buildSnapshot: (String) -> WorldSnapshot,
    onSignInGoogle: () -> Unit,
    onSignOutGoogle: () -> Unit,
    onRestoreCloudJson: (String, String, (Boolean, String) -> Unit) -> Unit,
    onClose: () -> Unit,
    onUseItem: (String) -> Unit,
    onRepairItem: (String) -> Unit,
    onDropItem: (String) -> Unit,
    onDepositStorage: (String) -> Unit,
    onWithdrawStorage: (String) -> Unit,
    onCraft: (String) -> Unit,
    onUnlockTech: (String) -> Unit,
    onTrade: (String) -> Unit,
    onClaimQuest: (String) -> Unit,
    onClaimWeeklyChallenge: (String) -> Unit,
    onSelectBuilding: (BuildingType) -> Unit,
    onUpdateHudPrefs: (HudPreferences) -> Unit,
    onSave: () -> Unit,
    onDeleteSave: () -> Unit,
    onReturnMenu: () -> Unit,
) {
    if (state.activePanel == ActivePanel.NONE) return

    val accent = if (state.hudPrefs.accentTheme == HudAccentTheme.PHOSPHOR_GREEN) PipGreen else PipAmber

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
            border = BorderStroke(1.5.dp, accent.copy(alpha = 0.55f)),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.92f)
                .clickable(enabled = false, onClick = {}),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Subtle Pip-Boy CRT scanline veneer inside open menus only
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val lineStep = 6f
                    val scanColor = accent.copy(alpha = 0.042f)
                    var y = 0f
                    while (y < size.height) {
                        drawLine(scanColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                        y += lineStep
                    }
                }
                Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                    val title = when (state.activePanel) {
                        ActivePanel.INVENTORY -> "INVENTÁRIO • ${"%.1f".format(state.currentWeightKg)} / ${"%.0f".format(state.maxWeightKg)} kg"
                        ActivePanel.CRAFTING -> {
                            val wb = if (state.buildings.any { it.type.isWorkbench }) " • BANCADA ATIVA" else ""
                            "CRAFTING & COZINHA$wb"
                        }
                        ActivePanel.BUILD -> "CONSTRUÇÃO & ENERGIA (${"%.0f".format(state.powerGrid.generationKw)}/${"%.0f".format(state.powerGrid.demandKw)} kW)"
                        ActivePanel.STORAGE -> "BAÚ DE ARMAZENAMENTO (${state.storage.sumOf { it.quantity }} itens)"
                        ActivePanel.TECH_TREE -> "ÁRVORE TECNOLÓGICA (${state.unlockedTechIds.size}/${ItemCatalog.techTree.size})"
                        ActivePanel.TRADE -> "COMÉRCIO • REP. ${state.reputation} (${ItemCatalog.reputationTitle(state.reputation)})"
                        ActivePanel.JOURNAL -> "DIÁRIO DE MISSÕES (${state.claimedQuestIds.size}/${QuestCatalog.quests.size}) • PEIXES: ${state.fishCaughtCount}"
                        ActivePanel.MAP -> "MAPA 480×480m • CHUNK (${state.currentChunkX},${state.currentChunkZ}) [${state.loadedChunkCount} ativos]"
                        ActivePanel.CLOUD_RANKING -> "NUVEM & RANKING • FIREBASE GRATUITO"
                        ActivePanel.SETTINGS -> "CONFIGURAÇÕES & TERMINAL"
                        ActivePanel.NONE -> ""
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(title, style = MaterialTheme.typography.headlineSmall, color = accent)
                        IconButton(onClick = onClose, modifier = Modifier.testTag("panel_close_button")) {
                            Icon(Icons.Default.Close, contentDescription = "Fechar", tint = BoneWhite)
                        }
                    }
                    HorizontalDivider(color = accent.copy(alpha = 0.35f))
                    Spacer(Modifier.height(8.dp))

                when (state.activePanel) {
                    ActivePanel.INVENTORY -> InventoryBody(state, onUseItem, onRepairItem, onDropItem)
                    ActivePanel.CRAFTING -> CraftingBody(state, onCraft)
                    ActivePanel.BUILD -> BuildBody(state, onSelectBuilding)
                    ActivePanel.STORAGE -> StorageBody(state, onDepositStorage, onWithdrawStorage)
                    ActivePanel.TECH_TREE -> TechTreeBody(state, onUnlockTech)
                    ActivePanel.TRADE -> TradeBody(state, onTrade)
                    ActivePanel.JOURNAL -> JournalBody(state, onClaimQuest)
                    ActivePanel.MAP -> WorldMapBody(state)
                    ActivePanel.CLOUD_RANKING -> CloudRankingBody(
                        state = state,
                        currentUserUid = currentUserUid,
                        currentUserName = currentUserName,
                        cloudRepo = cloudRepo,
                        buildSnapshot = buildSnapshot,
                        onSignInGoogle = onSignInGoogle,
                        onSignOutGoogle = onSignOutGoogle,
                        onRestoreCloudJson = onRestoreCloudJson,
                        onClaimWeeklyChallenge = onClaimWeeklyChallenge,
                    )
                    ActivePanel.SETTINGS -> SettingsBody(state, onUpdateHudPrefs, onSave, onDeleteSave, onReturnMenu)
                    ActivePanel.NONE -> Unit
                }
                }
            }
        }
    }
}

@Composable
private fun InventoryBody(
    state: GameUiState,
    onUseItem: (String) -> Unit,
    onRepairItem: (String) -> Unit,
    onDropItem: (String) -> Unit,
) {
    var filter by remember { mutableStateOf<ItemCategory?>(null) }
    val filtered = state.inventory.filter { slot -> filter == null || ItemCatalog.get(slot.itemId)?.category == filter }
    val hasScrap = state.inventory.any { it.itemId == "scrap" && it.quantity > 0 }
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
                    val durRatio = (slot.durability.toFloat() / def.maxDurability.coerceAtLeast(1)).coerceIn(0f, 1f)
                    val isDamaged = slot.durability < def.maxDurability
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
                                Text("Peso: ${def.weightKg} kg • Dur.: ${(durRatio * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = if (durRatio < 0.35f) HealthCrimson else AshMuted)
                                if (def.category == ItemCategory.TOOL || def.category == ItemCategory.EQUIPMENT) {
                                    Box(modifier = Modifier.fillMaxWidth(0.65f).height(4.dp).background(ObsidianBg)) {
                                        Box(modifier = Modifier.fillMaxWidth(durRatio).height(4.dp).background(if (durRatio < 0.35f) HealthCrimson else RadGreen))
                                    }
                                }
                            }
                            if (isDamaged && (def.category == ItemCategory.TOOL || def.category == ItemCategory.EQUIPMENT)) {
                                OutlinedButton(
                                    onClick = { onRepairItem(slot.itemId) },
                                    enabled = hasScrap,
                                    border = BorderStroke(1.dp, if (hasScrap) WaterTeal else TrenchBorder),
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Text("REPARAR", style = MaterialTheme.typography.labelSmall, color = if (hasScrap) WaterTeal else AshMuted)
                                }
                                Spacer(Modifier.width(6.dp))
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
    val hasWorkbench = state.buildings.any { it.type.isWorkbench }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items(ItemCatalog.recipes, key = { it.id }) { recipe ->
            val out = ItemCatalog.get(recipe.outputItemId) ?: return@items
            val techLocked = recipe.requiredTechId != null && recipe.requiredTechId !in state.unlockedTechIds
            val wbLocked = recipe.requiresWorkbench && !hasWorkbench
            val locked = techLocked || wbLocked
            val canCraft = SurvivalEngine.canCraft(state.inventory, recipe, state.unlockedTechIds, hasWorkbench = hasWorkbench)
            Surface(
                color = AshSurfaceVariant.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, if (canCraft) RustedAmber.copy(alpha = 0.75f) else TrenchBorder),
                shape = MaterialTheme.shapes.small,
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${out.name} (x${recipe.outputQuantity})", style = MaterialTheme.typography.titleMedium, color = if (locked) AshMuted else BoneWhite)
                        Text(out.description, style = MaterialTheme.typography.bodySmall, color = AshMuted)
                        val reqText = when {
                            techLocked -> "Requer pesquisa na Árvore Tecnológica"
                            wbLocked -> "Requer Bancada de Trabalho na base"
                            else -> recipe.ingredients.joinToString("  •  ") { req ->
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
private fun StorageBody(
    state: GameUiState,
    onDeposit: (String) -> Unit,
    onWithdraw: (String) -> Unit,
) {
    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(modifier = Modifier.weight(1f)) {
            Text("MOCHILA (${state.inventory.size} tipos)", style = MaterialTheme.typography.titleMedium, color = RustedAmber)
            Spacer(Modifier.height(6.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                items(state.inventory, key = { "inv_${it.itemId}" }) { slot ->
                    val name = ItemCatalog.get(slot.itemId)?.name ?: slot.itemId
                    Surface(color = AshSurfaceVariant.copy(alpha = 0.72f), border = BorderStroke(1.dp, TrenchBorder)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("$name x${slot.quantity}", style = MaterialTheme.typography.bodySmall, color = BoneWhite, modifier = Modifier.weight(1f))
                            Button(onClick = { onDeposit(slot.itemId) }, colors = ButtonDefaults.buttonColors(containerColor = WaterTeal, contentColor = ObsidianBg), modifier = Modifier.height(48.dp)) {
                                Text("GUARDAR", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text("BAÚ (${state.storage.size} tipos)", style = MaterialTheme.typography.titleMedium, color = WaterTeal)
            Spacer(Modifier.height(6.dp))
            if (state.storage.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Baú vazio.", color = AshMuted, style = MaterialTheme.typography.bodySmall)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    items(state.storage, key = { "st_${it.itemId}" }) { slot ->
                        val name = ItemCatalog.get(slot.itemId)?.name ?: slot.itemId
                        Surface(color = AshSurfaceVariant.copy(alpha = 0.72f), border = BorderStroke(1.dp, WaterTeal.copy(alpha = 0.6f))) {
                            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("$name x${slot.quantity}", style = MaterialTheme.typography.bodySmall, color = BoneWhite, modifier = Modifier.weight(1f))
                                Button(onClick = { onWithdraw(slot.itemId) }, colors = ButtonDefaults.buttonColors(containerColor = RustedAmber, contentColor = ObsidianBg), modifier = Modifier.height(48.dp)) {
                                    Text("RETIRAR", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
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
                bt.isBed -> "Permite descansar para pular a noite (até 06:00) e recuperar sono/HP."
                bt.isTrap -> "Dano periódico e lentidão em criaturas hostis próximas (desgasta com uso)."
                bt.isFarmPlot -> "Produz frutas e ervas continuamente, inclusive offline."
                bt.isAnimalPen -> "Cria galinhas que produzem Ovos Frescos (+2), inclusive offline."
                bt.isStorage -> "Guarda itens extras fora da mochila (alivia peso)."
                bt.isWorkbench -> "Desbloqueia receitas avançadas (Pistola 9mm, Munição, Kit Médico, Máscara)."
                bt == BuildingType.GENERATOR -> "Gera +20 kW consumindo combustível."
                bt == BuildingType.SOLAR_PANEL -> "Gera até +12 kW de dia sem combustível."
                bt == BuildingType.BATTERY -> "Armazena 100 kWh para uso noturno."
                bt == BuildingType.FLOODLIGHT -> "Consome 6 kW; ilumina e repele predadores noturnos."
                else -> "Barreira defensiva evoluível (Nív. 1 Madeira → Nív. 2 Pedra → Nív. 3 Aço)."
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
                drawCircle(WaterTeal.copy(alpha = 0.28f), 18f * scale, mp(WorldGenerator.HOSPITAL_CENTER_X, WorldGenerator.HOSPITAL_CENTER_Z))
                drawCircle(WaterTeal.copy(alpha = 0.7f), 18f * scale, mp(WorldGenerator.HOSPITAL_CENTER_X, WorldGenerator.HOSPITAL_CENTER_Z), style = Stroke(2f))

                state.ruins.forEach { drawCircle(AshMuted, 3.8f, mp(it.x, it.z)) }
                state.buildings.forEach { drawCircle(RustedAmber, 4.5f, mp(it.x, it.z)) }
                state.vehicles.forEach { drawCircle(Color(0xFF56B4E9), 5f, mp(it.x, it.z)) }
                state.npcs.forEach { drawCircle(RadGreen, 5f, mp(it.x, it.z)) }
                drawCircle(WaterTeal, 5.5f, mp(WorldGenerator.FISHING_DOCK_X, WorldGenerator.FISHING_DOCK_Z))
                val hc = mp(WorldGenerator.HOSPITAL_CACHE_X, WorldGenerator.HOSPITAL_CACHE_Z)
                drawLine(WaterTeal, Offset(hc.x - 5f, hc.y), Offset(hc.x + 5f, hc.y), strokeWidth = 3f)
                drawLine(WaterTeal, Offset(hc.x, hc.y - 5f), Offset(hc.x, hc.y + 5f), strokeWidth = 3f)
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
            LegendRow(WaterTeal, "Hospital (NO) / Cais / Lago")
            LegendRow(HealthCrimson, "Criaturas & Chefes")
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
    val accent = if (prefs.accentTheme == HudAccentTheme.PHOSPHOR_GREEN) PipGreen else PipAmber
    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("CONTROLES & TERMINAL", style = MaterialTheme.typography.titleMedium, color = accent)
            SliderSetting("Controles: ${(prefs.controlScale * 100).toInt()}%", prefs.controlScale, 0.75f..1.35f, accent) { onUpdateHudPrefs(prefs.copy(controlScale = it)) }
            SliderSetting("Opacidade do HUD: ${(prefs.hudOpacity * 100).toInt()}%", prefs.hudOpacity, 0.50f..1.0f, accent) { onUpdateHudPrefs(prefs.copy(hudOpacity = it)) }
            SliderSetting("Sensibilidade câmera: ${"%.1f".format(prefs.cameraSensitivity)}x", prefs.cameraSensitivity, 0.5f..2.0f, accent) { onUpdateHudPrefs(prefs.copy(cameraSensitivity = it)) }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChipBtn("VISOR: ÂMBAR", prefs.accentTheme == HudAccentTheme.AMBER, PipAmber, "chip_visor_amber") {
                    onUpdateHudPrefs(prefs.copy(accentTheme = HudAccentTheme.AMBER))
                }
                FilterChipBtn("VISOR: VERDE", prefs.accentTheme == HudAccentTheme.PHOSPHOR_GREEN, PipGreen, "chip_visor_green") {
                    onUpdateHudPrefs(prefs.copy(accentTheme = HudAccentTheme.PHOSPHOR_GREEN))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChipBtn(if (prefs.audioEnabled) "SOM: ON" else "SOM: OFF", prefs.audioEnabled, accent) {
                    onUpdateHudPrefs(prefs.copy(audioEnabled = !prefs.audioEnabled))
                }
                FilterChipBtn(if (prefs.hapticsEnabled) "VIBRA: ON" else "VIBRA: OFF", prefs.hapticsEnabled, accent) {
                    onUpdateHudPrefs(prefs.copy(hapticsEnabled = !prefs.hapticsEnabled))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                GraphicsQuality.entries.forEach { q ->
                    FilterChipBtn(q.displayName.uppercase().take(10), prefs.graphicsQuality == q, accent) {
                        onUpdateHudPrefs(prefs.copy(graphicsQuality = q))
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onSave, colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = ObsidianBg), modifier = Modifier.height(48.dp)) {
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
            Text("TELEMETRIA & ARQUITETURA", style = MaterialTheme.typography.titleMedium, color = accent)
            StatusLine("FPS estimado / Chunks ativos", "${state.fpsEstimate} FPS • ${state.loadedChunkCount} chunks", RadGreen)
            StatusLine("Visuais estilizados + texturas procedurais", "OPERACIONAL", RadGreen)
            StatusLine("Céu dinâmico, nuvens, poeira & grama ao vento", "OPERACIONAL", RadGreen)
            StatusLine("IA calma, cone de visão & furtividade", state.stealthStatus.label, accent)
            StatusLine("HUD Pip-Boy & bússola horizontal", prefs.accentTheme.displayName.uppercase(), accent)
            StatusLine("Hospital, Cama, Muros Nív.1-3 & Armadilhas", "OPERACIONAL", RadGreen)
            StatusLine("Desafios Semanais UTC & Medalhas no Ranking", "OPERACIONAL", RadGreen)
            StatusLine("Firebase Auth + Firestore Backup & Ranking", "OPERACIONAL (SPARK)", RadGreen)
            StatusLine("Persistência local Room + sim. offline", "OPERACIONAL", RadGreen)
        }
    }
}

@Composable
private fun SliderSetting(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accent: Color = RustedAmber,
    onChange: (Float) -> Unit,
) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = BoneWhite)
        Slider(value = value, onValueChange = onChange, valueRange = range, colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent, inactiveTrackColor = TrenchBorder))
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
private fun FilterChipBtn(
    label: String,
    active: Boolean,
    accent: Color = RustedAmber,
    tag: String? = null,
    onClick: () -> Unit,
) {
    Surface(
        color = if (active) accent.copy(alpha = 0.28f) else ObsidianBg,
        border = BorderStroke(1.dp, if (active) accent else TrenchBorder),
        shape = MaterialTheme.shapes.extraSmall,
        modifier = Modifier
            .height(48.dp)
            .let { if (tag != null) it.testTag(tag) else it }
            .clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = if (active) accent else AshMuted)
        }
    }
}
