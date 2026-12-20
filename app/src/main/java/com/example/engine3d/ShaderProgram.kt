package com.example.engine3d

import android.opengl.GLES20
import android.util.Log

class LitShaderProgram {
    val programId: Int

    val uMvp: Int
    val uModel: Int
    val uNormalMat: Int
    val uColorTint: Int
    val uUseTexture: Int
    val uTex: Int
    val uCameraPos: Int
    val uSunDir: Int
    val uSunColor: Int
    val uAmbientSky: Int
    val uAmbientGround: Int
    val uFogColor: Int
    val uFogStart: Int
    val uFogEnd: Int
    val uSpecularStrength: Int
    val uShininess: Int
    val uEmissive: Int

    val aPos: Int
    val aNormal: Int
    val aColor: Int
    val aUv: Int

    init {
        val vert = compileShader(GLES20.GL_VERTEX_SHADER, VERTEX_SRC)
        val frag = compileShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SRC)
        programId = linkProgram(vert, frag)

        uMvp = GLES20.glGetUniformLocation(programId, "uMvp")
        uModel = GLES20.glGetUniformLocation(programId, "uModel")
        uNormalMat = GLES20.glGetUniformLocation(programId, "uNormalMat")
        uColorTint = GLES20.glGetUniformLocation(programId, "uColorTint")
        uUseTexture = GLES20.glGetUniformLocation(programId, "uUseTexture")
        uTex = GLES20.glGetUniformLocation(programId, "uTex")
        uCameraPos = GLES20.glGetUniformLocation(programId, "uCameraPos")
        uSunDir = GLES20.glGetUniformLocation(programId, "uSunDir")
        uSunColor = GLES20.glGetUniformLocation(programId, "uSunColor")
        uAmbientSky = GLES20.glGetUniformLocation(programId, "uAmbientSky")
        uAmbientGround = GLES20.glGetUniformLocation(programId, "uAmbientGround")
        uFogColor = GLES20.glGetUniformLocation(programId, "uFogColor")
        uFogStart = GLES20.glGetUniformLocation(programId, "uFogStart")
        uFogEnd = GLES20.glGetUniformLocation(programId, "uFogEnd")
        uSpecularStrength = GLES20.glGetUniformLocation(programId, "uSpecularStrength")
        uShininess = GLES20.glGetUniformLocation(programId, "uShininess")
        uEmissive = GLES20.glGetUniformLocation(programId, "uEmissive")

        aPos = GLES20.glGetAttribLocation(programId, "aPos")
        aNormal = GLES20.glGetAttribLocation(programId, "aNormal")
        aColor = GLES20.glGetAttribLocation(programId, "aColor")
        aUv = GLES20.glGetAttribLocation(programId, "aUv")
    }

    fun use() = GLES20.glUseProgram(programId)

    companion object {
        private const val VERTEX_SRC = """
            uniform mat4 uMvp;
            uniform mat4 uModel;
            uniform mat3 uNormalMat;
            attribute vec3 aPos;
            attribute vec3 aNormal;
            attribute vec3 aColor;
            attribute vec2 aUv;
            varying vec3 vWorldPos;
            varying vec3 vNormal;
            varying vec3 vColor;
            varying vec2 vUv;
            void main() {
                vec4 worldPos = uModel * vec4(aPos, 1.0);
                vWorldPos = worldPos.xyz;
                vNormal = normalize(uNormalMat * aNormal);
                vColor = aColor;
                vUv = aUv;
                gl_Position = uMvp * vec4(aPos, 1.0);
            }
        """

        private const val FRAGMENT_SRC = """
            precision mediump float;
            uniform vec4 uColorTint;
            uniform float uUseTexture;
            uniform sampler2D uTex;
            uniform vec3 uCameraPos;
            uniform vec3 uSunDir;
            uniform vec3 uSunColor;
            uniform vec3 uAmbientSky;
            uniform vec3 uAmbientGround;
            uniform vec3 uFogColor;
            uniform float uFogStart;
            uniform float uFogEnd;
            uniform float uSpecularStrength;
            uniform float uShininess;
            uniform vec3 uEmissive;
            varying vec3 vWorldPos;
            varying vec3 vNormal;
            varying vec3 vColor;
            varying vec2 vUv;

            void main() {
                vec3 texCol = mix(vec3(1.0), texture2D(uTex, vUv).rgb, uUseTexture);
                vec3 baseColor = vColor * uColorTint.rgb * texCol;

                vec3 N = normalize(vNormal);
                vec3 L = normalize(uSunDir);
                vec3 V = normalize(uCameraPos - vWorldPos);
                vec3 H = normalize(L + V);

                // Hemisphere sky/ground ambient
                float hemi = clamp(N.y * 0.5 + 0.5, 0.0, 1.0);
                vec3 ambient = mix(uAmbientGround, uAmbientSky, hemi);

                // Directional diffuse with soft wrap for stylized arcade look
                float ndotl = max(dot(N, L), 0.0);
                float wrap = clamp((dot(N, L) + 0.25) / 1.25, 0.0, 1.0);
                vec3 diffuse = uSunColor * mix(ndotl, wrap, 0.35);

                // Blinn-Phong specular highlight + subtle Fresnel rim
                float spec = pow(max(dot(N, H), 0.0), uShininess) * uSpecularStrength;
                float rim = pow(1.0 - max(dot(N, V), 0.0), 3.0) * 0.16 * uSpecularStrength;

                vec3 color = baseColor * (ambient * 0.85 + diffuse * 0.92) +
                             uSunColor * (spec + rim) + uEmissive;

                // Atmospheric distance fog
                float dist = length(uCameraPos - vWorldPos);
                float fogFactor = clamp((dist - uFogStart) / max(uFogEnd - uFogStart, 1.0), 0.0, 1.0);
                color = mix(color, uFogColor, fogFactor);

                gl_FragColor = vec4(color, uColorTint.a);
            }
        """
    }
}

class UnlitShaderProgram {
    val programId: Int
    val uMvp: Int
    val uColor: Int
    val uUseTexture: Int
    val uTex: Int
    val aPos: Int
    val aColor: Int
    val aUv: Int

    init {
        val vert = compileShader(GLES20.GL_VERTEX_SHADER, VERTEX_SRC)
        val frag = compileShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SRC)
        programId = linkProgram(vert, frag)

        uMvp = GLES20.glGetUniformLocation(programId, "uMvp")
        uColor = GLES20.glGetUniformLocation(programId, "uColor")
        uUseTexture = GLES20.glGetUniformLocation(programId, "uUseTexture")
        uTex = GLES20.glGetUniformLocation(programId, "uTex")
        aPos = GLES20.glGetAttribLocation(programId, "aPos")
        aColor = GLES20.glGetAttribLocation(programId, "aColor")
        aUv = GLES20.glGetAttribLocation(programId, "aUv")
    }

    fun use() = GLES20.glUseProgram(programId)

    companion object {
        private const val VERTEX_SRC = """
            uniform mat4 uMvp;
            attribute vec3 aPos;
            attribute vec3 aColor;
            attribute vec2 aUv;
            varying vec3 vColor;
            varying vec2 vUv;
            void main() {
                vColor = aColor;
                vUv = aUv;
                gl_Position = uMvp * vec4(aPos, 1.0);
            }
        """

        private const val FRAGMENT_SRC = """
            precision mediump float;
            uniform vec4 uColor;
            uniform float uUseTexture;
            uniform sampler2D uTex;
            varying vec3 vColor;
            varying vec2 vUv;
            void main() {
                vec4 texCol = mix(vec4(1.0), texture2D(uTex, vUv), uUseTexture);
                gl_FragColor = vec4(vColor, 1.0) * uColor * texCol;
            }
        """
    }
}

private fun compileShader(type: Int, source: String): Int {
    val shader = GLES20.glCreateShader(type)
    GLES20.glShaderSource(shader, source)
    GLES20.glCompileShader(shader)
    val status = IntArray(1)
    GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
    if (status[0] == 0) {
        val log = GLES20.glGetShaderInfoLog(shader)
        Log.e("ApexShader", "Shader compile error: $log")
        GLES20.glDeleteShader(shader)
        return 0
    }
    return shader
}

private fun linkProgram(vert: Int, frag: Int): Int {
    val prog = GLES20.glCreateProgram()
    GLES20.glAttachShader(prog, vert)
    GLES20.glAttachShader(prog, frag)
    GLES20.glLinkProgram(prog)
    val status = IntArray(1)
    GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, status, 0)
    if (status[0] == 0) {
        Log.e("ApexShader", "Program link error: ${GLES20.glGetProgramInfoLog(prog)}")
    }
    return prog
}
