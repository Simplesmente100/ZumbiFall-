package com.example.game.render

import android.graphics.Bitmap
import android.graphics.Color
import android.opengl.GLES20
import android.opengl.GLUtils
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Generates crisp, tileable procedural OpenGL ES 2.0 surface textures purely in memory.
 * Zero external asset downloads, fast boot, rich tactile surface detail across terrain and props.
 */
class ProceduralTextures private constructor(
    val white: Int,
    val ground: Int,
    val concrete: Int,
    val metal: Int,
    val fabric: Int,
    val wood: Int,
    val foliage: Int,
    val asphalt: Int,
) {
    companion object {
        fun createAll(): ProceduralTextures = ProceduralTextures(
            white = uploadSolidWhite(),
            ground = uploadTexture(256, ::sampleGround),
            concrete = uploadTexture(256, ::sampleConcrete),
            metal = uploadTexture(256, ::sampleRustedMetal),
            fabric = uploadTexture(128, ::sampleFabric),
            wood = uploadTexture(128, ::sampleWoodBark),
            foliage = uploadTexture(128, ::sampleFoliage),
            asphalt = uploadTexture(128, ::sampleAsphalt),
        )

        private fun hash2(x: Int, y: Int, seed: Int): Float {
            var n = x * 374761393 + y * 668265263 + seed * 1442695041
            n = (n xor (n shl 13)) * 1274126177
            return ((n xor (n shr 16)) and 0x7FFFFFFF).toFloat() / 0x7FFFFFFF.toFloat()
        }

        private fun tileableNoise(u: Float, v: Float, period: Int, seed: Int): Float {
            val fx = u * period
            val fy = v * period
            val x0 = fx.toInt().mod(period)
            val y0 = fy.toInt().mod(period)
            val x1 = (x0 + 1) % period
            val y1 = (y0 + 1) % period
            val tx = fx - fx.toInt()
            val ty = fy - fy.toInt()
            val sx = tx * tx * (3f - 2f * tx)
            val sy = ty * ty * (3f - 2f * ty)
            val n00 = hash2(x0, y0, seed)
            val n10 = hash2(x1, y0, seed)
            val n01 = hash2(x0, y1, seed)
            val n11 = hash2(x1, y1, seed)
            val nx0 = n00 + (n10 - n00) * sx
            val nx1 = n01 + (n11 - n01) * sx
            return nx0 + (nx1 - nx0) * sy
        }

        private fun fbm(u: Float, v: Float, baseFreq: Int, seed: Int): Float {
            var sum = 0f
            var amp = 0.55f
            var norm = 0f
            var freq = baseFreq
            repeat(4) { oct ->
                sum += tileableNoise(u, v, freq, seed + oct * 19) * amp
                norm += amp
                amp *= 0.5f
                freq *= 2
            }
            return (sum / norm).coerceIn(0f, 1f)
        }

        // Neutral multiplicative detail textures (centered around ~0.85..1.0 so vertex color tints biome/material cleanly)
        private fun sampleGround(u: Float, v: Float): Int {
            val macro = fbm(u, v, 6, 11)
            val grit = fbm(u, v, 24, 41)
            val pebbles = if (tileableNoise(u, v, 32, 77) > 0.86f) -0.18f else 0f
            val blades = (sin((u * 40f + macro * 5f) * 6.283f) * 0.5f + 0.5f) * 0.08f
            val lum = (0.72f + macro * 0.24f + (grit - 0.5f) * 0.22f + pebbles + blades).coerceIn(0.45f, 1.0f)
            val r = (lum * (0.98f + macro * 0.06f)).coerceIn(0f, 1f)
            val g = (lum * (0.96f + (1f - macro) * 0.05f)).coerceIn(0f, 1f)
            val b = (lum * 0.90f).coerceIn(0f, 1f)
            return Color.rgb((r * 255).toInt(), (g * 255).toInt(), (b * 255).toInt())
        }

        private fun sampleConcrete(u: Float, v: Float): Int {
            val n = fbm(u, v, 8, 103)
            val fine = tileableNoise(u, v, 40, 211)
            // Subtle brutalist slab seams
            val seamX = if (abs(u - 0.5f) < 0.012f || u < 0.01f || u > 0.99f) 0.72f else 1.0f
            val seamY = if (abs(v - 0.5f) < 0.012f || v < 0.01f || v > 0.99f) 0.74f else 1.0f
            val stain = (if (v > 0.65f) (v - 0.65f) * 0.45f * n else 0f)
            val crack = if (abs(fbm(u, v, 10, 307) - 0.5f) < 0.018f) 0.62f else 1.0f
            val lum = ((0.76f + n * 0.24f + (fine - 0.5f) * 0.14f - stain) * seamX * seamY * crack).coerceIn(0.35f, 1.0f)
            val r = (lum * 0.99f).coerceIn(0f, 1f)
            val g = (lum * 0.97f).coerceIn(0f, 1f)
            val b = (lum * 0.93f).coerceIn(0f, 1f)
            return Color.rgb((r * 255).toInt(), (g * 255).toInt(), (b * 255).toInt())
        }

        private fun sampleRustedMetal(u: Float, v: Float): Int {
            val brush = tileableNoise(u * 0.25f, v, 24, 509)
            val rustMask = fbm(u, v, 8, 607)
            val rust = ((rustMask - 0.52f) * 2.8f).coerceIn(0f, 1f)
            val base = 0.78f + (brush - 0.5f) * 0.18f
            val rivet = run {
                val dx = (u * 4f - (u * 4f).toInt()) - 0.5f
                val dy = (v * 4f - (v * 4f).toInt()) - 0.5f
                if (sqrt(dx * dx + dy * dy) < 0.08f && (u < 0.18f || u > 0.82f || v < 0.18f || v > 0.82f)) 0.72f else 1.0f
            }
            val r = ((base * (1f - rust) + 0.88f * rust) * rivet).coerceIn(0.3f, 1f)
            val g = ((base * (1f - rust) + 0.52f * rust) * rivet).coerceIn(0.25f, 1f)
            val b = ((base * (1f - rust) + 0.34f * rust) * rivet).coerceIn(0.2f, 1f)
            return Color.rgb((r * 255).toInt(), (g * 255).toInt(), (b * 255).toInt())
        }

        private fun sampleFabric(u: Float, v: Float): Int {
            val warp = sin(u * 64f * 6.283f) * 0.045f
            val weft = sin(v * 64f * 6.283f) * 0.045f
            val fold = fbm(u, v, 6, 719)
            val lum = (0.80f + fold * 0.20f + warp + weft).coerceIn(0.55f, 1.0f)
            val r = (lum * 1.0f).coerceIn(0f, 1f)
            val g = (lum * 0.98f).coerceIn(0f, 1f)
            val b = (lum * 0.93f).coerceIn(0f, 1f)
            return Color.rgb((r * 255).toInt(), (g * 255).toInt(), (b * 255).toInt())
        }

        private fun sampleWoodBark(u: Float, v: Float): Int {
            val streak = fbm(u * 0.9f, v * 0.3f, 12, 823)
            val ridge = sin((u * 18f + streak * 3f) * 6.283f) * 0.5f + 0.5f
            val lum = (0.64f + streak * 0.24f + ridge * 0.16f).coerceIn(0.42f, 1.0f)
            val r = (lum * 1.0f).coerceIn(0f, 1f)
            val g = (lum * 0.90f).coerceIn(0f, 1f)
            val b = (lum * 0.78f).coerceIn(0f, 1f)
            return Color.rgb((r * 255).toInt(), (g * 255).toInt(), (b * 255).toInt())
        }

        private fun sampleFoliage(u: Float, v: Float): Int {
            val leaf = fbm(u, v, 10, 911)
            val speckle = tileableNoise(u, v, 28, 977)
            val lum = (0.66f + leaf * 0.28f + (speckle - 0.5f) * 0.22f).coerceIn(0.45f, 1.0f)
            val r = (lum * 0.94f).coerceIn(0f, 1f)
            val g = (lum * 1.0f).coerceIn(0f, 1f)
            val b = (lum * 0.86f).coerceIn(0f, 1f)
            return Color.rgb((r * 255).toInt(), (g * 255).toInt(), (b * 255).toInt())
        }

        private fun sampleAsphalt(u: Float, v: Float): Int {
            val grit = tileableNoise(u, v, 36, 1013)
            val patch = fbm(u, v, 6, 1103)
            val crack = if (abs(fbm(u, v, 8, 1201) - 0.52f) < 0.015f) 0.58f else 1.0f
            val lum = ((0.68f + patch * 0.22f + (grit - 0.5f) * 0.24f) * crack).coerceIn(0.35f, 1.0f)
            val c = (lum * 255).toInt()
            return Color.rgb(c, c, (c * 1.02f).toInt().coerceAtMost(255))
        }

        private fun uploadSolidWhite(): Int {
            val bmp = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
            bmp.eraseColor(Color.WHITE)
            return uploadBitmap(bmp)
        }

        private fun uploadTexture(size: Int, sampler: (Float, Float) -> Int): Int {
            val pixels = IntArray(size * size)
            val inv = 1f / size.toFloat()
            for (y in 0 until size) {
                val v = y * inv
                val row = y * size
                for (x in 0 until size) {
                    pixels[row + x] = sampler(x * inv, v)
                }
            }
            val bmp = Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
            return uploadBitmap(bmp)
        }

        private fun uploadBitmap(bmp: Bitmap): Int {
            val ids = IntArray(1)
            GLES20.glGenTextures(1, ids, 0)
            val id = ids[0]
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, id)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_REPEAT)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_REPEAT)
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
            GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
            bmp.recycle()
            return id
        }
    }
}
