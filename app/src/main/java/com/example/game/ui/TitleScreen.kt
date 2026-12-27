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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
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
import com.example.ui.theme.AshMuted
import com.example.ui.theme.BoneWhite
import com.example.ui.theme.HazardOchre
import com.example.ui.theme.HudGlassStrong
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RustedAmber
import com.example.ui.theme.TrenchBorder

@Composable
fun TitleScreen(
    hasSavedWorld: Boolean,
    savedSummary: String,
    onContinue: () -> Unit,
    onNewWorld: (String, GameMode) -> Unit,
) {
    var seedText by remember { mutableStateOf("204901") }
    var selectedMode by remember { mutableStateOf(GameMode.SOLO) }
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
        // Dark gradient scrim on the left for bold readable title typography
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to ObsidianBg.copy(alpha = 0.94f),
                        0.48f to ObsidianBg.copy(alpha = 0.72f),
                        1.0f to ObsidianBg.copy(alpha = 0.25f),
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 28.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left column: Branding + Seed + Play buttons
            Column(
                modifier = Modifier
                    .weight(1.1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.Center,
            ) {
                Surface(
                    color = RustedAmber.copy(alpha = 0.20f),
                    border = BorderStroke(1.dp, RustedAmber.copy(alpha = 0.65f)),
                ) {
                    Text(
                        text = "PROJETO NATIVO ANDROID • PROTÓTIPO 3D",
                        style = MaterialTheme.typography.labelSmall,
                        color = RustedAmber,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "AFTERFALL",
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 58.sp, letterSpacing = 5.sp),
                    color = BoneWhite,
                )
                Text(
                    text = "SOBREVIVA AO FIM",
                    style = MaterialTheme.typography.headlineSmall.copy(letterSpacing = 4.sp),
                    color = RustedAmber,
                )
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = seedText,
                    onValueChange = { if (it.length <= 16) seedText = it },
                    label = { Text("Semente do mundo", style = MaterialTheme.typography.labelSmall) },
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
                        .width(230.dp)
                        .testTag("world_seed_input"),
                )
                Spacer(Modifier.height(16.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (hasSavedWorld) {
                        Button(
                            onClick = onContinue,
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
                            onClick = { onNewWorld(seedText, selectedMode) },
                            border = BorderStroke(1.dp, BoneWhite.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("new_world_button"),
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, tint = BoneWhite, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("NOVO MUNDO", color = BoneWhite, style = MaterialTheme.typography.titleMedium)
                        }
                    } else {
                        Button(
                            onClick = { onNewWorld(seedText, selectedMode) },
                            colors = ButtonDefaults.buttonColors(containerColor = RustedAmber, contentColor = ObsidianBg),
                            modifier = Modifier
                                .height(50.dp)
                                .testTag("start_new_world_button"),
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("INICIAR SOBREVIVÊNCIA", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
                if (hasSavedWorld && savedSummary.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = savedSummary,
                        style = MaterialTheme.typography.labelSmall,
                        color = AshMuted,
                    )
                }
            }

            Spacer(Modifier.width(24.dp))

            // Right column: Mode selector cards (honest playable vs Phase 4 backend)
            Column(
                modifier = Modifier
                    .weight(0.95f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
            ) {
                ModeCard(
                    title = "SOLO — ÚLTIMO SOBREVIVENTE",
                    desc = "Mundo persistente local, clima, radiação, IA, construção e crafting.",
                    badge = "JOGÁVEL AGORA",
                    badgeColor = RustedAmber,
                    selected = selectedMode == GameMode.SOLO,
                    enabled = true,
                    icon = { Icon(Icons.Default.Person, contentDescription = null, tint = RustedAmber) },
                    onClick = { selectedMode = GameMode.SOLO },
                )
                ModeCard(
                    title = "LEI DA SOBREVIVÊNCIA (PvP)",
                    desc = "Até 20 jogadores. Requer servidor dedicado ASP.NET/PostgreSQL (Fase 4).",
                    badge = "PENDENTE • BACKEND",
                    badgeColor = HazardOchre,
                    selected = false,
                    enabled = false,
                    icon = { Icon(Icons.Default.Public, contentDescription = null, tint = AshMuted) },
                    onClick = {},
                )
                ModeCard(
                    title = "NOVA ESPERANÇA (CO-OP)",
                    desc = "Comunidades e defesa coletiva. Requer servidor dedicado (Fase 4).",
                    badge = "PENDENTE • BACKEND",
                    badgeColor = HazardOchre,
                    selected = false,
                    enabled = false,
                    icon = { Icon(Icons.Default.Groups, contentDescription = null, tint = AshMuted) },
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
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                if (enabled) icon() else Icon(Icons.Default.CloudOff, contentDescription = null, tint = AshMuted, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                        color = if (enabled) BoneWhite else AshMuted,
                    )
                }
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodySmall,
                    color = AshMuted,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = badgeColor.copy(alpha = if (enabled) 1f else 0.78f),
                )
            }
        }
    }
}
