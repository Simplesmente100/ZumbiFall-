package com.example.game.render

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.core.BuildingType
import com.example.game.core.CreatureState
import com.example.game.core.CreatureType
import com.example.game.core.GameUiState
import com.example.game.core.NpcRole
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
    private var lineProgram = 0
    private var lastFrameNs = 0L
    private var elapsedSec = 0f
    private var fpsAccumSec = 0f
    private var fpsFrameCount = 0

    private var uMVP = 0; private var uModel = 0
    private var uSunDir = 0; private var uSunColor = 0
    private var uAmbSky = 0; private var uAmbGround = 0
    private var uFogColor = 0; private var uFogDensity = 0
    private var uCamPos = 0
    private var uPointPos = 0; private var uPointCol = 0; private var uPointInt = 0
    private var uTintCol = 0; private var uTintMix = 0; private var uAlpha = 0
    private var aPos = 0; private var aNormal = 0; private var aColor = 0

    private var lineUMVP = 0; private var lineUColor = 0; private var lineAPos = 0

    private val proj = FloatArray(16)
    private val view = FloatArray(16)
    private val vp = FloatArray(16)
    private val model = FloatArray(16)
    private val mvp = FloatArray(16)
    private val childModel = FloatArray(16)

    // Dynamic 5x5 chunk streaming cache around player (48x48m per chunk)
    private var builtSeed = Long.MIN_VALUE
    private val chunkCache = HashMap<WorldGenerator.ChunkCoord, GlMesh>()
    private var lastChunkCountReported = -1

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
    private lateinit var pickupMesh: GlMesh
    private lateinit var motoMesh: GlMesh
    private lateinit var deerMesh: GlMesh
    private lateinit var wolfMesh: GlMesh
    private lateinit var unitBox: GlMesh
    private lateinit var survivorCoatBox: GlMesh
    private lateinit var traderCoatBox: GlMesh
    private lateinit var mechanicCoatBox: GlMesh
    private lateinit var skinBox: GlMesh
    private lateinit var packBox: GlMesh
    private lateinit var scarfBox: GlMesh
    private lateinit var infectedBox: GlMesh
    private lateinit var runnerBox: GlMesh
    private lateinit var bruteBox: GlMesh
    private lateinit var eyeBox: GlMesh
    private lateinit var toolBox: GlMesh
    private lateinit var rainBuffer: FloatBuffer
    private val rainDropCount = 180

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        program = AfterfallShaders.compileProgram(AfterfallShaders.VERTEX_SHADER, AfterfallShaders.FRAGMENT_SHADER)
        uMVP = GLES20.glGetUniformLocation(program, "uMVPMatrix")
        uModel = GLES20.glGetUniformLocation(program, "uModelMatrix")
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

        lineProgram = AfterfallShaders.compileProgram(AfterfallShaders.LINE_VERTEX_SHADER, AfterfallShaders.LINE_FRAGMENT_SHADER)
        lineUMVP = GLES20.glGetUniformLocation(lineProgram, "uMVPMatrix")
        lineUColor = GLES20.glGetUniformLocation(lineProgram, "uColor")
        lineAPos = GLES20.glGetAttribLocation(lineProgram, "aPosition")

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
        ruinBox = MeshBuilder.buildUnitBox(0.36f, 0.35f, 0.33f)
        radRuinBox = MeshBuilder.buildUnitBox(0.38f, 0.39f, 0.25f)
        milRuinBox = MeshBuilder.buildUnitBox(0.29f, 0.33f, 0.26f)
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
        pickupMesh = MeshBuilder.buildPickupTruck()
        motoMesh = MeshBuilder.buildMotorcycle()
        deerMesh = MeshBuilder.buildQuadruped(0.58f, 0.42f, 0.26f, 1.35f, 0.52f, 0.72f)
        wolfMesh = MeshBuilder.buildQuadruped(0.34f, 0.32f, 0.30f, 1.15f, 0.44f, 0.52f)
        unitBox = MeshBuilder.buildUnitBox(0.20f, 0.22f, 0.20f)
        survivorCoatBox = MeshBuilder.buildUnitBox(0.32f, 0.35f, 0.26f)
        traderCoatBox = MeshBuilder.buildUnitBox(0.22f, 0.46f, 0.54f)
        mechanicCoatBox = MeshBuilder.buildUnitBox(0.62f, 0.44f, 0.20f)
        skinBox = MeshBuilder.buildUnitBox(0.76f, 0.61f, 0.48f)
        packBox = MeshBuilder.buildUnitBox(0.38f, 0.31f, 0.19f)
        scarfBox = MeshBuilder.buildUnitBox(0.84f, 0.42f, 0.14f)
        infectedBox = MeshBuilder.buildUnitBox(0.38f, 0.43f, 0.32f)
        runnerBox = MeshBuilder.buildUnitBox(0.55f, 0.28f, 0.24f)
        bruteBox = MeshBuilder.buildUnitBox(0.30f, 0.27f, 0.26f)
        eyeBox = MeshBuilder.buildUnitBox(1.0f, 0.38f, 0.16f)
        toolBox = MeshBuilder.buildUnitBox(0.72f, 0.66f, 0.56f)

        rainBuffer = ByteBuffer.allocateDirect(rainDropCount * 6 * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        val aspect = width.toFloat() / height.coerceAtLeast(1).toFloat()
        Matrix.perspectiveM(proj, 0, 56f, aspect, 0.25f, 165f)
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
            builtSeed = state.seed
        }

        val p = state.player
        val centerChunk = WorldGenerator.chunkCoordAt(p.x, p.z)
        streamChunks(state.seed, centerChunk.cx, centerChunk.cz, activeRadius = quality.chunkRadius)

        val hours = state.timeOfDayHours
        val sunInt = WeatherSystem.sunIntensity(hours)
        val weather = state.weather
        val duskFactor = (1f - kotlin.math.abs(hours - 17.8f) / 2.2f).coerceIn(0f, 1f) +
            (1f - kotlin.math.abs(hours - 6.5f) / 2.0f).coerceIn(0f, 1f) * 0.7f
        val dusk = duskFactor.coerceIn(0f, 1f)

        var fogR = 0.08f + sunInt * 0.36f + dusk * 0.28f
        var fogG = 0.10f + sunInt * 0.38f + dusk * 0.12f
        var fogB = 0.13f + sunInt * 0.40f - dusk * 0.05f
        when (weather) {
            WeatherType.RAD_STORM -> { fogR = fogR * 0.7f + 0.28f; fogG = fogG * 0.8f + 0.34f; fogB *= 0.32f }
            WeatherType.STORM -> { fogR *= 0.55f; fogG *= 0.58f; fogB *= 0.65f }
            WeatherType.RAIN -> { fogR *= 0.72f; fogG *= 0.75f; fogB *= 0.82f }
            WeatherType.EXTREME_COLD -> { fogR = fogR * 0.82f + 0.12f; fogG = fogG * 0.86f + 0.16f; fogB = fogB * 0.9f + 0.22f }
            else -> Unit
        }
        GLES20.glClearColor(fogR, fogG, fogB, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val driving = p.drivingVehicleId != null
        val yawRad = Math.toRadians(state.cameraYawDeg.toDouble()).toFloat()
        val camDist = if (driving) 10.6f else 7.4f
        val camHeight = if (driving) 4.4f else if (p.isCrouching) 2.5f else 3.25f
        val camX = p.x - sin(yawRad) * camDist
        val camZ = p.z - cos(yawRad) * camDist
        val camY = p.y + camHeight
        Matrix.setLookAtM(view, 0, camX, camY, camZ, p.x, p.y + 1.25f, p.z, 0f, 1f, 0f)
        Matrix.multiplyMM(vp, 0, proj, 0, view, 0)

        // Dynamic point light: powered floodlight overrides campfire when closer
        val nearestLight = state.buildings
            .filter { it.type == BuildingType.CAMPFIRE || (it.type == BuildingType.FLOODLIGHT && state.powerGrid.gridPowered) }
            .minByOrNull { hypot(it.x - p.x, it.z - p.z) }
        val fireFlicker = 1.65f + sin(elapsedSec * 11f) * 0.28f

        GLES20.glUseProgram(program)
        val sunAngle = ((hours - 6f) / 12f) * Math.PI.toFloat()
        GLES20.glUniform3f(uSunDir, cos(sunAngle) * 0.65f, sin(sunAngle).coerceAtLeast(0.28f), 0.45f)
        GLES20.glUniform3f(uSunColor, (0.45f + sunInt * 0.58f + dusk * 0.3f).coerceAtMost(1.2f), 0.42f + sunInt * 0.52f, 0.38f + sunInt * 0.45f - dusk * 0.12f)
        GLES20.glUniform3f(uAmbSky, 0.20f + sunInt * 0.28f, 0.22f + sunInt * 0.28f, 0.26f + sunInt * 0.28f)
        GLES20.glUniform3f(uAmbGround, 0.12f + sunInt * 0.10f, 0.11f + sunInt * 0.10f, 0.09f + sunInt * 0.08f)
        GLES20.glUniform3f(uFogColor, fogR, fogG, fogB)
        GLES20.glUniform1f(uFogDensity, weather.fogDensity)
        GLES20.glUniform3f(uCamPos, camX, camY, camZ)
        if (driving) {
            // Vehicle headlight dynamic beam ahead of chassis
            val hx = p.x + sin(p.rotationY) * 6.5f
            val hz = p.z + cos(p.rotationY) * 6.5f
            GLES20.glUniform3f(uPointPos, hx, p.y + 1.5f, hz)
            GLES20.glUniform3f(uPointCol, 1.0f, 0.94f, 0.72f)
            GLES20.glUniform1f(uPointInt, if (sunInt < 0.45f) 4.2f else 1.2f)
        } else if (nearestLight != null) {
            if (nearestLight.type == BuildingType.FLOODLIGHT) {
                GLES20.glUniform3f(uPointPos, nearestLight.x, nearestLight.y + 3.0f, nearestLight.z)
                GLES20.glUniform3f(uPointCol, 0.96f, 0.94f, 0.78f)
                GLES20.glUniform1f(uPointInt, 3.2f)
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

        // 1. Streamed Terrain Chunks + Lake Water
        Matrix.setIdentityM(model, 0)
        chunkCache.values.forEach { drawMesh(it) }
        GLES20.glUniform1f(uAlpha, 0.78f)
        drawMesh(waterMesh)
        GLES20.glUniform1f(uAlpha, 1f)
        // Fishing dock landmark at the Contaminated Lake shore
        if (hypot(WorldGenerator.FISHING_DOCK_X - p.x, WorldGenerator.FISHING_DOCK_Z - p.z) < 120f) {
            Matrix.setIdentityM(model, 0)
            Matrix.translateM(model, 0, WorldGenerator.FISHING_DOCK_X, WorldGenerator.WATER_LEVEL + 0.12f, WorldGenerator.FISHING_DOCK_Z)
            Matrix.rotateM(model, 0, 48f, 0f, 1f, 0f)
            drawMesh(dockMesh)
        }

        // 2. Ruins & Landmarks
        state.ruins.forEach { r ->
            if (hypot(r.x - p.x, r.z - p.z) > 125f) return@forEach
            Matrix.setIdentityM(model, 0)
            Matrix.translateM(model, 0, r.x, r.y - 0.5f, r.z)
            Matrix.rotateM(model, 0, Math.toDegrees(r.rotationY.toDouble()).toFloat(), 0f, 1f, 0f)
            Matrix.scaleM(model, 0, r.width, r.height, r.depth)
            val m = when {
                r.isRadioactive -> radRuinBox
                r.isMilitary -> milRuinBox
                else -> ruinBox
            }
            drawMesh(m)
        }

        // 3. Resources
        state.resourceNodes.forEach { n ->
            if (n.depletedAtGameTime != null) return@forEach
            if (hypot(n.x - p.x, n.z - p.z) > quality.resourceCullDist) return@forEach
            Matrix.setIdentityM(model, 0)
            Matrix.translateM(model, 0, n.x, n.y - 0.08f, n.z)
            Matrix.rotateM(model, 0, Math.toDegrees(n.rotationY.toDouble()).toFloat(), 0f, 1f, 0f)
            Matrix.scaleM(model, 0, n.scale, n.scale, n.scale)
            val mesh = when (n.type) {
                ResourceType.TREE -> treeMesh
                ResourceType.ROCK -> rockMesh
                ResourceType.SCRAP -> scrapMesh
                ResourceType.BERRY_BUSH -> bushMesh
                ResourceType.SUPPLY_CRATE -> crateMesh
                ResourceType.TECH_CACHE -> techCacheMesh
                ResourceType.WATER_BARREL -> waterBarrelMesh
                ResourceType.FUEL_DRUM -> fuelDrumMesh
                ResourceType.HERB_PATCH -> herbMesh
            }
            drawMesh(mesh)
        }

        // 4. Built Structures (incl. Power Grid)
        state.buildings.forEach { b ->
            drawBuilding(b.type, b.x, b.y, b.z, b.rotationY, b.cropProgress, ghost = false, valid = true)
        }
        state.buildModeType?.let { bt ->
            drawBuilding(bt, state.buildPreviewX, state.buildPreviewY, state.buildPreviewZ, state.buildPreviewRotY, 0.5f, ghost = true, valid = state.buildPreviewValid)
        }

        // 5. Drivable Vehicles
        state.vehicles.forEach { v ->
            if (hypot(v.x - p.x, v.z - p.z) > 110f) return@forEach
            Matrix.setIdentityM(model, 0)
            Matrix.translateM(model, 0, v.x, v.y, v.z)
            Matrix.rotateM(model, 0, Math.toDegrees(v.rotationY.toDouble()).toFloat(), 0f, 1f, 0f)
            drawMesh(if (v.type == VehicleType.PICKUP) pickupMesh else motoMesh)
        }

        // 6. Friendly NPCs
        state.npcs.forEach { npc ->
            if (hypot(npc.x - p.x, npc.z - p.z) > 95f) return@forEach
            drawHumanoid(
                npc.x, npc.y, npc.z, npc.rotationY,
                if (npc.role == NpcRole.TRADER) traderCoatBox else mechanicCoatBox,
                0f, 0f, 0f, false, false, null,
            )
        }

        // 7. Creatures & Wild Animals
        state.creatures.forEach { c ->
            if (c.state == CreatureState.DEAD) return@forEach
            if (hypot(c.x - p.x, c.z - p.z) > 76f) return@forEach
            when (c.type) {
                CreatureType.DEER -> drawQuadrupedEntity(deerMesh, c.x, c.y, c.z, c.rotationY, c.hitFlash)
                CreatureType.WOLF -> drawQuadrupedEntity(wolfMesh, c.x, c.y, c.z, c.rotationY, c.hitFlash)
                else -> drawCreature(c.type, c.x, c.y, c.z, c.rotationY, c.state != CreatureState.PATROL, c.hitFlash)
            }
        }

        // 8. Third-person Survivor (hidden inside vehicle cabin while driving)
        if (!driving) {
            val crouchDrop = if (p.isCrouching) -0.28f else 0f
            val walkSwing = if (p.isMoving) sin(p.walkCycle) * 28f else 0f
            val attackSwing = if (p.attackAnimTimer > 0f) sin(p.attackAnimTimer * 18f) * 72f else 0f
            drawHumanoid(p.x, p.y + crouchDrop, p.z, p.rotationY, survivorCoatBox, walkSwing, attackSwing, 0f, p.hasRadMask, p.hasReinforcedPack, p.equippedItemId)
        }

        if (weather.rainIntensity > 0.05f) {
            drawWeatherParticles(p.x, p.y, p.z, weather, quality.rainScale)
        }
        // Rising embers above nearby campfire
        if (nearestLight != null && nearestLight.type == BuildingType.CAMPFIRE && hypot(nearestLight.x - p.x, nearestLight.z - p.z) < 28f) {
            drawCampfireEmbers(nearestLight.x, nearestLight.y, nearestLight.z)
        }
    }

    private fun streamChunks(seed: Long, centerX: Int, centerZ: Int, activeRadius: Int) {
        val needed = HashSet<WorldGenerator.ChunkCoord>()
        var builtThisFrame = 0
        for (dz in -activeRadius..activeRadius) {
            for (dx in -activeRadius..activeRadius) {
                val coord = WorldGenerator.ChunkCoord(centerX + dx, centerZ + dz)
                needed.add(coord)
                // Build up to 2 new chunks per frame so movement stays buttery smooth
                if (!chunkCache.containsKey(coord) && (chunkCache.size < 9 || builtThisFrame < 2)) {
                    chunkCache[coord] = MeshBuilder.buildTerrainChunk(seed, coord.cx, coord.cz)
                    builtThisFrame++
                }
            }
        }
        val iter = chunkCache.entries.iterator()
        while (iter.hasNext()) {
            val entry = iter.next()
            if (entry.key !in needed) {
                iter.remove()
            }
        }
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
    ) {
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
            BuildingType.WALL -> drawMesh(wallMesh)
            BuildingType.WATER_COLLECTOR -> drawMesh(collectorMesh)
            BuildingType.GENERATOR -> drawMesh(generatorMesh)
            BuildingType.SOLAR_PANEL -> drawMesh(solarMesh)
            BuildingType.BATTERY -> drawMesh(batteryMesh)
            BuildingType.FLOODLIGHT -> drawMesh(floodlightMesh)
            BuildingType.CAMPFIRE -> {
                drawMesh(campfireMesh)
                if (!ghost) {
                    Matrix.scaleM(model, 0, 1f, 0.85f + sin(elapsedSec * 14f + x) * 0.22f, 1f)
                    GLES20.glUniform3f(uTintCol, 1f, 0.58f, 0.14f)
                    GLES20.glUniform1f(uTintMix, 0.55f)
                    drawMesh(flameMesh)
                    GLES20.glUniform1f(uTintMix, 0f)
                }
            }
            BuildingType.FARM_PLOT -> {
                drawMesh(farmMesh)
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
        coatMesh: GlMesh,
        walkSwing: Float, attackSwing: Float, crouchTilt: Float,
        hasMask: Boolean, bigPack: Boolean, equippedTool: String?,
    ) {
        Matrix.setIdentityM(model, 0)
        Matrix.translateM(model, 0, x, y, z)
        Matrix.rotateM(model, 0, Math.toDegrees(rotY.toDouble()).toFloat(), 0f, 1f, 0f)
        drawChildBox(unitBox, -0.15f, 0.36f, 0f, 0.18f, 0.72f, 0.20f, walkSwing)
        drawChildBox(unitBox, 0.15f, 0.36f, 0f, 0.18f, 0.72f, 0.20f, -walkSwing)
        drawChildBox(coatMesh, 0f, 1.02f, 0f, 0.54f, 0.68f, 0.30f, crouchTilt)
        val packScale = if (bigPack) 1.35f else 1.0f
        drawChildBox(packBox, 0f, 1.06f, -0.24f, 0.42f * packScale, 0.52f * packScale, 0.24f * packScale, 0f)
        drawChildBox(scarfBox, 0f, 1.38f, 0.02f, 0.38f, 0.12f, 0.34f, 0f)
        if (hasMask) {
            drawChildBox(unitBox, 0f, 1.62f, 0f, 0.34f, 0.34f, 0.34f, 0f)
            drawChildBox(eyeBox, 0f, 1.62f, 0.18f, 0.24f, 0.10f, 0.06f, 0f)
        } else {
            drawChildBox(skinBox, 0f, 1.62f, 0f, 0.32f, 0.32f, 0.32f, 0f)
            drawChildBox(unitBox, 0f, 1.76f, -0.02f, 0.34f, 0.14f, 0.36f, 0f)
        }
        drawChildBox(coatMesh, -0.36f, 1.02f, 0f, 0.16f, 0.60f, 0.16f, -walkSwing * 0.7f)
        drawChildBox(coatMesh, 0.36f, 1.02f, 0f, 0.16f, 0.60f, 0.16f, walkSwing * 0.7f - attackSwing)
        if (equippedTool != null) {
            drawChildBox(toolBox, 0.40f, 0.94f, 0.45f, 0.08f, 0.10f, 0.95f, -attackSwing)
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

    private fun drawCreature(type: CreatureType, x: Float, y: Float, z: Float, rotY: Float, alert: Boolean, hitFlash: Float) {
        val scale = when (type) {
            CreatureType.BRUTE -> 1.42f
            CreatureType.RUNNER -> 0.92f
            else -> 1.05f
        }
        val bodyMesh = when (type) {
            CreatureType.BRUTE -> bruteBox
            CreatureType.RUNNER -> runnerBox
            else -> infectedBox
        }
        if (hitFlash > 0.05f) {
            GLES20.glUniform3f(uTintCol, 1f, 0.92f, 0.85f)
            GLES20.glUniform1f(uTintMix, hitFlash.coerceIn(0f, 0.9f))
        }
        val swing = sin(elapsedSec * (if (alert) 11f else 4f) + x) * (if (alert) 32f else 14f)
        Matrix.setIdentityM(model, 0)
        Matrix.translateM(model, 0, x, y, z)
        Matrix.rotateM(model, 0, Math.toDegrees(rotY.toDouble()).toFloat(), 0f, 1f, 0f)
        Matrix.scaleM(model, 0, scale, scale, scale)
        drawChildBox(bodyMesh, -0.16f, 0.35f, 0f, 0.18f, 0.72f, 0.20f, swing)
        drawChildBox(bodyMesh, 0.16f, 0.35f, 0f, 0.18f, 0.72f, 0.20f, -swing)
        drawChildBox(bodyMesh, 0f, 1.02f, 0.06f, 0.56f, 0.70f, 0.34f, 12f)
        drawChildBox(bodyMesh, 0f, 1.56f, 0.18f, 0.34f, 0.34f, 0.34f, 0f)
        drawChildBox(eyeBox, -0.09f, 1.58f, 0.36f, 0.08f, 0.06f, 0.04f, 0f)
        drawChildBox(eyeBox, 0.09f, 1.58f, 0.36f, 0.08f, 0.06f, 0.04f, 0f)
        drawChildBox(bodyMesh, -0.36f, 1.12f, 0.24f, 0.16f, 0.56f, 0.16f, -62f + swing * 0.4f)
        drawChildBox(bodyMesh, 0.36f, 1.12f, 0.24f, 0.16f, 0.56f, 0.16f, -62f - swing * 0.4f)
        if (hitFlash > 0.05f) GLES20.glUniform1f(uTintMix, 0f)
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
        val stride = 9 * 4
        mesh.buffer.position(0)
        GLES20.glEnableVertexAttribArray(aPos)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, stride, mesh.buffer)
        mesh.buffer.position(3)
        GLES20.glEnableVertexAttribArray(aNormal)
        GLES20.glVertexAttribPointer(aNormal, 3, GLES20.GL_FLOAT, false, stride, mesh.buffer)
        mesh.buffer.position(6)
        GLES20.glEnableVertexAttribArray(aColor)
        GLES20.glVertexAttribPointer(aColor, 3, GLES20.GL_FLOAT, false, stride, mesh.buffer)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount)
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
}
