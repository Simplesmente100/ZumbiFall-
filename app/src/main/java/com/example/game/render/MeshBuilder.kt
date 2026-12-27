package com.example.game.render

import com.example.game.core.BiomeType
import com.example.game.world.WorldGenerator
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class GlMesh(data: FloatArray) {
    val vertexCount: Int = data.size / 9
    val buffer: FloatBuffer = ByteBuffer.allocateDirect(data.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(data)
            position(0)
        }
}

class MeshBuilder {
    private val floats = ArrayList<Float>(1024)

    private fun pushVert(
        x: Float, y: Float, z: Float,
        nx: Float, ny: Float, nz: Float,
        r: Float, g: Float, b: Float,
    ) {
        floats.add(x); floats.add(y); floats.add(z)
        floats.add(nx); floats.add(ny); floats.add(nz)
        floats.add(r); floats.add(g); floats.add(b)
    }

    fun addTri(
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        r: Float, g: Float, b: Float,
    ) {
        val ux = x2 - x1; val uy = y2 - y1; val uz = z2 - z1
        val vx = x3 - x1; val vy = y3 - y1; val vz = z3 - z1
        var nx = uy * vz - uz * vy
        var ny = uz * vx - ux * vz
        var nz = ux * vy - uy * vx
        val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
        nx /= len; ny /= len; nz /= len
        pushVert(x1, y1, z1, nx, ny, nz, r, g, b)
        pushVert(x2, y2, z2, nx, ny, nz, r, g, b)
        pushVert(x3, y3, z3, nx, ny, nz, r, g, b)
    }

    fun addBox(cx: Float, cy: Float, cz: Float, sx: Float, sy: Float, sz: Float, r: Float, g: Float, b: Float) {
        val hx = sx * 0.5f; val hy = sy * 0.5f; val hz = sz * 0.5f
        val x0 = cx - hx; val x1 = cx + hx
        val y0 = cy - hy; val y1 = cy + hy
        val z0 = cz - hz; val z1 = cz + hz
        addQuad(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0f, 0f, 1f, r, g, b)
        addQuad(x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0f, 0f, -1f, r * 0.92f, g * 0.92f, b * 0.92f)
        addQuad(x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 1f, 0f, 0f, r * 0.96f, g * 0.96f, b * 0.96f)
        addQuad(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, -1f, 0f, 0f, r * 0.9f, g * 0.9f, b * 0.9f)
        addQuad(x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, 0f, 1f, 0f, (r * 1.08f).coerceAtMost(1f), (g * 1.08f).coerceAtMost(1f), (b * 1.08f).coerceAtMost(1f))
        addQuad(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0f, -1f, 0f, r * 0.72f, g * 0.72f, b * 0.72f)
    }

    private fun addQuad(
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        x4: Float, y4: Float, z4: Float,
        nx: Float, ny: Float, nz: Float,
        r: Float, g: Float, b: Float,
    ) {
        pushVert(x1, y1, z1, nx, ny, nz, r, g, b)
        pushVert(x2, y2, z2, nx, ny, nz, r, g, b)
        pushVert(x3, y3, z3, nx, ny, nz, r, g, b)
        pushVert(x1, y1, z1, nx, ny, nz, r, g, b)
        pushVert(x3, y3, z3, nx, ny, nz, r, g, b)
        pushVert(x4, y4, z4, nx, ny, nz, r, g, b)
    }

    fun addCone(cx: Float, baseY: Float, cz: Float, radius: Float, height: Float, segments: Int, r: Float, g: Float, b: Float) {
        val apexY = baseY + height
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * 6.283185f
            val a1 = ((i + 1).toFloat() / segments) * 6.283185f
            val x0 = cx + cos(a0) * radius; val z0 = cz + sin(a0) * radius
            val x1 = cx + cos(a1) * radius; val z1 = cz + sin(a1) * radius
            addTri(x1, baseY, z1, x0, baseY, z0, cx, apexY, cz, r, g, b)
        }
    }

    fun addCylinder(cx: Float, baseY: Float, cz: Float, radius: Float, height: Float, segments: Int, r: Float, g: Float, b: Float) {
        val topY = baseY + height
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * 6.283185f
            val a1 = ((i + 1).toFloat() / segments) * 6.283185f
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val x0 = cx + c0 * radius; val z0 = cz + s0 * radius
            val x1 = cx + c1 * radius; val z1 = cz + s1 * radius
            pushVert(x0, baseY, z0, c0, 0f, s0, r, g, b)
            pushVert(x0, topY, z0, c0, 0f, s0, r, g, b)
            pushVert(x1, topY, z1, c1, 0f, s1, r, g, b)
            pushVert(x0, baseY, z0, c0, 0f, s0, r, g, b)
            pushVert(x1, topY, z1, c1, 0f, s1, r, g, b)
            pushVert(x1, baseY, z1, c1, 0f, s1, r, g, b)
            addTri(cx, topY, cz, x1, topY, z1, x0, topY, z0, r * 1.05f, g * 1.05f, b * 1.05f)
        }
    }

    fun build(): GlMesh = GlMesh(floats.toFloatArray())

    companion object {
        /** Builds a seamless 48x48m deterministic terrain chunk at grid coord (cx, cz). */
        fun buildTerrainChunk(seed: Long, cx: Int, cz: Int, subdivisions: Int = 12): GlMesh {
            val mb = MeshBuilder()
            val size = WorldGenerator.CHUNK_SIZE
            val step = size / subdivisions
            val startX = cx * size
            val startZ = cz * size

            fun sampleColor(x: Float, z: Float, y: Float): FloatArray {
                val biome = WorldGenerator.biomeAt(x, z, seed)
                val roadDist = abs(x - WorldGenerator.roadCenterX(z, seed))
                if (roadDist < 3.8f) {
                    return if (roadDist < 0.24f && (abs(z.toInt()) % 5 < 2)) {
                        floatArrayOf(0.82f, 0.65f, 0.22f)
                    } else {
                        floatArrayOf(0.18f, 0.19f, 0.20f)
                    }
                }
                if (y < WorldGenerator.WATER_LEVEL + 0.35f) return floatArrayOf(0.32f, 0.29f, 0.22f)
                val noise = (sin(x * 0.25f) * cos(z * 0.21f)) * 0.045f
                return when (biome) {
                    BiomeType.FOREST -> floatArrayOf((0.24f + noise).coerceIn(0f, 1f), (0.31f + noise).coerceIn(0f, 1f), (0.18f + noise * 0.5f).coerceIn(0f, 1f))
                    BiomeType.RUINS -> floatArrayOf((0.34f + noise).coerceIn(0f, 1f), (0.32f + noise).coerceIn(0f, 1f), (0.27f + noise).coerceIn(0f, 1f))
                    BiomeType.RAD_ZONE -> floatArrayOf((0.36f + noise).coerceIn(0f, 1f), (0.41f + noise).coerceIn(0f, 1f), (0.19f + noise * 0.5f).coerceIn(0f, 1f))
                    BiomeType.FARM -> floatArrayOf((0.38f + noise).coerceIn(0f, 1f), (0.34f + noise).coerceIn(0f, 1f), (0.20f + noise * 0.5f).coerceIn(0f, 1f))
                    BiomeType.MILITARY -> floatArrayOf((0.31f + noise).coerceIn(0f, 1f), (0.32f + noise).coerceIn(0f, 1f), (0.29f + noise).coerceIn(0f, 1f))
                    BiomeType.GAS_STATION -> floatArrayOf((0.29f + noise).coerceIn(0f, 1f), (0.28f + noise).coerceIn(0f, 1f), (0.26f + noise).coerceIn(0f, 1f))
                    BiomeType.VILLAGE -> floatArrayOf((0.35f + noise).coerceIn(0f, 1f), (0.33f + noise).coerceIn(0f, 1f), (0.22f + noise).coerceIn(0f, 1f))
                    BiomeType.MOUNTAIN -> floatArrayOf((0.44f + noise).coerceIn(0f, 1f), (0.42f + noise).coerceIn(0f, 1f), (0.39f + noise).coerceIn(0f, 1f))
                    BiomeType.LAKE -> floatArrayOf(0.28f, 0.29f, 0.22f)
                    BiomeType.ROAD -> floatArrayOf(0.22f, 0.22f, 0.22f)
                }
            }

            fun sampleNormal(x: Float, z: Float): FloatArray {
                val e = 0.6f
                val hL = WorldGenerator.heightAt(x - e, z, seed)
                val hR = WorldGenerator.heightAt(x + e, z, seed)
                val hD = WorldGenerator.heightAt(x, z - e, seed)
                val hU = WorldGenerator.heightAt(x, z + e, seed)
                val nx = hL - hR; val ny = 2f * e; val nz = hD - hU
                val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
                return floatArrayOf(nx / len, ny / len, nz / len)
            }

            for (iz in 0 until subdivisions) {
                for (ix in 0 until subdivisions) {
                    val x0 = startX + ix * step
                    val z0 = startZ + iz * step
                    val x1 = x0 + step
                    val z1 = z0 + step

                    val y00 = WorldGenerator.heightAt(x0, z0, seed)
                    val y10 = WorldGenerator.heightAt(x1, z0, seed)
                    val y11 = WorldGenerator.heightAt(x1, z1, seed)
                    val y01 = WorldGenerator.heightAt(x0, z1, seed)

                    val n00 = sampleNormal(x0, z0); val c00 = sampleColor(x0, z0, y00)
                    val n10 = sampleNormal(x1, z0); val c10 = sampleColor(x1, z0, y10)
                    val n11 = sampleNormal(x1, z1); val c11 = sampleColor(x1, z1, y11)
                    val n01 = sampleNormal(x0, z1); val c01 = sampleColor(x0, z1, y01)

                    mb.pushVert(x0, y00, z0, n00[0], n00[1], n00[2], c00[0], c00[1], c00[2])
                    mb.pushVert(x0, y01, z1, n01[0], n01[1], n01[2], c01[0], c01[1], c01[2])
                    mb.pushVert(x1, y11, z1, n11[0], n11[1], n11[2], c11[0], c11[1], c11[2])

                    mb.pushVert(x0, y00, z0, n00[0], n00[1], n00[2], c00[0], c00[1], c00[2])
                    mb.pushVert(x1, y11, z1, n11[0], n11[1], n11[2], c11[0], c11[1], c11[2])
                    mb.pushVert(x1, y10, z0, n10[0], n10[1], n10[2], c10[0], c10[1], c10[2])
                }
            }
            return mb.build()
        }

        fun buildWaterPlane(): GlMesh = MeshBuilder().apply {
            val cx = -36f; val cz = -34f; val r = 25f; val y = WorldGenerator.WATER_LEVEL
            addQuad(cx - r, y, cz + r, cx + r, y, cz + r, cx + r, y, cz - r, cx - r, y, cz - r, 0f, 1f, 0f, 0.15f, 0.34f, 0.36f)
        }.build()

        fun buildTree(): GlMesh = MeshBuilder().apply {
            addCylinder(0f, 0f, 0f, 0.24f, 2.2f, 6, 0.32f, 0.22f, 0.14f)
            addCone(0f, 1.8f, 0f, 1.65f, 2.3f, 7, 0.16f, 0.29f, 0.14f)
            addCone(0f, 3.2f, 0f, 1.25f, 2.0f, 7, 0.19f, 0.34f, 0.16f)
            addCone(0f, 4.4f, 0f, 0.8f, 1.6f, 6, 0.22f, 0.38f, 0.18f)
        }.build()

        fun buildRock(): GlMesh = MeshBuilder().apply {
            addBox(0f, 0.42f, 0f, 1.35f, 0.88f, 1.15f, 0.45f, 0.44f, 0.41f)
            addBox(0.35f, 0.72f, 0.2f, 0.78f, 0.55f, 0.75f, 0.52f, 0.50f, 0.47f)
            addBox(-0.42f, 0.32f, -0.25f, 0.65f, 0.62f, 0.62f, 0.39f, 0.38f, 0.35f)
        }.build()

        fun buildScrap(): GlMesh = MeshBuilder().apply {
            addBox(0f, 0.30f, 0f, 1.5f, 0.55f, 1.0f, 0.48f, 0.28f, 0.18f)
            addBox(0.28f, 0.65f, -0.15f, 0.85f, 0.38f, 0.65f, 0.38f, 0.40f, 0.42f)
            addBox(-0.35f, 0.56f, 0.25f, 0.72f, 0.24f, 0.52f, 0.62f, 0.34f, 0.18f)
        }.build()

        fun buildBerryBush(): GlMesh = MeshBuilder().apply {
            addBox(0f, 0.42f, 0f, 1.05f, 0.78f, 1.05f, 0.18f, 0.36f, 0.15f)
            addBox(0.35f, 0.58f, 0.42f, 0.18f, 0.18f, 0.18f, 0.82f, 0.18f, 0.20f)
            addBox(-0.32f, 0.66f, 0.38f, 0.16f, 0.16f, 0.16f, 0.85f, 0.22f, 0.16f)
        }.build()

        fun buildCrate(): GlMesh = MeshBuilder().apply {
            addBox(0f, 0.45f, 0f, 1.1f, 0.9f, 0.9f, 0.42f, 0.44f, 0.26f)
            addBox(0f, 0.91f, 0f, 1.14f, 0.1f, 0.94f, 0.30f, 0.32f, 0.19f)
            addBox(0f, 0.45f, 0.46f, 0.65f, 0.18f, 0.06f, 0.82f, 0.56f, 0.20f)
        }.build()

        fun buildTechCache(): GlMesh = MeshBuilder().apply {
            addBox(0f, 0.55f, 0f, 1.0f, 1.1f, 0.72f, 0.22f, 0.28f, 0.32f)
            addBox(0f, 0.78f, 0.37f, 0.72f, 0.42f, 0.06f, 0.24f, 0.78f, 0.92f)
            addCylinder(0.32f, 1.1f, 0f, 0.04f, 0.85f, 6, 0.72f, 0.75f, 0.78f)
        }.build()

        fun buildWaterBarrel(): GlMesh = MeshBuilder().apply {
            addCylinder(0f, 0f, 0f, 0.48f, 1.15f, 10, 0.22f, 0.48f, 0.62f)
            addCylinder(0f, 1.15f, 0f, 0.50f, 0.08f, 10, 0.18f, 0.34f, 0.46f)
        }.build()

        fun buildFuelDrum(): GlMesh = MeshBuilder().apply {
            addCylinder(0f, 0f, 0f, 0.46f, 1.18f, 10, 0.72f, 0.22f, 0.16f)
            addCylinder(0f, 0.55f, 0f, 0.48f, 0.12f, 10, 0.85f, 0.68f, 0.20f)
        }.build()

        fun buildHerb(): GlMesh = MeshBuilder().apply {
            addCone(-0.18f, 0f, 0.08f, 0.22f, 0.58f, 5, 0.36f, 0.72f, 0.32f)
            addCone(0.20f, 0f, -0.05f, 0.20f, 0.52f, 5, 0.42f, 0.78f, 0.35f)
            addCone(0f, 0f, 0.18f, 0.18f, 0.68f, 5, 0.52f, 0.86f, 0.42f)
        }.build()

        fun buildUnitBox(r: Float, g: Float, b: Float): GlMesh = MeshBuilder().apply {
            addBox(0f, 0.5f, 0f, 1f, 1f, 1f, r, g, b)
        }.build()

        fun buildTent(): GlMesh = MeshBuilder().apply {
            addBox(0f, 0.04f, 0f, 2.5f, 0.08f, 2.6f, 0.25f, 0.24f, 0.21f)
            addTri(-1.25f, 0.08f, -1.25f, -1.25f, 0.08f, 1.25f, 0f, 1.75f, 1.25f, 0.45f, 0.41f, 0.32f)
            addTri(-1.25f, 0.08f, -1.25f, 0f, 1.75f, 1.25f, 0f, 1.75f, -1.25f, 0.45f, 0.41f, 0.32f)
            addTri(1.25f, 0.08f, 1.25f, 1.25f, 0.08f, -1.25f, 0f, 1.75f, -1.25f, 0.40f, 0.37f, 0.28f)
            addTri(1.25f, 0.08f, 1.25f, 0f, 1.75f, -1.25f, 0f, 1.75f, 1.25f, 0.40f, 0.37f, 0.28f)
            addTri(-1.25f, 0.08f, -1.25f, 0f, 1.75f, -1.25f, 1.25f, 0.08f, -1.25f, 0.30f, 0.28f, 0.22f)
            addBox(0f, 1.74f, 0f, 0.14f, 0.14f, 2.75f, 0.35f, 0.22f, 0.14f)
        }.build()

        fun buildCampfireBase(): GlMesh = MeshBuilder().apply {
            for (i in 0 until 7) {
                val a = i * (6.283f / 7f)
                addBox(cos(a) * 0.55f, 0.14f, sin(a) * 0.55f, 0.28f, 0.26f, 0.28f, 0.45f, 0.44f, 0.41f)
            }
            addBox(0f, 0.10f, 0f, 0.85f, 0.14f, 0.20f, 0.30f, 0.18f, 0.10f)
            addBox(0f, 0.10f, 0f, 0.20f, 0.14f, 0.85f, 0.30f, 0.18f, 0.10f)
        }.build()

        fun buildFlame(): GlMesh = MeshBuilder().apply {
            addCone(0f, 0.12f, 0f, 0.30f, 0.92f, 6, 1.0f, 0.52f, 0.12f)
            addCone(0.08f, 0.16f, -0.04f, 0.18f, 0.65f, 5, 1.0f, 0.82f, 0.28f)
        }.build()

        fun buildWall(): GlMesh = MeshBuilder().apply {
            addBox(0f, 1.15f, 0f, 3.2f, 2.3f, 0.32f, 0.42f, 0.30f, 0.19f)
            addBox(-1.45f, 1.25f, 0f, 0.26f, 2.5f, 0.42f, 0.32f, 0.22f, 0.13f)
            addBox(1.45f, 1.25f, 0f, 0.26f, 2.5f, 0.42f, 0.32f, 0.22f, 0.13f)
        }.build()

        fun buildWaterCollector(): GlMesh = MeshBuilder().apply {
            addBox(-0.45f, 0.5f, -0.45f, 0.16f, 1.0f, 0.16f, 0.36f, 0.26f, 0.18f)
            addBox(0.45f, 0.5f, -0.45f, 0.16f, 1.0f, 0.16f, 0.36f, 0.26f, 0.18f)
            addBox(-0.45f, 0.5f, 0.45f, 0.16f, 1.0f, 0.16f, 0.36f, 0.26f, 0.18f)
            addBox(0.45f, 0.5f, 0.45f, 0.16f, 1.0f, 0.16f, 0.36f, 0.26f, 0.18f)
            addCylinder(0f, 0.92f, 0f, 0.58f, 0.72f, 10, 0.24f, 0.54f, 0.68f)
            addBox(0f, 1.72f, 0f, 1.35f, 0.12f, 1.35f, 0.52f, 0.54f, 0.55f)
        }.build()

        fun buildFarmPlot(): GlMesh = MeshBuilder().apply {
            addBox(0f, 0.12f, 0f, 2.0f, 0.24f, 2.0f, 0.36f, 0.25f, 0.15f)
            addBox(0f, 0.19f, 0f, 1.76f, 0.14f, 1.76f, 0.22f, 0.16f, 0.10f)
        }.build()

        fun buildCropSprout(): GlMesh = MeshBuilder().apply {
            addCone(-0.45f, 0.22f, -0.4f, 0.18f, 0.55f, 5, 0.32f, 0.68f, 0.22f)
            addCone(0.45f, 0.22f, -0.4f, 0.18f, 0.55f, 5, 0.32f, 0.68f, 0.22f)
            addCone(-0.45f, 0.22f, 0.4f, 0.18f, 0.55f, 5, 0.32f, 0.68f, 0.22f)
            addCone(0.45f, 0.22f, 0.4f, 0.18f, 0.55f, 5, 0.32f, 0.68f, 0.22f)
        }.build()

        fun buildCoop(): GlMesh = MeshBuilder().apply {
            // Straw base
            addBox(0f, 0.06f, 0f, 2.3f, 0.12f, 1.9f, 0.62f, 0.52f, 0.26f)
            // Small wooden coop house on back half
            addBox(0f, 0.68f, -0.48f, 1.85f, 1.15f, 0.82f, 0.48f, 0.32f, 0.18f)
            addBox(0f, 1.32f, -0.48f, 2.02f, 0.18f, 1.02f, 0.58f, 0.22f, 0.16f)
            // Front low fence enclosure
            addBox(-1.12f, 0.36f, 0.42f, 0.10f, 0.60f, 1.06f, 0.42f, 0.30f, 0.18f)
            addBox(1.12f, 0.36f, 0.42f, 0.10f, 0.60f, 1.06f, 0.42f, 0.30f, 0.18f)
            addBox(0f, 0.36f, 0.94f, 2.30f, 0.60f, 0.10f, 0.42f, 0.30f, 0.18f)
        }.build()

        fun buildChicken(): GlMesh = MeshBuilder().apply {
            addBox(0f, 0.28f, 0f, 0.24f, 0.22f, 0.32f, 0.92f, 0.90f, 0.84f)
            addBox(0f, 0.44f, 0.16f, 0.14f, 0.16f, 0.16f, 0.95f, 0.92f, 0.86f)
            addBox(0f, 0.44f, 0.26f, 0.06f, 0.06f, 0.08f, 0.96f, 0.62f, 0.14f)
            addBox(0f, 0.54f, 0.16f, 0.06f, 0.08f, 0.10f, 0.86f, 0.18f, 0.18f)
        }.build()

        fun buildFishingDock(): GlMesh = MeshBuilder().apply {
            // Wooden pier deck
            addBox(0f, 0.20f, 0f, 2.4f, 0.18f, 4.6f, 0.44f, 0.31f, 0.19f)
            // Corner pilings
            addCylinder(-1.05f, -1.6f, -1.9f, 0.14f, 2.6f, 6, 0.30f, 0.21f, 0.13f)
            addCylinder(1.05f, -1.6f, -1.9f, 0.14f, 2.6f, 6, 0.30f, 0.21f, 0.13f)
            addCylinder(-1.05f, -1.6f, 1.9f, 0.14f, 2.6f, 6, 0.30f, 0.21f, 0.13f)
            addCylinder(1.05f, -1.6f, 1.9f, 0.14f, 2.6f, 6, 0.30f, 0.21f, 0.13f)
            // Amber lantern marker on lakeward post
            addBox(1.05f, 1.12f, -1.9f, 0.24f, 0.28f, 0.24f, 0.98f, 0.72f, 0.24f)
        }.build()

        fun buildGenerator(): GlMesh = MeshBuilder().apply {
            addBox(0f, 0.48f, 0f, 1.35f, 0.92f, 0.95f, 0.68f, 0.44f, 0.16f)
            addBox(0f, 1.02f, 0f, 1.1f, 0.22f, 0.72f, 0.26f, 0.28f, 0.30f)
            addCylinder(0.45f, 0.95f, 0f, 0.12f, 0.62f, 6, 0.22f, 0.22f, 0.24f)
        }.build()

        fun buildSolarPanel(): GlMesh = MeshBuilder().apply {
            addCylinder(0f, 0f, 0f, 0.12f, 1.0f, 6, 0.42f, 0.44f, 0.46f)
            addBox(0f, 1.12f, 0f, 1.95f, 0.12f, 1.35f, 0.16f, 0.32f, 0.62f)
            addBox(0f, 1.19f, 0f, 1.82f, 0.04f, 0.06f, 0.75f, 0.80f, 0.85f)
        }.build()

        fun buildBattery(): GlMesh = MeshBuilder().apply {
            addBox(0f, 0.62f, 0f, 1.05f, 1.24f, 0.85f, 0.26f, 0.30f, 0.32f)
            addBox(0f, 0.92f, 0.43f, 0.62f, 0.18f, 0.05f, 0.35f, 0.85f, 0.42f)
        }.build()

        fun buildFloodlight(): GlMesh = MeshBuilder().apply {
            addCylinder(0f, 0f, 0f, 0.11f, 2.85f, 6, 0.36f, 0.38f, 0.40f)
            addBox(0f, 2.95f, 0.18f, 0.78f, 0.42f, 0.28f, 0.96f, 0.92f, 0.74f)
        }.build()

        fun buildPickupTruck(): GlMesh = MeshBuilder().apply {
            // Chassis bed
            addBox(0f, 0.75f, -0.25f, 1.95f, 0.78f, 3.9f, 0.48f, 0.32f, 0.22f)
            // Cabin
            addBox(0f, 1.48f, 0.42f, 1.85f, 0.78f, 1.65f, 0.42f, 0.28f, 0.19f)
            // Windshield
            addBox(0f, 1.50f, 1.26f, 1.60f, 0.54f, 0.08f, 0.22f, 0.36f, 0.44f)
            // Headlights
            addBox(-0.66f, 0.78f, 1.72f, 0.34f, 0.22f, 0.08f, 1.0f, 0.92f, 0.64f)
            addBox(0.66f, 0.78f, 1.72f, 0.34f, 0.22f, 0.08f, 1.0f, 0.92f, 0.64f)
            // 4 Wheels
            addBox(-0.96f, 0.36f, 1.05f, 0.32f, 0.72f, 0.72f, 0.14f, 0.14f, 0.15f)
            addBox(0.96f, 0.36f, 1.05f, 0.32f, 0.72f, 0.72f, 0.14f, 0.14f, 0.15f)
            addBox(-0.96f, 0.36f, -1.35f, 0.32f, 0.72f, 0.72f, 0.14f, 0.14f, 0.15f)
            addBox(0.96f, 0.36f, -1.35f, 0.32f, 0.72f, 0.72f, 0.14f, 0.14f, 0.15f)
        }.build()

        fun buildMotorcycle(): GlMesh = MeshBuilder().apply {
            addBox(0f, 0.78f, 0f, 0.46f, 0.52f, 1.65f, 0.68f, 0.28f, 0.18f)
            addBox(0f, 1.16f, 0.55f, 0.92f, 0.10f, 0.12f, 0.22f, 0.22f, 0.24f)
            addBox(0f, 0.38f, 0.85f, 0.24f, 0.70f, 0.70f, 0.14f, 0.14f, 0.15f)
            addBox(0f, 0.38f, -0.82f, 0.26f, 0.70f, 0.70f, 0.14f, 0.14f, 0.15f)
            addBox(0f, 0.98f, 0.88f, 0.20f, 0.20f, 0.08f, 1.0f, 0.92f, 0.64f)
        }.build()

        fun buildQuadruped(r: Float, g: Float, b: Float, bodyLen: Float, bodyH: Float, legH: Float): GlMesh = MeshBuilder().apply {
            addBox(-0.22f, legH * 0.5f, bodyLen * 0.36f, 0.14f, legH, 0.14f, r * 0.85f, g * 0.85f, b * 0.85f)
            addBox(0.22f, legH * 0.5f, bodyLen * 0.36f, 0.14f, legH, 0.14f, r * 0.85f, g * 0.85f, b * 0.85f)
            addBox(-0.22f, legH * 0.5f, -bodyLen * 0.36f, 0.14f, legH, 0.14f, r * 0.85f, g * 0.85f, b * 0.85f)
            addBox(0.22f, legH * 0.5f, -bodyLen * 0.36f, 0.14f, legH, 0.14f, r * 0.85f, g * 0.85f, b * 0.85f)
            addBox(0f, legH + bodyH * 0.45f, 0f, 0.58f, bodyH, bodyLen, r, g, b)
            addBox(0f, legH + bodyH * 0.95f, bodyLen * 0.52f, 0.34f, 0.34f, 0.46f, r * 1.05f, g * 1.05f, b * 1.05f)
        }.build()
    }
}
