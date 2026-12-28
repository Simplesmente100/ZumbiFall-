package com.example.game.render

import android.opengl.GLES20

object AfterfallShaders {
    // Upgraded vertex shader: UVs, world-space tiling toggle, gentle wind sway for foliage & grass
    val VERTEX_SHADER = """
        uniform mat4 uMVPMatrix;
        uniform mat4 uModelMatrix;
        uniform float uTime;
        uniform float uWindStrength;
        uniform float uSwayFactor;
        uniform float uWorldUVScale;
        attribute vec3 aPosition;
        attribute vec3 aNormal;
        attribute vec3 aColor;
        attribute vec2 aUV;
        varying vec3 vWorldPos;
        varying vec3 vNormal;
        varying vec3 vColor;
        varying vec2 vUV;
        void main() {
            vec4 worldPos = uModelMatrix * vec4(aPosition, 1.0);
            if (uSwayFactor > 0.001) {
                float h = clamp(aPosition.y, 0.0, 4.0) * 0.35;
                float phase = uTime * 2.1 + worldPos.x * 0.45 + worldPos.z * 0.37;
                worldPos.x += sin(phase) * uWindStrength * uSwayFactor * h;
                worldPos.z += cos(phase * 0.8) * uWindStrength * uSwayFactor * h * 0.65;
            }
            vWorldPos = worldPos.xyz;
            vNormal = normalize(mat3(uModelMatrix) * aNormal);
            vColor = aColor;
            if (uWorldUVScale > 0.001) {
                vUV = worldPos.xz * uWorldUVScale;
            } else {
                vUV = aUV;
            }
            gl_Position = uMVPMatrix * vec4(aPosition, 1.0);
        }
    """.trimIndent()

    // Upgraded fragment shader: procedural texture + Blinn-Phong specular + hemisphere ambient + campfire point light + rim + atmospheric fog + subtle filmic curve
    val FRAGMENT_SHADER = """
        precision mediump float;
        uniform sampler2D uTexture;
        uniform float uTexBlend;
        uniform float uSpecStrength;
        uniform float uShininess;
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
        varying vec2 vUV;
        void main() {
            vec3 n = normalize(vNormal);
            vec3 sunDir = normalize(uSunDir);
            vec3 viewDir = normalize(uCameraPos - vWorldPos);

            float ndl = max(dot(n, sunDir), 0.0);
            float hemi = n.y * 0.5 + 0.5;
            vec3 ambient = mix(uAmbientGround, uAmbientSky, hemi);

            // Soft wrap diffuse for organic wasteland readability
            float wrapNdl = max((dot(n, sunDir) + 0.25) / 1.25, 0.0);

            // Blinn-Phong specular highlight (metal, wet surfaces, goggles, vehicles)
            vec3 halfVec = normalize(sunDir + viewDir);
            float spec = pow(max(dot(n, halfVec), 0.0), max(uShininess, 2.0)) * uSpecStrength * ndl;

            // Subtle Fresnel rim light for strong cinematic silhouettes
            float rim = pow(1.0 - max(dot(n, viewDir), 0.0), 3.2) * 0.19;

            // Local dynamic point light (campfire / floodlight / vehicle headlights)
            vec3 toLight = uPointLightPos - vWorldPos;
            float dist = length(toLight);
            float att = uPointLightIntensity / (1.0 + 0.12 * dist + 0.06 * dist * dist);
            float pNdl = max(dot(n, normalize(toLight)), 0.22);
            vec3 pointLight = uPointLightColor * att * pNdl;

            vec3 texCol = texture2D(uTexture, vUV).rgb;
            vec3 baseColor = mix(vColor, vColor * texCol, uTexBlend);
            baseColor = mix(baseColor, uTintColor, uTintMix);

            vec3 lit = baseColor * (ambient + uSunColor * wrapNdl + pointLight)
                + uSunColor * (spec + rim);

            // Gentle filmic shoulder to prevent harsh clipping during dusk/lightning
            lit = lit / (lit + vec3(0.95)) * 1.62;

            // Warm exponential squared atmospheric fog
            float viewDist = length(uCameraPos - vWorldPos);
            float fogFactor = clamp(exp(-pow(viewDist * uFogDensity, 1.85)), 0.0, 1.0);
            vec3 finalColor = mix(uFogColor, lit, fogFactor);
            gl_FragColor = vec4(finalColor, uAlpha);
        }
    """.trimIndent()

    // Atmospheric Sky Dome Shader: gradient + sun disc/corona + moon + animated drifting clouds
    val SKY_VERTEX_SHADER = """
        uniform mat4 uMVPMatrix;
        attribute vec3 aPosition;
        varying vec3 vDir;
        void main() {
            vDir = normalize(aPosition);
            gl_Position = uMVPMatrix * vec4(aPosition, 1.0);
        }
    """.trimIndent()

    val SKY_FRAGMENT_SHADER = """
        precision mediump float;
        uniform vec3 uZenithColor;
        uniform vec3 uHorizonColor;
        uniform vec3 uSunDir;
        uniform vec3 uSunColor;
        uniform vec3 uCloudColor;
        uniform float uTime;
        uniform float uCloudCoverage;
        uniform float uSunIntensity;
        varying vec3 vDir;

        float cloudNoise(vec2 p) {
            float n = sin(p.x * 1.1 + p.y * 0.4) * cos(p.y * 1.3 - p.x * 0.5);
            n += sin(p.x * 2.3 - p.y * 1.7 + 1.4) * 0.5;
            n += cos(p.x * 4.1 + p.y * 3.2 + 2.7) * 0.25;
            return n * 0.5 + 0.5;
        }

        void main() {
            vec3 d = normalize(vDir);
            float h = clamp(d.y, 0.0, 1.0);
            vec3 sky = mix(uHorizonColor, uZenithColor, pow(h, 0.58));

            // Glowing sun disc & warm atmospheric scattering halo
            vec3 sDir = normalize(uSunDir);
            float sunAmt = max(dot(d, sDir), 0.0);
            float sunHalo = pow(sunAmt, 10.0) * 0.42 * uSunIntensity;
            float sunDisc = smoothstep(0.9965, 0.999, sunAmt) * uSunIntensity;
            sky += uSunColor * (sunHalo + sunDisc * 1.5);

            // Soft pale moon on opposite side at night
            float nightAmt = clamp(1.0 - uSunIntensity * 1.4, 0.0, 1.0);
            float moonAmt = max(dot(d, -sDir), 0.0);
            float moonDisc = smoothstep(0.997, 0.9992, moonAmt) * nightAmt;
            sky += vec3(0.75, 0.84, 0.98) * (pow(moonAmt, 18.0) * 0.14 * nightAmt + moonDisc * 0.9);

            // Layered drifting wasteland clouds
            if (d.y > 0.03) {
                vec2 uv = d.xz / (d.y + 0.22);
                float c1 = cloudNoise(uv * 1.4 + vec2(uTime * 0.018, uTime * 0.008));
                float c2 = cloudNoise(uv * 2.7 - vec2(uTime * 0.012, -uTime * 0.014));
                float density = smoothstep(1.0 - uCloudCoverage, 1.05 - uCloudCoverage * 0.4, c1 * 0.65 + c2 * 0.35);
                float fade = smoothstep(0.03, 0.22, d.y);
                sky = mix(sky, uCloudColor, density * fade * 0.68);
            }

            gl_FragColor = vec4(sky, 1.0);
        }
    """.trimIndent()

    // Simple unlit shader for rain streaks / embers / floating dust / HP bars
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
