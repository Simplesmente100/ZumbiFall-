package com.example.game.ui

import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.core.ActivePanel
import com.example.game.engine.AfterfallViewModel
import com.example.game.render.AfterfallSurfaceView

@Composable
fun AfterfallApp(viewModel: AfterfallViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    if (!state.isInGame) {
        TitleScreen(
            hasSavedWorld = state.hasSavedWorld,
            savedSummary = state.savedWorldSummary,
            onContinue = viewModel::continueSavedWorld,
            onNewWorld = viewModel::startNewWorld,
        )
    } else {
        val context = LocalContext.current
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
                onInteract = viewModel::interact,
                onAttack = viewModel::performAttackOrHarvest,
                onUseQuickItem = viewModel::useOrEquipItem,
                onTogglePanel = viewModel::togglePanel,
                onSave = viewModel::saveWorld,
                onRotateBuild = viewModel::rotateBuildPreview,
                onConfirmBuild = viewModel::confirmBuildPlacement,
                onCancelBuild = viewModel::cancelBuildMode,
                onRespawn = viewModel::respawnPlayer,
                onReturnMenu = viewModel::returnToMenu,
            )
            ActiveGamePanelHost(
                state = state,
                onClose = viewModel::closePanels,
                onUseItem = viewModel::useOrEquipItem,
                onDropItem = viewModel::dropItem,
                onCraft = viewModel::craftRecipe,
                onUnlockTech = viewModel::unlockTech,
                onTrade = viewModel::executeTrade,
                onClaimQuest = viewModel::claimQuest,
                onSelectBuilding = viewModel::enterBuildMode,
                onUpdateHudPrefs = viewModel::updateHudPrefs,
                onSave = viewModel::saveWorld,
                onDeleteSave = viewModel::deleteSaveAndReset,
                onReturnMenu = viewModel::returnToMenu,
            )
        }
    }
}
