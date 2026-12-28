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

/**
 * 11 floats per vertex: pos(3) + normal(3) + color(3) + uv(2)
 */
class GlMesh(data: FloatArray) {
    val vertexCount: Int = data.size / 11
    val buffer: FloatBuffer = ByteBuffer.allocateDirect(data.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(data)
            position(0)
        }
}

class MeshBuilder {
    private val floats = ArrayList<Float>(1536)

    private fun pushVert(
        x: Float, y: Float, z: Float,
        nx: Float, ny: Float, nz: Float,
        r: Float, g: Float, b: Float,
        u: Float = 0f, v: Float = 0f,
    ) {
        floats.add(x); floats.add(y); floats.add(z)
        floats.add(nx); floats.add(ny); floats.add(nz)
        floats.add(r); floats.add(g); floats.add(b)
        floats.add(u); floats.add(v)
    }

    fun addTri(
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        r: Float, g: Float, b: Float,
        u1: Float = 0f, v1: Float = 0f,
        u2: Float = 1f, v2: Float = 0f,
        u3: Float = 0.5f, v3: Float = 1f,
    ) {
        val ux = x2 - x1; val uy = y2 - y1; val uz = z2 - z1
        val vx = x3 - x1; val vy = y3 - y1; val vz = z3 - z1
        var nx = uy * vz - uz * vy
        var ny = uz * vx - ux * vz
        var nz = ux * vy - uy * vx
        val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
        nx /= len; ny /= len; nz /= len
        pushVert(x1, y1, z1, nx, ny, nz, r, g, b, u1, v1)
        pushVert(x2, y2, z2, nx, ny, nz, r, g, b, u2, v2)
        pushVert(x3, y3, z3, nx, ny, nz, r, g, b, u3, v3)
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
        pushVert(x1, y1, z1, nx, ny, nz, r, g, b, 0f, 0f)
        pushVert(x2, y2, z2, nx, ny, nz, r, g, b, 1f, 0f)
        pushVert(x3, y3, z3, nx, ny, nz, r, g, b, 1f, 1f)
        pushVert(x1, y1, z1, nx, ny, nz, r, g, b, 0f, 0f)
        pushVert(x3, y3, z3, nx, ny, nz, r, g, b, 1f, 1f)
        pushVert(x4, y4, z4, nx, ny, nz, r, g, b, 0f, 1f)
    }

    fun addCone(cx: Float, baseY: Float, cz: Float, radius: Float, height: Float, segments: Int, r: Float, g: Float, b: Float) {
        val apexY = baseY + height
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * 6.283185f
            val a1 = ((i + 1).toFloat() / segments) * 6.283185f
            val x0 = cx + cos(a0) * radius; val z0 = cz + sin(a0) * radius
            val x1 = cx + cos(a1) * radius; val z1 = cz + sin(a1) * radius
            addTri(x1, baseY, z1, x0, baseY, z0, cx, apexY, cz, r, g, b, 0f, 0f, 1f, 0f, 0.5f, 1f)
        }
    }

    /** Smoothly shaded tapered cylinder (optionally tilted/curved via top offset). */
    fun addCylinderTapered(
        cx: Float, baseY: Float, cz: Float,
        rBottom: Float, rTop: Float, height: Float,
        segments: Int,
        r: Float, g: Float, b: Float,
        topOffsetX: Float = 0f, topOffsetZ: Float = 0f,
        capTop: Boolean = true,
        capBottom: Boolean = false,
    ) {
        val topY = baseY + height
        for (i in 0 until segments) {
            val t0 = i.toFloat() / segments
            val t1 = (i + 1).toFloat() / segments
            val a0 = t0 * 6.283185f
            val a1 = t1 * 6.283185f
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val bx0 = cx + c0 * rBottom; val bz0 = cz + s0 * rBottom
            val bx1 = cx + c1 * rBottom; val bz1 = cz + s1 * rBottom
            val tx0 = cx + topOffsetX + c0 * rTop; val tz0 = cz + topOffsetZ + s0 * rTop
            val tx1 = cx + topOffsetX + c1 * rTop; val tz1 = cz + topOffsetZ + s1 * rTop
            val nySlope = ((rBottom - rTop) / height.coerceAtLeast(0.01f)).coerceIn(-0.6f, 0.6f)
            val nl0 = sqrt(1f + nySlope * nySlope)
            val nx0 = c0 / nl0; val nz0 = s0 / nl0; val ny0 = nySlope / nl0
            val nx1 = c1 / nl0; val nz1 = s1 / nl0

            pushVert(bx0, baseY, bz0, nx0, ny0, nz0, r * 0.9f, g * 0.9f, b * 0.9f, t0, 0f)
            pushVert(bx1, baseY, bz1, nx1, ny0, nz1, r * 0.9f, g * 0.9f, b * 0.9f, t1, 0f)
            pushVert(tx1, topY, tz1, nx1, ny0, nz1, (r * 1.06f).coerceAtMost(1f), (g * 1.06f).coerceAtMost(1f), (b * 1.06f).coerceAtMost(1f), t1, 1f)

            pushVert(bx0, baseY, bz0, nx0, ny0, nz0, r * 0.9f, g * 0.9f, b * 0.9f, t0, 0f)
            pushVert(tx1, topY, tz1, nx1, ny0, nz1, (r * 1.06f).coerceAtMost(1f), (g * 1.06f).coerceAtMost(1f), (b * 1.06f).coerceAtMost(1f), t1, 1f)
            pushVert(tx0, topY, tz0, nx0, ny0, nz0, (r * 1.06f).coerceAtMost(1f), (g * 1.06f).coerceAtMost(1f), (b * 1.06f).coerceAtMost(1f), t0, 1f)

            if (capTop && rTop > 0.005f) {
                addTri(cx + topOffsetX, topY, cz + topOffsetZ, tx1, topY, tz1, tx0, topY, tz0, (r * 1.08f).coerceAtMost(1f), (g * 1.08f).coerceAtMost(1f), (b * 1.08f).coerceAtMost(1f))
            }
            if (capBottom && rBottom > 0.005f) {
                addTri(cx, baseY, cz, bx0, baseY, bz0, bx1, baseY, bz1, r * 0.7f, g * 0.7f, b * 0.7f)
            }
        }
    }

    fun addCylinder(cx: Float, baseY: Float, cz: Float, radius: Float, height: Float, segments: Int, r: Float, g: Float, b: Float) {
        addCylinderTapered(cx, baseY, cz, radius, radius, height, segments, r, g, b, capTop = true)
    }

    /** Horizontal cylinder along X axis (used for smooth rounded wheels/tires & axles). */
    fun addWheelX(cx: Float, cy: Float, cz: Float, radius: Float, width: Float, segments: Int, r: Float, g: Float, b: Float) {
        val hx = width * 0.5f
        for (i in 0 until segments) {
            val t0 = i.toFloat() / segments
            val t1 = (i + 1).toFloat() / segments
            val a0 = t0 * 6.283185f; val a1 = t1 * 6.283185f
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val y0 = cy + c0 * radius; val z0 = cz + s0 * radius
            val y1 = cy + c1 * radius; val z1 = cz + s1 * radius
            // Tread
            pushVert(cx - hx, y0, z0, 0f, c0, s0, r, g, b, t0, 0f)
            pushVert(cx + hx, y0, z0, 0f, c0, s0, r, g, b, t0, 1f)
            pushVert(cx + hx, y1, z1, 0f, c1, s1, r, g, b, t1, 1f)
            pushVert(cx - hx, y0, z0, 0f, c0, s0, r, g, b, t0, 0f)
            pushVert(cx + hx, y1, z1, 0f, c1, s1, r, g, b, t1, 1f)
            pushVert(cx - hx, y1, z1, 0f, c1, s1, r, g, b, t1, 0f)
            // Sidewalls + subtle metallic rim center
            pushVert(cx + hx, cy, cz, 1f, 0f, 0f, 0.55f, 0.56f, 0.58f, 0.5f, 0.5f)
            pushVert(cx + hx, y1, z1, 1f, 0f, 0f, r * 0.9f, g * 0.9f, b * 0.9f, c1 * 0.5f + 0.5f, s1 * 0.5f + 0.5f)
            pushVert(cx + hx, y0, z0, 1f, 0f, 0f, r * 0.9f, g * 0.9f, b * 0.9f, c0 * 0.5f + 0.5f, s0 * 0.5f + 0.5f)
            pushVert(cx - hx, cy, cz, -1f, 0f, 0f, 0.55f, 0.56f, 0.58f, 0.5f, 0.5f)
            pushVert(cx - hx, y0, z0, -1f, 0f, 0f, r * 0.9f, g * 0.9f, b * 0.9f, c0 * 0.5f + 0.5f, s0 * 0.5f + 0.5f)
            pushVert(cx - hx, y1, z1, -1f, 0f, 0f, r * 0.9f, g * 0.9f, b * 0.9f, c1 * 0.5f + 0.5f, s1 * 0.5f + 0.5f)
        }
    }

    /** Smoothly shaded ellipsoid/organic boulder with optional deterministic surface displacement. */
    fun addEllipsoid(
        cx: Float, cy: Float, cz: Float,
        rx: Float, ry: Float, rz: Float,
        stacks: Int, slices: Int,
        r: Float, g: Float, b: Float,
        displaceAmp: Float = 0f,
        seedPhase: Float = 0f,
    ) {
        fun vert(phi: Float, theta: Float): FloatArray {
            val sp = sin(phi); val cp = cos(phi)
            val ct = cos(theta); val st = sin(theta)
            val nx = sp * ct
            val ny = cp
            val nz = sp * st
            val wobble = if (displaceAmp > 0f) {
                1f + displaceAmp * (
                    sin(nx * 3.7f + seedPhase) * cos(nz * 4.1f - seedPhase * 0.6f) * 0.65f +
                        sin(ny * 5.3f + nx * 2.1f) * 0.35f
                    )
            } else 1f
            return floatArrayOf(
                cx + nx * rx * wobble,
                cy + ny * ry * wobble,
                cz + nz * rz * wobble,
                nx, ny, nz,
            )
        }
        for (st in 0 until stacks) {
            val p0 = (st.toFloat() / stacks) * 3.141593f
            val p1 = ((st + 1).toFloat() / stacks) * 3.141593f
            val v0 = st.toFloat() / stacks
            val v1 = (st + 1).toFloat() / stacks
            for (sl in 0 until slices) {
                val u0 = sl.toFloat() / slices
                val u1 = (sl + 1).toFloat() / slices
                val t0 = u0 * 6.283185f
                val t1 = u1 * 6.283185f
                val a = vert(p0, t0); val bPt = vert(p1, t0)
                val c = vert(p1, t1); val d = vert(p0, t1)
                val shade0 = (0.86f + a[4] * 0.16f).coerceIn(0.65f, 1.12f)
                val shade1 = (0.86f + bPt[4] * 0.16f).coerceIn(0.65f, 1.12f)
                pushVert(a[0], a[1], a[2], a[3], a[4], a[5], (r * shade0).coerceAtMost(1f), (g * shade0).coerceAtMost(1f), (b * shade0).coerceAtMost(1f), u0, v0)
                pushVert(c[0], c[1], c[2], c[3], c[4], c[5], (r * shade1).coerceAtMost(1f), (g * shade1).coerceAtMost(1f), (b * shade1).coerceAtMost(1f), u1, v1)
                pushVert(bPt[0], bPt[1], bPt[2], bPt[3], bPt[4], bPt[5], (r * shade1).coerceAtMost(1f), (g * shade1).coerceAtMost(1f), (b * shade1).coerceAtMost(1f), u0, v1)

                pushVert(a[0], a[1], a[2], a[3], a[4], a[5], (r * shade0).coerceAtMost(1f), (g * shade0).coerceAtMost(1f), (b * shade0).coerceAtMost(1f), u0, v0)
                pushVert(d[0], d[1], d[2], d[3], d[4], d[5], (r * shade0).coerceAtMost(1f), (g * shade0).coerceAtMost(1f), (b * shade0).coerceAtMost(1f), u1, v0)
                pushVert(c[0], c[1], c[2], c[3], c[4], c[5], (r * shade1).coerceAtMost(1f), (g * shade1).coerceAtMost(1f), (b * shade1).coerceAtMost(1f), u1, v1)
            }
        }
    }

    /** Organic tapered vertical capsule centered horizontally at (cx, cz), base at y0, height h. */
    fun addCapsuleLimb(cx: Float, y0: Float, cz: Float, rBot: Float, rTop: Float, h: Float, r: Float, g: Float, b: Float) {
        addCylinderTapered(cx, y0, cz, rBot, rTop, h, 8, r, g, b, capTop = false)
        addEllipsoid(cx, y0 + h, cz, rTop, rTop * 0.9f, rTop, 3, 8, (r * 1.05f).coerceAtMost(1f), (g * 1.05f).coerceAtMost(1f), (b * 1.05f).coerceAtMost(1f))
        addEllipsoid(cx, y0, cz, rBot, rBot * 0.85f, rBot, 3, 8, r * 0.9f, g * 0.9f, b * 0.9f)
    }

    fun build(): GlMesh = GlMesh(floats.toFloatArray())

    companion object {
        /** Inverted hemisphere dome for atmospheric sky, sun disc, moon, and drifting clouds. */
        fun buildSkyDome(radius: Float = 138f, stacks: Int = 10, slices: Int = 20): GlMesh = MeshBuilder().apply {
            for (st in 0 until stacks) {
                val p0 = (st.toFloat() / stacks) * 1.62f
                val p1 = ((st + 1).toFloat() / stacks) * 1.62f
                for (sl in 0 until slices) {
                    val t0 = (sl.toFloat() / slices) * 6.283185f
                    val t1 = ((sl + 1).toFloat() / slices) * 6.283185f
                    val x00 = sin(p0) * cos(t0) * radius; val y00 = cos(p0) * radius; val z00 = sin(p0) * sin(t0) * radius
                    val x10 = sin(p1) * cos(t0) * radius; val y10 = cos(p1) * radius; val z10 = sin(p1) * sin(t0) * radius
                    val x11 = sin(p1) * cos(t1) * radius; val y11 = cos(p1) * radius; val z11 = sin(p1) * sin(t1) * radius
                    val x01 = sin(p0) * cos(t1) * radius; val y01 = cos(p0) * radius; val z01 = sin(p0) * sin(t1) * radius
                    // Wound inward so back-face culling keeps inside visible
                    pushVert(x00, y00, z00, 0f, -1f, 0f, 1f, 1f, 1f)
                    pushVert(x10, y10, z10, 0f, -1f, 0f, 1f, 1f, 1f)
                    pushVert(x11, y11, z11, 0f, -1f, 0f, 1f, 1f, 1f)
                    pushVert(x00, y00, z00, 0f, -1f, 0f, 1f, 1f, 1f)
                    pushVert(x11, y11, z11, 0f, -1f, 0f, 1f, 1f, 1f)
                    pushVert(x01, y01, z01, 0f, -1f, 0f, 1f, 1f, 1f)
                }
            }
        }.build()

        /** Builds a seamless 48x48m deterministic terrain chunk at grid coord (cx, cz). */
        fun buildTerrainChunk(seed: Long, cx: Int, cz: Int, subdivisions: Int = 14): GlMesh {
            val mb = MeshBuilder()
            val size = WorldGenerator.CHUNK_SIZE
            val step = size / subdivisions
            val startX = cx * size
            val startZ = cz * size

            fun sampleColor(x: Float, z: Float, y: Float): FloatArray {
                val biome = WorldGenerator.biomeAt(x, z, seed)
                val roadDist = abs(x - WorldGenerator.roadCenterX(z, seed))
                if (roadDist < 3.8f) {
                    return if (roadDist < 0.22f && (abs(z.toInt()) % 5 < 2)) {
                        floatArrayOf(0.84f, 0.64f, 0.22f)
                    } else {
                        floatArrayOf(0.24f, 0.25f, 0.26f)
                    }
                }
                if (y < WorldGenerator.WATER_LEVEL + 0.35f) return floatArrayOf(0.38f, 0.33f, 0.24f)
                val noise = (sin(x * 0.22f) * cos(z * 0.19f)) * 0.05f
                return when (biome) {
                    BiomeType.FOREST -> floatArrayOf((0.30f + noise).coerceIn(0f, 1f), (0.37f + noise).coerceIn(0f, 1f), (0.21f + noise * 0.5f).coerceIn(0f, 1f))
                    BiomeType.RUINS -> floatArrayOf((0.40f + noise).coerceIn(0f, 1f), (0.37f + noise).coerceIn(0f, 1f), (0.30f + noise).coerceIn(0f, 1f))
                    BiomeType.RAD_ZONE -> floatArrayOf((0.42f + noise).coerceIn(0f, 1f), (0.45f + noise).coerceIn(0f, 1f), (0.21f + noise * 0.5f).coerceIn(0f, 1f))
                    BiomeType.FARM -> floatArrayOf((0.45f + noise).coerceIn(0f, 1f), (0.39f + noise).coerceIn(0f, 1f), (0.22f + noise * 0.5f).coerceIn(0f, 1f))
                    BiomeType.MILITARY -> floatArrayOf((0.35f + noise).coerceIn(0f, 1f), (0.36f + noise).coerceIn(0f, 1f), (0.32f + noise).coerceIn(0f, 1f))
                    BiomeType.GAS_STATION -> floatArrayOf((0.34f + noise).coerceIn(0f, 1f), (0.32f + noise).coerceIn(0f, 1f), (0.28f + noise).coerceIn(0f, 1f))
                    BiomeType.VILLAGE -> floatArrayOf((0.42f + noise).coerceIn(0f, 1f), (0.38f + noise).coerceIn(0f, 1f), (0.25f + noise).coerceIn(0f, 1f))
                    BiomeType.MOUNTAIN -> floatArrayOf((0.48f + noise).coerceIn(0f, 1f), (0.45f + noise).coerceIn(0f, 1f), (0.40f + noise).coerceIn(0f, 1f))
                    BiomeType.LAKE -> floatArrayOf(0.32f, 0.33f, 0.24f)
                    BiomeType.ROAD -> floatArrayOf(0.28f, 0.28f, 0.27f)
                    BiomeType.HOSPITAL -> floatArrayOf((0.39f + noise).coerceIn(0f, 1f), (0.43f + noise).coerceIn(0f, 1f), (0.42f + noise).coerceIn(0f, 1f))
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
                val z0 = startZ + iz * step
                val z1 = z0 + step
                for (ix in 0 until subdivisions) {
                    val x0 = startX + ix * step
                    val x1 = x0 + step
                    val y00 = WorldGenerator.heightAt(x0, z0, seed); val n00 = sampleNormal(x0, z0); val c00 = sampleColor(x0, z0, y00)
                    val y10 = WorldGenerator.heightAt(x1, z0, seed); val n10 = sampleNormal(x1, z0); val c10 = sampleColor(x1, z0, y10)
                    val y01 = WorldGenerator.heightAt(x0, z1, seed); val n01 = sampleNormal(x0, z1); val c01 = sampleColor(x0, z1, y01)
                    val y11 = WorldGenerator.heightAt(x1, z1, seed); val n11 = sampleNormal(x1, z1); val c11 = sampleColor(x1, z1, y11)
                    mb.pushVert(x0, y00, z0, n00[0], n00[1], n00[2], c00[0], c00[1], c00[2], x0 * 0.14f, z0 * 0.14f)
                    mb.pushVert(x0, y01, z1, n01[0], n01[1], n01[2], c01[0], c01[1], c01[2], x0 * 0.14f, z1 * 0.14f)
                    mb.pushVert(x1, y11, z1, n11[0], n11[1], n11[2], c11[0], c11[1], c11[2], x1 * 0.14f, z1 * 0.14f)
                    mb.pushVert(x0, y00, z0, n00[0], n00[1], n00[2], c00[0], c00[1], c00[2], x0 * 0.14f, z0 * 0.14f)
                    mb.pushVert(x1, y11, z1, n11[0], n11[1], n11[2], c11[0], c11[1], c11[2], x1 * 0.14f, z1 * 0.14f)
                    mb.pushVert(x1, y10, z0, n10[0], n10[1], n10[2], c10[0], c10[1], c10[2], x1 * 0.14f, z0 * 0.14f)
                }
            }
            return mb.build()
        }

        /** Deterministic swaying dry-grass tuft clusters per chunk to break flat ground silhouettes. */
        fun buildGrassChunk(seed: Long, cx: Int, cz: Int, count: Int = 52): GlMesh? {
            val mb = MeshBuilder()
            val size = WorldGenerator.CHUNK_SIZE
            val startX = cx * size
            val startZ = cz * size
            var h = seed xor (cx * 73856093L) xor (cz * 19349663L)
            fun nextF(): Float {
                h = h * 6364136223846793005L + 1442695040888963407L
                return ((h ushr 33) and 0x7FFFFFL).toFloat() / 0x7FFFFFL.toFloat()
            }
            var added = 0
            repeat(count) {
                val gx = startX + nextF() * size
                val gz = startZ + nextF() * size
                val gy = WorldGenerator.heightAt(gx, gz, seed)
                if (gy < WorldGenerator.WATER_LEVEL + 0.45f) return@repeat
                if (abs(gx - WorldGenerator.roadCenterX(gz, seed)) < 4.5f) return@repeat
                val biome = WorldGenerator.biomeAt(gx, gz, seed)
                if (biome == BiomeType.MILITARY || biome == BiomeType.HOSPITAL) return@repeat
                val tall = 0.42f + nextF() * 0.48f
                val w = 0.24f + nextF() * 0.18f
                val (r, g, b) = when (biome) {
                    BiomeType.RAD_ZONE -> Triple(0.56f, 0.58f, 0.22f)
                    BiomeType.FARM -> Triple(0.64f, 0.54f, 0.22f)
                    else -> Triple(0.36f + nextF() * 0.18f, 0.42f + nextF() * 0.12f, 0.18f)
                }
                val yaw = nextF() * 3.1415f
                val c = cos(yaw) * w; val s = sin(yaw) * w
                // Two crossed tapered blades (double-sided)
                mb.pushVert(gx - c, gy, gz - s, 0f, 1f, 0f, r * 0.72f, g * 0.72f, b * 0.72f, 0f, 0f)
                mb.pushVert(gx + c, gy, gz + s, 0f, 1f, 0f, r * 0.72f, g * 0.72f, b * 0.72f, 1f, 0f)
                mb.pushVert(gx + s * 0.2f, gy + tall, gz - c * 0.2f, 0f, 1f, 0f, r, g, b, 0.5f, 1f)
                mb.pushVert(gx + c, gy, gz + s, 0f, 1f, 0f, r * 0.72f, g * 0.72f, b * 0.72f, 0f, 0f)
                mb.pushVert(gx - c, gy, gz - s, 0f, 1f, 0f, r * 0.72f, g * 0.72f, b * 0.72f, 1f, 0f)
                mb.pushVert(gx + s * 0.2f, gy + tall, gz - c * 0.2f, 0f, 1f, 0f, r, g, b, 0.5f, 1f)

                mb.pushVert(gx - s, gy, gz + c, 0f, 1f, 0f, r * 0.72f, g * 0.72f, b * 0.72f, 0f, 0f)
                mb.pushVert(gx + s, gy, gz - c, 0f, 1f, 0f, r * 0.72f, g * 0.72f, b * 0.72f, 1f, 0f)
                mb.pushVert(gx - c * 0.15f, gy + tall * 0.9f, gz - s * 0.15f, 0f, 1f, 0f, r * 1.05f, g * 1.05f, b, 0.5f, 1f)
                mb.pushVert(gx + s, gy, gz - c, 0f, 1f, 0f, r * 0.72f, g * 0.72f, b * 0.72f, 0f, 0f)
                mb.pushVert(gx - s, gy, gz + c, 0f, 1f, 0f, r * 0.72f, g * 0.72f, b * 0.72f, 1f, 0f)
                mb.pushVert(gx - c * 0.15f, gy + tall * 0.9f, gz - s * 0.15f, 0f, 1f, 0f, r * 1.05f, g * 1.05f, b, 0.5f, 1f)
                added++
            }
            return if (added > 0) mb.build() else null
        }

        fun buildWaterPlane(): GlMesh = MeshBuilder().apply {
            val y = WorldGenerator.WATER_LEVEL
            val cx = -36f; val cz = -34f; val rad = 29f; val seg = 24
            for (i in 0 until seg) {
                val a0 = (i.toFloat() / seg) * 6.283185f
                val a1 = ((i + 1).toFloat() / seg) * 6.283185f
                val x0 = cx + cos(a0) * rad; val z0 = cz + sin(a0) * rad
                val x1 = cx + cos(a1) * rad; val z1 = cz + sin(a1) * rad
                pushVert(cx, y, cz, 0f, 1f, 0f, 0.16f, 0.42f, 0.48f, 0.5f, 0.5f)
                pushVert(x1, y, z1, 0f, 1f, 0f, 0.22f, 0.50f, 0.52f, cos(a1) * 0.5f + 0.5f, sin(a1) * 0.5f + 0.5f)
                pushVert(x0, y, z0, 0f, 1f, 0f, 0.22f, 0.50f, 0.52f, cos(a0) * 0.5f + 0.5f, sin(a0) * 0.5f + 0.5f)
            }
        }.build()

        fun buildUnitBox(r: Float, g: Float, b: Float): GlMesh = MeshBuilder().apply {
            addBox(0f, 0.5f, 0f, 1f, 1f, 1f, r, g, b)
        }.build()

        /** Rounded capsule unit primitive centered at (0, 0.5, 0) height 1, used for organic humanoid limbs/torsos. */
        fun buildOrganicTorso(r: Float, g: Float, b: Float): GlMesh = MeshBuilder().apply {
            addEllipsoid(0f, 0.52f, 0f, 0.50f, 0.52f, 0.46f, 5, 10, r, g, b)
            // Collar/shoulder mantle
            addEllipsoid(0f, 0.88f, 0f, 0.58f, 0.18f, 0.42f, 4, 10, r * 0.92f, g * 0.92f, b * 0.92f)
        }.build()

        fun buildOrganicLimb(r: Float, g: Float, b: Float): GlMesh = MeshBuilder().apply {
            addCylinderTapered(0f, 0.08f, 0f, 0.38f, 0.48f, 0.84f, 8, r, g, b, capTop = false)
            addEllipsoid(0f, 0.92f, 0f, 0.48f, 0.16f, 0.48f, 3, 8, (r * 1.04f).coerceAtMost(1f), (g * 1.04f).coerceAtMost(1f), (b * 1.04f).coerceAtMost(1f))
            addEllipsoid(0f, 0.08f, 0f, 0.38f, 0.14f, 0.42f, 3, 8, r * 0.82f, g * 0.82f, b * 0.82f)
        }.build()

        fun buildOrganicHead(r: Float, g: Float, b: Float): GlMesh = MeshBuilder().apply {
            addEllipsoid(0f, 0.5f, 0f, 0.48f, 0.54f, 0.50f, 5, 10, r, g, b)
        }.build()

        fun buildBackpack(): GlMesh = MeshBuilder().apply {
            addEllipsoid(0f, 0.5f, 0f, 0.48f, 0.52f, 0.44f, 4, 8, 0.38f, 0.31f, 0.20f)
            // Rolled bedroll across top
            addWheelX(0f, 1.04f, 0f, 0.19f, 0.96f, 8, 0.46f, 0.38f, 0.26f)
        }.build()

        fun buildTree(): GlMesh = MeshBuilder().apply {
            // Curved tapered organic bark trunk + flared root base
            addCylinderTapered(0f, 0f, 0f, 0.40f, 0.22f, 2.0f, 8, 0.34f, 0.24f, 0.16f, topOffsetX = 0.14f, topOffsetZ = -0.06f)
            addCylinderTapered(0.14f, 1.9f, -0.06f, 0.22f, 0.12f, 1.8f, 7, 0.32f, 0.22f, 0.14f, topOffsetX = -0.10f, topOffsetZ = 0.08f)
            // Main organic branches
            addCylinderTapered(0.10f, 2.2f, -0.04f, 0.10f, 0.04f, 1.1f, 6, 0.30f, 0.21f, 0.13f, topOffsetX = 0.72f, topOffsetZ = 0.32f)
            addCylinderTapered(0.06f, 2.5f, 0f, 0.09f, 0.04f, 0.95f, 6, 0.30f, 0.21f, 0.13f, topOffsetX = -0.68f, topOffsetZ = -0.28f)
            // Layered soft organic foliage clusters (textured with foliage map + wind sway)
            addEllipsoid(0.02f, 4.0f, 0.02f, 1.45f, 1.12f, 1.38f, 5, 10, 0.26f, 0.38f, 0.18f, displaceAmp = 0.14f, seedPhase = 0.5f)
            addEllipsoid(0.86f, 3.35f, 0.38f, 0.98f, 0.78f, 0.92f, 4, 8, 0.30f, 0.42f, 0.19f, displaceAmp = 0.16f, seedPhase = 1.9f)
            addEllipsoid(-0.78f, 3.45f, -0.32f, 0.92f, 0.72f, 0.95f, 4, 8, 0.22f, 0.34f, 0.16f, displaceAmp = 0.16f, seedPhase = 3.2f)
            addEllipsoid(0.12f, 4.85f, -0.10f, 0.85f, 0.68f, 0.82f, 4, 8, 0.32f, 0.45f, 0.20f, displaceAmp = 0.14f, seedPhase = 4.4f)
        }.build()

        fun buildRock(): GlMesh = MeshBuilder().apply {
            addEllipsoid(0f, 0.46f, 0f, 0.98f, 0.64f, 0.86f, 5, 9, 0.48f, 0.45f, 0.41f, displaceAmp = 0.18f, seedPhase = 1.1f)
            addEllipsoid(0.56f, 0.28f, 0.44f, 0.52f, 0.38f, 0.46f, 4, 7, 0.42f, 0.40f, 0.36f, displaceAmp = 0.16f, seedPhase = 2.7f)
            addEllipsoid(-0.48f, 0.24f, -0.38f, 0.44f, 0.32f, 0.40f, 4, 7, 0.44f, 0.42f, 0.37f, displaceAmp = 0.15f, seedPhase = 4.0f)
        }.build()

        fun buildScrap(): GlMesh = MeshBuilder().apply {
            // Rusted axle, gear rim & bent sheet metal
            addWheelX(-0.18f, 0.34f, 0.10f, 0.32f, 0.16f, 10, 0.54f, 0.34f, 0.22f)
            addCylinderTapered(0.28f, 0.04f, -0.18f, 0.26f, 0.22f, 0.46f, 8, 0.48f, 0.42f, 0.36f, topOffsetX = 0.18f, topOffsetZ = 0.12f)
            addBox(0.02f, 0.18f, 0.24f, 0.88f, 0.12f, 0.36f, 0.58f, 0.36f, 0.22f)
        }.build()

        fun buildBerryBush(): GlMesh = MeshBuilder().apply {
            addEllipsoid(0f, 0.42f, 0f, 0.68f, 0.52f, 0.64f, 4, 8, 0.24f, 0.40f, 0.19f, displaceAmp = 0.18f, seedPhase = 0.8f)
            addEllipsoid(0.32f, 0.32f, 0.24f, 0.42f, 0.34f, 0.40f, 3, 7, 0.27f, 0.44f, 0.21f, displaceAmp = 0.15f, seedPhase = 2.2f)
            addEllipsoid(-0.26f, 0.58f, 0.38f, 0.09f, 0.09f, 0.09f, 3, 6, 0.86f, 0.20f, 0.22f)
            addEllipsoid(0.30f, 0.52f, 0.28f, 0.08f, 0.08f, 0.08f, 3, 6, 0.86f, 0.20f, 0.22f)
            addEllipsoid(0.04f, 0.72f, -0.22f, 0.09f, 0.09f, 0.09f, 3, 6, 0.86f, 0.20f, 0.22f)
        }.build()

        fun buildCrate(): GlMesh = MeshBuilder().apply {
            addBox(0f, 0.46f, 0f, 1.06f, 0.92f, 1.06f, 0.54f, 0.38f, 0.22f)
            // Reinforced steel corner slats
            addBox(0f, 0.94f, 0f, 1.12f, 0.08f, 1.12f, 0.32f, 0.34f, 0.33f)
            addBox(0f, 0.06f, 0f, 1.12f, 0.10f, 1.12f, 0.32f, 0.34f, 0.33f)
            addBox(0f, 0.50f, 0.54f, 0.98f, 0.14f, 0.05f, 0.84f, 0.62f, 0.20f)
        }.build()

        fun buildTechCache(): GlMesh = MeshBuilder().apply {
            addBox(0f, 0.38f, 0f, 1.16f, 0.76f, 0.86f, 0.26f, 0.30f, 0.32f)
            addCylinderTapered(0f, 0.76f, 0f, 0.44f, 0.38f, 0.10f, 8, 0.34f, 0.38f, 0.40f)
            addBox(0f, 0.54f, 0.44f, 0.56f, 0.14f, 0.05f, 0.28f, 0.86f, 0.92f)
            addCylinder(0.42f, 0.74f, -0.22f, 0.04f, 0.52f, 6, 0.62f, 0.64f, 0.66f)
        }.build()

        fun buildWaterBarrel(): GlMesh = MeshBuilder().apply {
            addCylinder(0f, 0f, 0f, 0.48f, 1.24f, 12, 0.22f, 0.46f, 0.60f)
            // Raised stiffening ribs
            addCylinder(0f, 0.34f, 0f, 0.51f, 0.06f, 12, 0.18f, 0.36f, 0.48f)
            addCylinder(0f, 0.86f, 0f, 0.51f, 0.06f, 12, 0.18f, 0.36f, 0.48f)
        }.build()

        fun buildFuelDrum(): GlMesh = MeshBuilder().apply {
            addCylinder(0f, 0f, 0f, 0.48f, 1.24f, 12, 0.68f, 0.24f, 0.18f)
            addCylinder(0f, 0.40f, 0f, 0.51f, 0.08f, 12, 0.88f, 0.68f, 0.22f)
            addCylinder(0f, 0.84f, 0f, 0.51f, 0.06f, 12, 0.42f, 0.18f, 0.14f)
        }.build()

        fun buildHerb(): GlMesh = MeshBuilder().apply {
            for (i in 0 until 5) {
                val a = i * 1.256f
                addEllipsoid(cos(a) * 0.26f, 0.22f, sin(a) * 0.26f, 0.20f, 0.30f, 0.18f, 3, 6, 0.34f, 0.66f, 0.26f)
            }
            addEllipsoid(0f, 0.48f, 0f, 0.14f, 0.14f, 0.14f, 3, 6, 0.88f, 0.82f, 0.34f)
        }.build()

        fun buildTent(): GlMesh = MeshBuilder().apply {
            // Sloped canvas A-frame shelter with soft rounded ridge & guy poles
            addTri(-1.6f, 0f, -1.9f, 1.6f, 0f, -1.9f, 0f, 1.92f, -1.9f, 0.46f, 0.40f, 0.28f)
            addTri(1.6f, 0f, 1.9f, -1.6f, 0f, 1.9f, 0f, 1.92f, 1.9f, 0.24f, 0.21f, 0.16f)
            addTri(-1.6f, 0f, 1.9f, -1.6f, 0f, -1.9f, 0f, 1.92f, -1.9f, 0.52f, 0.46f, 0.32f)
            addTri(-1.6f, 0f, 1.9f, 0f, 1.92f, -1.9f, 0f, 1.92f, 1.9f, 0.52f, 0.46f, 0.32f)
            addTri(1.6f, 0f, -1.9f, 1.6f, 0f, 1.9f, 0f, 1.92f, 1.9f, 0.44f, 0.39f, 0.27f)
            addTri(1.6f, 0f, -1.9f, 0f, 1.92f, 1.9f, 0f, 1.92f, -1.9f, 0.44f, 0.39f, 0.27f)
            // Wooden ridge pole
            addCylinder(0f, 0f, 1.88f, 0.08f, 1.96f, 6, 0.32f, 0.22f, 0.14f)
            addCylinder(0f, 0f, -1.88f, 0.08f, 1.96f, 6, 0.32f, 0.22f, 0.14f)
        }.build()

        fun buildWall(): GlMesh = MeshBuilder().apply {
            // Palisade posts with tapered tops + horizontal crossbeams
            for (i in -3..3) {
                addCylinderTapered(i * 0.42f, 0f, 0f, 0.21f, 0.16f, 2.25f + (i % 2) * 0.16f, 7, 0.42f, 0.30f, 0.18f)
            }
            addBox(0f, 0.68f, 0.18f, 3.05f, 0.22f, 0.12f, 0.32f, 0.22f, 0.14f)
            addBox(0f, 1.62f, 0.18f, 3.05f, 0.22f, 0.12f, 0.32f, 0.22f, 0.14f)
        }.build()

        fun buildCampfireBase(): GlMesh = MeshBuilder().apply {
            for (i in 0 until 9) {
                val a = (i / 9f) * 6.283185f
                addEllipsoid(cos(a) * 0.72f, 0.16f, sin(a) * 0.72f, 0.24f, 0.18f, 0.22f, 3, 6, 0.44f, 0.41f, 0.38f)
            }
            addCylinderTapered(-0.45f, 0.10f, 0f, 0.12f, 0.10f, 0.9f, 6, 0.34f, 0.22f, 0.12f, topOffsetX = 0.85f)
            addCylinderTapered(0f, 0.10f, -0.45f, 0.12f, 0.10f, 0.9f, 6, 0.30f, 0.20f, 0.11f, topOffsetZ = 0.85f)
        }.build()

        fun buildFlame(): GlMesh = MeshBuilder().apply {
            addCone(0f, 0.24f, 0f, 0.40f, 1.15f, 7, 1.0f, 0.56f, 0.14f)
            addCone(0f, 0.34f, 0f, 0.22f, 0.76f, 6, 1.0f, 0.88f, 0.34f)
        }.build()

        fun buildWaterCollector(): GlMesh = MeshBuilder().apply {
            for (ox in listOf(-0.6f, 0.6f)) {
                for (oz in listOf(-0.6f, 0.6f)) {
                    addCylinder(ox, 0f, oz, 0.08f, 1.65f, 6, 0.38f, 0.28f, 0.18f)
                }
            }
            addCylinderTapered(0f, 1.38f, 0f, 0.24f, 0.95f, 0.46f, 10, 0.48f, 0.54f, 0.58f)
            addCylinder(0f, 0.02f, 0f, 0.48f, 0.88f, 10, 0.22f, 0.52f, 0.66f)
        }.build()

        fun buildFarmPlot(): GlMesh = MeshBuilder().apply {
            addBox(0f, 0.12f, 0f, 2.25f, 0.24f, 2.25f, 0.36f, 0.25f, 0.15f)
            addBox(0f, 0.22f, 0f, 1.98f, 0.08f, 1.98f, 0.26f, 0.18f, 0.11f)
        }.build()

        fun buildCropSprout(): GlMesh = MeshBuilder().apply {
            addEllipsoid(-0.45f, 0.42f, -0.4f, 0.28f, 0.36f, 0.28f, 3, 6, 0.32f, 0.66f, 0.22f)
            addEllipsoid(0.45f, 0.42f, -0.4f, 0.28f, 0.36f, 0.28f, 3, 6, 0.32f, 0.66f, 0.22f)
            addEllipsoid(-0.45f, 0.42f, 0.4f, 0.28f, 0.36f, 0.28f, 3, 6, 0.32f, 0.66f, 0.22f)
            addEllipsoid(0.45f, 0.42f, 0.4f, 0.28f, 0.36f, 0.28f, 3, 6, 0.32f, 0.66f, 0.22f)
        }.build()

        fun buildCoop(): GlMesh = MeshBuilder().apply {
            addBox(0f, 0.06f, 0f, 2.3f, 0.12f, 1.9f, 0.62f, 0.52f, 0.26f)
            addBox(0f, 0.68f, -0.48f, 1.85f, 1.15f, 0.82f, 0.48f, 0.32f, 0.18f)
            addBox(0f, 1.32f, -0.48f, 2.02f, 0.18f, 1.02f, 0.58f, 0.22f, 0.16f)
            addBox(-1.12f, 0.36f, 0.42f, 0.10f, 0.60f, 1.06f, 0.42f, 0.30f, 0.18f)
            addBox(1.12f, 0.36f, 0.42f, 0.10f, 0.60f, 1.06f, 0.42f, 0.30f, 0.18f)
            addBox(0f, 0.36f, 0.94f, 2.30f, 0.60f, 0.10f, 0.42f, 0.30f, 0.18f)
        }.build()

        fun buildChicken(): GlMesh = MeshBuilder().apply {
            addEllipsoid(0f, 0.28f, 0f, 0.14f, 0.13f, 0.19f, 3, 7, 0.92f, 0.90f, 0.84f)
            addEllipsoid(0f, 0.44f, 0.15f, 0.08f, 0.09f, 0.09f, 3, 6, 0.95f, 0.92f, 0.86f)
            addCone(0f, 0.44f, 0.25f, 0.03f, 0.07f, 5, 0.96f, 0.62f, 0.14f)
        }.build()

        fun buildFishingDock(): GlMesh = MeshBuilder().apply {
            addBox(0f, 0.20f, 0f, 2.4f, 0.18f, 4.6f, 0.44f, 0.31f, 0.19f)
            addCylinder(-1.05f, -1.6f, -1.9f, 0.14f, 2.6f, 8, 0.30f, 0.21f, 0.13f)
            addCylinder(1.05f, -1.6f, -1.9f, 0.14f, 2.6f, 8, 0.30f, 0.21f, 0.13f)
            addCylinder(-1.05f, -1.6f, 1.9f, 0.14f, 2.6f, 8, 0.30f, 0.21f, 0.13f)
            addCylinder(1.05f, -1.6f, 1.9f, 0.14f, 2.6f, 8, 0.30f, 0.21f, 0.13f)
            addEllipsoid(1.05f, 1.14f, -1.9f, 0.15f, 0.18f, 0.15f, 3, 7, 1.0f, 0.74f, 0.26f)
        }.build()

        fun buildGenerator(): GlMesh = MeshBuilder().apply {
            addBox(0f, 0.48f, 0f, 1.35f, 0.92f, 0.95f, 0.68f, 0.44f, 0.16f)
            addCylinder(0f, 0.96f, 0f, 0.36f, 0.24f, 10, 0.28f, 0.30f, 0.32f)
            addCylinder(0.45f, 0.95f, 0f, 0.11f, 0.68f, 8, 0.22f, 0.22f, 0.24f)
        }.build()

        fun buildSolarPanel(): GlMesh = MeshBuilder().apply {
            addCylinder(0f, 0f, 0f, 0.12f, 1.0f, 8, 0.42f, 0.44f, 0.46f)
            addBox(0f, 1.12f, 0f, 1.95f, 0.10f, 1.35f, 0.16f, 0.32f, 0.62f)
            addBox(0f, 1.18f, 0f, 1.82f, 0.04f, 0.06f, 0.75f, 0.80f, 0.85f)
        }.build()

        fun buildBattery(): GlMesh = MeshBuilder().apply {
            addBox(0f, 0.62f, 0f, 1.05f, 1.24f, 0.85f, 0.26f, 0.30f, 0.32f)
            addCylinder(-0.28f, 1.24f, 0f, 0.11f, 0.14f, 8, 0.85f, 0.66f, 0.22f)
            addCylinder(0.28f, 1.24f, 0f, 0.11f, 0.14f, 8, 0.85f, 0.66f, 0.22f)
            addBox(0f, 0.92f, 0.43f, 0.62f, 0.18f, 0.05f, 0.35f, 0.85f, 0.42f)
        }.build()

        fun buildFloodlight(): GlMesh = MeshBuilder().apply {
            addCylinderTapered(0f, 0f, 0f, 0.14f, 0.08f, 2.85f, 8, 0.36f, 0.38f, 0.40f)
            addEllipsoid(0f, 2.95f, 0.18f, 0.42f, 0.24f, 0.18f, 4, 8, 0.98f, 0.94f, 0.76f)
        }.build()

        fun buildPickupTruck(): GlMesh = MeshBuilder().apply {
            // Sculpted wasteland pickup body with sloped hood, curved cab roof, bumpers & cylindrical tires
            addBox(0f, 0.72f, -0.35f, 1.92f, 0.70f, 3.65f, 0.50f, 0.31f, 0.21f)
            // Sloped hood nose
            addBox(0f, 0.82f, 1.38f, 1.80f, 0.46f, 0.92f, 0.46f, 0.28f, 0.19f)
            // Rounded cab roof + side pillars
            addEllipsoid(0f, 1.56f, 0.28f, 0.94f, 0.34f, 0.88f, 4, 10, 0.44f, 0.28f, 0.20f)
            addBox(0f, 1.36f, 0.32f, 1.80f, 0.56f, 1.48f, 0.42f, 0.26f, 0.18f)
            // Windshield glass
            addBox(0f, 1.42f, 1.07f, 1.56f, 0.44f, 0.08f, 0.24f, 0.42f, 0.50f)
            // Chrome/rusted bumpers
            addBox(0f, 0.46f, 1.86f, 2.02f, 0.20f, 0.18f, 0.38f, 0.37f, 0.35f)
            addBox(0f, 0.46f, -2.20f, 2.02f, 0.20f, 0.18f, 0.38f, 0.37f, 0.35f)
            // Round glowing headlights
            addEllipsoid(-0.66f, 0.76f, 1.82f, 0.16f, 0.14f, 0.07f, 3, 7, 1.0f, 0.92f, 0.66f)
            addEllipsoid(0.66f, 0.76f, 1.82f, 0.16f, 0.14f, 0.07f, 3, 7, 1.0f, 0.92f, 0.66f)
            // 4 Smooth cylindrical rubber tires with rims
            addWheelX(-0.98f, 0.38f, 1.08f, 0.38f, 0.34f, 12, 0.13f, 0.13f, 0.14f)
            addWheelX(0.98f, 0.38f, 1.08f, 0.38f, 0.34f, 12, 0.13f, 0.13f, 0.14f)
            addWheelX(-0.98f, 0.38f, -1.32f, 0.38f, 0.34f, 12, 0.13f, 0.13f, 0.14f)
            addWheelX(0.98f, 0.38f, -1.32f, 0.38f, 0.34f, 12, 0.13f, 0.13f, 0.14f)
        }.build()

        fun buildMotorcycle(): GlMesh = MeshBuilder().apply {
            addEllipsoid(0f, 0.80f, 0.06f, 0.25f, 0.24f, 0.66f, 4, 8, 0.68f, 0.28f, 0.18f)
            addBox(0f, 1.12f, 0.56f, 0.92f, 0.08f, 0.08f, 0.28f, 0.28f, 0.30f)
            addWheelX(0f, 0.38f, 0.86f, 0.36f, 0.20f, 12, 0.13f, 0.13f, 0.14f)
            addWheelX(0f, 0.38f, -0.80f, 0.36f, 0.22f, 12, 0.13f, 0.13f, 0.14f)
            addEllipsoid(0f, 0.96f, 0.86f, 0.13f, 0.13f, 0.09f, 3, 7, 1.0f, 0.92f, 0.66f)
        }.build()

        /** Organic rounded quadruped with optional antlers (deer) or ears/tail (wolf). */
        fun buildQuadruped(r: Float, g: Float, b: Float, bodyLen: Float, bodyH: Float, legH: Float, isDeer: Boolean = false): GlMesh = MeshBuilder().apply {
            // Tapered legs
            addCapsuleLimb(-0.20f, 0f, bodyLen * 0.34f, 0.055f, 0.085f, legH, r * 0.80f, g * 0.80f, b * 0.80f)
            addCapsuleLimb(0.20f, 0f, bodyLen * 0.34f, 0.055f, 0.085f, legH, r * 0.80f, g * 0.80f, b * 0.80f)
            addCapsuleLimb(-0.20f, 0f, -bodyLen * 0.34f, 0.055f, 0.095f, legH, r * 0.80f, g * 0.80f, b * 0.80f)
            addCapsuleLimb(0.20f, 0f, -bodyLen * 0.34f, 0.055f, 0.095f, legH, r * 0.80f, g * 0.80f, b * 0.80f)
            // Rounded torso & chest
            addEllipsoid(0f, legH + bodyH * 0.42f, 0f, 0.30f, bodyH * 0.56f, bodyLen * 0.58f, 4, 10, r, g, b)
            // Neck & head
            addCylinderTapered(0f, legH + bodyH * 0.55f, bodyLen * 0.40f, 0.14f, 0.11f, 0.46f, 7, r, g, b, topOffsetZ = 0.20f)
            addEllipsoid(0f, legH + bodyH * 0.98f, bodyLen * 0.62f, 0.15f, 0.15f, 0.26f, 4, 8, (r * 1.04f).coerceAtMost(1f), (g * 1.04f).coerceAtMost(1f), (b * 1.04f).coerceAtMost(1f))
            if (isDeer) {
                // Antlers
                addCylinderTapered(-0.08f, legH + bodyH * 1.12f, bodyLen * 0.56f, 0.025f, 0.015f, 0.42f, 5, 0.80f, 0.72f, 0.58f, topOffsetX = -0.22f, topOffsetZ = -0.06f)
                addCylinderTapered(0.08f, legH + bodyH * 1.12f, bodyLen * 0.56f, 0.025f, 0.015f, 0.42f, 5, 0.80f, 0.72f, 0.58f, topOffsetX = 0.22f, topOffsetZ = -0.06f)
            } else {
                // Wolf pointed ears & tail
                addCone(-0.10f, legH + bodyH * 1.10f, bodyLen * 0.56f, 0.06f, 0.16f, 5, r * 0.85f, g * 0.85f, b * 0.85f)
                addCone(0.10f, legH + bodyH * 1.10f, bodyLen * 0.56f, 0.06f, 0.16f, 5, r * 0.85f, g * 0.85f, b * 0.85f)
                addCylinderTapered(0f, legH + bodyH * 0.45f, -bodyLen * 0.54f, 0.07f, 0.03f, 0.36f, 6, r * 0.7f, g * 0.7f, b * 0.7f, topOffsetZ = -0.32f)
            }
        }.build()

        fun buildStorageChest(): GlMesh = MeshBuilder().apply {
            addBox(0f, 0.36f, 0f, 1.24f, 0.72f, 0.82f, 0.44f, 0.30f, 0.16f)
            addEllipsoid(0f, 0.74f, 0f, 0.64f, 0.14f, 0.43f, 3, 8, 0.38f, 0.26f, 0.14f)
            addBox(0f, 0.52f, 0.43f, 0.22f, 0.20f, 0.06f, 0.86f, 0.68f, 0.24f)
        }.build()

        fun buildWorkbench(): GlMesh = MeshBuilder().apply {
            addBox(-0.78f, 0.44f, -0.34f, 0.14f, 0.88f, 0.14f, 0.32f, 0.22f, 0.13f)
            addBox(0.78f, 0.44f, -0.34f, 0.14f, 0.88f, 0.14f, 0.32f, 0.22f, 0.13f)
            addBox(-0.78f, 0.44f, 0.34f, 0.14f, 0.88f, 0.14f, 0.32f, 0.22f, 0.13f)
            addBox(0.78f, 0.44f, 0.34f, 0.14f, 0.88f, 0.14f, 0.32f, 0.22f, 0.13f)
            addBox(0f, 0.90f, 0f, 1.92f, 0.14f, 0.96f, 0.52f, 0.36f, 0.20f)
            addBox(-0.45f, 1.04f, -0.10f, 0.38f, 0.16f, 0.34f, 0.32f, 0.38f, 0.44f)
            addCylinder(0.48f, 0.98f, 0.08f, 0.10f, 0.26f, 7, 0.72f, 0.66f, 0.58f)
        }.build()

        fun buildBunkerTerminal(): GlMesh = MeshBuilder().apply {
            addBox(0f, 0.78f, 0f, 1.5f, 1.55f, 1.2f, 0.28f, 0.32f, 0.28f)
            addBox(0f, 1.18f, 0.62f, 0.92f, 0.52f, 0.06f, 0.96f, 0.62f, 0.18f)
            addCylinder(0.55f, 1.55f, 0f, 0.10f, 0.75f, 8, 0.48f, 0.50f, 0.52f)
        }.build()

        fun buildBunkerVault(): GlMesh = MeshBuilder().apply {
            addBox(0f, 1.25f, 0f, 2.4f, 2.5f, 1.2f, 0.24f, 0.26f, 0.28f)
            addWheelX(0f, 1.25f, 0.66f, 0.74f, 0.22f, 12, 0.52f, 0.54f, 0.56f)
            addBox(0f, 1.25f, 0.78f, 0.96f, 0.14f, 0.10f, 0.92f, 0.68f, 0.22f)
            addBox(0f, 1.25f, 0.78f, 0.14f, 0.96f, 0.10f, 0.92f, 0.68f, 0.22f)
        }.build()

        fun buildBed(): GlMesh = MeshBuilder().apply {
            addCylinder(-0.62f, 0f, -0.92f, 0.07f, 0.40f, 6, 0.34f, 0.22f, 0.12f)
            addCylinder(0.62f, 0f, -0.92f, 0.07f, 0.40f, 6, 0.34f, 0.22f, 0.12f)
            addCylinder(-0.62f, 0f, 0.92f, 0.07f, 0.40f, 6, 0.34f, 0.22f, 0.12f)
            addCylinder(0.62f, 0f, 0.92f, 0.07f, 0.40f, 6, 0.34f, 0.22f, 0.12f)
            addBox(0f, 0.40f, 0f, 1.38f, 0.14f, 2.02f, 0.42f, 0.28f, 0.16f)
            addBox(0f, 0.72f, -0.96f, 1.38f, 0.56f, 0.12f, 0.36f, 0.24f, 0.14f)
            addEllipsoid(0f, 0.56f, 0.02f, 0.66f, 0.14f, 0.92f, 3, 8, 0.78f, 0.76f, 0.70f)
            addEllipsoid(0f, 0.64f, 0.28f, 0.68f, 0.11f, 0.62f, 3, 8, 0.28f, 0.34f, 0.52f)
            addEllipsoid(0f, 0.70f, -0.64f, 0.46f, 0.11f, 0.24f, 3, 8, 0.88f, 0.85f, 0.78f)
        }.build()

        fun buildSpikeTrap(): GlMesh = MeshBuilder().apply {
            addBox(0f, 0.05f, 0f, 1.65f, 0.10f, 1.65f, 0.36f, 0.25f, 0.15f)
            addBox(0f, 0.11f, 0f, 1.48f, 0.04f, 1.48f, 0.28f, 0.28f, 0.30f)
            val offsets = listOf(-0.48f, 0f, 0.48f)
            for (ox in offsets) {
                for (oz in offsets) {
                    addCone(ox, 0.12f, oz, 0.11f, 0.58f, 6, 0.74f, 0.74f, 0.70f)
                }
            }
        }.build()

        fun buildHospitalCache(): GlMesh = MeshBuilder().apply {
            addBox(0f, 0.72f, 0f, 1.45f, 1.44f, 0.92f, 0.84f, 0.88f, 0.88f)
            addBox(0f, 1.48f, 0f, 1.54f, 0.12f, 1.00f, 0.20f, 0.62f, 0.66f)
            addBox(0f, 0.08f, 0f, 1.54f, 0.16f, 1.00f, 0.24f, 0.28f, 0.30f)
            addBox(0f, 0.82f, 0.48f, 0.62f, 0.18f, 0.06f, 0.86f, 0.18f, 0.18f)
            addBox(0f, 0.82f, 0.48f, 0.18f, 0.62f, 0.06f, 0.86f, 0.18f, 0.18f)
        }.build()

        fun buildShadowDisc(segments: Int = 16): GlMesh = MeshBuilder().apply {
            for (i in 0 until segments) {
                val a0 = (i.toFloat() / segments) * 6.283185f
                val a1 = ((i + 1).toFloat() / segments) * 6.283185f
                pushVert(0f, 0.04f, 0f, 0f, 1f, 0f, 0.03f, 0.03f, 0.04f)
                pushVert(cos(a1), 0.04f, sin(a1), 0f, 1f, 0f, 0.03f, 0.03f, 0.04f)
                pushVert(cos(a0), 0.04f, sin(a0), 0f, 1f, 0f, 0.03f, 0.03f, 0.04f)
            }
        }.build()

        fun buildTargetRing(segments: Int = 24): GlMesh = MeshBuilder().apply {
            val inner = 0.80f
            val outer = 0.98f
            for (i in 0 until segments) {
                val a0 = (i.toFloat() / segments) * 6.283185f
                val a1 = ((i + 1).toFloat() / segments) * 6.283185f
                val c0 = cos(a0); val s0 = sin(a0)
                val c1 = cos(a1); val s1 = sin(a1)
                pushVert(c0 * inner, 0.08f, s0 * inner, 0f, 1f, 0f, 1f, 1f, 1f)
                pushVert(c1 * outer, 0.08f, s1 * outer, 0f, 1f, 0f, 1f, 1f, 1f)
                pushVert(c0 * outer, 0.08f, s0 * outer, 0f, 1f, 0f, 1f, 1f, 1f)
                pushVert(c0 * inner, 0.08f, s0 * inner, 0f, 1f, 0f, 1f, 1f, 1f)
                pushVert(c1 * inner, 0.08f, s1 * inner, 0f, 1f, 0f, 1f, 1f, 1f)
                pushVert(c1 * outer, 0.08f, s1 * outer, 0f, 1f, 0f, 1f, 1f, 1f)
            }
        }.build()
    }
}
