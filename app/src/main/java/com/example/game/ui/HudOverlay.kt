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
import com.example.game.core.ItemCatalog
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
import com.example.ui.theme.RadGreen
import com.example.ui.theme.RustedAmber
import com.example.ui.theme.SleepIndigo
import com.example.ui.theme.StaminaGold
import com.example.ui.theme.TempCold
import com.example.ui.theme.TempWarm
import com.example.ui.theme.TrenchBorder
import com.example.ui.theme.WaterTeal
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun HudOverlay(
    state: GameUiState,
    onJoystickChange: (Float, Float) -> Unit,
    onToggleCrouch: () -> Unit,
    onToggleSprint: () -> Unit,
    onJump: () -> Unit,
    onInteract: () -> Unit,
    onAttack: () -> Unit,
    onUseQuickItem: (String) -> Unit,
    onTogglePanel: (ActivePanel) -> Unit,
    onSave: () -> Unit,
    onRotateBuild: () -> Unit,
    onConfirmBuild: () -> Unit,
    onCancelBuild: () -> Unit,
    onRespawn: () -> Unit,
    onReturnMenu: () -> Unit,
) {
    val hudAlpha = state.hudPrefs.hudOpacity.coerceIn(0.45f, 1.0f)
    val ctrlScale = state.hudPrefs.controlScale.coerceIn(0.75f, 1.35f)
    val s = state.player.stats

    Box(modifier = Modifier.fillMaxSize()) {
        // Damage / Radiation screen tint overlay
        if (state.damageFlash > 0.02f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(HealthCrimson.copy(alpha = state.damageFlash * 0.42f))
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
            // TOP-LEFT: Compact physiological vitals
            Surface(
                color = HudGlass,
                border = BorderStroke(1.dp, TrenchBorder),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .width(168.dp),
            ) {
                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    StatBar("HP", s.health, HealthCrimson)
                    StatBar("FOME", s.hunger, RustedAmber)
                    StatBar("SEDE", s.thirst, WaterTeal)
                    StatBar("ENERG", s.stamina, StaminaGold)
                    StatBar("SONO", s.sleep, SleepIndigo)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            val tempColor = when {
                                s.bodyTempC < 34.5f -> TempCold
                                s.bodyTempC > 38.2f -> TempWarm
                                else -> BoneWhite
                            }
                            Icon(Icons.Default.Thermostat, contentDescription = "Temperatura", tint = tempColor, modifier = Modifier.size(13.dp))
                            Text("${"%.1f".format(s.bodyTempC)}°", style = MaterialTheme.typography.labelSmall, color = tempColor)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            val radColor = if (s.radiation > 30f) RadGreen else AshMuted
                            Icon(Icons.Default.Warning, contentDescription = "Radiação", tint = radColor, modifier = Modifier.size(12.dp))
                            Text("${s.radiation.toInt()} µSv", style = MaterialTheme.typography.labelSmall, color = radColor)
                        }
                    }
                    // Active status chips
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (s.isSheltered) Icon(Icons.Default.Home, contentDescription = "Abrigado", tint = RadGreen, modifier = Modifier.size(13.dp))
                        if (s.nearWarmth) Icon(Icons.Default.LocalFireDepartment, contentDescription = "Aquecido", tint = RustedAmber, modifier = Modifier.size(13.dp))
                        if (state.player.hasRadMask) Icon(Icons.Default.Shield, contentDescription = "Máscara ativa", tint = WaterTeal, modifier = Modifier.size(13.dp))
                        if (s.isBleeding) Text("SANG", style = MaterialTheme.typography.labelSmall, color = HealthCrimson)
                        if (s.isInfected) Text("INF", style = MaterialTheme.typography.labelSmall, color = RadGreen)
                        if (s.isPoisoned) Text("TOX", style = MaterialTheme.typography.labelSmall, color = HazardOchre)
                        if (s.isFractured) Text("FRAT", style = MaterialTheme.typography.labelSmall, color = HealthCrimson)
                    }
                }
            }

            // TOP-CENTER: Compass / Day-Time / Weather / Biome / Banner
            Column(
                modifier = Modifier.align(Alignment.TopCenter),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Surface(
                    color = HudGlass,
                    border = BorderStroke(1.dp, TrenchBorder),
                    shape = MaterialTheme.shapes.small,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "DIA ${state.gameDay}  ${WeatherSystem.formatClock(state.timeOfDayHours)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = BoneWhite,
                        )
                        Text(text = "|", color = TrenchBorder)
                        Text(
                            text = cardinalLabel(state.cameraYawDeg),
                            style = MaterialTheme.typography.labelMedium,
                            color = RustedAmber,
                        )
                        Text(text = "|", color = TrenchBorder)
                        Text(
                            text = "${state.weather.displayName} (${state.ambientTempC.toInt()}°C)",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (state.weather == WeatherType.RAD_STORM) RadGreen else AshMuted,
                        )
                    }
                }
                Text(
                    text = state.currentBiome.displayName.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = BoneWhite.copy(alpha = 0.85f),
                )
                if (state.geigerAlert) {
                    Text(
                        text = "☢ GEIGER: ${"%.1f".format(state.ambientRadRate)} µSv/s",
                        style = MaterialTheme.typography.labelSmall,
                        color = RadGreen,
                    )
                }
                AnimatedVisibility(visible = state.statusBanner != null, enter = fadeIn(), exit = fadeOut()) {
                    Surface(
                        color = HudGlassStrong,
                        border = BorderStroke(1.dp, RustedAmber.copy(alpha = 0.7f)),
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
                        color = RustedAmber.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, RustedAmber),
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
                        HudIconBtn(Icons.Default.Backpack, "Inventário", state.activePanel == ActivePanel.INVENTORY, "btn_inventory") {
                            onTogglePanel(ActivePanel.INVENTORY)
                        }
                        HudIconBtn(Icons.Default.Build, "Crafting", state.activePanel == ActivePanel.CRAFTING, "btn_crafting") {
                            onTogglePanel(ActivePanel.CRAFTING)
                        }
                        HudIconBtn(Icons.Default.Construction, "Construção", state.activePanel == ActivePanel.BUILD, "btn_build") {
                            onTogglePanel(ActivePanel.BUILD)
                        }
                        HudIconBtn(Icons.Default.Science, "Tecnologia", state.activePanel == ActivePanel.TECH_TREE, "btn_tech_tree") {
                            onTogglePanel(ActivePanel.TECH_TREE)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        Box {
                            HudIconBtn(Icons.Default.Assignment, "Diário de Missões", state.activePanel == ActivePanel.JOURNAL, "btn_journal") {
                                onTogglePanel(ActivePanel.JOURNAL)
                            }
                            if (state.hasClaimableQuest) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(9.dp)
                                        .background(RustedAmber, CircleShape)
                                )
                            }
                        }
                        HudIconBtn(Icons.Default.Map, "Mapa", state.activePanel == ActivePanel.MAP, "btn_map") {
                            onTogglePanel(ActivePanel.MAP)
                        }
                        HudIconBtn(Icons.Default.Save, "Salvar", state.isSaving, "btn_save", onSave)
                        HudIconBtn(Icons.Default.Settings, "Configurações", state.activePanel == ActivePanel.SETTINGS, "btn_settings") {
                            onTogglePanel(ActivePanel.SETTINGS)
                        }
                    }
                }
                MiniMapWidget(state = state, onClick = { onTogglePanel(ActivePanel.MAP) })
            }

            // Subtle center crosshair
            Box(modifier = Modifier.align(Alignment.Center)) {
                Icon(
                    imageVector = Icons.Default.GpsFixed,
                    contentDescription = null,
                    tint = BoneWhite.copy(alpha = 0.28f),
                    modifier = Modifier.size(18.dp),
                )
            }

            // Contextual interaction prompt above quickbar
            state.prompt?.let { prompt ->
                if (state.buildModeType == null && state.activePanel == ActivePanel.NONE) {
                    val promptAccent = when {
                        prompt.isEnemy -> HealthCrimson
                        prompt.isFishing -> WaterTeal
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
                    onVector = onJoystickChange,
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ActionPillButton(
                        icon = Icons.Default.DirectionsRun,
                        label = if (state.player.isSprinting) "CORRER" else "ANDAR",
                        active = state.player.isSprinting,
                        tag = "btn_sprint",
                        onClick = onToggleSprint,
                    )
                    ActionPillButton(
                        icon = Icons.Default.Nightlight,
                        label = if (state.player.isCrouching) "AGACH." else "EM PÉ",
                        active = state.player.isCrouching,
                        tag = "btn_crouch",
                        onClick = onToggleCrouch,
                    )
                }
            }

            // BOTTOM-CENTER: Quickbar slots
            if (state.buildModeType == null) {
                val quickIds = listOf("bandage", "canned_food", "clean_water", "axe", "spear")
                Surface(
                    color = HudGlass,
                    border = BorderStroke(1.dp, TrenchBorder),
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
                                color = if (equipped) RustedAmber.copy(alpha = 0.35f) else ObsidianBg.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, if (equipped) RustedAmber else TrenchBorder),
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
                                        Text("x${slot.quantity}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = RustedAmber, modifier = Modifier.align(Alignment.BottomEnd))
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
                        CircleActionButton(
                            Icons.Default.FlashOn,
                            if (state.player.drivingVehicleId != null) "Sair do veículo" else "Saltar",
                            WaterTeal,
                            (48f * ctrlScale).dp,
                            "btn_jump",
                            onJump,
                            labelOverride = if (state.player.drivingVehicleId != null) "SAIR" else null,
                        )
                        CircleActionButton(Icons.Default.PanTool, "Coletar / Interagir", RustedAmber, (52f * ctrlScale).dp, "btn_interact", onInteract)
                    }
                    CircleActionButton(Icons.Default.FlashOn, "Atacar", HealthCrimson, (62f * ctrlScale).dp, "btn_attack", onAttack, labelOverride = "ATACAR")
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
                        Text("VOCÊ SUCUMBIU", style = MaterialTheme.typography.displayMedium, color = HealthCrimson)
                        Text(
                            "Sobreviveu ${state.gameDay} dia(s) • ${state.killsCount} criatura(s) eliminada(s) • ${state.resourcesGatheredCount} recursos coletados",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AshMuted,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Button(
                                onClick = onRespawn,
                                colors = ButtonDefaults.buttonColors(containerColor = RustedAmber, contentColor = ObsidianBg),
                                modifier = Modifier.height(48.dp).testTag("btn_respawn"),
                            ) {
                                Text("RENASCER NO ACAMPAMENTO", style = MaterialTheme.typography.titleMedium)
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
private fun StatBar(label: String, value: Float, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = AshMuted,
            modifier = Modifier.width(34.dp),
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
    onClick: () -> Unit,
) {
    Surface(
        color = if (active) RustedAmber.copy(alpha = 0.28f) else HudGlass,
        border = BorderStroke(1.dp, if (active) RustedAmber else TrenchBorder),
        shape = MaterialTheme.shapes.small,
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.testTag(tag),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDesc,
                tint = if (active) RustedAmber else BoneWhite,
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
    tag: String,
    onClick: () -> Unit,
) {
    Surface(
        color = if (active) RustedAmber.copy(alpha = 0.35f) else HudGlass,
        border = BorderStroke(1.dp, if (active) RustedAmber else TrenchBorder),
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
            Icon(icon, contentDescription = label, tint = if (active) RustedAmber else BoneWhite, modifier = Modifier.size(16.dp))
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
            drawCircle(color = TrenchBorder, style = Stroke(width = 2.5f))
            drawCircle(color = RustedAmber.copy(alpha = 0.16f), radius = size.minDimension * 0.2f)
        }
        Box(
            modifier = Modifier
                .offset { IntOffset(knob.x.roundToInt(), knob.y.roundToInt()) }
                .size(44.dp)
                .background(RustedAmber.copy(alpha = 0.85f), CircleShape)
        )
    }
}

@Composable
private fun MiniMapWidget(
    state: GameUiState,
    onClick: () -> Unit,
) {
    Surface(
        color = HudGlassStrong,
        border = BorderStroke(1.dp, TrenchBorder),
        shape = MaterialTheme.shapes.small,
        modifier = Modifier
            .size(92.dp)
            .clickable(onClick = onClick)
            .testTag("minimap_widget"),
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
            val scale = size.width / (WorldGenerator.WORLD_HALF_EXTENT * 2f)
            val cx = size.width * 0.5f
            val cz = size.height * 0.5f
            fun mapPos(wx: Float, wz: Float) = Offset(cx + wx * scale, cz + wz * scale)

            // Lake circle (SW)
            drawCircle(color = WaterTeal.copy(alpha = 0.45f), radius = 19f * scale, center = mapPos(-36f, -34f))
            // Rad zone circle (NE) & Military base (SE)
            drawCircle(color = RadGreen.copy(alpha = 0.30f), radius = 32f * scale, center = mapPos(52f, -48f))
            drawCircle(color = HazardOchre.copy(alpha = 0.25f), radius = 34f * scale, center = mapPos(92f, 82f))
            // Ruins
            state.ruins.forEach { r ->
                drawCircle(color = AshMuted.copy(alpha = 0.7f), radius = 2.0f, center = mapPos(r.x, r.z))
            }
            // Vehicles & NPCs
            state.vehicles.forEach { v ->
                drawCircle(color = Color(0xFF56B4E9), radius = 2.6f, center = mapPos(v.x, v.z))
            }
            state.npcs.forEach { n ->
                drawCircle(color = RadGreen, radius = 2.6f, center = mapPos(n.x, n.z))
            }
            // Player buildings
            state.buildings.forEach { b ->
                drawCircle(color = RustedAmber, radius = 2.8f, center = mapPos(b.x, b.z))
            }
            // Lake fishing dock marker
            drawCircle(color = WaterTeal, radius = 3.0f, center = mapPos(WorldGenerator.FISHING_DOCK_X, WorldGenerator.FISHING_DOCK_Z))
            // Active quest waypoint ring
            state.questWaypoint?.let { (wx, wz) ->
                drawCircle(color = RustedAmber, radius = 5.5f, center = mapPos(wx, wz), style = Stroke(width = 2f))
            }
            // Dynamic event ping
            state.activeEvent?.let { e ->
                drawCircle(color = HazardOchre, radius = 5f, center = mapPos(e.x, e.z), style = Stroke(width = 2f))
            }
            // Nearby enemies
            state.creatures.filter { it.state != CreatureState.DEAD }.forEach { c ->
                drawCircle(color = HealthCrimson, radius = 2.2f, center = mapPos(c.x, c.z))
            }
            // Player heading arrow
            val pPos = mapPos(state.player.x, state.player.z)
            val a = Math.toRadians(state.cameraYawDeg.toDouble()).toFloat()
            val tip = Offset(pPos.x + sin(a) * 6f, pPos.y + cos(a) * 6f)
            val left = Offset(pPos.x + sin(a + 2.4f) * 4.5f, pPos.y + cos(a + 2.4f) * 4.5f)
            val right = Offset(pPos.x + sin(a - 2.4f) * 4.5f, pPos.y + cos(a - 2.4f) * 4.5f)
            val arrow = Path().apply {
                moveTo(tip.x, tip.y)
                lineTo(left.x, left.y)
                lineTo(right.x, right.y)
                close()
            }
            drawPath(arrow, color = BoneWhite)
        }
    }
}

private fun cardinalLabel(yawDeg: Float): String {
    val norm = ((yawDeg % 360f) + 360f) % 360f
    return when {
        norm < 22.5f || norm >= 337.5f -> "S"
        norm < 67.5f -> "SE"
        norm < 112.5f -> "L"
        norm < 157.5f -> "NE"
        norm < 202.5f -> "N"
        norm < 247.5f -> "NO"
        norm < 292.5f -> "O"
        else -> "SO"
    }
}
