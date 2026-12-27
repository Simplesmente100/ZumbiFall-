package com.example.game.render

import android.opengl.GLES20

object AfterfallShaders {
    // Vertex shader: world-space transform, normal transform, vertex color, view distance for fog
    val VERTEX_SHADER = """
        uniform mat4 uMVPMatrix;
        uniform mat4 uModelMatrix;
        attribute vec3 aPosition;
        attribute vec3 aNormal;
        attribute vec3 aColor;
        varying vec3 vWorldPos;
        varying vec3 vNormal;
        varying vec3 vColor;
        void main() {
            vec4 worldPos = uModelMatrix * vec4(aPosition, 1.0);
            vWorldPos = worldPos.xyz;
            vNormal = normalize(mat3(uModelMatrix) * aNormal);
            vColor = aColor;
            gl_Position = uMVPMatrix * vec4(aPosition, 1.0);
        }
    """.trimIndent()

    // Fragment shader: directional sun/moon lighting + hemisphere ambient + campfire point light + distance fog + alpha override
    val FRAGMENT_SHADER = """
        precision mediump float;
        uniform vec3 uSunDir;
        uniform vec3 uSunColor;
        uniform vec3 uAmbientSky;
        uniform vec3 uAmbientGround;
        uniform vec3 uFogColor;
        uniform float uFogDensity;
        uniform vec3 uCameraPos;
        uniform vec3 uPointLightPos;
        uniform vec3 uPointLightColor;
        uniform float uPointLightIntensity;
        uniform vec3 uTintColor;
        uniform float uTintMix;
        uniform float uAlpha;
        varying vec3 vWorldPos;
        varying vec3 vNormal;
        varying vec3 vColor;
        void main() {
            vec3 n = normalize(vNormal);
            float ndl = max(dot(n, normalize(uSunDir)), 0.0);
            float hemi = n.y * 0.5 + 0.5;
            vec3 ambient = mix(uAmbientGround, uAmbientSky, hemi);

            // Subtle rim light for strong semi-realistic silhouette readability
            vec3 viewDir = normalize(uCameraPos - vWorldPos);
            float rim = pow(1.0 - max(dot(n, viewDir), 0.0), 3.0) * 0.16;

            // Campfire warm local point light
            vec3 toLight = uPointLightPos - vWorldPos;
            float dist = length(toLight);
            float att = uPointLightIntensity / (1.0 + 0.14 * dist + 0.08 * dist * dist);
            float pNdl = max(dot(n, normalize(toLight)), 0.25);
            vec3 pointLight = uPointLightColor * att * pNdl;

            vec3 baseColor = mix(vColor, uTintColor, uTintMix);
            vec3 lit = baseColor * (ambient + uSunColor * ndl + pointLight) + uSunColor * rim;

            // Exponential squared atmospheric fog
            float viewDist = length(uCameraPos - vWorldPos);
            float fogFactor = clamp(exp(-pow(viewDist * uFogDensity, 1.8)), 0.0, 1.0);
            vec3 finalColor = mix(uFogColor, lit, fogFactor);
            gl_FragColor = vec4(finalColor, uAlpha);
        }
    """.trimIndent()

    // Simple unlit shader for rain streaks / flames / glowing accents
    val LINE_VERTEX_SHADER = """
        uniform mat4 uMVPMatrix;
        attribute vec3 aPosition;
        void main() {
            gl_Position = uMVPMatrix * vec4(aPosition, 1.0);
        }
    """.trimIndent()

    val LINE_FRAGMENT_SHADER = """
        precision mediump float;
        uniform vec4 uColor;
        void main() {
            gl_FragColor = uColor;
        }
    """.trimIndent()

    fun compileProgram(vsSrc: String, fsSrc: String): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vsSrc)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fsSrc)
        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vs)
        GLES20.glAttachShader(prog, fs)
        GLES20.glLinkProgram(prog)
        return prog
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        return shader
    }
}
