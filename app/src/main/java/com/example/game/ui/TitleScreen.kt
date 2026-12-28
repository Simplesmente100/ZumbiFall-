package com.example.game.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.game.core.GameMode
import com.example.game.core.SaveSlotSummary
import com.example.ui.theme.AshMuted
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
fun TitleScreen(
    hasSavedWorld: Boolean,
    savedSummary: String,
    savedSlots: List<SaveSlotSummary>,
    signedInUserName: String?,
    onContinueSlot: (String) -> Unit,
    onNewWorld: (String, GameMode, String, Boolean) -> Unit,
    onSignInGoogle: () -> Unit,
) {
    var seedText by remember { mutableStateOf("204901") }
    var selectedMode by remember { mutableStateOf(GameMode.SOLO) }
    var selectedSlotId by remember { mutableStateOf("solo_slot_1") }
    var hardcoreEnabled by remember { mutableStateOf(false) }
    val selectedSlot = savedSlots.find { it.slotId == selectedSlotId }
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_afterfall_hero_1798409652021) else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        AsyncImage(
            model = R.drawable.img_afterfall_hero_1798409652021,
            contentDescription = "Cenário pós-apocalíptico AFTERFALL",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to ObsidianBg.copy(alpha = 0.94f),
                        0.50f to ObsidianBg.copy(alpha = 0.74f),
                        1.0f to ObsidianBg.copy(alpha = 0.28f),
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left column: Branding + Slots + Seed + Hardcore + Play buttons
            Column(
                modifier = Modifier
                    .weight(1.15f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.Center,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = RustedAmber.copy(alpha = 0.20f),
                        border = BorderStroke(1.dp, RustedAmber.copy(alpha = 0.65f)),
                    ) {
                        Text(
                            text = "ANDROID 3D • FASE 6",
                            style = MaterialTheme.typography.labelSmall,
                            color = RustedAmber,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    Surface(
                        color = HudGlassStrong,
                        border = BorderStroke(1.dp, if (signedInUserName != null) RadGreen else WaterTeal.copy(alpha = 0.7f)),
                        shape = MaterialTheme.shapes.extraSmall,
                        modifier = Modifier
                            .height(48.dp)
                            .clickable(onClick = onSignInGoogle)
                            .testTag("title_google_signin_btn"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                Icons.Default.Cloud,
                                contentDescription = "Conta na nuvem",
                                tint = if (signedInUserName != null) RadGreen else WaterTeal,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = signedInUserName?.take(14) ?: "ENTRAR GOOGLE",
                                style = MaterialTheme.typography.labelSmall,
                                color = BoneWhite,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "AFTERFALL",
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 48.sp, letterSpacing = 4.sp),
                    color = BoneWhite,
                )
                Text(
                    text = "SOBREVIVA AO FIM",
                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 15.sp, letterSpacing = 3.sp),
                    color = RustedAmber,
                )
                Spacer(Modifier.height(8.dp))

                // 3 Save Slot selector
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    savedSlots.forEach { slot ->
                        val active = slot.slotId == selectedSlotId
                        Surface(
                            color = if (active) RustedAmber.copy(alpha = 0.24f) else HudGlassStrong,
                            border = BorderStroke(1.dp, if (active) RustedAmber else TrenchBorder),
                            shape = MaterialTheme.shapes.extraSmall,
                            modifier = Modifier
                                .height(48.dp)
                                .weight(1f)
                                .clickable { selectedSlotId = slot.slotId }
                                .testTag("slot_${slot.slotId}"),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Text(
                                    text = slot.label.uppercase() + if (slot.isHardcore) " [HC]" else "",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                    color = if (active) RustedAmber else BoneWhite,
                                )
                                Text(
                                    text = if (slot.exists) slot.summary.take(18) else "Vazio",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                    color = if (slot.exists) AshMuted else AshMuted.copy(alpha = 0.65f),
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = seedText,
                        onValueChange = { if (it.length <= 16) seedText = it },
                        label = { Text("Semente", style = MaterialTheme.typography.labelSmall) },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.labelMedium.copy(color = BoneWhite),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RustedAmber,
                            unfocusedBorderColor = TrenchBorder,
                            focusedLabelColor = RustedAmber,
                            unfocusedLabelColor = AshMuted,
                            focusedContainerColor = HudGlassStrong,
                            unfocusedContainerColor = HudGlassStrong,
                        ),
                        modifier = Modifier
                            .width(165.dp)
                            .testTag("world_seed_input"),
                    )
                    Surface(
                        color = if (hardcoreEnabled) HealthCrimson.copy(alpha = 0.25f) else HudGlassStrong,
                        border = BorderStroke(1.dp, if (hardcoreEnabled) HealthCrimson else TrenchBorder),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .height(48.dp)
                            .clickable { hardcoreEnabled = !hardcoreEnabled }
                            .testTag("hardcore_toggle"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                Icons.Default.Warning,
                                contentDescription = "Modo Hardcore",
                                tint = if (hardcoreEnabled) HealthCrimson else AshMuted,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = if (hardcoreEnabled) "HARDCORE: ON" else "HARDCORE: OFF",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (hardcoreEnabled) HealthCrimson else BoneWhite,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val slotHasSave = selectedSlot?.exists == true
                    if (slotHasSave || (selectedSlotId == "solo_slot_1" && hasSavedWorld)) {
                        Button(
                            onClick = { onContinueSlot(selectedSlotId) },
                            colors = ButtonDefaults.buttonColors(containerColor = RustedAmber, contentColor = ObsidianBg),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("continue_world_button"),
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("CONTINUAR", style = MaterialTheme.typography.titleMedium)
                        }
                        OutlinedButton(
                            onClick = { onNewWorld(seedText, selectedMode, selectedSlotId, hardcoreEnabled) },
                            border = BorderStroke(1.dp, BoneWhite.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("new_world_button"),
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, tint = BoneWhite, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("NOVO", color = BoneWhite, style = MaterialTheme.typography.titleMedium)
                        }
                    } else {
                        Button(
                            onClick = { onNewWorld(seedText, selectedMode, selectedSlotId, hardcoreEnabled) },
                            colors = ButtonDefaults.buttonColors(containerColor = RustedAmber, contentColor = ObsidianBg),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("start_new_world_button"),
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("INICIAR NO ${selectedSlot?.label?.uppercase() ?: "SLOT 1"}", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
                val activeSummary = selectedSlot?.summary?.takeIf { selectedSlot.exists } ?: savedSummary
                if (activeSummary.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = activeSummary,
                        style = MaterialTheme.typography.labelSmall,
                        color = AshMuted,
                    )
                }
            }

            Spacer(Modifier.width(18.dp))

            // Right column: Mode selector cards
            Column(
                modifier = Modifier
                    .weight(0.92f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
            ) {
                ModeCard(
                    title = "SOLO — ÚLTIMO SOBREVIVENTE",
                    desc = "3 slots, Hardcore, Bunker, arco/pistola, baú, bancada e backup Firebase gratuito.",
                    badge = "JOGÁVEL + BACKUP NUVEM",
                    badgeColor = RustedAmber,
                    selected = selectedMode == GameMode.SOLO,
                    enabled = true,
                    icon = { Icon(Icons.Default.Person, contentDescription = null, tint = RustedAmber) },
                    onClick = { selectedMode = GameMode.SOLO },
                )
                ModeCard(
                    title = "LEI DA SOBREVIVÊNCIA (PvP)",
                    desc = "Até 20 jogadores. Requer servidor dedicado externo (schema SQL pronto).",
                    badge = "DEPLOY PENDENTE",
                    badgeColor = HazardOchre,
                    selected = false,
                    enabled = false,
                    icon = { Icon(Icons.Default.Public, contentDescription = null, tint = AshMuted) },
                    onClick = {},
                )
                ModeCard(
                    title = "NOVA ESPERANÇA (CO-OP)",
                    desc = "Ranking comunitário ativo no Firebase! Co-op em tempo real requer servidor.",
                    badge = "RANKING ATIVO",
                    badgeColor = WaterTeal,
                    selected = false,
                    enabled = false,
                    icon = { Icon(Icons.Default.Groups, contentDescription = null, tint = WaterTeal) },
                    onClick = {},
                )
            }
        }
    }
}

@Composable
private fun ModeCard(
    title: String,
    desc: String,
    badge: String,
    badgeColor: Color,
    selected: Boolean,
    enabled: Boolean,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
) {
    Surface(
        color = if (selected) HudGlassStrong else Color(0x99111513),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) RustedAmber else TrenchBorder,
        ),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                if (enabled) icon() else Icon(Icons.Default.CloudOff, contentDescription = null, tint = AshMuted, modifier = Modifier.size(19.dp))
            }
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                    color = if (enabled) BoneWhite else AshMuted,
                )
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = AshMuted,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = badgeColor.copy(alpha = if (enabled) 1f else 0.85f),
                )
            }
        }
    }
}
