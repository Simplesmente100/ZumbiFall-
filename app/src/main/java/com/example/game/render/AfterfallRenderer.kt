package com.example.game.render

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.core.BuildingType
import com.example.game.core.CreatureState
import com.example.game.core.CreatureType
import com.example.game.core.GameUiState
import com.example.game.core.GraphicsQuality
import com.example.game.core.NpcRole
import com.example.game.core.ParticleKind
import com.example.game.core.ResourceType
import com.example.game.core.VehicleType
import com.example.game.core.WeatherType
import com.example.game.world.WeatherSystem
import com.example.game.world.WorldGenerator
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

class AfterfallRenderer(
    private val stateProvider: () -> GameUiState,
    private val onFrameTick: (Float) -> Unit,
    private val onLoadedChunksChanged: (Int) -> Unit = {},
    private val onFpsUpdated: (Int) -> Unit = {},
) : GLSurfaceView.Renderer {

    private var program = 0
    private var skyProgram = 0
    private var lineProgram = 0
    private var lastFrameNs = 0L
    private var elapsedSec = 0f
    private var fpsAccumSec = 0f
    private var fpsFrameCount = 0

    // Main shader uniforms & attribs
    private var uMVP = 0; private var uModel = 0
    private var uTime = 0; private var uWindStrength = 0; private var uSwayFactor = 0; private var uWorldUVScale = 0
    private var uTexture = 0; private var uTexBlend = 0; private var uSpecStrength = 0; private var uShininess = 0
    private var uSunDir = 0; private var uSunColor = 0
    private var uAmbSky = 0; private var uAmbGround = 0
    private var uFogColor = 0; private var uFogDensity = 0
    private var uCamPos = 0
    private var uPointPos = 0; private var uPointCol = 0; private var uPointInt = 0
    private var uTintCol = 0; private var uTintMix = 0; private var uAlpha = 0
    private var aPos = 0; private var aNormal = 0; private var aColor = 0; private var aUV = 0

    // Sky dome shader uniforms & attribs
    private var skyUMVP = 0; private var skyUZenith = 0; private var skyUHorizon = 0
    private var skyUSunDir = 0; private var skyUSunColor = 0; private var skyUCloudColor = 0
    private var skyUTime = 0; private var skyUCloudCoverage = 0; private var skyUSunIntensity = 0
    private var skyAPos = 0

    // Line shader uniforms & attribs
    private var lineUMVP = 0; private var lineUColor = 0; private var lineAPos = 0

    private lateinit var textures: ProceduralTextures

    private val proj = FloatArray(16)
    private val view = FloatArray(16)
    private val vp = FloatArray(16)
    private val model = FloatArray(16)
    private val mvp = FloatArray(16)
    private val childModel = FloatArray(16)

    // Dynamic chunk streaming cache around player (terrain + swaying grass tufts)
    private var builtSeed = Long.MIN_VALUE
    private val chunkCache = HashMap<WorldGenerator.ChunkCoord, GlMesh>()
    private val grassCache = HashMap<WorldGenerator.ChunkCoord, GlMesh>()
    private var lastChunkCountReported = -1

    private lateinit var skyDomeMesh: GlMesh
    private lateinit var waterMesh: GlMesh
    private lateinit var treeMesh: GlMesh
    private lateinit var rockMesh: GlMesh
    private lateinit var scrapMesh: GlMesh
    private lateinit var bushMesh: GlMesh
    private lateinit var crateMesh: GlMesh
    private lateinit var techCacheMesh: GlMesh
    private lateinit var waterBarrelMesh: GlMesh
    private lateinit var fuelDrumMesh: GlMesh
    private lateinit var herbMesh: GlMesh
    private lateinit var ruinBox: GlMesh
    private lateinit var radRuinBox: GlMesh
    private lateinit var milRuinBox: GlMesh
    private lateinit var tentMesh: GlMesh
    private lateinit var wallMesh: GlMesh
    private lateinit var campfireMesh: GlMesh
    private lateinit var flameMesh: GlMesh
    private lateinit var collectorMesh: GlMesh
    private lateinit var farmMesh: GlMesh
    private lateinit var cropMesh: GlMesh
    private lateinit var coopMesh: GlMesh
    private lateinit var chickenMesh: GlMesh
    private lateinit var dockMesh: GlMesh
    private lateinit var generatorMesh: GlMesh
    private lateinit var solarMesh: GlMesh
    private lateinit var batteryMesh: GlMesh
    private lateinit var floodlightMesh: GlMesh
    private lateinit var chestMesh: GlMesh
    private lateinit var workbenchMesh: GlMesh
    private lateinit var bunkerGenMesh: GlMesh
    private lateinit var bunkerVaultMesh: GlMesh
    private lateinit var bedMesh: GlMesh
    private lateinit var spikeTrapMesh: GlMesh
    private lateinit var hospitalCacheMesh: GlMesh
    private lateinit var shadowDiscMesh: GlMesh
    private lateinit var targetRingMesh: GlMesh
    private lateinit var pickupMesh: GlMesh
    private lateinit var motoMesh: GlMesh
    private lateinit var deerMesh: GlMesh
    private lateinit var wolfMesh: GlMesh

    // Organic sculpted character & creature primitives
    private lateinit var survivorTorso: GlMesh
    private lateinit var traderTorso: GlMesh
    private lateinit var mechanicTorso: GlMesh
    private lateinit var limbDark: GlMesh
    private lateinit var survivorArm: GlMesh
    private lateinit var traderArm: GlMesh
    private lateinit var mechanicArm: GlMesh
    private lateinit var skinHead: GlMesh
    private lateinit var maskHead: GlMesh
    private lateinit var packMesh: GlMesh
    private lateinit var scarfMesh: GlMesh
    private lateinit var infectedTorso: GlMesh
    private lateinit var infectedLimb: GlMesh
    private lateinit var runnerTorso: GlMesh
    private lateinit var runnerLimb: GlMesh
    private lateinit var bruteTorso: GlMesh
    private lateinit var bruteLimb: GlMesh
    private lateinit var acidTorso: GlMesh
    private lateinit var acidLimb: GlMesh
    private lateinit var alphaTorso: GlMesh
    private lateinit var alphaLimb: GlMesh
    private lateinit var eyeOrb: GlMesh
    private lateinit var toolMesh: GlMesh
    private lateinit var particleBox: GlMesh
    private lateinit var rainBuffer: FloatBuffer
    private val rainDropCount = 180

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        textures = ProceduralTextures.createAll()

        program = AfterfallShaders.compileProgram(AfterfallShaders.VERTEX_SHADER, AfterfallShaders.FRAGMENT_SHADER)
        uMVP = GLES20.glGetUniformLocation(program, "uMVPMatrix")
        uModel = GLES20.glGetUniformLocation(program, "uModelMatrix")
        uTime = GLES20.glGetUniformLocation(program, "uTime")
        uWindStrength = GLES20.glGetUniformLocation(program, "uWindStrength")
        uSwayFactor = GLES20.glGetUniformLocation(program, "uSwayFactor")
        uWorldUVScale = GLES20.glGetUniformLocation(program, "uWorldUVScale")
        uTexture = GLES20.glGetUniformLocation(program, "uTexture")
        uTexBlend = GLES20.glGetUniformLocation(program, "uTexBlend")
        uSpecStrength = GLES20.glGetUniformLocation(program, "uSpecStrength")
        uShininess = GLES20.glGetUniformLocation(program, "uShininess")
        uSunDir = GLES20.glGetUniformLocation(program, "uSunDir")
        uSunColor = GLES20.glGetUniformLocation(program, "uSunColor")
        uAmbSky = GLES20.glGetUniformLocation(program, "uAmbientSky")
        uAmbGround = GLES20.glGetUniformLocation(program, "uAmbientGround")
        uFogColor = GLES20.glGetUniformLocation(program, "uFogColor")
        uFogDensity = GLES20.glGetUniformLocation(program, "uFogDensity")
        uCamPos = GLES20.glGetUniformLocation(program, "uCameraPos")
        uPointPos = GLES20.glGetUniformLocation(program, "uPointLightPos")
        uPointCol = GLES20.glGetUniformLocation(program, "uPointLightColor")
        uPointInt = GLES20.glGetUniformLocation(program, "uPointLightIntensity")
        uTintCol = GLES20.glGetUniformLocation(program, "uTintColor")
        uTintMix = GLES20.glGetUniformLocation(program, "uTintMix")
        uAlpha = GLES20.glGetUniformLocation(program, "uAlpha")
        aPos = GLES20.glGetAttribLocation(program, "aPosition")
        aNormal = GLES20.glGetAttribLocation(program, "aNormal")
        aColor = GLES20.glGetAttribLocation(program, "aColor")
        aUV = GLES20.glGetAttribLocation(program, "aUV")

        skyProgram = AfterfallShaders.compileProgram(AfterfallShaders.SKY_VERTEX_SHADER, AfterfallShaders.SKY_FRAGMENT_SHADER)
        skyUMVP = GLES20.glGetUniformLocation(skyProgram, "uMVPMatrix")
        skyUZenith = GLES20.glGetUniformLocation(skyProgram, "uZenithColor")
        skyUHorizon = GLES20.glGetUniformLocation(skyProgram, "uHorizonColor")
        skyUSunDir = GLES20.glGetUniformLocation(skyProgram, "uSunDir")
        skyUSunColor = GLES20.glGetUniformLocation(skyProgram, "uSunColor")
        skyUCloudColor = GLES20.glGetUniformLocation(skyProgram, "uCloudColor")
        skyUTime = GLES20.glGetUniformLocation(skyProgram, "uTime")
        skyUCloudCoverage = GLES20.glGetUniformLocation(skyProgram, "uCloudCoverage")
        skyUSunIntensity = GLES20.glGetUniformLocation(skyProgram, "uSunIntensity")
        skyAPos = GLES20.glGetAttribLocation(skyProgram, "aPosition")

        lineProgram = AfterfallShaders.compileProgram(AfterfallShaders.LINE_VERTEX_SHADER, AfterfallShaders.LINE_FRAGMENT_SHADER)
        lineUMVP = GLES20.glGetUniformLocation(lineProgram, "uMVPMatrix")
        lineUColor = GLES20.glGetUniformLocation(lineProgram, "uColor")
        lineAPos = GLES20.glGetAttribLocation(lineProgram, "aPosition")

        skyDomeMesh = MeshBuilder.buildSkyDome()
        waterMesh = MeshBuilder.buildWaterPlane()
        treeMesh = MeshBuilder.buildTree()
        rockMesh = MeshBuilder.buildRock()
        scrapMesh = MeshBuilder.buildScrap()
        bushMesh = MeshBuilder.buildBerryBush()
        crateMesh = MeshBuilder.buildCrate()
        techCacheMesh = MeshBuilder.buildTechCache()
        waterBarrelMesh = MeshBuilder.buildWaterBarrel()
        fuelDrumMesh = MeshBuilder.buildFuelDrum()
        herbMesh = MeshBuilder.buildHerb()
        ruinBox = MeshBuilder.buildUnitBox(0.46f, 0.43f, 0.39f)
        radRuinBox = MeshBuilder.buildUnitBox(0.44f, 0.46f, 0.30f)
        milRuinBox = MeshBuilder.buildUnitBox(0.36f, 0.39f, 0.32f)
        tentMesh = MeshBuilder.buildTent()
        wallMesh = MeshBuilder.buildWall()
        campfireMesh = MeshBuilder.buildCampfireBase()
        flameMesh = MeshBuilder.buildFlame()
        collectorMesh = MeshBuilder.buildWaterCollector()
        farmMesh = MeshBuilder.buildFarmPlot()
        cropMesh = MeshBuilder.buildCropSprout()
        coopMesh = MeshBuilder.buildCoop()
        chickenMesh = MeshBuilder.buildChicken()
        dockMesh = MeshBuilder.buildFishingDock()
        generatorMesh = MeshBuilder.buildGenerator()
        solarMesh = MeshBuilder.buildSolarPanel()
        batteryMesh = MeshBuilder.buildBattery()
        floodlightMesh = MeshBuilder.buildFloodlight()
        chestMesh = MeshBuilder.buildStorageChest()
        workbenchMesh = MeshBuilder.buildWorkbench()
        bunkerGenMesh = MeshBuilder.buildBunkerTerminal()
        bunkerVaultMesh = MeshBuilder.buildBunkerVault()
        bedMesh = MeshBuilder.buildBed()
        spikeTrapMesh = MeshBuilder.buildSpikeTrap()
        hospitalCacheMesh = MeshBuilder.buildHospitalCache()
        shadowDiscMesh = MeshBuilder.buildShadowDisc()
        targetRingMesh = MeshBuilder.buildTargetRing()
        pickupMesh = MeshBuilder.buildPickupTruck()
        motoMesh = MeshBuilder.buildMotorcycle()
        deerMesh = MeshBuilder.buildQuadruped(0.60f, 0.43f, 0.27f, 1.38f, 0.54f, 0.74f, isDeer = true)
        wolfMesh = MeshBuilder.buildQuadruped(0.36f, 0.34f, 0.31f, 1.18f, 0.44f, 0.52f, isDeer = false)

        survivorTorso = MeshBuilder.buildOrganicTorso(0.34f, 0.36f, 0.26f)
        traderTorso = MeshBuilder.buildOrganicTorso(0.24f, 0.46f, 0.52f)
        mechanicTorso = MeshBuilder.buildOrganicTorso(0.66f, 0.44f, 0.20f)
        limbDark = MeshBuilder.buildOrganicLimb(0.22f, 0.23f, 0.21f)
        survivorArm = MeshBuilder.buildOrganicLimb(0.34f, 0.36f, 0.26f)
        traderArm = MeshBuilder.buildOrganicLimb(0.24f, 0.46f, 0.52f)
        mechanicArm = MeshBuilder.buildOrganicLimb(0.66f, 0.44f, 0.20f)
        skinHead = MeshBuilder.buildOrganicHead(0.78f, 0.62f, 0.48f)
        maskHead = MeshBuilder.buildOrganicHead(0.25f, 0.27f, 0.26f)
        packMesh = MeshBuilder.buildBackpack()
        scarfMesh = MeshBuilder.buildUnitBox(0.86f, 0.46f, 0.16f)

        infectedTorso = MeshBuilder.buildOrganicTorso(0.40f, 0.43f, 0.34f)
        infectedLimb = MeshBuilder.buildOrganicLimb(0.36f, 0.39f, 0.31f)
        runnerTorso = MeshBuilder.buildOrganicTorso(0.54f, 0.30f, 0.25f)
        runnerLimb = MeshBuilder.buildOrganicLimb(0.48f, 0.26f, 0.22f)
        bruteTorso = MeshBuilder.buildOrganicTorso(0.32f, 0.29f, 0.27f)
        bruteLimb = MeshBuilder.buildOrganicLimb(0.28f, 0.26f, 0.24f)
        acidTorso = MeshBuilder.buildOrganicTorso(0.32f, 0.58f, 0.24f)
        acidLimb = MeshBuilder.buildOrganicLimb(0.26f, 0.46f, 0.20f)
        alphaTorso = MeshBuilder.buildOrganicTorso(0.20f, 0.14f, 0.17f)
        alphaLimb = MeshBuilder.buildOrganicLimb(0.18f, 0.13f, 0.16f)
        eyeOrb = MeshBuilder.buildOrganicHead(1.0f, 0.45f, 0.16f)
        toolMesh = MeshBuilder.buildUnitBox(0.76f, 0.68f, 0.56f)
        particleBox = MeshBuilder.buildUnitBox(1f, 1f, 1f)

        rainBuffer = ByteBuffer.allocateDirect(rainDropCount * 6 * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        val aspect = width.toFloat() / height.coerceAtLeast(1).toFloat()
        Matrix.perspectiveM(proj, 0, 56f, aspect, 0.25f, 220f)
    }

    private fun bindMaterial(texId: Int, texBlend: Float, specStrength: Float, shininess: Float, sway: Float = 0f, worldUVScale: Float = 0f) {
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        GLES20.glUniform1i(uTexture, 0)
        GLES20.glUniform1f(uTexBlend, texBlend)
        GLES20.glUniform1f(uSpecStrength, specStrength)
        GLES20.glUniform1f(uShininess, shininess)
        GLES20.glUniform1f(uSwayFactor, sway)
        GLES20.glUniform1f(uWorldUVScale, worldUVScale)
    }

    override fun onDrawFrame(gl: GL10?) {
        val nowNs = System.nanoTime()
        val dt = ((nowNs - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNs = nowNs
        elapsedSec += dt
        fpsAccumSec += dt
        fpsFrameCount += 1
        if (fpsAccumSec >= 1.0f) {
            onFpsUpdated((fpsFrameCount / fpsAccumSec).toInt().coerceIn(1, 120))
            fpsAccumSec = 0f
            fpsFrameCount = 0
        }

        onFrameTick(dt)
        val state = stateProvider()
        val quality = state.hudPrefs.graphicsQuality

        if (builtSeed != state.seed) {
            chunkCache.clear()
            grassCache.clear()
            builtSeed = state.seed
        }

        val p = state.player
        val centerChunk = WorldGenerator.chunkCoordAt(p.x, p.z)
        streamChunks(state.seed, centerChunk.cx, centerChunk.cz, activeRadius = quality.chunkRadius, buildGrass = quality != GraphicsQuality.ECO_30FPS)

        val hours = state.timeOfDayHours
        val sunInt = WeatherSystem.sunIntensity(hours)
        val weather = state.weather
        val duskFactor = (1f - kotlin.math.abs(hours - 17.8f) / 2.4f).coerceIn(0f, 1f) +
            (1f - kotlin.math.abs(hours - 6.4f) / 2.2f).coerceIn(0f, 1f) * 0.78f
        val dusk = duskFactor.coerceIn(0f, 1f)

        // Warm Fallout-style atmospheric horizon & zenith palette
        var horR = 0.14f + sunInt * 0.56f + dusk * 0.34f
        var horG = 0.16f + sunInt * 0.48f + dusk * 0.12f
        var horB = 0.21f + sunInt * 0.38f - dusk * 0.08f
        var zenR = 0.05f + sunInt * 0.20f + dusk * 0.12f
        var zenG = 0.08f + sunInt * 0.32f + dusk * 0.04f
        var zenB = 0.15f + sunInt * 0.48f - dusk * 0.06f
        var cloudCoverage = 0.44f
        when (weather) {
            WeatherType.RAD_STORM -> {
                horR = horR * 0.55f + 0.32f; horG = horG * 0.65f + 0.38f; horB *= 0.28f
                zenR = 0.16f; zenG = 0.24f; zenB = 0.10f; cloudCoverage = 0.78f
            }
            WeatherType.THUNDERSTORM -> {
                horR *= 0.44f; horG *= 0.48f; horB *= 0.60f
                zenR *= 0.36f; zenG *= 0.40f; zenB *= 0.56f; cloudCoverage = 0.85f
            }
            WeatherType.STORM -> {
                horR *= 0.52f; horG *= 0.56f; horB *= 0.62f
                zenR *= 0.42f; zenG *= 0.45f; zenB *= 0.52f; cloudCoverage = 0.78f
            }
            WeatherType.RAIN -> {
                horR *= 0.70f; horG *= 0.74f; horB *= 0.80f
                zenR *= 0.58f; zenG *= 0.62f; zenB *= 0.72f; cloudCoverage = 0.70f
            }
            WeatherType.EXTREME_COLD -> {
                horR = horR * 0.78f + 0.16f; horG = horG * 0.84f + 0.18f; horB = horB * 0.90f + 0.24f
                cloudCoverage = 0.62f
            }
            else -> Unit
        }
        val flash = state.lightningFlash.coerceIn(0f, 1f)
        if (flash > 0.01f) {
            horR = (horR + flash * 0.65f).coerceAtMost(1f)
            horG = (horG + flash * 0.70f).coerceAtMost(1f)
            horB = (horB + flash * 0.82f).coerceAtMost(1f)
            zenR = (zenR + flash * 0.55f).coerceAtMost(1f)
            zenG = (zenG + flash * 0.60f).coerceAtMost(1f)
            zenB = (zenB + flash * 0.75f).coerceAtMost(1f)
        }
        val fogR = horR.coerceIn(0f, 1f)
        val fogG = horG.coerceIn(0f, 1f)
        val fogB = horB.coerceIn(0f, 1f)

        GLES20.glClearColor(fogR, fogG, fogB, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val driving = p.drivingVehicleId != null
        val yawRad = Math.toRadians(state.cameraYawDeg.toDouble()).toFloat()
        val camDist = if (driving) 10.6f else 7.2f
        val camHeight = if (driving) 4.3f else if (p.isCrouching) 2.45f else 3.15f
        val camX = p.x - sin(yawRad) * camDist
        val camZ = p.z - cos(yawRad) * camDist
        val camY = p.y + camHeight
        Matrix.setLookAtM(view, 0, camX, camY, camZ, p.x, p.y + 1.25f, p.z, 0f, 1f, 0f)
        Matrix.multiplyMM(vp, 0, proj, 0, view, 0)

        val sunAngle = ((hours - 6f) / 12f) * Math.PI.toFloat()
        val sunDirX = cos(sunAngle) * 0.68f
        val sunDirY = sin(sunAngle).coerceAtLeast(0.18f)
        val sunDirZ = 0.48f
        val sunR = (0.55f + sunInt * 0.62f + dusk * 0.36f + flash * 0.85f).coerceAtMost(1.8f)
        val sunG = (0.48f + sunInt * 0.54f + dusk * 0.08f + flash * 0.85f).coerceAtMost(1.8f)
        val sunB = (0.38f + sunInt * 0.42f - dusk * 0.14f + flash * 0.95f).coerceAtMost(1.8f)

        // 0. Draw Atmospheric Sky Dome centered on camera
        GLES20.glDepthMask(false)
        GLES20.glUseProgram(skyProgram)
        Matrix.setIdentityM(model, 0)
        Matrix.translateM(model, 0, camX, camY - 12f, camZ)
        Matrix.multiplyMM(mvp, 0, vp, 0, model, 0)
        GLES20.glUniformMatrix4fv(skyUMVP, 1, false, mvp, 0)
        GLES20.glUniform3f(skyUZenith, zenR, zenG, zenB)
        GLES20.glUniform3f(skyUHorizon, fogR, fogG, fogB)
        GLES20.glUniform3f(skyUSunDir, sunDirX, sunDirY, sunDirZ)
        GLES20.glUniform3f(skyUSunColor, sunR.coerceAtMost(1.2f), sunG.coerceAtMost(1.1f), sunB.coerceAtMost(1.0f))
        GLES20.glUniform3f(skyUCloudColor, (fogR * 0.88f + 0.14f).coerceAtMost(1f), (fogG * 0.88f + 0.12f).coerceAtMost(1f), (fogB * 0.88f + 0.10f).coerceAtMost(1f))
        GLES20.glUniform1f(skyUTime, elapsedSec)
        GLES20.glUniform1f(skyUCloudCoverage, cloudCoverage)
        GLES20.glUniform1f(skyUSunIntensity, sunInt.coerceIn(0.08f, 1.0f))
        skyDomeMesh.buffer.position(0)
        GLES20.glEnableVertexAttribArray(skyAPos)
        GLES20.glVertexAttribPointer(skyAPos, 3, GLES20.GL_FLOAT, false, 11 * 4, skyDomeMesh.buffer)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, skyDomeMesh.vertexCount)
        GLES20.glDepthMask(true)

        // Setup main lit shader
        val windStrength = when (weather) {
            WeatherType.THUNDERSTORM -> 0.65f
            WeatherType.STORM, WeatherType.RAD_STORM -> 0.52f
            WeatherType.RAIN -> 0.30f
            else -> 0.16f
        }
        val nearestLight = state.buildings
            .filter { it.type == BuildingType.CAMPFIRE || (it.type == BuildingType.FLOODLIGHT && state.powerGrid.gridPowered) }
            .minByOrNull { hypot(it.x - p.x, it.z - p.z) }
        val fireFlicker = 1.95f + sin(elapsedSec * 11f) * 0.32f

        GLES20.glUseProgram(program)
        GLES20.glUniform1f(uTime, elapsedSec)
        GLES20.glUniform1f(uWindStrength, windStrength)
        GLES20.glUniform3f(uSunDir, sunDirX, sunDirY, sunDirZ)
        GLES20.glUniform3f(uSunColor, sunR, sunG, sunB)
        GLES20.glUniform3f(uAmbSky, 0.24f + sunInt * 0.28f + flash * 0.5f, 0.25f + sunInt * 0.28f + flash * 0.52f, 0.28f + sunInt * 0.28f + flash * 0.6f)
        GLES20.glUniform3f(uAmbGround, 0.16f + sunInt * 0.12f + flash * 0.2f, 0.14f + sunInt * 0.11f + flash * 0.2f, 0.11f + sunInt * 0.08f + flash * 0.24f)
        GLES20.glUniform3f(uFogColor, fogR, fogG, fogB)
        GLES20.glUniform1f(uFogDensity, weather.fogDensity * 0.88f)
        GLES20.glUniform3f(uCamPos, camX, camY, camZ)
        if (driving) {
            val hx = p.x + sin(p.rotationY) * 6.5f
            val hz = p.z + cos(p.rotationY) * 6.5f
            GLES20.glUniform3f(uPointPos, hx, p.y + 1.5f, hz)
            GLES20.glUniform3f(uPointCol, 1.0f, 0.94f, 0.72f)
            GLES20.glUniform1f(uPointInt, if (sunInt < 0.45f) 4.4f else 1.4f)
        } else if (nearestLight != null) {
            if (nearestLight.type == BuildingType.FLOODLIGHT) {
                GLES20.glUniform3f(uPointPos, nearestLight.x, nearestLight.y + 3.0f, nearestLight.z)
                GLES20.glUniform3f(uPointCol, 0.96f, 0.94f, 0.78f)
                GLES20.glUniform1f(uPointInt, 3.6f)
            } else {
                GLES20.glUniform3f(uPointPos, nearestLight.x, nearestLight.y + 0.85f, nearestLight.z)
                GLES20.glUniform3f(uPointCol, 1.0f, 0.56f, 0.18f)
                GLES20.glUniform1f(uPointInt, fireFlicker)
            }
        } else {
            GLES20.glUniform1f(uPointInt, 0f)
        }
        GLES20.glUniform1f(uTintMix, 0f)
        GLES20.glUniform1f(uAlpha, 1f)

        // 1. Streamed Terrain Chunks (procedural soil/grass texture)
        Matrix.setIdentityM(model, 0)
        bindMaterial(textures.ground, texBlend = 0.88f, specStrength = 0.06f, shininess = 8f, sway = 0f, worldUVScale = 0.13f)
        chunkCache.values.forEach { drawMesh(it) }

        // 1b. Swaying wasteland grass tufts
        if (grassCache.isNotEmpty()) {
            bindMaterial(textures.foliage, texBlend = 0.65f, specStrength = 0.04f, shininess = 6f, sway = 1.0f)
            grassCache.values.forEach { drawMesh(it) }
        }

        // 1c. Lake Water with glossy specular sheen
        bindMaterial(textures.asphalt, texBlend = 0.30f, specStrength = 0.72f, shininess = 42f, sway = 0f, worldUVScale = 0.08f)
        GLES20.glUniform1f(uAlpha, 0.80f)
        drawMesh(waterMesh)
        GLES20.glUniform1f(uAlpha, 1f)

        // Dock landmark
        if (hypot(WorldGenerator.FISHING_DOCK_X - p.x, WorldGenerator.FISHING_DOCK_Z - p.z) < 120f) {
            bindMaterial(textures.wood, texBlend = 0.82f, specStrength = 0.12f, shininess = 10f)
            Matrix.setIdentityM(model, 0)
            Matrix.translateM(model, 0, WorldGenerator.FISHING_DOCK_X, WorldGenerator.WATER_LEVEL + 0.12f, WorldGenerator.FISHING_DOCK_Z)
            Matrix.rotateM(model, 0, 48f, 0f, 1f, 0f)
            drawMesh(dockMesh)
        }

        // Military Bunker & Hospital landmarks (rusted metal / sterile concrete)
        bindMaterial(textures.metal, texBlend = 0.82f, specStrength = 0.42f, shininess = 24f)
        if (hypot(WorldGenerator.BUNKER_GEN_X - p.x, WorldGenerator.BUNKER_GEN_Z - p.z) < 130f) {
            val gy = WorldGenerator.heightAt(WorldGenerator.BUNKER_GEN_X, WorldGenerator.BUNKER_GEN_Z, state.seed)
            Matrix.setIdentityM(model, 0)
            Matrix.translateM(model, 0, WorldGenerator.BUNKER_GEN_X, gy, WorldGenerator.BUNKER_GEN_Z)
            if (state.bunkerState.generatorPowered) {
                GLES20.glUniform3f(uTintCol, 0.25f, 0.92f, 0.42f); GLES20.glUniform1f(uTintMix, 0.30f)
            }
            drawMesh(bunkerGenMesh)
            GLES20.glUniform1f(uTintMix, 0f)

            val vy = WorldGenerator.heightAt(WorldGenerator.BUNKER_VAULT_X, WorldGenerator.BUNKER_VAULT_Z, state.seed)
            Matrix.setIdentityM(model, 0)
            Matrix.translateM(model, 0, WorldGenerator.BUNKER_VAULT_X, vy, WorldGenerator.BUNKER_VAULT_Z)
            if (state.bunkerState.vaultOpened) {
                GLES20.glUniform3f(uTintCol, 0.25f, 0.85f, 0.42f); GLES20.glUniform1f(uTintMix, 0.24f)
            } else if (state.bunkerState.generatorPowered) {
                GLES20.glUniform3f(uTintCol, 0.98f, 0.72f, 0.18f); GLES20.glUniform1f(uTintMix, 0.20f)
            }
            drawMesh(bunkerVaultMesh)
            GLES20.glUniform1f(uTintMix, 0f)
        }
        if (hypot(WorldGenerator.HOSPITAL_CACHE_X - p.x, WorldGenerator.HOSPITAL_CACHE_Z - p.z) < 130f) {
            bindMaterial(textures.concrete, texBlend = 0.65f, specStrength = 0.28f, shininess = 20f)
            val hy = WorldGenerator.heightAt(WorldGenerator.HOSPITAL_CACHE_X, WorldGenerator.HOSPITAL_CACHE_Z, state.seed)
            Matrix.setIdentityM(model, 0)
            Matrix.translateM(model, 0, WorldGenerator.HOSPITAL_CACHE_X, hy, WorldGenerator.HOSPITAL_CACHE_Z)
            Matrix.rotateM(model, 0, 28f, 0f, 1f, 0f)
            if (state.hospitalState.cacheLooted) {
                GLES20.glUniform3f(uTintCol, 0.22f, 0.72f, 0.42f); GLES20.glUniform1f(uTintMix, 0.26f)
            } else if (state.hospitalState.bossDefeated) {
                val pulse = 0.18f + 0.14f * sin(elapsedSec * 5f)
                GLES20.glUniform3f(uTintCol, 0.22f, 0.88f, 0.92f); GLES20.glUniform1f(uTintMix, pulse.coerceIn(0.05f, 0.4f))
            }
            drawMesh(hospitalCacheMesh)
            GLES20.glUniform1f(uTintMix, 0f)
        }

        // 2. Ruins & Landmarks (weathered concrete slab texture)
        bindMaterial(textures.concrete, texBlend = 0.92f, specStrength = 0.12f, shininess = 10f, worldUVScale = 0.18f)
        state.ruins.forEach { r ->
            if (hypot(r.x - p.x, r.z - p.z) > 125f) return@forEach
            Matrix.setIdentityM(model, 0)
            Matrix.translateM(model, 0, r.x, r.y - 0.5f, r.z)
            Matrix.rotateM(model, 0, Math.toDegrees(r.rotationY.toDouble()).toFloat(), 0f, 1f, 0f)
            Matrix.scaleM(model, 0, r.width, r.height, r.depth)
            drawMesh(when {
                r.isRadioactive -> radRuinBox
                r.isMilitary -> milRuinBox
                else -> ruinBox
            })
        }

        // 3. Resources (material-specific texture + gentle sway on trees/bushes/herbs)
        state.resourceNodes.forEach { n ->
            if (n.depletedAtGameTime != null) return@forEach
            if (hypot(n.x - p.x, n.z - p.z) > quality.resourceCullDist) return@forEach
            Matrix.setIdentityM(model, 0)
            Matrix.translateM(model, 0, n.x, n.y - 0.08f, n.z)
            Matrix.rotateM(model, 0, Math.toDegrees(n.rotationY.toDouble()).toFloat(), 0f, 1f, 0f)
            Matrix.scaleM(model, 0, n.scale, n.scale, n.scale)
            when (n.type) {
                ResourceType.TREE -> {
                    bindMaterial(textures.foliage, texBlend = 0.72f, specStrength = 0.08f, shininess = 8f, sway = 0.24f)
                    drawMesh(treeMesh)
                }
                ResourceType.ROCK -> {
                    bindMaterial(textures.concrete, texBlend = 0.85f, specStrength = 0.14f, shininess = 12f)
                    drawMesh(rockMesh)
                }
                ResourceType.SCRAP -> {
                    bindMaterial(textures.metal, texBlend = 0.90f, specStrength = 0.46f, shininess = 26f)
                    drawMesh(scrapMesh)
                }
                ResourceType.BERRY_BUSH -> {
                    bindMaterial(textures.foliage, texBlend = 0.72f, specStrength = 0.08f, shininess = 8f, sway = 0.35f)
                    drawMesh(bushMesh)
                }
                ResourceType.SUPPLY_CRATE -> {
                    bindMaterial(textures.wood, texBlend = 0.85f, specStrength = 0.14f, shininess = 12f)
                    drawMesh(crateMesh)
                }
                ResourceType.TECH_CACHE -> {
                    bindMaterial(textures.metal, texBlend = 0.78f, specStrength = 0.56f, shininess = 34f)
                    drawMesh(techCacheMesh)
                }
                ResourceType.WATER_BARREL, ResourceType.FUEL_DRUM -> {
                    bindMaterial(textures.metal, texBlend = 0.82f, specStrength = 0.48f, shininess = 28f)
                    drawMesh(if (n.type == ResourceType.WATER_BARREL) waterBarrelMesh else fuelDrumMesh)
                }
                ResourceType.HERB_PATCH -> {
                    bindMaterial(textures.foliage, texBlend = 0.65f, specStrength = 0.06f, shininess = 8f, sway = 0.48f)
                    drawMesh(herbMesh)
                }
            }
        }

        // 4. Built Structures
        state.buildings.forEach { b ->
            drawBuilding(b.type, b.x, b.y, b.z, b.rotationY, b.cropProgress, ghost = false, valid = true, level = b.level)
        }
        state.buildModeType?.let { bt ->
            drawBuilding(bt, state.buildPreviewX, state.buildPreviewY, state.buildPreviewZ, state.buildPreviewRotY, 0.5f, ghost = true, valid = state.buildPreviewValid, level = 1)
        }

        // 5. Drivable Vehicles (rusted steel + specular sheen)
        state.vehicles.forEach { v ->
            if (hypot(v.x - p.x, v.z - p.z) > 110f) return@forEach
            drawShadow(v.x, v.y, v.z, if (v.type == VehicleType.PICKUP) 2.25f else 1.25f)
            bindMaterial(textures.metal, texBlend = 0.78f, specStrength = 0.56f, shininess = 32f)
            Matrix.setIdentityM(model, 0)
            Matrix.translateM(model, 0, v.x, v.y, v.z)
            Matrix.rotateM(model, 0, Math.toDegrees(v.rotationY.toDouble()).toFloat(), 0f, 1f, 0f)
            drawMesh(if (v.type == VehicleType.PICKUP) pickupMesh else motoMesh)
        }

        // 6. Friendly NPCs (organic rounded silhouettes + woven fabric texture)
        bindMaterial(textures.fabric, texBlend = 0.78f, specStrength = 0.14f, shininess = 12f)
        state.npcs.forEach { npc ->
            if (hypot(npc.x - p.x, npc.z - p.z) > 95f) return@forEach
            drawShadow(npc.x, npc.y, npc.z, 0.68f)
            val breath = sin(elapsedSec * 2.2f + npc.x) * 0.025f
            drawHumanoid(
                npc.x, npc.y + breath, npc.z, npc.rotationY,
                if (npc.role == NpcRole.TRADER) traderTorso else mechanicTorso,
                if (npc.role == NpcRole.TRADER) traderArm else mechanicArm,
                0f, 0f, 0f, false, false, null,
            )
        }

        // 7. Creatures & Wild Animals
        state.creatures.forEach { c ->
            if (c.state == CreatureState.DEAD) return@forEach
            if (hypot(c.x - p.x, c.z - p.z) > 76f) return@forEach
            val shadowR = when {
                c.id == "bunker_boss" || c.id == "hospital_boss" -> 1.38f
                c.type == CreatureType.BRUTE -> 1.05f
                c.type == CreatureType.NIGHT_ALPHA -> 0.88f
                else -> 0.72f
            }
            drawShadow(c.x, c.y, c.z, shadowR)
            bindMaterial(textures.fabric, texBlend = 0.65f, specStrength = 0.16f, shininess = 14f)
            when (c.type) {
                CreatureType.DEER -> drawQuadrupedEntity(deerMesh, c.x, c.y, c.z, c.rotationY, c.hitFlash)
                CreatureType.WOLF -> drawQuadrupedEntity(wolfMesh, c.x, c.y, c.z, c.rotationY, c.hitFlash)
                else -> drawCreature(c.type, c.x, c.y, c.z, c.rotationY, c.state, c.hitFlash, c.id == "hospital_boss")
            }
        }

        // 8. Third-person Survivor
        if (!driving) {
            drawShadow(p.x, WorldGenerator.heightAt(p.x, p.z, state.seed), p.z, 0.72f)
            bindMaterial(textures.fabric, texBlend = 0.80f, specStrength = 0.16f, shininess = 14f)
            val isDodging = p.dodgeTimer > 0f
            val breath = if (!p.isMoving && !isDodging) sin(elapsedSec * 2.4f) * 0.025f else 0f
            val crouchDrop = if (isDodging) -0.45f else if (p.isCrouching) -0.28f else 0f
            val walkSwing = if (isDodging) 48f else if (p.isMoving) sin(p.walkCycle) * 28f else 0f
            val attackSwing = if (p.attackAnimTimer > 0f) sin(p.attackAnimTimer * 18f) * 72f else 0f
            val dodgeTilt = if (isDodging) 58f else if (p.isCrouching) 14f else 0f
            drawHumanoid(p.x, p.y + crouchDrop + breath, p.z, p.rotationY, survivorTorso, survivorArm, walkSwing, attackSwing, dodgeTilt, p.hasRadMask, p.hasReinforcedPack, p.equippedItemId)
        }

        // 9. Ground target ring
        bindMaterial(textures.white, texBlend = 0f, specStrength = 0f, shininess = 4f)
        state.prompt?.let { pr ->
            if (state.buildModeType == null && !pr.isFishing && pr.targetId != p.drivingVehicleId) {
                val pulse = 1.0f + sin(elapsedSec * 6.0f) * 0.08f
                val ry = WorldGenerator.heightAt(pr.targetX, pr.targetZ, state.seed)
                Matrix.setIdentityM(model, 0)
                Matrix.translateM(model, 0, pr.targetX, ry, pr.targetZ)
                Matrix.scaleM(model, 0, pulse, 1f, pulse)
                when {
                    pr.isEnemy -> GLES20.glUniform3f(uTintCol, 0.94f, 0.24f, 0.24f)
                    pr.isBunker -> GLES20.glUniform3f(uTintCol, 0.95f, 0.68f, 0.24f)
                    pr.isHospital -> GLES20.glUniform3f(uTintCol, 0.25f, 0.88f, 0.84f)
                    else -> GLES20.glUniform3f(uTintCol, 0.96f, 0.72f, 0.20f)
                }
                GLES20.glUniform1f(uTintMix, 1f)
                GLES20.glUniform1f(uAlpha, 0.82f)
                drawMesh(targetRingMesh)
                GLES20.glUniform1f(uTintMix, 0f)
                GLES20.glUniform1f(uAlpha, 1f)
            }
        }

        // 10. Projectiles & 11. Particles
        state.projectiles.forEach { projItem ->
            val rotY = kotlin.math.atan2(projItem.vx, projItem.vz)
            Matrix.setIdentityM(model, 0)
            Matrix.translateM(model, 0, projItem.x, projItem.y, projItem.z)
            Matrix.rotateM(model, 0, Math.toDegrees(rotY.toDouble()).toFloat(), 0f, 1f, 0f)
            when {
                projItem.isAcid -> { Matrix.scaleM(model, 0, 0.28f, 0.28f, 0.36f); GLES20.glUniform3f(uTintCol, 0.45f, 0.96f, 0.22f) }
                projItem.isBullet -> { Matrix.scaleM(model, 0, 0.09f, 0.09f, 0.42f); GLES20.glUniform3f(uTintCol, 1.0f, 0.88f, 0.35f) }
                else -> { Matrix.scaleM(model, 0, 0.08f, 0.08f, 0.95f); GLES20.glUniform3f(uTintCol, 0.82f, 0.62f, 0.32f) }
            }
            GLES20.glUniform1f(uTintMix, 1f)
            drawMesh(particleBox)
            GLES20.glUniform1f(uTintMix, 0f)
        }
        state.particles.forEach { pt ->
            val life = (pt.ttl / pt.maxTtl.coerceAtLeast(0.05f)).coerceIn(0f, 1f)
            val sz = 0.14f + 0.10f * life
            Matrix.setIdentityM(model, 0)
            Matrix.translateM(model, 0, pt.x, pt.y, pt.z)
            Matrix.scaleM(model, 0, sz, sz, sz)
            when (pt.kind) {
                ParticleKind.WOOD -> GLES20.glUniform3f(uTintCol, 0.56f, 0.36f, 0.18f)
                ParticleKind.STONE -> GLES20.glUniform3f(uTintCol, 0.62f, 0.62f, 0.60f)
                ParticleKind.BLOOD -> GLES20.glUniform3f(uTintCol, 0.86f, 0.14f, 0.16f)
                ParticleKind.WATER -> GLES20.glUniform3f(uTintCol, 0.28f, 0.72f, 0.86f)
                ParticleKind.SPARK -> GLES20.glUniform3f(uTintCol, 1.0f, 0.78f, 0.22f)
            }
            GLES20.glUniform1f(uTintMix, 1f)
            GLES20.glUniform1f(uAlpha, life)
            drawMesh(particleBox)
        }
        GLES20.glUniform1f(uTintMix, 0f)
        GLES20.glUniform1f(uAlpha, 1f)

        // 12. Floating 3D HP bars above wounded creatures
        drawCreatureHealthBars(state.creatures, p.x, p.z, yawRad)

        // 13. Atmospheric weather streaks + sunlit dust motes + embers
        if (weather.rainIntensity > 0.05f) {
            drawWeatherParticles(p.x, p.y, p.z, weather, quality.rainScale)
        } else if (quality != GraphicsQuality.ECO_30FPS) {
            drawDustMotes(p.x, p.y, p.z, sunInt, weather == WeatherType.RAD_STORM)
        }
        if (nearestLight != null && nearestLight.type == BuildingType.CAMPFIRE && hypot(nearestLight.x - p.x, nearestLight.z - p.z) < 28f) {
            drawCampfireEmbers(nearestLight.x, nearestLight.y, nearestLight.z)
        }
    }

    private fun streamChunks(seed: Long, centerX: Int, centerZ: Int, activeRadius: Int, buildGrass: Boolean) {
        val needed = HashSet<WorldGenerator.ChunkCoord>()
        var builtThisFrame = 0
        for (dz in -activeRadius..activeRadius) {
            for (dx in -activeRadius..activeRadius) {
                val coord = WorldGenerator.ChunkCoord(centerX + dx, centerZ + dz)
                needed.add(coord)
                if (!chunkCache.containsKey(coord) && (chunkCache.size < 9 || builtThisFrame < 2)) {
                    chunkCache[coord] = MeshBuilder.buildTerrainChunk(seed, coord.cx, coord.cz)
                    if (buildGrass) {
                        MeshBuilder.buildGrassChunk(seed, coord.cx, coord.cz)?.let { grassCache[coord] = it }
                    }
                    builtThisFrame++
                }
            }
        }
        chunkCache.entries.removeAll { it.key !in needed }
        grassCache.entries.removeAll { it.key !in needed }
        if (chunkCache.size != lastChunkCountReported) {
            lastChunkCountReported = chunkCache.size
            onLoadedChunksChanged(chunkCache.size)
        }
    }

    private fun drawBuilding(
        type: BuildingType,
        x: Float, y: Float, z: Float, rotY: Float,
        cropProgress: Float,
        ghost: Boolean,
        valid: Boolean,
        level: Int = 1,
    ) {
        when (type) {
            BuildingType.TENT, BuildingType.BED -> bindMaterial(textures.fabric, 0.80f, 0.10f, 8f)
            BuildingType.GENERATOR, BuildingType.SOLAR_PANEL, BuildingType.BATTERY, BuildingType.FLOODLIGHT, BuildingType.WATER_COLLECTOR ->
                bindMaterial(textures.metal, 0.82f, 0.48f, 28f)
            BuildingType.WALL -> when {
                level >= 3 -> bindMaterial(textures.metal, 0.86f, 0.52f, 30f)
                level == 2 -> bindMaterial(textures.concrete, 0.88f, 0.14f, 12f)
                else -> bindMaterial(textures.wood, 0.85f, 0.10f, 8f)
            }
            else -> bindMaterial(textures.wood, 0.82f, 0.14f, 10f)
        }
        if (ghost) {
            if (valid) GLES20.glUniform3f(uTintCol, 0.25f, 0.92f, 0.36f)
            else GLES20.glUniform3f(uTintCol, 0.94f, 0.24f, 0.22f)
            GLES20.glUniform1f(uTintMix, 0.65f)
            GLES20.glUniform1f(uAlpha, 0.58f)
        }
        Matrix.setIdentityM(model, 0)
        Matrix.translateM(model, 0, x, y, z)
        Matrix.rotateM(model, 0, Math.toDegrees(rotY.toDouble()).toFloat(), 0f, 1f, 0f)
        when (type) {
            BuildingType.TENT -> drawMesh(tentMesh)
            BuildingType.WALL -> {
                when {
                    level >= 3 -> {
                        Matrix.scaleM(model, 0, 1.04f, 1.18f, 1.18f)
                        if (!ghost) { GLES20.glUniform3f(uTintCol, 0.26f, 0.31f, 0.36f); GLES20.glUniform1f(uTintMix, 0.60f) }
                    }
                    level == 2 -> {
                        Matrix.scaleM(model, 0, 1.02f, 1.08f, 1.10f)
                        if (!ghost) { GLES20.glUniform3f(uTintCol, 0.60f, 0.59f, 0.56f); GLES20.glUniform1f(uTintMix, 0.55f) }
                    }
                }
                drawMesh(wallMesh)
                if (!ghost && level >= 2) GLES20.glUniform1f(uTintMix, 0f)
            }
            BuildingType.BED -> drawMesh(bedMesh)
            BuildingType.SPIKE_TRAP -> drawMesh(spikeTrapMesh)
            BuildingType.WATER_COLLECTOR -> drawMesh(collectorMesh)
            BuildingType.GENERATOR -> drawMesh(generatorMesh)
            BuildingType.SOLAR_PANEL -> drawMesh(solarMesh)
            BuildingType.BATTERY -> drawMesh(batteryMesh)
            BuildingType.FLOODLIGHT -> drawMesh(floodlightMesh)
            BuildingType.STORAGE_CHEST -> drawMesh(chestMesh)
            BuildingType.WORKBENCH -> drawMesh(workbenchMesh)
            BuildingType.CAMPFIRE -> {
                drawMesh(campfireMesh)
                if (!ghost) {
                    bindMaterial(textures.white, 0f, 0f, 4f)
                    Matrix.scaleM(model, 0, 1f, 0.85f + sin(elapsedSec * 14f + x) * 0.22f, 1f)
                    GLES20.glUniform3f(uTintCol, 1f, 0.58f, 0.14f)
                    GLES20.glUniform1f(uTintMix, 0.55f)
                    drawMesh(flameMesh)
                    GLES20.glUniform1f(uTintMix, 0f)
                }
            }
            BuildingType.FARM_PLOT -> {
                drawMesh(farmMesh)
                bindMaterial(textures.foliage, 0.72f, 0.08f, 8f, sway = 0.25f)
                Matrix.scaleM(model, 0, 1f, (0.25f + cropProgress * 0.95f).coerceIn(0.25f, 1.2f), 1f)
                drawMesh(cropMesh)
            }
            BuildingType.COOP -> {
                drawMesh(coopMesh)
                if (!ghost) {
                    val peck1 = sin(elapsedSec * 4.2f + x) * 0.14f
                    val peck2 = cos(elapsedSec * 3.6f + z) * 0.12f
                    System.arraycopy(model, 0, childModel, 0, 16)
                    Matrix.translateM(childModel, 0, -0.45f + peck1, 0.08f, 0.42f)
                    drawMeshWithMatrix(chickenMesh, childModel)
                    System.arraycopy(model, 0, childModel, 0, 16)
                    Matrix.translateM(childModel, 0, 0.42f, 0.08f, 0.36f + peck2)
                    Matrix.rotateM(childModel, 0, 115f, 0f, 1f, 0f)
                    drawMeshWithMatrix(chickenMesh, childModel)
                }
            }
        }
        if (ghost) {
            GLES20.glUniform1f(uTintMix, 0f)
            GLES20.glUniform1f(uAlpha, 1f)
        }
    }

    private fun drawHumanoid(
        x: Float, y: Float, z: Float, rotY: Float,
        torsoMesh: GlMesh, armMesh: GlMesh,
        walkSwing: Float, attackSwing: Float, crouchTilt: Float,
        hasMask: Boolean, bigPack: Boolean, equippedTool: String?,
    ) {
        Matrix.setIdentityM(model, 0)
        Matrix.translateM(model, 0, x, y, z)
        Matrix.rotateM(model, 0, Math.toDegrees(rotY.toDouble()).toFloat(), 0f, 1f, 0f)
        drawChildBox(limbDark, -0.15f, 0.36f, 0f, 0.20f, 0.72f, 0.20f, walkSwing)
        drawChildBox(limbDark, 0.15f, 0.36f, 0f, 0.20f, 0.72f, 0.20f, -walkSwing)
        drawChildBox(torsoMesh, 0f, 1.02f, 0f, 0.56f, 0.68f, 0.34f, crouchTilt)
        val packScale = if (bigPack) 1.32f else 1.0f
        drawChildBox(packMesh, 0f, 1.05f, -0.25f, 0.42f * packScale, 0.52f * packScale, 0.28f * packScale, 0f)
        drawChildBox(scarfMesh, 0f, 1.38f, 0.02f, 0.34f, 0.10f, 0.32f, 0f)
        if (hasMask) {
            drawChildBox(maskHead, 0f, 1.60f, 0f, 0.35f, 0.36f, 0.35f, 0f)
            drawChildBox(eyeOrb, 0f, 1.62f, 0.18f, 0.22f, 0.09f, 0.08f, 0f)
        } else {
            drawChildBox(skinHead, 0f, 1.60f, 0f, 0.34f, 0.35f, 0.34f, 0f)
            drawChildBox(maskHead, 0f, 1.78f, -0.02f, 0.36f, 0.12f, 0.37f, 0f)
        }
        drawChildBox(armMesh, -0.35f, 1.02f, 0f, 0.18f, 0.60f, 0.18f, -walkSwing * 0.7f)
        drawChildBox(armMesh, 0.35f, 1.02f, 0f, 0.18f, 0.60f, 0.18f, walkSwing * 0.7f - attackSwing)
        if (equippedTool != null) {
            drawChildBox(toolMesh, 0.40f, 0.94f, 0.45f, 0.08f, 0.10f, 0.95f, -attackSwing)
        }
    }

    private fun drawQuadrupedEntity(mesh: GlMesh, x: Float, y: Float, z: Float, rotY: Float, hitFlash: Float) {
        if (hitFlash > 0.05f) {
            GLES20.glUniform3f(uTintCol, 1f, 0.92f, 0.85f)
            GLES20.glUniform1f(uTintMix, hitFlash.coerceIn(0f, 0.9f))
        }
        Matrix.setIdentityM(model, 0)
        Matrix.translateM(model, 0, x, y, z)
        Matrix.rotateM(model, 0, Math.toDegrees(rotY.toDouble()).toFloat(), 0f, 1f, 0f)
        drawMesh(mesh)
        if (hitFlash > 0.05f) GLES20.glUniform1f(uTintMix, 0f)
    }

    private fun drawCreature(type: CreatureType, x: Float, y: Float, z: Float, rotY: Float, state: CreatureState, hitFlash: Float, isHospitalBoss: Boolean = false) {
        val alert = state == CreatureState.CHASE || state == CreatureState.ATTACK
        val suspicious = state == CreatureState.SUSPICIOUS || state == CreatureState.INVESTIGATE
        val scale = when {
            isHospitalBoss -> 1.48f
            type == CreatureType.BRUTE -> 1.42f
            type == CreatureType.NIGHT_ALPHA -> 1.22f
            type == CreatureType.ACID_SPITTER -> 1.02f
            type == CreatureType.RUNNER -> 0.92f
            else -> 1.05f
        }
        val (torsoMesh, limbMesh) = when (type) {
            CreatureType.BRUTE -> bruteTorso to bruteLimb
            CreatureType.RUNNER -> runnerTorso to runnerLimb
            CreatureType.ACID_SPITTER -> acidTorso to acidLimb
            CreatureType.NIGHT_ALPHA -> alphaTorso to alphaLimb
            else -> infectedTorso to infectedLimb
        }
        when {
            hitFlash > 0.05f -> { GLES20.glUniform3f(uTintCol, 1f, 0.92f, 0.85f); GLES20.glUniform1f(uTintMix, hitFlash.coerceIn(0f, 0.9f)) }
            isHospitalBoss -> { GLES20.glUniform3f(uTintCol, 0.22f, 0.84f, 0.86f); GLES20.glUniform1f(uTintMix, 0.28f) }
        }
        val swing = sin(elapsedSec * (if (alert) 10.5f else if (suspicious) 5.5f else 3.2f) + x) * (if (alert) 30f else if (suspicious) 18f else 11f)
        Matrix.setIdentityM(model, 0)
        Matrix.translateM(model, 0, x, y, z)
        Matrix.rotateM(model, 0, Math.toDegrees(rotY.toDouble()).toFloat(), 0f, 1f, 0f)
        Matrix.scaleM(model, 0, scale, scale, scale)
        drawChildBox(limbMesh, -0.16f, 0.35f, 0f, 0.20f, 0.72f, 0.20f, swing)
        drawChildBox(limbMesh, 0.16f, 0.35f, 0f, 0.20f, 0.72f, 0.20f, -swing)
        drawChildBox(torsoMesh, 0f, 1.02f, 0.06f, 0.56f, 0.68f, 0.38f, 14f)
        drawChildBox(torsoMesh, 0f, 1.56f, 0.18f, 0.34f, 0.34f, 0.34f, 0f)
        // Eye color signals AI alertness: calm pale, suspicious amber, hostile bright crimson
        if (alert) {
            GLES20.glUniform3f(uTintCol, 1f, 0.18f, 0.14f); GLES20.glUniform1f(uTintMix, 0.9f)
        } else if (suspicious) {
            GLES20.glUniform3f(uTintCol, 1f, 0.74f, 0.16f); GLES20.glUniform1f(uTintMix, 0.85f)
        }
        drawChildBox(eyeOrb, -0.09f, 1.58f, 0.34f, 0.08f, 0.07f, 0.06f, 0f)
        drawChildBox(eyeOrb, 0.09f, 1.58f, 0.34f, 0.08f, 0.07f, 0.06f, 0f)
        if ((alert || suspicious) && hitFlash <= 0.05f && !isHospitalBoss) GLES20.glUniform1f(uTintMix, 0f)
        val armAngle = if (alert) -64f else if (suspicious) -38f else -22f
        drawChildBox(limbMesh, -0.36f, 1.12f, 0.18f, 0.18f, 0.56f, 0.18f, armAngle + swing * 0.4f)
        drawChildBox(limbMesh, 0.36f, 1.12f, 0.18f, 0.18f, 0.56f, 0.18f, armAngle - swing * 0.4f)
        if (hitFlash > 0.05f || isHospitalBoss) GLES20.glUniform1f(uTintMix, 0f)
    }

    private fun drawChildBox(mesh: GlMesh, ox: Float, oy: Float, oz: Float, sx: Float, sy: Float, sz: Float, rotXDeg: Float) {
        System.arraycopy(model, 0, childModel, 0, 16)
        Matrix.translateM(childModel, 0, ox, oy, oz)
        if (rotXDeg != 0f) Matrix.rotateM(childModel, 0, rotXDeg, 1f, 0f, 0f)
        Matrix.scaleM(childModel, 0, sx, sy, sz)
        Matrix.translateM(childModel, 0, 0f, -0.5f, 0f)
        drawMeshWithMatrix(mesh, childModel)
    }

    private fun drawMesh(mesh: GlMesh) = drawMeshWithMatrix(mesh, model)

    private fun drawMeshWithMatrix(mesh: GlMesh, modelMatrix: FloatArray) {
        Matrix.multiplyMM(mvp, 0, vp, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(uModel, 1, false, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(uMVP, 1, false, mvp, 0)
        val stride = 11 * 4
        mesh.buffer.position(0)
        GLES20.glEnableVertexAttribArray(aPos)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, stride, mesh.buffer)
        mesh.buffer.position(3)
        GLES20.glEnableVertexAttribArray(aNormal)
        GLES20.glVertexAttribPointer(aNormal, 3, GLES20.GL_FLOAT, false, stride, mesh.buffer)
        mesh.buffer.position(6)
        GLES20.glEnableVertexAttribArray(aColor)
        GLES20.glVertexAttribPointer(aColor, 3, GLES20.GL_FLOAT, false, stride, mesh.buffer)
        mesh.buffer.position(9)
        GLES20.glEnableVertexAttribArray(aUV)
        GLES20.glVertexAttribPointer(aUV, 2, GLES20.GL_FLOAT, false, stride, mesh.buffer)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount)
    }

    private fun drawDustMotes(px: Float, py: Float, pz: Float, sunInt: Float, isRad: Boolean) {
        val count = 48
        rainBuffer.clear()
        for (i in 0 until count) {
            val drift = elapsedSec * 0.65f + i * 1.7f
            val dx = ((i * 53) % 260) / 10f - 13f + sin(drift) * 0.8f
            val dz = ((i * 97) % 260) / 10f - 13f + cos(drift * 0.8f) * 0.8f
            val dy = 0.6f + ((i * 29) % 45) / 10f + sin(drift * 1.3f) * 0.25f
            val wx = px + dx; val wy = py + dy; val wz = pz + dz
            rainBuffer.put(wx).put(wy).put(wz)
            rainBuffer.put(wx + 0.14f).put(wy + 0.04f).put(wz)
        }
        rainBuffer.position(0)
        GLES20.glUseProgram(lineProgram)
        GLES20.glUniformMatrix4fv(lineUMVP, 1, false, vp, 0)
        GLES20.glLineWidth(3f)
        if (isRad) GLES20.glUniform4f(lineUColor, 0.72f, 0.96f, 0.28f, 0.55f)
        else GLES20.glUniform4f(lineUColor, 0.96f, 0.86f, 0.66f, 0.22f + sunInt * 0.22f)
        GLES20.glEnableVertexAttribArray(lineAPos)
        GLES20.glVertexAttribPointer(lineAPos, 3, GLES20.GL_FLOAT, false, 0, rainBuffer)
        GLES20.glDrawArrays(GLES20.GL_LINES, 0, count * 2)
        GLES20.glLineWidth(2f)
    }

    private fun drawWeatherParticles(px: Float, py: Float, pz: Float, weather: WeatherType, rainScale: Float) {
        val count = (rainDropCount * weather.rainIntensity * rainScale).toInt().coerceIn(0, rainDropCount)
        if (count == 0) return
        rainBuffer.clear()
        val fall = elapsedSec * (if (weather == WeatherType.EXTREME_COLD) 5.5f else 18f)
        for (i in 0 until count) {
            val rx = ((i * 73) % 240) / 10f - 12f
            val rz = ((i * 131) % 240) / 10f - 12f
            val ry = (11f - ((i * 19.3f + fall) % 12f))
            val wx = px + rx; val wy = py + ry; val wz = pz + rz
            rainBuffer.put(wx).put(wy).put(wz)
            rainBuffer.put(wx + 0.08f).put(wy - (if (weather == WeatherType.EXTREME_COLD) 0.14f else 0.75f)).put(wz)
        }
        rainBuffer.position(0)
        GLES20.glUseProgram(lineProgram)
        GLES20.glUniformMatrix4fv(lineUMVP, 1, false, vp, 0)
        when (weather) {
            WeatherType.RAD_STORM -> GLES20.glUniform4f(lineUColor, 0.76f, 0.94f, 0.25f, 0.52f)
            WeatherType.THUNDERSTORM -> GLES20.glUniform4f(lineUColor, 0.80f, 0.88f, 0.98f, 0.58f)
            WeatherType.EXTREME_COLD -> GLES20.glUniform4f(lineUColor, 0.88f, 0.94f, 1.0f, 0.60f)
            else -> GLES20.glUniform4f(lineUColor, 0.72f, 0.80f, 0.86f, 0.45f)
        }
        GLES20.glEnableVertexAttribArray(lineAPos)
        GLES20.glVertexAttribPointer(lineAPos, 3, GLES20.GL_FLOAT, false, 0, rainBuffer)
        GLES20.glDrawArrays(GLES20.GL_LINES, 0, count * 2)
    }

    private fun drawCampfireEmbers(fx: Float, fy: Float, fz: Float) {
        val count = 18
        rainBuffer.clear()
        for (i in 0 until count) {
            val phase = (elapsedSec * 1.4f + i * 0.37f) % 1f
            val sway = sin(elapsedSec * 3.5f + i * 1.9f) * 0.25f * phase
            val ex = fx + cos(i * 2.1f) * 0.28f + sway
            val ez = fz + sin(i * 2.1f) * 0.28f + sway * 0.6f
            val ey = fy + 0.55f + phase * 2.8f
            rainBuffer.put(ex).put(ey).put(ez)
            rainBuffer.put(ex).put(ey + 0.14f).put(ez)
        }
        rainBuffer.position(0)
        GLES20.glUseProgram(lineProgram)
        GLES20.glUniformMatrix4fv(lineUMVP, 1, false, vp, 0)
        GLES20.glUniform4f(lineUColor, 1.0f, 0.62f, 0.16f, 0.82f)
        GLES20.glEnableVertexAttribArray(lineAPos)
        GLES20.glVertexAttribPointer(lineAPos, 3, GLES20.GL_FLOAT, false, 0, rainBuffer)
        GLES20.glDrawArrays(GLES20.GL_LINES, 0, count * 2)
    }

    private fun drawShadow(x: Float, y: Float, z: Float, radius: Float) {
        bindMaterial(textures.white, 0f, 0f, 4f)
        Matrix.setIdentityM(model, 0)
        Matrix.translateM(model, 0, x, y + 0.02f, z)
        Matrix.scaleM(model, 0, radius, 1f, radius)
        GLES20.glUniform3f(uTintCol, 0.02f, 0.02f, 0.03f)
        GLES20.glUniform1f(uTintMix, 1f)
        GLES20.glUniform1f(uAlpha, 0.44f)
        drawMesh(shadowDiscMesh)
        GLES20.glUniform1f(uTintMix, 0f)
        GLES20.glUniform1f(uAlpha, 1f)
    }

    private fun drawCreatureHealthBars(
        creatures: List<com.example.game.core.CreatureEntity>,
        px: Float, pz: Float, camYawRad: Float,
    ) {
        val rightX = cos(camYawRad)
        val rightZ = -sin(camYawRad)
        val halfW = 0.62f
        val damaged = creatures.filter {
            val maxHp = when (it.id) {
                "bunker_boss" -> 240f
                "hospital_boss" -> 210f
                else -> it.type.maxHp
            }
            it.state != CreatureState.DEAD && it.hp < maxHp && hypot(it.x - px, it.z - pz) < 42f
        }.take(20)
        if (damaged.isEmpty()) return

        GLES20.glUseProgram(lineProgram)
        GLES20.glUniformMatrix4fv(lineUMVP, 1, false, vp, 0)
        GLES20.glLineWidth(6f)
        GLES20.glEnableVertexAttribArray(lineAPos)

        damaged.forEach { c ->
            val maxHp = when (c.id) {
                "bunker_boss" -> 240f
                "hospital_boss" -> 210f
                else -> c.type.maxHp
            }
            val frac = (c.hp / maxHp).coerceIn(0.05f, 1f)
            val barY = c.y + when {
                c.id == "bunker_boss" || c.id == "hospital_boss" -> 3.0f
                c.type == CreatureType.BRUTE -> 2.75f
                c.type == CreatureType.NIGHT_ALPHA -> 2.4f
                c.type == CreatureType.DEER || c.type == CreatureType.WOLF -> 1.65f
                else -> 2.15f
            }
            rainBuffer.clear()
            rainBuffer.put(c.x - rightX * halfW).put(barY).put(c.z - rightZ * halfW)
            rainBuffer.put(c.x + rightX * halfW).put(barY).put(c.z + rightZ * halfW)
            rainBuffer.position(0)
            GLES20.glUniform4f(lineUColor, 0.1f, 0.1f, 0.12f, 0.85f)
            GLES20.glVertexAttribPointer(lineAPos, 3, GLES20.GL_FLOAT, false, 0, rainBuffer)
            GLES20.glDrawArrays(GLES20.GL_LINES, 0, 2)

            val fillEnd = -halfW + (halfW * 2f) * frac
            rainBuffer.clear()
            rainBuffer.put(c.x - rightX * halfW).put(barY + 0.02f).put(c.z - rightZ * halfW)
            rainBuffer.put(c.x + rightX * fillEnd).put(barY + 0.02f).put(c.z + rightZ * fillEnd)
            rainBuffer.position(0)
            GLES20.glUniform4f(lineUColor, 0.94f, 0.24f, 0.22f, 0.95f)
            GLES20.glVertexAttribPointer(lineAPos, 3, GLES20.GL_FLOAT, false, 0, rainBuffer)
            GLES20.glDrawArrays(GLES20.GL_LINES, 0, 2)
        }
        GLES20.glLineWidth(2f)
    }
}
