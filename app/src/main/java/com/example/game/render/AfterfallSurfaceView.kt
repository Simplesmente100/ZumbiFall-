package com.example.game.render

import android.content.Context
import android.opengl.GLSurfaceView
import android.view.MotionEvent
import com.example.game.core.GameUiState

class AfterfallSurfaceView(
    context: Context,
    stateProvider: () -> GameUiState,
    onFrameTick: (Float) -> Unit,
    onLoadedChunksChanged: (Int) -> Unit,
    onFpsUpdated: (Int) -> Unit,
    private val onCameraDrag: (Float) -> Unit,
) : GLSurfaceView(context) {

    private var lastTouchX = 0f
    private var draggingCamera = false

    init {
        setEGLContextClientVersion(2)
        preserveEGLContextOnPause = true
        setRenderer(AfterfallRenderer(stateProvider, onFrameTick, onLoadedChunksChanged, onFpsUpdated))
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> { draggingCamera = true; lastTouchX = event.x; return true }
            MotionEvent.ACTION_MOVE -> {
                if (draggingCamera) {
                    val dx = event.x - lastTouchX; lastTouchX = event.x; onCameraDrag(dx)
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> { draggingCamera = false; return true }
        }
        return super.onTouchEvent(event)
    }
}
