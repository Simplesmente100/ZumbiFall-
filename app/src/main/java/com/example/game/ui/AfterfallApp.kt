package com.example.game.ui

import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.game.cloud.AfterfallCloudRepository
import com.example.game.cloud.FirebaseAuthHelper
import com.example.game.cloud.GoogleSignInResult
import com.example.game.core.ActivePanel
import com.example.game.engine.AfterfallViewModel
import com.example.game.render.AfterfallSurfaceView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

@Composable
fun AfterfallApp(viewModel: AfterfallViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val auth = remember { runCatching { FirebaseAuth.getInstance() }.getOrNull() }
    var currentUserUid by remember { mutableStateOf(auth?.currentUser?.uid) }
    var currentUserName by remember { mutableStateOf(auth?.currentUser?.displayName ?: auth?.currentUser?.email) }

    DisposableEffect(auth) {
        if (auth == null) return@DisposableEffect onDispose {}
        val listener = FirebaseAuth.AuthStateListener { fa ->
            currentUserUid = fa.currentUser?.uid
            currentUserName = fa.currentUser?.displayName ?: fa.currentUser?.email
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val cloudRepo = remember(currentUserUid) {
        if (currentUserUid == null || auth == null) {
            null
        } else {
            runCatching {
                val dbId = context.getString(R.string.firestore_database_id)
                AfterfallCloudRepository(FirebaseFirestore.getInstance(dbId), auth)
            }.getOrNull()
        }
    }

    val handleGoogleSignIn: () -> Unit = {
        scope.launch {
            val fa = auth ?: run {
                Toast.makeText(context, "Firebase Auth indisponível neste dispositivo.", Toast.LENGTH_SHORT).show()
                return@launch
            }
            when (val res = FirebaseAuthHelper.signInWithGoogle(context, fa)) {
                is GoogleSignInResult.Success -> {
                    Toast.makeText(context, "Conectado como ${res.user.displayName ?: "Sobrevivente"}!", Toast.LENGTH_SHORT).show()
                }
                GoogleSignInResult.Cancelled -> Unit
                GoogleSignInResult.NoCredential -> {
                    Toast.makeText(context, "Nenhuma conta Google disponível neste emulador/aparelho.", Toast.LENGTH_LONG).show()
                }
                is GoogleSignInResult.Failure -> {
                    Toast.makeText(context, res.message, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val handleGoogleSignOut: () -> Unit = {
        scope.launch {
            auth?.let { FirebaseAuthHelper.signOut(context, it) }
            Toast.makeText(context, "Sessão Google encerrada.", Toast.LENGTH_SHORT).show()
        }
    }

    if (!state.isInGame) {
        TitleScreen(
            hasSavedWorld = state.hasSavedWorld,
            savedSummary = state.savedWorldSummary,
            savedSlots = state.savedSlots,
            signedInUserName = currentUserName,
            onContinueSlot = viewModel::continueSavedWorld,
            onNewWorld = viewModel::startNewWorld,
            onSignInGoogle = handleGoogleSignIn,
        )
    } else {
        val lifecycleOwner = LocalLifecycleOwner.current
        val surfaceView = remember {
            AfterfallSurfaceView(
                context = context,
                stateProvider = viewModel::snapshotForRenderer,
                onFrameTick = viewModel::onFrameTick,
                onLoadedChunksChanged = viewModel::onLoadedChunksChanged,
                onFpsUpdated = viewModel::onFpsUpdated,
                onCameraDrag = viewModel::onCameraDrag,
            ).apply {
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            }
        }

        DisposableEffect(lifecycleOwner, surfaceView) {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> surfaceView.onResume()
                    Lifecycle.Event.ON_PAUSE -> { viewModel.saveWorld(); surfaceView.onPause() }
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer); surfaceView.onPause() }
        }

        BackHandler {
            when {
                state.activePanel != ActivePanel.NONE -> viewModel.closePanels()
                state.buildModeType != null -> viewModel.cancelBuildMode()
                else -> viewModel.returnToMenu()
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            AndroidView(factory = { surfaceView }, modifier = Modifier.fillMaxSize())
            HudOverlay(
                state = state,
                onJoystickChange = viewModel::setJoystickInput,
                onToggleCrouch = viewModel::toggleCrouch,
                onToggleSprint = viewModel::toggleSprint,
                onJump = viewModel::jump,
                onDodge = viewModel::dodge,
                onInteract = viewModel::interact,
                onAttack = viewModel::performAttackOrHarvest,
                onUseQuickItem = viewModel::useOrEquipItem,
                onTogglePanel = viewModel::togglePanel,
                onSave = viewModel::saveWorld,
                onRotateBuild = viewModel::rotateBuildPreview,
                onConfirmBuild = viewModel::confirmBuildPlacement,
                onCancelBuild = viewModel::cancelBuildMode,
                onDismissTutorial = viewModel::dismissTutorial,
                onRespawn = viewModel::respawnPlayer,
                onReturnMenu = viewModel::returnToMenu,
            )
            ActiveGamePanelHost(
                state = state,
                currentUserUid = currentUserUid,
                currentUserName = currentUserName,
                cloudRepo = cloudRepo,
                buildSnapshot = viewModel::buildCurrentSnapshot,
                onSignInGoogle = handleGoogleSignIn,
                onSignOutGoogle = handleGoogleSignOut,
                onRestoreCloudJson = viewModel::importWorldFromCloud,
                onClose = viewModel::closePanels,
                onUseItem = viewModel::useOrEquipItem,
                onRepairItem = viewModel::repairInventoryItem,
                onDropItem = viewModel::dropItem,
                onDepositStorage = { viewModel.depositToStorage(it, 1) },
                onWithdrawStorage = { viewModel.withdrawFromStorage(it, 1) },
                onCraft = viewModel::craftRecipe,
                onUnlockTech = viewModel::unlockTech,
                onTrade = viewModel::executeTrade,
                onClaimQuest = viewModel::claimQuest,
                onClaimWeeklyChallenge = viewModel::claimWeeklyChallenge,
                onSelectBuilding = viewModel::enterBuildMode,
                onUpdateHudPrefs = viewModel::updateHudPrefs,
                onSave = viewModel::saveWorld,
                onDeleteSave = { viewModel.deleteSaveAndReset(state.activeSlotId) },
                onReturnMenu = viewModel::returnToMenu,
            )
        }
    }
}
