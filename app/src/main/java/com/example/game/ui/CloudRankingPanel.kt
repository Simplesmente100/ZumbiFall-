package com.example.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.cloud.AfterfallCloudRepository
import com.example.game.cloud.CloudWorldSaveDto
import com.example.game.cloud.LeaderboardEntryDto
import com.example.game.core.BadgeDef
import com.example.game.core.GameUiState
import com.example.game.core.WeeklyChallenges
import com.example.game.core.WorldSnapshot
import com.example.ui.theme.AshMuted
import com.example.ui.theme.AshSurfaceVariant
import com.example.ui.theme.BoneWhite
import com.example.ui.theme.HazardOchre
import com.example.ui.theme.HealthCrimson
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RadGreen
import com.example.ui.theme.RustedAmber
import com.example.ui.theme.TrenchBorder
import com.example.ui.theme.WaterTeal
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

@Composable
fun CloudRankingBody(
    state: GameUiState,
    currentUserUid: String?,
    currentUserName: String?,
    cloudRepo: AfterfallCloudRepository?,
    buildSnapshot: (String) -> WorldSnapshot,
    onSignInGoogle: () -> Unit,
    onSignOutGoogle: () -> Unit,
    onRestoreCloudJson: (String, String, (Boolean, String) -> Unit) -> Unit,
    onClaimWeeklyChallenge: (String) -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Compact tab bar: Weekly Challenges work offline; Cloud Backups & Ranking require Google Sign-In
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TabSwitchButton(
                label = if (state.hasClaimableWeekly) "DESAFIOS & MEDALHAS (!)" else "DESAFIOS & MEDALHAS",
                active = selectedTab == 0,
                tag = "tab_weekly_challenges",
                modifier = Modifier.weight(1f),
            ) { selectedTab = 0 }
            TabSwitchButton(
                label = "BACKUPS & RANKING",
                active = selectedTab == 1,
                tag = "tab_cloud_ranking",
                modifier = Modifier.weight(1f),
            ) { selectedTab = 1 }
        }

        if (selectedTab == 0) {
            WeeklyChallengesAndBadgesBody(
                state = state,
                onClaimWeeklyChallenge = onClaimWeeklyChallenge,
            )
        } else {
            CloudBackupsAndLeaderboardBody(
                state = state,
                currentUserUid = currentUserUid,
                currentUserName = currentUserName,
                cloudRepo = cloudRepo,
                buildSnapshot = buildSnapshot,
                onSignInGoogle = onSignInGoogle,
                onSignOutGoogle = onSignOutGoogle,
                onRestoreCloudJson = onRestoreCloudJson,
            )
        }
    }
}

@Composable
private fun TabSwitchButton(
    label: String,
    active: Boolean,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        color = if (active) RustedAmber.copy(alpha = 0.28f) else ObsidianBg,
        border = BorderStroke(1.dp, if (active) RustedAmber else TrenchBorder),
        shape = MaterialTheme.shapes.small,
        modifier = modifier
            .height(48.dp)
            .clickable(onClick = onClick)
            .testTag(tag),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) RustedAmber else AshMuted,
            )
        }
    }
}

@Composable
private fun WeeklyChallengesAndBadgesBody(
    state: GameUiState,
    onClaimWeeklyChallenge: (String) -> Unit,
) {
    val wp = state.weeklyProgress
    val challenges = remember(wp.weekKey) { WeeklyChallenges.challengesForWeek(wp.weekKey) }

    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        // Left: Deterministic Weekly Challenges (ISO UTC week)
        Column(modifier = Modifier.weight(1.1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = RustedAmber, modifier = Modifier.size(18.dp))
                    Text("SEMANA ${wp.weekKey}", style = MaterialTheme.typography.titleMedium, color = RustedAmber)
                }
                Text("PTS SEMANAIS: ${wp.weeklyScore}", style = MaterialTheme.typography.labelSmall, color = RadGreen)
            }
            Text(
                "Rotação automática UTC (funciona offline). Publique seu recorde na aba Ranking para sincronizar pontos e medalhas.",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = AshMuted,
            )
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(challenges, key = { it.id }) { def ->
                    val current = WeeklyChallenges.progressValue(def, state)
                    val claimed = def.id in wp.claimedChallengeIds
                    val claimable = WeeklyChallenges.isClaimable(def, state)
                    val pct = (current.toFloat() / def.target.coerceAtLeast(1)).coerceIn(0f, 1f)
                    Surface(
                        color = if (claimed) RadGreen.copy(alpha = 0.12f) else AshSurfaceVariant.copy(alpha = 0.72f),
                        border = BorderStroke(
                            1.dp,
                            when {
                                claimed -> RadGreen.copy(alpha = 0.7f)
                                claimable -> RustedAmber
                                else -> TrenchBorder
                            },
                        ),
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(def.title, style = MaterialTheme.typography.titleMedium, color = if (claimed) RadGreen else BoneWhite)
                                Text(def.description, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp), color = AshMuted)
                                Box(modifier = Modifier.fillMaxWidth(0.92f).height(5.dp).background(ObsidianBg)) {
                                    Box(modifier = Modifier.fillMaxWidth(pct).height(5.dp).background(if (claimed || claimable) RadGreen else RustedAmber))
                                }
                                Text(
                                    "$current/${def.target} • +${def.rewardPoints} pts • Medalha: ${BadgeDef.byId(def.badgeId)?.title ?: def.badgeId}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = if (claimable) RustedAmber else AshMuted,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = { onClaimWeeklyChallenge(def.id) },
                                enabled = claimable,
                                colors = ButtonDefaults.buttonColors(containerColor = RustedAmber, contentColor = ObsidianBg),
                                modifier = Modifier.height(48.dp).testTag("weekly_claim_${def.id}"),
                            ) {
                                Text(
                                    when {
                                        claimed -> "FEITO"
                                        claimable -> "RESGATAR"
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

        // Right: Badges showcase
        Column(modifier = Modifier.weight(0.9f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.MilitaryTech, contentDescription = null, tint = HazardOchre, modifier = Modifier.size(18.dp))
                Text("MEDALHAS (${wp.unlockedBadges.size}/${BadgeDef.entries.size})", style = MaterialTheme.typography.titleMedium, color = HazardOchre)
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                items(BadgeDef.entries, key = { it.id }) { badge ->
                    val unlocked = badge.id in wp.unlockedBadges
                    Surface(
                        color = if (unlocked) RustedAmber.copy(alpha = 0.16f) else ObsidianBg.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, if (unlocked) RustedAmber else TrenchBorder),
                        shape = MaterialTheme.shapes.extraSmall,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                Icons.Default.MilitaryTech,
                                contentDescription = if (unlocked) "Medalha desbloqueada" else "Medalha bloqueada",
                                tint = if (unlocked) RustedAmber else AshMuted.copy(alpha = 0.45f),
                                modifier = Modifier.size(20.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    badge.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (unlocked) BoneWhite else AshMuted,
                                )
                                Text(
                                    badge.description,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = if (unlocked) WaterTeal else AshMuted.copy(alpha = 0.7f),
                                )
                            }
                            Text(
                                if (unlocked) "ATIVA" else "+${badge.points}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = if (unlocked) RadGreen else AshMuted,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CloudBackupsAndLeaderboardBody(
    state: GameUiState,
    currentUserUid: String?,
    currentUserName: String?,
    cloudRepo: AfterfallCloudRepository?,
    buildSnapshot: (String) -> WorldSnapshot,
    onSignInGoogle: () -> Unit,
    onSignOutGoogle: () -> Unit,
    onRestoreCloudJson: (String, String, (Boolean, String) -> Unit) -> Unit,
) {
    if (currentUserUid == null || cloudRepo == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(24.dp),
            ) {
                Icon(Icons.Default.Cloud, contentDescription = null, tint = WaterTeal, modifier = Modifier.size(44.dp))
                Text("BACKUP EM NUVEM & RANKING GRATUITO", style = MaterialTheme.typography.titleMedium, color = BoneWhite)
                Text(
                    "Entre com sua conta Google para salvar seus 3 slots no Firebase (plano gratuito) e publicar seu recorde, pontos semanais e medalhas no ranking global. O jogo Solo e os desafios continuam funcionando offline sem login.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AshMuted,
                )
                Button(
                    onClick = onSignInGoogle,
                    colors = ButtonDefaults.buttonColors(containerColor = RustedAmber, contentColor = ObsidianBg),
                    modifier = Modifier.height(48.dp).testTag("cloud_google_signin_btn"),
                ) {
                    Text("ENTRAR COM GOOGLE", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
        return
    }

    // Scope all Firestore collectors to the authenticated UID
    key(currentUserUid) {
        val scope = rememberCoroutineScope()
        var cloudSaves by remember { mutableStateOf<List<CloudWorldSaveDto>>(emptyList()) }
        var leaderboard by remember { mutableStateOf<List<LeaderboardEntryDto>>(emptyList()) }
        var statusMsg by remember { mutableStateOf("Conectado como ${currentUserName ?: "Sobrevivente"}.") }
        var busy by remember { mutableStateOf(false) }

        LaunchedEffect(cloudRepo) {
            cloudRepo.observeCloudSaves()
                .catch { statusMsg = "Erro ao carregar backups: ${it.localizedMessage}" }
                .collect { cloudSaves = it }
        }
        LaunchedEffect(cloudRepo) {
            cloudRepo.observeLeaderboard()
                .catch { statusMsg = "Erro ao carregar ranking: ${it.localizedMessage}" }
                .collect { leaderboard = it }
        }

        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(statusMsg, style = MaterialTheme.typography.labelSmall, color = WaterTeal, modifier = Modifier.weight(1f))
                OutlinedButton(
                    onClick = onSignOutGoogle,
                    border = BorderStroke(1.dp, TrenchBorder),
                    modifier = Modifier.height(48.dp).testTag("cloud_signout_btn"),
                ) {
                    Icon(Icons.Default.Logout, contentDescription = null, tint = BoneWhite, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("SAIR", color = BoneWhite, style = MaterialTheme.typography.labelSmall)
                }
            }

            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                // Left: Cloud Save Backups (3 slots)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("BACKUPS PRIVADOS (${cloudSaves.size}/3)", style = MaterialTheme.typography.titleMedium, color = RustedAmber)
                    val slotIds = listOf("solo_slot_1", "solo_slot_2", "solo_slot_3")
                    slotIds.forEachIndexed { idx, slotId ->
                        val remote = cloudSaves.find { it.slotId == slotId }
                        Surface(
                            color = AshSurfaceVariant.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, if (slotId == state.activeSlotId) RustedAmber else TrenchBorder),
                            shape = MaterialTheme.shapes.small,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "SLOT ${idx + 1}" + if (slotId == state.activeSlotId) " (ATIVO)" else "",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = BoneWhite,
                                    )
                                    Text(
                                        if (remote != null) {
                                            "Dia ${remote.gameDay} • ${remote.killsCount} abates${if (remote.hardcoreMode) " • HC" else ""}"
                                        } else "Sem backup na nuvem",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = AshMuted,
                                    )
                                }
                                if (slotId == state.activeSlotId) {
                                    Button(
                                        onClick = {
                                            busy = true
                                            statusMsg = "Enviando backup para a nuvem..."
                                            scope.launch {
                                                val res = cloudRepo.uploadSave(slotId, buildSnapshot(slotId))
                                                statusMsg = if (res.isSuccess) "Backup enviado (${slotId.uppercase()})!" else "Falha ao enviar: ${res.exceptionOrNull()?.localizedMessage}"
                                                busy = false
                                            }
                                        },
                                        enabled = !busy,
                                        colors = ButtonDefaults.buttonColors(containerColor = RustedAmber, contentColor = ObsidianBg),
                                        modifier = Modifier.height(48.dp).testTag("cloud_upload_$slotId"),
                                    ) {
                                        Icon(Icons.Default.CloudUpload, contentDescription = "Enviar backup", modifier = Modifier.size(16.dp))
                                    }
                                    Spacer(Modifier.width(4.dp))
                                }
                                if (remote != null) {
                                    IconButton(
                                        onClick = {
                                            busy = true
                                            onRestoreCloudJson(remote.payloadJson, slotId) { ok, msg ->
                                                statusMsg = msg
                                                busy = false
                                            }
                                        },
                                        enabled = !busy,
                                        modifier = Modifier.testTag("cloud_restore_$slotId"),
                                    ) {
                                        Icon(Icons.Default.CloudDownload, contentDescription = "Restaurar backup", tint = WaterTeal, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = {
                                            busy = true
                                            scope.launch {
                                                val res = cloudRepo.deleteCloudSave(slotId)
                                                statusMsg = if (res.isSuccess) "Backup removido da nuvem." else "Falha ao remover."
                                                busy = false
                                            }
                                        },
                                        enabled = !busy,
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Apagar backup", tint = HealthCrimson, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = {
                            busy = true
                            statusMsg = "Publicando recorde, semana e medalhas..."
                            scope.launch {
                                val res = cloudRepo.publishScore(
                                    displayName = currentUserName ?: "Sobrevivente",
                                    bestDay = state.gameDay,
                                    killsCount = state.killsCount,
                                    questsClaimed = state.claimedQuestIds.size,
                                    reputation = state.reputation,
                                    hardcoreRun = state.isHardcore,
                                    weekKey = state.weeklyProgress.weekKey,
                                    weeklyScore = state.weeklyProgress.weeklyScore,
                                    badges = state.weeklyProgress.unlockedBadges,
                                )
                                statusMsg = if (res.isSuccess) "Recorde e medalhas publicados!" else "Erro ao publicar: ${res.exceptionOrNull()?.localizedMessage}"
                                busy = false
                            }
                        },
                        enabled = !busy,
                        colors = ButtonDefaults.buttonColors(containerColor = RadGreen, contentColor = ObsidianBg),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("publish_score_btn"),
                    ) {
                        Icon(Icons.Default.Leaderboard, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("PUBLICAR RECORDE (DIA ${state.gameDay})", style = MaterialTheme.typography.labelMedium)
                    }
                }

                // Right: Public non-PII Leaderboard with Weekly Score & Badges
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("RANKING COMUNITÁRIO (TOP 20)", style = MaterialTheme.typography.titleMedium, color = RustedAmber)
                    if (leaderboard.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("Nenhum recorde publicado ainda.", style = MaterialTheme.typography.bodySmall, color = AshMuted)
                        }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            itemsIndexed(leaderboard, key = { _, e -> e.userId.ifEmpty { e.id } }) { idx, entry ->
                                val isMe = entry.userId == currentUserUid
                                Surface(
                                    color = if (isMe) RustedAmber.copy(alpha = 0.22f) else AshSurfaceVariant.copy(alpha = 0.68f),
                                    border = BorderStroke(1.dp, if (isMe) RustedAmber else TrenchBorder),
                                    shape = MaterialTheme.shapes.extraSmall,
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text("#${idx + 1}", style = MaterialTheme.typography.labelMedium, color = RustedAmber, modifier = Modifier.width(28.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                entry.displayName + if (entry.hardcoreRun) " [HC]" else "",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = BoneWhite,
                                            )
                                            Text(
                                                "Abates: ${entry.killsCount} • Missões: ${entry.questsClaimed} • Rep.: ${entry.reputation}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                color = AshMuted,
                                            )
                                            if (entry.weeklyScore > 0 || entry.badges.isNotEmpty()) {
                                                Text(
                                                    "Sem.: ${entry.weeklyScore} pts • Medalhas: ${entry.badges.size}/${BadgeDef.entries.size}",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                    color = HazardOchre,
                                                )
                                            }
                                        }
                                        Text("DIA ${entry.bestDay}", style = MaterialTheme.typography.labelMedium, color = RadGreen)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
