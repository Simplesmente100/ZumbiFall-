package com.example.game.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Nightlight
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.core.ActivePanel
import com.example.game.core.CreatureState
import com.example.game.core.GameUiState
import com.example.game.core.HudAccentTheme
import com.example.game.core.ItemCatalog
import com.example.game.core.StealthStatus
import com.example.game.core.WeatherType
import com.example.game.world.WeatherSystem
import com.example.game.world.WorldGenerator
import com.example.ui.theme.AshMuted
import com.example.ui.theme.BoneWhite
import com.example.ui.theme.HazardOchre
import com.example.ui.theme.HealthCrimson
import com.example.ui.theme.HudGlass
import com.example.ui.theme.HudGlassStrong
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PipAmber
import com.example.ui.theme.PipAmberDim
import com.example.ui.theme.PipGreen
import com.example.ui.theme.PipGreenDim
import com.example.ui.theme.RadGreen
import com.example.ui.theme.RustedAmber
import com.example.ui.theme.SleepIndigo
import com.example.ui.theme.StaminaGold
import com.example.ui.theme.TempCold
import com.example.ui.theme.TempWarm
import com.example.ui.theme.TrenchBorder
import com.example.ui.theme.WaterTeal
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun HudOverlay(
    state: GameUiState,
    onJoystickChange: (Float, Float) -> Unit,
    onToggleCrouch: () -> Unit,
    onToggleSprint: () -> Unit,
    onJump: () -> Unit,
    onDodge: () -> Unit,
    onInteract: () -> Unit,
    onAttack: () -> Unit,
    onUseQuickItem: (String) -> Unit,
    onTogglePanel: (ActivePanel) -> Unit,
    onSave: () -> Unit,
    onRotateBuild: () -> Unit,
    onConfirmBuild: () -> Unit,
    onCancelBuild: () -> Unit,
    onDismissTutorial: () -> Unit,
    onRespawn: () -> Unit,
    onReturnMenu: () -> Unit,
) {
    val hudAlpha = state.hudPrefs.hudOpacity.coerceIn(0.45f, 1.0f)
    val ctrlScale = state.hudPrefs.controlScale.coerceIn(0.75f, 1.35f)
    val accent = if (state.hudPrefs.accentTheme == HudAccentTheme.PHOSPHOR_GREEN) PipGreen else PipAmber
    val accentDim = if (state.hudPrefs.accentTheme == HudAccentTheme.PHOSPHOR_GREEN) PipGreenDim else PipAmberDim
    val s = state.player.stats

    Box(modifier = Modifier.fillMaxSize()) {
        // Damage / Lightning / Radiation screen tint overlay
        if (state.damageFlash > 0.02f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(HealthCrimson.copy(alpha = state.damageFlash * 0.42f))
            )
        } else if (state.lightningFlash > 0.05f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFDDEEFF).copy(alpha = (state.lightningFlash * 0.30f).coerceAtMost(0.32f)))
            )
        } else if (s.radiation > 45f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(RadGreen.copy(alpha = ((s.radiation - 45f) / 160f).coerceAtMost(0.22f)))
            )
        }

        // Main safe-area HUD container
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 10.dp, vertical = 8.dp)
                .alpha(hudAlpha)
        ) {
            // TOP-LEFT: Clean Pip-Boy segmented vitals (HP, FOME, SEDE, RAD + compact ENERG/SONO)
            Surface(
                color = HudGlass,
                border = BorderStroke(1.dp, accentDim.copy(alpha = 0.85f)),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .width(166.dp),
            ) {
                Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp), verticalArrangement = Arrangement.spacedBy(3.5.dp)) {
                    StatBar("HP", s.health, HealthCrimson)
                    StatBar("FOME", s.hunger, accent)
                    StatBar("SEDE", s.thirst, WaterTeal)
                    StatBar("RAD", s.radiation, RadGreen)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 1.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MiniMeter("EN", s.stamina, StaminaGold, Modifier.weight(1f))
                        MiniMeter("SN", s.sleep, SleepIndigo, Modifier.weight(1f))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 1.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            val tempColor = when {
                                s.bodyTempC < 34.5f -> TempCold
                                s.bodyTempC > 38.2f -> TempWarm
                                else -> BoneWhite
                            }
                            Icon(Icons.Default.Thermostat, contentDescription = "Temperatura", tint = tempColor, modifier = Modifier.size(12.dp))
                            Text("${"%.1f".format(s.bodyTempC)}°C", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = tempColor)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (s.isSheltered) Icon(Icons.Default.Home, contentDescription = "Abrigado", tint = RadGreen, modifier = Modifier.size(12.dp))
                            if (s.nearWarmth) Icon(Icons.Default.LocalFireDepartment, contentDescription = "Aquecido", tint = accent, modifier = Modifier.size(12.dp))
                            if (state.player.hasRadMask) Icon(Icons.Default.Shield, contentDescription = "Máscara ativa", tint = WaterTeal, modifier = Modifier.size(12.dp))
                            if (s.isBleeding) Text("SANG", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = HealthCrimson)
                            if (s.isInfected) Text("INF", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = RadGreen)
                            if (s.isPoisoned) Text("TOX", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = HazardOchre)
                            if (s.isFractured) Text("FRAT", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = HealthCrimson)
                        }
                    }
                }
            }

            // TOP-CENTER: Fallout Horizontal Compass + Stealth Status + Minimal Telemetry
            Column(
                modifier = Modifier.align(Alignment.TopCenter),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                FalloutCompassBar(
                    state = state,
                    accent = accent,
                    accentDim = accentDim,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "DIA ${state.gameDay} ${WeatherSystem.formatClock(state.timeOfDayHours)} • ${state.currentBiome.displayName.uppercase()} • ${state.weather.displayName}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = when (state.weather) {
                            WeatherType.RAD_STORM -> RadGreen
                            WeatherType.THUNDERSTORM -> WaterTeal
                            else -> BoneWhite.copy(alpha = 0.82f)
                        },
                    )
                    if (state.isHardcore) {
                        Text(
                            text = "HARDCORE",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = HealthCrimson,
                        )
                    }
                }
                StealthBadge(status = state.stealthStatus, accent = accent)
                    if (state.nightSiegeActive) {
                        Surface(
                            color = HazardOchre.copy(alpha = 0.24f),
                            border = BorderStroke(1.dp, HazardOchre),
                            shape = MaterialTheme.shapes.extraSmall,
                        ) {
                            Text(
                                text = "ALERTA NOTURNO",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                color = BoneWhite,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                            )
                        }
                    }
                if (state.geigerAlert) {
                    Text(
                        text = "☢ GEIGER: ${"%.1f".format(state.ambientRadRate)} µSv/s",
                        style = MaterialTheme.typography.labelSmall,
                        color = RadGreen,
                    )
                }
                if (!state.tutorialDismissed && state.activePanel == ActivePanel.NONE && state.statusBanner == null) {
                    Surface(
                        color = HudGlassStrong,
                        border = BorderStroke(1.dp, WaterTeal.copy(alpha = 0.8f)),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .clickable(onClick = onDismissTutorial)
                            .testTag("tutorial_tip_chip"),
                    ) {
                        Text(
                            text = "Dica: arraste a tela p/ girar câmera • use o Arco (slot 5) • toque p/ fechar",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = WaterTeal,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
                AnimatedVisibility(visible = state.statusBanner != null, enter = fadeIn(), exit = fadeOut()) {
                    Surface(
                        color = HudGlassStrong,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.7f)),
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Text(
                            text = state.statusBanner.orEmpty(),
                            style = MaterialTheme.typography.labelMedium,
                            color = BoneWhite,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
                state.activeEvent?.let { evt ->
                    Surface(
                        color = accentDim.copy(alpha = 0.30f),
                        border = BorderStroke(1.dp, accent),
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Text(
                            text = "★ ${evt.title} (${evt.x.toInt()}, ${evt.z.toInt()}) • ${evt.timeRemaining.toInt()}s",
                            style = MaterialTheme.typography.labelSmall,
                            color = BoneWhite,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            // TOP-RIGHT: Tactical Minimap + Quick Action Icons
            Column(
                modifier = Modifier.align(Alignment.TopEnd),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        HudIconBtn(Icons.Default.Backpack, "Inventário", state.activePanel == ActivePanel.INVENTORY, "btn_inventory", accent) {
                            onTogglePanel(ActivePanel.INVENTORY)
                        }
                        HudIconBtn(Icons.Default.Build, "Crafting", state.activePanel == ActivePanel.CRAFTING, "btn_crafting", accent) {
                            onTogglePanel(ActivePanel.CRAFTING)
                        }
                        HudIconBtn(Icons.Default.Construction, "Construção", state.activePanel == ActivePanel.BUILD, "btn_build", accent) {
                            onTogglePanel(ActivePanel.BUILD)
                        }
                        HudIconBtn(Icons.Default.Science, "Tecnologia", state.activePanel == ActivePanel.TECH_TREE, "btn_tech_tree", accent) {
                            onTogglePanel(ActivePanel.TECH_TREE)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        Box {
                            HudIconBtn(Icons.Default.Assignment, "Diário de Missões", state.activePanel == ActivePanel.JOURNAL, "btn_journal", accent) {
                                onTogglePanel(ActivePanel.JOURNAL)
                            }
                            if (state.hasClaimableQuest) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(9.dp)
                                        .background(accent, CircleShape)
                                )
                            }
                        }
                        HudIconBtn(Icons.Default.Map, "Mapa", state.activePanel == ActivePanel.MAP, "btn_map", accent) {
                            onTogglePanel(ActivePanel.MAP)
                        }
                        Box {
                            HudIconBtn(Icons.Default.Cloud, "Nuvem, Desafios e Ranking", state.activePanel == ActivePanel.CLOUD_RANKING, "btn_cloud", accent) {
                                onTogglePanel(ActivePanel.CLOUD_RANKING)
                            }
                            if (state.hasClaimableWeekly) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(9.dp)
                                        .background(accent, CircleShape)
                                )
                            }
                        }
                        HudIconBtn(Icons.Default.Save, "Salvar", state.isSaving, "btn_save", accent, onSave)
                        HudIconBtn(Icons.Default.Settings, "Configurações", state.activePanel == ActivePanel.SETTINGS, "btn_settings", accent) {
                            onTogglePanel(ActivePanel.SETTINGS)
                        }
                    }
                }
                MiniMapWidget(state = state, accent = accent, onClick = { onTogglePanel(ActivePanel.MAP) })
            }

            // Subtle center crosshair
            Box(modifier = Modifier.align(Alignment.Center)) {
                Icon(
                    imageVector = Icons.Default.GpsFixed,
                    contentDescription = null,
                    tint = accent.copy(alpha = 0.34f),
                    modifier = Modifier.size(18.dp),
                )
            }

            // Contextual interaction prompt above quickbar
            state.prompt?.let { prompt ->
                if (state.buildModeType == null && state.activePanel == ActivePanel.NONE) {
                    val promptAccent = when {
                        prompt.isEnemy -> HealthCrimson
                        prompt.isFishing || prompt.isHospital -> WaterTeal
                        prompt.isBunker -> HazardOchre
                        else -> RustedAmber
                    }
                    Surface(
                        color = HudGlassStrong,
                        border = BorderStroke(1.dp, promptAccent),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 66.dp)
                            .clickable(onClick = if (prompt.isEnemy) onAttack else onInteract),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(prompt.label, style = MaterialTheme.typography.titleMedium, color = BoneWhite)
                            Text(prompt.detail, style = MaterialTheme.typography.labelSmall, color = promptAccent)
                        }
                    }
                }
            }

            // BOTTOM-LEFT: Virtual Joystick + Crouch/Sprint
            Row(
                modifier = Modifier.align(Alignment.BottomStart),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                VirtualJoystick(
                    sizeDp = (108f * ctrlScale).dp,
                    accent = accent,
                    onVector = onJoystickChange,
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ActionPillButton(
                        icon = Icons.Default.DirectionsRun,
                        label = if (state.player.isSprinting) "CORRER" else "ANDAR",
                        active = state.player.isSprinting,
                        accent = accent,
                        tag = "btn_sprint",
                        onClick = onToggleSprint,
                    )
                    ActionPillButton(
                        icon = Icons.Default.Nightlight,
                        label = if (state.player.isCrouching) "AGACH." else "EM PÉ",
                        active = state.player.isCrouching,
                        accent = accent,
                        tag = "btn_crouch",
                        onClick = onToggleCrouch,
                    )
                }
            }

            // BOTTOM-CENTER: Quickbar slots
            if (state.buildModeType == null) {
                val rangedSlot = when {
                    state.inventory.any { it.itemId == "pistol" } -> "pistol"
                    state.inventory.any { it.itemId == "bow" } -> "bow"
                    else -> "spear"
                }
                val quickIds = listOf("bandage", "canned_food", "clean_water", "axe", rangedSlot)
                Surface(
                    color = HudGlass,
                    border = BorderStroke(1.dp, accentDim.copy(alpha = 0.75f)),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.align(Alignment.BottomCenter),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        quickIds.forEachIndexed { idx, id ->
                            val slot = state.inventory.find { it.itemId == id }
                            val equipped = state.player.equippedItemId == id
                            Surface(
                                color = if (equipped) accent.copy(alpha = 0.30f) else ObsidianBg.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, if (equipped) accent else TrenchBorder),
                                shape = MaterialTheme.shapes.extraSmall,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clickable(enabled = slot != null) { onUseQuickItem(id) },
                            ) {
                                Box(modifier = Modifier.fillMaxSize().padding(3.dp)) {
                                    Text("${idx + 1}", style = MaterialTheme.typography.labelSmall, color = AshMuted, modifier = Modifier.align(Alignment.TopStart))
                                    if (slot != null) {
                                        val shortName = ItemCatalog.get(id)?.name?.take(5)?.uppercase() ?: id
                                        Text(shortName, style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = BoneWhite, modifier = Modifier.align(Alignment.Center))
                                        Text("x${slot.quantity}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = accent, modifier = Modifier.align(Alignment.BottomEnd))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // BOTTOM-RIGHT: Action cluster OR Build Mode Controls
            if (state.buildModeType != null) {
                Column(
                    modifier = Modifier.align(Alignment.BottomEnd),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        color = HudGlassStrong,
                        border = BorderStroke(1.dp, if (state.buildPreviewValid) RadGreen else HealthCrimson),
                    ) {
                        Text(
                            text = "${state.buildModeType.displayName} • ${if (state.buildPreviewValid) "LOCAL VÁLIDO" else "BLOQUEADO"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (state.buildPreviewValid) RadGreen else HealthCrimson,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircleActionButton(Icons.Default.Close, "Cancelar", HealthCrimson, 52.dp, "btn_build_cancel", onCancelBuild)
                        CircleActionButton(Icons.Default.RotateRight, "Girar", HazardOchre, 52.dp, "btn_build_rotate", onRotateBuild)
                        CircleActionButton(Icons.Default.Check, "Construir", RadGreen, 58.dp, "btn_build_confirm", onConfirmBuild)
                    }
                }
            } else {
                Column(
                    modifier = Modifier.align(Alignment.BottomEnd),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (state.player.drivingVehicleId == null) {
                            val cd = state.player.dodgeCooldown
                            DodgeActionButton(
                                cooldownSec = cd,
                                maxCooldownSec = 1.6f,
                                sizeDp = (48f * ctrlScale).dp,
                                onClick = onDodge,
                            )
                        }
                        CircleActionButton(
                            Icons.Default.FlashOn,
                            if (state.player.drivingVehicleId != null) "Sair do veículo" else "Saltar",
                            WaterTeal,
                            (48f * ctrlScale).dp,
                            "btn_jump",
                            onJump,
                            labelOverride = if (state.player.drivingVehicleId != null) "SAIR" else "PULAR",
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        CircleActionButton(Icons.Default.PanTool, "Coletar / Interagir", accent, (52f * ctrlScale).dp, "btn_interact", onInteract)
                        CircleActionButton(Icons.Default.FlashOn, "Atacar", HealthCrimson, (62f * ctrlScale).dp, "btn_attack", onAttack, labelOverride = "ATACAR")
                    }
                }
            }
        }

        // Death overlay
        if (state.player.isDead) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBg.copy(alpha = 0.85f)),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    color = HudGlassStrong,
                    border = BorderStroke(1.5.dp, HealthCrimson),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.padding(24.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            if (state.isHardcore) "MODO HARDCORE — seu slot foi apagado permanentemente." else "VOCÊ SUCUMBIU",
                            style = MaterialTheme.typography.displayMedium,
                            color = HealthCrimson,
                        )
                        Text(
                            "Sobreviveu ${state.gameDay} dia(s) • ${state.killsCount} criatura(s) eliminada(s) • ${state.resourcesGatheredCount} recursos coletados",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AshMuted,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (!state.isHardcore) {
                                Button(
                                    onClick = onRespawn,
                                    colors = ButtonDefaults.buttonColors(containerColor = RustedAmber, contentColor = ObsidianBg),
                                    modifier = Modifier.height(48.dp).testTag("btn_respawn"),
                                ) {
                                    Text("RENASCER NO ACAMPAMENTO", style = MaterialTheme.typography.titleMedium)
                                }
                            }
                            Button(
                                onClick = onReturnMenu,
                                colors = ButtonDefaults.buttonColors(containerColor = TrenchBorder, contentColor = BoneWhite),
                                modifier = Modifier.height(48.dp),
                            ) {
                                Text("MENU", style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FalloutCompassBar(
    state: GameUiState,
    accent: Color,
    accentDim: Color,
) {
    val barWidthDp = 246.dp
    val halfFovDeg = 85f
    // Convert camera yaw (deg) to world heading degrees where North (0,-Z) = 180°, South (0,+Z) = 0°
    val headingDeg = ((state.cameraYawDeg % 360f) + 360f) % 360f

    fun deltaAngleDeg(targetDeg: Float): Float {
        var d = (targetDeg - headingDeg) % 360f
        if (d > 180f) d -= 360f
        if (d < -180f) d += 360f
        return d
    }

    fun bearingToWorldPoint(wx: Float, wz: Float): Float {
        val dx = wx - state.player.x
        val dz = wz - state.player.z
        // Match camera forward vector (sin(yaw), cos(yaw))
        val rad = atan2(dx, dz)
        return ((Math.toDegrees(rad.toDouble()).toFloat()) % 360f + 360f) % 360f
    }

    data class CompassMarker(val deg: Float, val label: String, val color: Color)

    val cardinals = remember {
        listOf(
            CompassMarker(180f, "N", Color.Unspecified),
            CompassMarker(135f, "NE", Color.Unspecified),
            CompassMarker(90f, "L", Color.Unspecified),
            CompassMarker(45f, "SE", Color.Unspecified),
            CompassMarker(0f, "S", Color.Unspecified),
            CompassMarker(315f, "SO", Color.Unspecified),
            CompassMarker(270f, "O", Color.Unspecified),
            CompassMarker(225f, "NO", Color.Unspecified),
        )
    }

    val poiMarkers = buildList {
        add(CompassMarker(bearingToWorldPoint(WorldGenerator.HOSPITAL_CENTER_X, WorldGenerator.HOSPITAL_CENTER_Z), "H", WaterTeal))
        add(CompassMarker(bearingToWorldPoint(WorldGenerator.BUNKER_VAULT_X, WorldGenerator.BUNKER_VAULT_Z), "B", HazardOchre))
        state.questWaypoint?.let { (wx, wz) ->
            add(CompassMarker(bearingToWorldPoint(wx, wz), "◆", accent))
        }
        state.activeEvent?.let { e ->
            add(CompassMarker(bearingToWorldPoint(e.x, e.z), "★", HazardOchre))
        }
        val closestThreat = state.creatures
            .filter {
                !it.type.isPassive && (it.state == CreatureState.CHASE || it.state == CreatureState.ATTACK || it.state == CreatureState.SUSPICIOUS || it.state == CreatureState.INVESTIGATE)
            }
            .minByOrNull { hypot(it.x - state.player.x, it.z - state.player.z) }
        closestThreat?.let { t ->
            val col = if (t.state == CreatureState.CHASE || t.state == CreatureState.ATTACK) HealthCrimson else HazardOchre
            add(CompassMarker(bearingToWorldPoint(t.x, t.z), "▲", col))
        }
    }

    Surface(
        color = HudGlass,
        border = BorderStroke(1.dp, accentDim.copy(alpha = 0.85f)),
        shape = MaterialTheme.shapes.small,
        modifier = Modifier
            .width(barWidthDp)
            .height(28.dp)
            .testTag("fallout_compass_bar"),
    ) {
        Box(modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp)) {
            // Tick marks and center notch
            Canvas(modifier = Modifier.fillMaxSize()) {
                val midX = size.width * 0.5f
                drawLine(accentDim.copy(alpha = 0.5f), Offset(0f, size.height - 2f), Offset(size.width, size.height - 2f), strokeWidth = 1f)
                // Center needle notch
                drawLine(accent, Offset(midX, 0f), Offset(midX, 6f), strokeWidth = 2f)
                // Minor ticks every 15°
                for (deg in 0 until 360 step 15) {
                    val d = deltaAngleDeg(deg.toFloat())
                    if (abs(d) <= halfFovDeg) {
                        val frac = (-d / halfFovDeg) // screen right = -delta so clockwise feels natural
                        val x = midX + frac * (size.width * 0.46f)
                        val tickH = if (deg % 45 == 0) 6f else 3f
                        drawLine(accent.copy(alpha = 0.45f), Offset(x, size.height - tickH - 2f), Offset(x, size.height - 2f), strokeWidth = 1f)
                    }
                }
            }
            // Cardinal letters
            val usableHalfDp = 108f
            cardinals.forEach { m ->
                val d = deltaAngleDeg(m.deg)
                if (abs(d) <= halfFovDeg) {
                    val xOff = (-d / halfFovDeg) * usableHalfDp
                    Text(
                        text = m.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = if (m.label.length == 1) 10.sp else 8.sp),
                        color = if (m.label == "N") accent else BoneWhite.copy(alpha = 0.85f),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .offset(x = xOff.dp, y = (-1).dp),
                    )
                }
            }
            // POI markers on top edge of compass
            poiMarkers.forEach { p ->
                val d = deltaAngleDeg(p.deg)
                if (abs(d) <= halfFovDeg) {
                    val xOff = (-d / halfFovDeg) * usableHalfDp
                    Text(
                        text = p.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = p.color,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .offset(x = xOff.dp, y = 0.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun StealthBadge(status: StealthStatus, accent: Color) {
    val color = when (status) {
        StealthStatus.HIDDEN -> accent.copy(alpha = 0.78f)
        StealthStatus.CAUTION -> HazardOchre
        StealthStatus.DANGER -> HealthCrimson
    }
    Text(
        text = "[ ${status.label} ]",
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 1.6.sp),
        color = color,
        modifier = Modifier.testTag("stealth_indicator"),
    )
}

@Composable
private fun MiniMeter(label: String, value: Float, color: Color, modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = AshMuted)
        Box(modifier = Modifier.weight(1f).height(4.dp).background(ObsidianBg)) {
            Box(modifier = Modifier.fillMaxWidth((value / 100f).coerceIn(0f, 1f)).height(4.dp).background(color))
        }
    }
}

@Composable
private fun StatBar(label: String, value: Float, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = AshMuted,
            modifier = Modifier.width(30.dp),
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .background(ObsidianBg)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((value / 100f).coerceIn(0f, 1f))
                    .height(6.dp)
                    .background(color)
            )
            // Subtle Pip-Boy segment dividers
            Canvas(modifier = Modifier.fillMaxSize()) {
                for (i in 1..4) {
                    val x = size.width * (i / 5f)
                    drawLine(ObsidianBg.copy(alpha = 0.65f), Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.2f)
                }
            }
        }
        Text(
            text = "${value.toInt()}",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = BoneWhite,
            modifier = Modifier.width(22.dp),
        )
    }
}

@Composable
private fun HudIconBtn(
    icon: ImageVector,
    contentDesc: String,
    active: Boolean,
    tag: String,
    accent: Color = RustedAmber,
    onClick: () -> Unit,
) {
    Surface(
        color = if (active) accent.copy(alpha = 0.28f) else HudGlass,
        border = BorderStroke(1.dp, if (active) accent else TrenchBorder),
        shape = MaterialTheme.shapes.small,
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.testTag(tag),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDesc,
                tint = if (active) accent else BoneWhite,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun ActionPillButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    accent: Color = RustedAmber,
    tag: String,
    onClick: () -> Unit,
) {
    Surface(
        color = if (active) accent.copy(alpha = 0.32f) else HudGlass,
        border = BorderStroke(1.dp, if (active) accent else TrenchBorder),
        shape = MaterialTheme.shapes.small,
        modifier = Modifier
            .height(48.dp)
            .clickable(onClick = onClick)
            .testTag(tag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, contentDescription = label, tint = if (active) accent else BoneWhite, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = BoneWhite)
        }
    }
}

@Composable
private fun CircleActionButton(
    icon: ImageVector,
    contentDesc: String,
    accent: Color,
    sizeDp: androidx.compose.ui.unit.Dp,
    tag: String,
    onClick: () -> Unit,
    labelOverride: String? = null,
) {
    Surface(
        color = HudGlassStrong,
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.85f)),
        shape = CircleShape,
        modifier = Modifier
            .size(sizeDp.coerceAtLeast(48.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (labelOverride != null) {
                Text(labelOverride, style = MaterialTheme.typography.labelSmall, color = BoneWhite)
            } else {
                Icon(icon, contentDescription = contentDesc, tint = accent, modifier = Modifier.size(22.dp))
            }
        }
    }
}

@Composable
private fun VirtualJoystick(
    sizeDp: androidx.compose.ui.unit.Dp,
    accent: Color = RustedAmber,
    onVector: (Float, Float) -> Unit,
) {
    var knob by remember { mutableStateOf(Offset.Zero) }
    val maxRadiusPx = 95f

    Box(
        modifier = Modifier
            .size(sizeDp)
            .background(HudGlass, CircleShape)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        knob = Offset.Zero
                        onVector(0f, 0f)
                    },
                    onDragCancel = {
                        knob = Offset.Zero
                        onVector(0f, 0f)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val raw = knob + dragAmount
                        val dist = kotlin.math.hypot(raw.x, raw.y)
                        knob = if (dist > maxRadiusPx) raw * (maxRadiusPx / dist) else raw
                        // Screen Y up is forward (+Y)
                        onVector(knob.x / maxRadiusPx, -knob.y / maxRadiusPx)
                    },
                )
            }
            .testTag("virtual_joystick"),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(color = accent.copy(alpha = 0.45f), style = Stroke(width = 2.5f))
            drawCircle(color = accent.copy(alpha = 0.14f), radius = size.minDimension * 0.2f)
        }
        Box(
            modifier = Modifier
                .offset { IntOffset(knob.x.roundToInt(), knob.y.roundToInt()) }
                .size(44.dp)
                .background(accent.copy(alpha = 0.85f), CircleShape)
        )
    }
}

@Composable
private fun DodgeActionButton(
    cooldownSec: Float,
    maxCooldownSec: Float,
    sizeDp: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
) {
    val ready = cooldownSec <= 0.05f
    val progress = if (ready) 1f else (1f - (cooldownSec / maxCooldownSec.coerceAtLeast(0.1f))).coerceIn(0f, 1f)
    Surface(
        color = if (ready) HudGlassStrong else ObsidianBg.copy(alpha = 0.72f),
        border = BorderStroke(1.5.dp, if (ready) HazardOchre else TrenchBorder),
        shape = CircleShape,
        modifier = Modifier
            .size(sizeDp.coerceAtLeast(48.dp))
            .clickable(enabled = ready, onClick = onClick)
            .testTag("btn_dodge"),
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (!ready) {
                Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
                    drawArc(
                        color = HazardOchre.copy(alpha = 0.75f),
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        style = Stroke(width = 3.dp.toPx()),
                    )
                }
            }
            Text(
                text = if (ready) "ROLAR" else "${"%.1f".format(cooldownSec)}s",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = if (ready) BoneWhite else AshMuted,
            )
        }
    }
}

@Composable
private fun MiniMapWidget(
    state: GameUiState,
    accent: Color = RustedAmber,
    onClick: () -> Unit,
) {
    Surface(
        color = HudGlassStrong,
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.65f)),
        shape = CircleShape,
        modifier = Modifier
            .size(96.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("minimap_widget"),
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
            val radiusPx = size.minDimension * 0.5f
            val viewRangeMeters = 108f
            val scale = radiusPx / viewRangeMeters
            val cx = size.width * 0.5f
            val cz = size.height * 0.5f
            val yawRad = Math.toRadians(state.cameraYawDeg.toDouble()).toFloat()
            val cosY = cos(yawRad)
            val sinY = sin(yawRad)

            fun toRadar(wx: Float, wz: Float, clampToEdge: Boolean = false): Offset? {
                val dx = wx - state.player.x
                val dz = wz - state.player.z
                // Camera looks along (sinY, cosY); right on screen is (-cosY, sinY)
                var rx = (dx * (-cosY) + dz * sinY) * scale
                var ry = -(dx * sinY + dz * cosY) * scale
                val dist = kotlin.math.hypot(rx, ry)
                if (dist > radiusPx - 4f) {
                    if (!clampToEdge) return null
                    val k = (radiusPx - 6f) / dist
                    rx *= k
                    ry *= k
                }
                return Offset(cx + rx, cz + ry)
            }

            // Tactical radar rings & cross
            drawCircle(color = accent.copy(alpha = 0.28f), radius = radiusPx * 0.5f, center = Offset(cx, cz), style = Stroke(width = 1f))
            drawCircle(color = accent.copy(alpha = 0.48f), radius = radiusPx - 1f, center = Offset(cx, cz), style = Stroke(width = 1.5f))

            // Biome zones (clipped visually if inside radar range)
            toRadar(-36f, -34f)?.let { drawCircle(color = WaterTeal.copy(alpha = 0.38f), radius = 19f * scale, center = it) }
            toRadar(52f, -48f)?.let { drawCircle(color = RadGreen.copy(alpha = 0.28f), radius = 32f * scale, center = it) }
            toRadar(92f, 82f)?.let { drawCircle(color = HazardOchre.copy(alpha = 0.22f), radius = 34f * scale, center = it) }
            toRadar(WorldGenerator.HOSPITAL_CENTER_X, WorldGenerator.HOSPITAL_CENTER_Z)?.let {
                drawCircle(color = WaterTeal.copy(alpha = 0.28f), radius = 18f * scale, center = it)
            }

            // Ruins
            state.ruins.forEach { r ->
                toRadar(r.x, r.z)?.let { drawCircle(color = AshMuted.copy(alpha = 0.72f), radius = 2.0f, center = it) }
            }
            // Vehicles & NPCs
            state.vehicles.forEach { v ->
                toRadar(v.x, v.z)?.let { drawCircle(color = Color(0xFF56B4E9), radius = 2.8f, center = it) }
            }
            state.npcs.forEach { n ->
                toRadar(n.x, n.z)?.let { drawCircle(color = RadGreen, radius = 2.8f, center = it) }
            }
            // Player buildings & traps
            state.buildings.forEach { b ->
                val col = when {
                    b.type.isTrap -> HazardOchre
                    b.type.isBed -> SleepIndigo
                    else -> accent
                }
                toRadar(b.x, b.z)?.let { drawCircle(color = col, radius = 2.8f, center = it) }
            }
            // Landmarks (dock & hospital cache clamped to rim so player can orient)
            toRadar(WorldGenerator.FISHING_DOCK_X, WorldGenerator.FISHING_DOCK_Z, clampToEdge = false)?.let {
                drawCircle(color = WaterTeal, radius = 3.0f, center = it)
            }
            toRadar(WorldGenerator.HOSPITAL_CACHE_X, WorldGenerator.HOSPITAL_CACHE_Z, clampToEdge = true)?.let { hc ->
                drawLine(WaterTeal, Offset(hc.x - 3f, hc.y), Offset(hc.x + 3f, hc.y), strokeWidth = 2f)
                drawLine(WaterTeal, Offset(hc.x, hc.y - 3f), Offset(hc.x, hc.y + 3f), strokeWidth = 2f)
            }
            toRadar(WorldGenerator.BUNKER_VAULT_X, WorldGenerator.BUNKER_VAULT_Z, clampToEdge = true)?.let { bv ->
                drawCircle(color = HazardOchre, radius = 3.0f, center = bv)
            }
            // Active quest waypoint ring (clamped to rim)
            state.questWaypoint?.let { (wx, wz) ->
                toRadar(wx, wz, clampToEdge = true)?.let {
                    drawCircle(color = accent, radius = 5.5f, center = it, style = Stroke(width = 2f))
                }
            }
            // Dynamic event ping (clamped to rim)
            state.activeEvent?.let { e ->
                toRadar(e.x, e.z, clampToEdge = true)?.let {
                    drawCircle(color = HazardOchre, radius = 5f, center = it, style = Stroke(width = 2f))
                }
            }
            // Nearby enemies & animals
            state.creatures.filter { it.state != CreatureState.DEAD }.forEach { c ->
                val cCol = if (c.type.isPassive) Color(0xFFD9C3A3) else HealthCrimson
                toRadar(c.x, c.z)?.let { drawCircle(color = cCol, radius = if (c.id == "bunker_boss" || c.id == "hospital_boss") 3.8f else 2.2f, center = it) }
            }
            // Rotating North marker on rim
            val nOffset = Offset(cx + sinY * (radiusPx - 7f), cz - cosY * (radiusPx - 7f))
            drawCircle(color = accent, radius = 2.6f, center = nOffset)

            // Player heading arrow always points UP in rotatable radar
            val arrow = Path().apply {
                moveTo(cx, cz - 7f)
                lineTo(cx - 4.5f, cz + 4.5f)
                lineTo(cx + 4.5f, cz + 4.5f)
                close()
            }
            drawPath(arrow, color = BoneWhite)
        }
    }
}
