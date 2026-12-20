package com.example.engine3d

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.opengl.GLES20
import android.opengl.GLUtils
import com.example.data.CarBodyStyle
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class GpuMesh(val vertexData: FloatArray, val vertexCount: Int) {
    private val buffer: FloatBuffer = ByteBuffer
        .allocateDirect(vertexData.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(vertexData)
            position(0)
        }

    fun drawLit(shader: LitShaderProgram, mode: Int = GLES20.GL_TRIANGLES) {
        if (vertexCount == 0) return
        val stride = STRIDE_BYTES
        buffer.position(0)
        GLES20.glEnableVertexAttribArray(shader.aPos)
        GLES20.glVertexAttribPointer(shader.aPos, 3, GLES20.GL_FLOAT, false, stride, buffer)

        buffer.position(3)
        GLES20.glEnableVertexAttribArray(shader.aNormal)
        GLES20.glVertexAttribPointer(shader.aNormal, 3, GLES20.GL_FLOAT, false, stride, buffer)

        buffer.position(6)
        GLES20.glEnableVertexAttribArray(shader.aColor)
        GLES20.glVertexAttribPointer(shader.aColor, 3, GLES20.GL_FLOAT, false, stride, buffer)

        buffer.position(9)
        GLES20.glEnableVertexAttribArray(shader.aUv)
        GLES20.glVertexAttribPointer(shader.aUv, 2, GLES20.GL_FLOAT, false, stride, buffer)

        GLES20.glDrawArrays(mode, 0, vertexCount)
    }

    fun drawUnlit(shader: UnlitShaderProgram, mode: Int = GLES20.GL_TRIANGLES) {
        if (vertexCount == 0) return
        val stride = STRIDE_BYTES
        buffer.position(0)
        GLES20.glEnableVertexAttribArray(shader.aPos)
        GLES20.glVertexAttribPointer(shader.aPos, 3, GLES20.GL_FLOAT, false, stride, buffer)

        buffer.position(6)
        GLES20.glEnableVertexAttribArray(shader.aColor)
        GLES20.glVertexAttribPointer(shader.aColor, 3, GLES20.GL_FLOAT, false, stride, buffer)

        buffer.position(9)
        GLES20.glEnableVertexAttribArray(shader.aUv)
        GLES20.glVertexAttribPointer(shader.aUv, 2, GLES20.GL_FLOAT, false, stride, buffer)

        GLES20.glDrawArrays(mode, 0, vertexCount)
    }

    companion object {
        const val FLOATS_PER_VERTEX = 11
        const val STRIDE_BYTES = FLOATS_PER_VERTEX * 4
    }
}

class MeshBuilder {
    private val data = FloatArrayList(4096)

    fun vertex(
        x: Float, y: Float, z: Float,
        nx: Float, ny: Float, nz: Float,
        r: Float, g: Float, b: Float,
        u: Float = 0f, v: Float = 0f
    ) {
        data.add(x); data.add(y); data.add(z)
        data.add(nx); data.add(ny); data.add(nz)
        data.add(r); data.add(g); data.add(b)
        data.add(u); data.add(v)
    }

    fun triFlat(
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        r: Float, g: Float, b: Float,
        u0: Float = 0f, v0: Float = 0f,
        u1: Float = 0f, v1: Float = 0f,
        u2: Float = 0f, v2: Float = 0f
    ) {
        val ux = x1 - x0; val uy = y1 - y0; val uz = z1 - z0
        val vx = x2 - x0; val vy = y2 - y0; val vz = z2 - z0
        var nx = uy * vz - uz * vy
        var ny = uz * vx - ux * vz
        var nz = ux * vy - uy * vx
        val len = sqrt(nx * nx + ny * ny + nz * nz)
        if (len > 1e-6f) { nx /= len; ny /= len; nz /= len } else { nx = 0f; ny = 1f; nz = 0f }
        vertex(x0, y0, z0, nx, ny, nz, r, g, b, u0, v0)
        vertex(x1, y1, z1, nx, ny, nz, r, g, b, u1, v1)
        vertex(x2, y2, z2, nx, ny, nz, r, g, b, u2, v2)
    }

    fun quadFlat(
        a: Vec3, b: Vec3, c: Vec3, d: Vec3,
        r: Float, g: Float, bl: Float,
        u0: Float = 0f, v0: Float = 0f,
        u1: Float = 1f, v1: Float = 0f,
        u2: Float = 1f, v2: Float = 1f,
        u3: Float = 0f, v3: Float = 1f
    ) {
        triFlat(a.x, a.y, a.z, b.x, b.y, b.z, c.x, c.y, c.z, r, g, bl, u0, v0, u1, v1, u2, v2)
        triFlat(a.x, a.y, a.z, c.x, c.y, c.z, d.x, d.y, d.z, r, g, bl, u0, v0, u2, v2, u3, v3)
    }

    fun quadSmooth(
        a: Vec3, b: Vec3, c: Vec3, d: Vec3,
        na: Vec3, nb: Vec3, nc: Vec3, nd: Vec3,
        r: Float, g: Float, bl: Float,
        u0: Float = 0f, v0: Float = 0f,
        u1: Float = 1f, v1: Float = 0f,
        u2: Float = 1f, v2: Float = 1f,
        u3: Float = 0f, v3: Float = 1f
    ) {
        vertex(a.x, a.y, a.z, na.x, na.y, na.z, r, g, bl, u0, v0)
        vertex(b.x, b.y, b.z, nb.x, nb.y, nb.z, r, g, bl, u1, v1)
        vertex(c.x, c.y, c.z, nc.x, nc.y, nc.z, r, g, bl, u2, v2)
        vertex(a.x, a.y, a.z, na.x, na.y, na.z, r, g, bl, u0, v0)
        vertex(c.x, c.y, c.z, nc.x, nc.y, nc.z, r, g, bl, u2, v2)
        vertex(d.x, d.y, d.z, nd.x, nd.y, nd.z, r, g, bl, u3, v3)
    }

    fun box(
        cx: Float, cy: Float, cz: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float
    ) {
        val hx = sx * 0.5f; val hy = sy * 0.5f; val hz = sz * 0.5f
        val p000 = Vec3(cx - hx, cy - hy, cz - hz)
        val p100 = Vec3(cx + hx, cy - hy, cz - hz)
        val p110 = Vec3(cx + hx, cy + hy, cz - hz)
        val p010 = Vec3(cx - hx, cy + hy, cz - hz)
        val p001 = Vec3(cx - hx, cy - hy, cz + hz)
        val p101 = Vec3(cx + hx, cy - hy, cz + hz)
        val p111 = Vec3(cx + hx, cy + hy, cz + hz)
        val p011 = Vec3(cx - hx, cy + hy, cz + hz)
        quadFlat(p000, p010, p110, p100, r, g, b)
        quadFlat(p101, p111, p011, p001, r, g, b)
        quadFlat(p001, p011, p010, p000, r, g, b)
        quadFlat(p100, p110, p111, p101, r, g, b)
        quadFlat(p010, p011, p111, p110, r, g, b)
        quadFlat(p001, p000, p100, p101, r, g, b)
    }

    fun prism(
        cx: Float, cz: Float,
        yBottom: Float, yTop: Float,
        botW: Float, botL: Float,
        topW: Float, topL: Float,
        topOffsetZ: Float,
        r: Float, g: Float, b: Float
    ) {
        val bhw = botW * 0.5f; val bhl = botL * 0.5f
        val thw = topW * 0.5f; val thl = topL * 0.5f
        val p000 = Vec3(cx - bhw, yBottom, cz - bhl)
        val p100 = Vec3(cx + bhw, yBottom, cz - bhl)
        val p101 = Vec3(cx + bhw, yBottom, cz + bhl)
        val p001 = Vec3(cx - bhw, yBottom, cz + bhl)
        val p010 = Vec3(cx - thw, yTop, cz - thl + topOffsetZ)
        val p110 = Vec3(cx + thw, yTop, cz - thl + topOffsetZ)
        val p111 = Vec3(cx + thw, yTop, cz + thl + topOffsetZ)
        val p011 = Vec3(cx - thw, yTop, cz + thl + topOffsetZ)

        quadFlat(p000, p010, p110, p100, r, g, b)
        quadFlat(p101, p111, p011, p001, r, g, b)
        quadFlat(p001, p011, p010, p000, r, g, b)
        quadFlat(p100, p110, p111, p101, r, g, b)
        quadFlat(p010, p011, p111, p110, r, g, b)
        quadFlat(p001, p000, p100, p101, r, g, b)
    }

    fun cylinderY(
        cx: Float, yBottom: Float, cz: Float,
        height: Float, rBottom: Float, rTop: Float,
        segments: Int,
        r: Float, g: Float, b: Float,
        capTop: Boolean = true
    ) {
        val step = (2.0 * PI / segments).toFloat()
        for (i in 0 until segments) {
            val a0 = i * step; val a1 = (i + 1) * step
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val b0 = Vec3(cx + c0 * rBottom, yBottom, cz + s0 * rBottom)
            val b1 = Vec3(cx + c1 * rBottom, yBottom, cz + s1 * rBottom)
            val t1 = Vec3(cx + c1 * rTop, yBottom + height, cz + s1 * rTop)
            val t0 = Vec3(cx + c0 * rTop, yBottom + height, cz + s0 * rTop)
            quadFlat(b0, t0, t1, b1, r, g, b)
            if (capTop && rTop > 0.001f) {
                triFlat(cx, yBottom + height, cz, t1.x, t1.y, t1.z, t0.x, t0.y, t0.z, r, g, b)
            }
        }
    }

    fun wheelTireX(radius: Float, width: Float, segments: Int, tireR: Float, tireG: Float, tireB: Float) {
        val hw = width * 0.5f
        val shoulderW = hw * 0.80f
        val outerShoulderR = radius * 0.965f
        val innerR = radius * 0.65f
        val rimLipR = radius * 0.69f
        val segs = segments.coerceAtLeast(18)
        val step = (2.0 * PI / segs).toFloat()
        val sideR = (tireR * 1.16f).coerceAtMost(1f)
        val sideG = (tireG * 1.16f).coerceAtMost(1f)
        val sideB = (tireB * 1.18f).coerceAtMost(1f)
        val bevelR = (tireR * 0.94f).coerceAtLeast(0.04f)
        val bevelG = (tireG * 0.94f).coerceAtLeast(0.04f)
        val bevelB = (tireB * 0.96f).coerceAtLeast(0.05f)
        val innerDark = 0.045f

        for (i in 0 until segs) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)

            // Center flat contact tread
            val tl0 = Vec3(-shoulderW, c0 * radius, s0 * radius)
            val tl1 = Vec3(-shoulderW, c1 * radius, s1 * radius)
            val tr1 = Vec3(shoulderW, c1 * radius, s1 * radius)
            val tr0 = Vec3(shoulderW, c0 * radius, s0 * radius)
            val treadShade = if (i % 2 == 0) 1.0f else 0.90f
            quadFlat(tl0, tr0, tr1, tl1, tireR * treadShade, tireG * treadShade, tireB * treadShade)

            // Rounded outer & inner shoulder bevels (prevents sharp polygonal edges / flat look)
            val sl0 = Vec3(-hw, c0 * outerShoulderR, s0 * outerShoulderR)
            val sl1 = Vec3(-hw, c1 * outerShoulderR, s1 * outerShoulderR)
            val sr0 = Vec3(hw, c0 * outerShoulderR, s0 * outerShoulderR)
            val sr1 = Vec3(hw, c1 * outerShoulderR, s1 * outerShoulderR)
            quadFlat(sl0, tl0, tl1, sl1, bevelR, bevelG, bevelB)
            quadFlat(tr0, sr0, sr1, tr1, bevelR, bevelG, bevelB)

            // Closed solid outer & inner sidewalls down to rim lip
            val li0 = Vec3(-hw, c0 * rimLipR, s0 * rimLipR)
            val li1 = Vec3(-hw, c1 * rimLipR, s1 * rimLipR)
            val ri0 = Vec3(hw, c0 * rimLipR, s0 * rimLipR)
            val ri1 = Vec3(hw, c1 * rimLipR, s1 * rimLipR)
            quadFlat(sl0, sl1, li1, li0, sideR, sideG, sideB)
            quadFlat(sr1, sr0, ri0, ri1, sideR, sideG, sideB)

            // Solid recessed inner wheel barrel wall so wheels are NEVER hollow/see-through
            val lb0 = Vec3(-hw * 0.88f, c0 * innerR, s0 * innerR)
            val lb1 = Vec3(-hw * 0.88f, c1 * innerR, s1 * innerR)
            val rb0 = Vec3(hw * 0.88f, c0 * innerR, s0 * innerR)
            val rb1 = Vec3(hw * 0.88f, c1 * innerR, s1 * innerR)
            quadFlat(li0, li1, lb1, lb0, innerDark, innerDark, innerDark + 0.01f)
            quadFlat(ri1, ri0, rb0, rb1, innerDark, innerDark, innerDark + 0.01f)
            quadFlat(lb1, lb0, rb0, rb1, innerDark, innerDark, innerDark + 0.01f)
        }
    }

    fun wheelRimX(radius: Float, width: Float, segments: Int, spokes: Int = 5) {
        val hw = width * 0.5f
        val rimOuterR = radius * 0.695f
        val rimInnerR = radius * 0.615f
        val hubR = radius * 0.21f
        val faceX = hw + 0.008f
        val dishX = hw - 0.025f
        val barrelSegs = segments.coerceAtLeast(18)
        val bStep = (2.0 * PI / barrelSegs).toFloat()

        // Machined alloy outer lip ring on both faces
        for (i in 0 until barrelSegs) {
            val a0 = i * bStep; val a1 = (i + 1) * bStep
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val lipShade = 0.94f
            // Left (-X) outer lip
            quadFlat(
                Vec3(-faceX, c0 * rimOuterR, s0 * rimOuterR),
                Vec3(-faceX, c1 * rimOuterR, s1 * rimOuterR),
                Vec3(-faceX + 0.012f, c1 * rimInnerR, s1 * rimInnerR),
                Vec3(-faceX + 0.012f, c0 * rimInnerR, s0 * rimInnerR),
                lipShade, lipShade, lipShade
            )
            // Right (+X) outer lip
            quadFlat(
                Vec3(faceX, c1 * rimOuterR, s1 * rimOuterR),
                Vec3(faceX, c0 * rimOuterR, s0 * rimOuterR),
                Vec3(faceX - 0.012f, c0 * rimInnerR, s0 * rimInnerR),
                Vec3(faceX - 0.012f, c1 * rimInnerR, s1 * rimInnerR),
                lipShade, lipShade, lipShade
            )
        }

        // Solid inner brake disc backing shadow so no background ever leaks through spokes
        val backDiscR = rimInnerR * 0.92f
        val backX = hw * 0.42f
        for (i in 0 until barrelSegs) {
            val a0 = i * bStep; val a1 = (i + 1) * bStep
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val rotorShade = if (i % 2 == 0) 0.34f else 0.28f
            triFlat(-backX, 0f, 0f, -backX, c0 * backDiscR, s0 * backDiscR, -backX, c1 * backDiscR, s1 * backDiscR, rotorShade, rotorShade, rotorShade + 0.03f)
            triFlat(backX, 0f, 0f, backX, c1 * backDiscR, s1 * backDiscR, backX, c0 * backDiscR, s0 * backDiscR, rotorShade, rotorShade, rotorShade + 0.03f)
        }

        // Twin/sculpted 3D alloy spokes
        val spStep = (2.0 * PI / spokes).toFloat()
        val halfSpoke = spStep * if (spokes >= 8) 0.20f else 0.14f
        for (i in 0 until spokes) {
            val baseA = i * spStep
            val angles = if (spokes <= 6) listOf(baseA - halfSpoke * 1.15f, baseA + halfSpoke * 1.15f) else listOf(baseA)
            for (ang in angles) {
                val aL = ang - halfSpoke * 0.72f
                val aR = ang + halfSpoke * 0.72f
                val cL = cos(aL); val sL = sin(aL)
                val cR = cos(aR); val sR = sin(aR)
                val cRL = cos(ang - halfSpoke * 0.58f); val sRL = sin(ang - halfSpoke * 0.58f)
                val cRR = cos(ang + halfSpoke * 0.58f); val sRR = sin(ang + halfSpoke * 0.58f)
                // Left face spoke
                quadFlat(
                    Vec3(-dishX, cL * hubR, sL * hubR),
                    Vec3(-dishX, cR * hubR, sR * hubR),
                    Vec3(-faceX + 0.008f, cRR * rimInnerR, sRR * rimInnerR),
                    Vec3(-faceX + 0.008f, cRL * rimInnerR, sRL * rimInnerR),
                    1.0f, 1.0f, 1.0f
                )
                // Right face spoke
                quadFlat(
                    Vec3(dishX, cR * hubR, sR * hubR),
                    Vec3(dishX, cL * hubR, sL * hubR),
                    Vec3(faceX - 0.008f, cRL * rimInnerR, sRL * rimInnerR),
                    Vec3(faceX - 0.008f, cRR * rimInnerR, sRR * rimInnerR),
                    1.0f, 1.0f, 1.0f
                )
            }
        }

        // Center hub cap
        val capSegs = 10
        val cStep = (2.0 * PI / capSegs).toFloat()
        for (i in 0 until capSegs) {
            val a0 = i * cStep; val a1 = (i + 1) * cStep
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            triFlat(-faceX + 0.014f, 0f, 0f, -dishX, c0 * hubR, s0 * hubR, -dishX, c1 * hubR, s1 * hubR, 0.85f, 0.87f, 0.92f)
            triFlat(faceX - 0.014f, 0f, 0f, dishX, c1 * hubR, s1 * hubR, dishX, c0 * hubR, s0 * hubR, 0.85f, 0.87f, 0.92f)
        }
    }

    fun coinDisc(radius: Float, thickness: Float, segments: Int = 14) {
        val ht = thickness * 0.5f
        val step = (2.0 * PI / segments).toFloat()
        for (i in 0 until segments) {
            val a0 = i * step; val a1 = (i + 1) * step
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val f0 = Vec3(c0 * radius, s0 * radius, ht)
            val f1 = Vec3(c1 * radius, s1 * radius, ht)
            val b0 = Vec3(c0 * radius, s0 * radius, -ht)
            val b1 = Vec3(c1 * radius, s1 * radius, -ht)
            quadFlat(f0, f1, b1, b0, 0.96f, 0.72f, 0.10f)
            triFlat(0f, 0f, ht, f0.x, f0.y, f0.z, f1.x, f1.y, f1.z, 1.0f, 0.86f, 0.25f)
            triFlat(0f, 0f, -ht, b1.x, b1.y, b1.z, b0.x, b0.y, b0.z, 1.0f, 0.86f, 0.25f)
        }
    }

    fun build(): GpuMesh {
        val arr = data.toArray()
        return GpuMesh(arr, arr.size / GpuMesh.FLOATS_PER_VERTEX)
    }
}

class FloatArrayList(initialCapacity: Int = 1024) {
    private var arr = FloatArray(initialCapacity)
    private var size = 0

    fun add(v: Float) {
        if (size == arr.size) {
            arr = arr.copyOf(arr.size * 2)
        }
        arr[size++] = v
    }

    fun toArray(): FloatArray = arr.copyOf(size)
}

data class CarMeshBundle(
    val bodyPaintMesh: GpuMesh,
    val bodyTrimMesh: GpuMesh,
    val glassMesh: GpuMesh,
    val headlightsMesh: GpuMesh,
    val brakeLightsMesh: GpuMesh,
    val wheelMesh: GpuMesh,
    val wheelRimMesh: GpuMesh,
    val wheelOffsets: List<Vec3>
)

data class SpectatorMeshBundle(
    val torsoMesh: GpuMesh,
    val limbsMesh: GpuMesh,
    val flagMesh: GpuMesh
)

object CarMeshFactory {
    fun buildCar(style: CarBodyStyle): CarMeshBundle {
        val paint = MeshBuilder()
        val trim = MeshBuilder()
        val glass = MeshBuilder()
        val lights = MeshBuilder()
        val brakes = MeshBuilder()
        val wheelTire = MeshBuilder()
        val wheelRim = MeshBuilder()

        val length = when (style) {
            CarBodyStyle.STRADA_GT -> 4.40f
            CarBodyStyle.VORTEX_RS -> 4.65f
            CarBodyStyle.KITSUNE_DRIFT -> 4.35f
            CarBodyStyle.APEX_TITAN -> 4.95f
            CarBodyStyle.MUSCLE_V8 -> 4.72f
            CarBodyStyle.RALLY_WRC -> 4.28f
            CarBodyStyle.LMP_PROTO -> 4.88f
            CarBodyStyle.ROADSTER_SPYDER -> 4.36f
            CarBodyStyle.CYBER_EV -> 4.62f
            CarBodyStyle.TRUCK_BAJA -> 5.02f
        }
        val width = when (style) {
            CarBodyStyle.STRADA_GT -> 1.98f
            CarBodyStyle.VORTEX_RS -> 2.10f
            CarBodyStyle.KITSUNE_DRIFT -> 2.08f
            CarBodyStyle.APEX_TITAN -> 2.18f
            CarBodyStyle.MUSCLE_V8 -> 2.06f
            CarBodyStyle.RALLY_WRC -> 2.02f
            CarBodyStyle.LMP_PROTO -> 2.14f
            CarBodyStyle.ROADSTER_SPYDER -> 2.04f
            CarBodyStyle.CYBER_EV -> 2.10f
            CarBodyStyle.TRUCK_BAJA -> 2.26f
        }
        val isBaja = style == CarBodyStyle.TRUCK_BAJA
        val isOpen = style == CarBodyStyle.ROADSTER_SPYDER || style == CarBodyStyle.APEX_TITAN
        val bodyBottom = if (isBaja) 0.56f else 0.34f
        val bodyTop = if (isBaja) 1.18f else 0.82f
        val cabinH = when (style) {
            CarBodyStyle.STRADA_GT -> 1.24f
            CarBodyStyle.VORTEX_RS -> 1.12f
            CarBodyStyle.KITSUNE_DRIFT -> 1.28f
            CarBodyStyle.APEX_TITAN -> 1.00f
            CarBodyStyle.MUSCLE_V8 -> 1.26f
            CarBodyStyle.RALLY_WRC -> 1.38f
            CarBodyStyle.LMP_PROTO -> 1.08f
            CarBodyStyle.ROADSTER_SPYDER -> 1.06f
            CarBodyStyle.CYBER_EV -> 1.26f
            CarBodyStyle.TRUCK_BAJA -> 1.76f
        }

        // Undertray, front splitter & rear diffuser
        trim.box(0f, bodyBottom - 0.06f, 0f, width * 0.96f, 0.16f, length * 0.94f, 0.10f, 0.11f, 0.14f)
        trim.box(0f, bodyBottom - 0.09f, -length * 0.49f, width * 0.98f, 0.08f, 0.36f, 0.08f, 0.09f, 0.12f)
        trim.box(0f, bodyBottom - 0.02f, length * 0.47f, width * 0.84f, 0.22f, 0.28f, 0.09f, 0.10f, 0.13f)

        // Sculpted main body
        paint.prism(0f, 0f, bodyBottom, bodyTop, width, length, width * 0.92f, length * 0.94f, 0.05f, 1f, 1f, 1f)

        // Hood nose slope
        if (style == CarBodyStyle.CYBER_EV) {
            paint.prism(0f, -length * 0.28f, bodyTop - 0.04f, cabinH, width * 0.92f, length * 0.46f, width * 0.72f, length * 0.18f, 0.45f, 0.96f, 0.96f, 0.96f)
        } else {
            paint.prism(0f, -length * 0.32f, bodyTop - 0.10f, bodyTop + 0.08f, width * 0.88f, length * 0.36f, width * 0.68f, length * 0.28f, 0.12f, 0.96f, 0.96f, 0.96f)
        }

        // Flared fender haunches
        val fH = bodyTop - 0.14f
        paint.box(-width * 0.42f, fH, -length * 0.30f, 0.34f, 0.28f, 1.15f, 1f, 1f, 1f)
        paint.box(width * 0.42f, fH, -length * 0.30f, 0.34f, 0.28f, 1.15f, 1f, 1f, 1f)
        paint.box(-width * 0.44f, fH + 0.04f, length * 0.28f, 0.38f, 0.32f, 1.25f, 1f, 1f, 1f)
        paint.box(width * 0.44f, fH + 0.04f, length * 0.28f, 0.38f, 0.32f, 1.25f, 1f, 1f, 1f)

        // Cabin greenhouse glass (tintable at draw time!)
        if (style == CarBodyStyle.APEX_TITAN) {
            // Open-wheel Formula 1 cockpit halo & driver helmet
            glass.box(0f, 0.86f, 0.08f, 0.48f, 0.22f, 0.95f, 1f, 1f, 1f)
            trim.box(0f, 0.98f, -0.05f, 0.64f, 0.08f, 0.64f, 0.12f, 0.14f, 0.18f)
            trim.cylinderY(0f, 0.82f, 0.18f, 0.28f, 0.18f, 0.14f, 8, 0.98f, 0.84f, 0.14f)
            paint.box(0f, 0.92f, 0.85f, 0.56f, 0.34f, 1.35f, 1f, 1f, 1f)
            // Front wing & endplates
            trim.box(0f, 0.22f, -length * 0.52f, width * 1.06f, 0.08f, 0.46f, 0.12f, 0.13f, 0.17f)
        } else if (style == CarBodyStyle.ROADSTER_SPYDER) {
            // Sleek open-top windshield + twin headrests
            glass.prism(0f, -0.35f, bodyTop, cabinH, width * 0.72f, 0.55f, width * 0.62f, 0.14f, 0.14f, 1f, 1f, 1f)
            trim.box(-0.34f, bodyTop + 0.14f, 0.36f, 0.28f, 0.24f, 0.22f, 0.16f, 0.12f, 0.10f)
            trim.box(0.34f, bodyTop + 0.14f, 0.36f, 0.28f, 0.24f, 0.22f, 0.16f, 0.12f, 0.10f)
            paint.box(-0.34f, bodyTop + 0.08f, 0.95f, 0.38f, 0.20f, 0.92f, 1f, 1f, 1f)
            paint.box(0.34f, bodyTop + 0.08f, 0.95f, 0.38f, 0.20f, 0.92f, 1f, 1f, 1f)
        } else {
            val cabL = if (style == CarBodyStyle.RALLY_WRC) 2.25f else if (isBaja) 1.92f else 2.05f
            glass.prism(0f, if (isBaja) -0.10f else 0.24f, bodyTop - 0.04f, cabinH, width * 0.78f, cabL, width * 0.62f, cabL * 0.62f, 0.08f, 1f, 1f, 1f)
            if (!isOpen) {
                paint.box(0f, cabinH + 0.01f, if (isBaja) -0.02f else 0.34f, width * 0.60f, 0.08f, cabL * 0.56f, 1f, 1f, 1f)
            }
        }

        // Signature body accents per chassis style
        when (style) {
            CarBodyStyle.STRADA_GT -> {
                trim.box(-0.56f, 0.96f, length * 0.42f, 0.10f, 0.28f, 0.22f, 0.12f, 0.13f, 0.16f)
                trim.box(0.56f, 0.96f, length * 0.42f, 0.10f, 0.28f, 0.22f, 0.12f, 0.13f, 0.16f)
                paint.box(0f, 1.10f, length * 0.44f, width * 0.88f, 0.08f, 0.34f, 0.95f, 0.95f, 0.95f)
            }
            CarBodyStyle.VORTEX_RS -> {
                trim.box(-0.72f, 0.98f, length * 0.42f, 0.10f, 0.36f, 0.38f, 0.10f, 0.11f, 0.14f)
                trim.box(0.72f, 0.98f, length * 0.42f, 0.10f, 0.36f, 0.38f, 0.10f, 0.11f, 0.14f)
                paint.box(0f, 1.18f, length * 0.45f, width * 0.98f, 0.07f, 0.38f, 0.98f, 0.98f, 0.98f)
                trim.box(0f, 1.02f, 1.12f, 0.08f, 0.34f, 1.15f, 0.12f, 0.14f, 0.18f)
            }
            CarBodyStyle.KITSUNE_DRIFT -> {
                trim.box(-0.62f, 1.06f, length * 0.44f, 0.08f, 0.50f, 0.26f, 0.10f, 0.11f, 0.14f)
                trim.box(0.62f, 1.06f, length * 0.44f, 0.08f, 0.50f, 0.26f, 0.10f, 0.11f, 0.14f)
                trim.box(0f, 1.30f, length * 0.47f, width * 1.06f, 0.08f, 0.42f, 0.11f, 0.13f, 0.16f)
                paint.box(-width * 0.54f, 1.30f, length * 0.47f, 0.06f, 0.34f, 0.52f, 1f, 1f, 1f)
                paint.box(width * 0.54f, 1.30f, length * 0.47f, 0.06f, 0.34f, 0.52f, 1f, 1f, 1f)
            }
            CarBodyStyle.APEX_TITAN, CarBodyStyle.LMP_PROTO -> {
                paint.box(0f, 1.06f, 1.25f, 0.09f, 0.44f, 1.75f, 1f, 1f, 1f)
                trim.box(-0.82f, 1.02f, length * 0.43f, 0.09f, 0.44f, 0.46f, 0.09f, 0.10f, 0.14f)
                trim.box(0.82f, 1.02f, length * 0.43f, 0.09f, 0.44f, 0.46f, 0.09f, 0.10f, 0.14f)
                paint.box(0f, 1.24f, length * 0.46f, width * 1.08f, 0.08f, 0.46f, 1f, 1f, 1f)
            }
            CarBodyStyle.MUSCLE_V8 -> {
                // Iconic hood scoop & lip spoiler
                trim.box(0f, bodyTop + 0.12f, -1.15f, 0.62f, 0.16f, 0.96f, 0.10f, 0.11f, 0.14f)
                trim.box(0f, bodyTop + 0.10f, length * 0.44f, width * 0.90f, 0.16f, 0.22f, 0.10f, 0.11f, 0.14f)
                trim.box(0f, 0.62f, -length * 0.49f, width * 0.68f, 0.26f, 0.08f, 0.05f, 0.06f, 0.08f)
            }
            CarBodyStyle.RALLY_WRC -> {
                // Rally roof scoop + big box wing + front light pod
                paint.box(0f, cabinH + 0.10f, 0.12f, 0.44f, 0.14f, 0.56f, 1f, 1f, 1f)
                paint.box(-0.74f, 1.18f, length * 0.45f, 0.10f, 0.44f, 0.34f, 1f, 1f, 1f)
                paint.box(0.74f, 1.18f, length * 0.45f, 0.10f, 0.44f, 0.34f, 1f, 1f, 1f)
                paint.box(0f, 1.38f, length * 0.46f, width * 0.92f, 0.09f, 0.38f, 1f, 1f, 1f)
            }
            CarBodyStyle.TRUCK_BAJA -> {
                // Truck bed side walls + spare tire mount + roll cage
                paint.box(-width * 0.42f, bodyTop + 0.14f, 1.48f, 0.28f, 0.32f, 1.65f, 1f, 1f, 1f)
                paint.box(width * 0.42f, bodyTop + 0.14f, 1.48f, 0.28f, 0.32f, 1.65f, 1f, 1f, 1f)
                trim.box(0f, bodyTop + 0.04f, 1.48f, width * 0.72f, 0.14f, 1.60f, 0.12f, 0.13f, 0.16f)
                trim.box(-0.62f, cabinH - 0.16f, 1.18f, 0.10f, 0.72f, 0.88f, 0.16f, 0.18f, 0.22f)
                trim.box(0.62f, cabinH - 0.16f, 1.18f, 0.10f, 0.72f, 0.88f, 0.16f, 0.18f, 0.22f)
            }
            else -> Unit
        }

        // Side air intakes
        trim.box(-width * 0.47f, bodyBottom + 0.24f, 0.28f, 0.12f, 0.28f, 0.72f, 0.07f, 0.08f, 0.10f)
        trim.box(width * 0.47f, bodyBottom + 0.24f, 0.28f, 0.12f, 0.28f, 0.72f, 0.07f, 0.08f, 0.10f)

        // Headlights & brake lights
        if (style == CarBodyStyle.CYBER_EV) {
            lights.box(0f, bodyTop - 0.04f, -length * 0.485f, width * 0.88f, 0.08f, 0.12f, 1f, 1f, 1f)
            brakes.box(0f, bodyTop - 0.02f, length * 0.49f, width * 0.90f, 0.09f, 0.10f, 1f, 1f, 1f)
        } else {
            lights.box(-width * 0.34f, bodyBottom + 0.32f, -length * 0.48f, 0.42f, 0.12f, 0.12f, 1f, 1f, 1f)
            lights.box(width * 0.34f, bodyBottom + 0.32f, -length * 0.48f, 0.42f, 0.12f, 0.12f, 1f, 1f, 1f)
            brakes.box(-width * 0.33f, bodyBottom + 0.34f, length * 0.485f, 0.48f, 0.12f, 0.10f, 1f, 1f, 1f)
            brakes.box(width * 0.33f, bodyBottom + 0.34f, length * 0.485f, 0.48f, 0.12f, 0.10f, 1f, 1f, 1f)
            brakes.box(0f, bodyBottom + 0.34f, length * 0.49f, 0.68f, 0.06f, 0.08f, 1f, 1f, 1f)
        }

        val wRadius = if (isBaja) 0.50f else 0.37f
        val wWidth = if (isBaja) 0.42f else 0.30f
        wheelTire.wheelTireX(wRadius, wWidth, 20, 0.095f, 0.098f, 0.112f)
        wheelRim.wheelRimX(wRadius, wWidth, 20, 5)

        val wx = width * 0.48f
        val wf = -length * 0.31f
        val wr = length * 0.30f
        return CarMeshBundle(
            bodyPaintMesh = paint.build(),
            bodyTrimMesh = trim.build(),
            glassMesh = glass.build(),
            headlightsMesh = lights.build(),
            brakeLightsMesh = brakes.build(),
            wheelMesh = wheelTire.build(),
            wheelRimMesh = wheelRim.build(),
            wheelOffsets = listOf(
                Vec3(-wx, wRadius, wf),
                Vec3(wx, wRadius, wf),
                Vec3(-wx, wRadius, wr),
                Vec3(wx, wRadius, wr)
            )
        )
    }

    fun buildSpectatorMesh(): SpectatorMeshBundle {
        val torso = MeshBuilder()
        val limbs = MeshBuilder()
        val flag = MeshBuilder()
        torso.box(0f, 0.92f, 0f, 0.44f, 0.62f, 0.28f, 1f, 1f, 1f)
        limbs.box(-0.12f, 0.30f, 0f, 0.16f, 0.60f, 0.18f, 0.16f, 0.20f, 0.28f)
        limbs.box(0.12f, 0.30f, 0f, 0.16f, 0.60f, 0.18f, 0.16f, 0.20f, 0.28f)
        limbs.cylinderY(0f, 1.24f, 0f, 0.32f, 0.18f, 0.16f, 8, 0.92f, 0.74f, 0.58f)
        limbs.box(-0.30f, 1.24f, 0f, 0.12f, 0.52f, 0.12f, 0.92f, 0.74f, 0.58f)
        limbs.box(0.30f, 1.24f, 0f, 0.12f, 0.52f, 0.12f, 0.92f, 0.74f, 0.58f)
        flag.box(0.36f, 1.72f, 0f, 0.05f, 0.68f, 0.05f, 0.78f, 0.82f, 0.88f)
        flag.box(0.62f, 1.92f, 0f, 0.48f, 0.30f, 0.04f, 1f, 1f, 1f)
        return SpectatorMeshBundle(torso.build(), limbs.build(), flag.build())
    }

    fun buildBalloonMesh(): GpuMesh {
        val b = MeshBuilder()
        // Hot air balloon envelope + basket
        b.cylinderY(0f, -2.6f, 0f, 1.8f, 1.2f, 1.2f, 6, 0.48f, 0.32f, 0.18f)
        b.cylinderY(0f, 0f, 0f, 3.2f, 2.2f, 5.4f, 10, 1f, 1f, 1f)
        b.cylinderY(0f, 3.2f, 0f, 4.2f, 5.4f, 5.8f, 10, 0.96f, 0.96f, 0.98f)
        b.cylinderY(0f, 7.4f, 0f, 3.2f, 5.8f, 1.8f, 10, 1f, 1f, 1f)
        return b.build()
    }

    fun buildFlameCone(): GpuMesh {
        val b = MeshBuilder()
        val segs = 10
        val step = (2.0 * PI / segs).toFloat()
        for (i in 0 until segs) {
            val a0 = i * step; val a1 = (i + 1) * step
            b.triFlat(cos(a0) * 0.16f, sin(a0) * 0.16f, 0f, cos(a1) * 0.16f, sin(a1) * 0.16f, 0f, 0f, 0f, 1.55f, 1f, 1f, 1f)
        }
        return b.build()
    }

    fun buildShadowQuad(): GpuMesh {
        val b = MeshBuilder()
        val hw = 1.48f; val hl = 2.65f
        b.quadFlat(
            Vec3(-hw, 0f, -hl), Vec3(-hw, 0f, hl),
            Vec3(hw, 0f, hl), Vec3(hw, 0f, -hl),
            1f, 1f, 1f,
            0f, 0f, 0f, 1f, 1f, 1f, 1f, 0f
        )
        return b.build()
    }

    fun buildUnitQuadY(): GpuMesh {
        val b = MeshBuilder()
        b.quadFlat(
            Vec3(-0.5f, 0f, -0.5f), Vec3(-0.5f, 0f, 0.5f),
            Vec3(0.5f, 0f, 0.5f), Vec3(0.5f, 0f, -0.5f),
            1f, 1f, 1f,
            0f, 0f, 0f, 1f, 1f, 1f, 1f, 0f
        )
        return b.build()
    }

    fun buildCoinMesh(): GpuMesh = MeshBuilder().apply { coinDisc(0.68f, 0.18f, 14) }.build()

    fun buildSkyDome(top: FloatArray, bottom: FloatArray): GpuMesh {
        val b = MeshBuilder()
        val radius = 560f
        val stacks = 6
        val slices = 14
        for (y in 0 until stacks) {
            val t0 = y.toFloat() / stacks
            val t1 = (y + 1).toFloat() / stacks
            val phi0 = (-0.12f + t0 * 1.12f) * (PI.toFloat() * 0.5f)
            val phi1 = (-0.12f + t1 * 1.12f) * (PI.toFloat() * 0.5f)
            val c0 = lerpColor(bottom, top, t0.coerceIn(0f, 1f))
            val c1 = lerpColor(bottom, top, t1.coerceIn(0f, 1f))
            for (x in 0 until slices) {
                val th0 = (x.toFloat() / slices) * (2f * PI.toFloat())
                val th1 = ((x + 1).toFloat() / slices) * (2f * PI.toFloat())
                val p00 = spherePoint(radius, phi0, th0)
                val p10 = spherePoint(radius, phi0, th1)
                val p11 = spherePoint(radius, phi1, th1)
                val p01 = spherePoint(radius, phi1, th0)
                b.vertex(p00.x, p00.y, p00.z, 0f, 1f, 0f, c0[0], c0[1], c0[2])
                b.vertex(p01.x, p01.y, p01.z, 0f, 1f, 0f, c1[0], c1[1], c1[2])
                b.vertex(p11.x, p11.y, p11.z, 0f, 1f, 0f, c1[0], c1[1], c1[2])
                b.vertex(p00.x, p00.y, p00.z, 0f, 1f, 0f, c0[0], c0[1], c0[2])
                b.vertex(p11.x, p11.y, p11.z, 0f, 1f, 0f, c1[0], c1[1], c1[2])
                b.vertex(p10.x, p10.y, p10.z, 0f, 1f, 0f, c0[0], c0[1], c0[2])
            }
        }
        return b.build()
    }

    private fun spherePoint(r: Float, phi: Float, theta: Float): Vec3 = Vec3(
        r * cos(phi) * cos(theta),
        r * sin(phi),
        r * cos(phi) * sin(theta)
    )

    private fun lerpColor(a: FloatArray, b: FloatArray, t: Float): FloatArray = floatArrayOf(
        a[0] + (b[0] - a[0]) * t,
        a[1] + (b[1] - a[1]) * t,
        a[2] + (b[2] - a[2]) * t
    )
}

object ProceduralTextures {
    fun createAsphaltTexture(): Int {
        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.rgb(218, 218, 222))
        val rng = Random(7)
        val grain = Paint()
        for (i in 0 until 320) {
            val x = rng.nextInt(size); val y = rng.nextInt(size)
            val v = rng.nextInt(185, 248)
            grain.color = Color.rgb(v, v, v)
            canvas.drawRect(x.toFloat(), y.toFloat(), (x + 2).toFloat(), (y + 2).toFloat(), grain)
        }
        val trackPaint = Paint().apply { color = Color.argb(38, 90, 95, 105) }
        canvas.drawRect(26f, 0f, 42f, size.toFloat(), trackPaint)
        canvas.drawRect(86f, 0f, 102f, size.toFloat(), trackPaint)
        val white = Paint().apply { color = Color.rgb(252, 252, 255) }
        canvas.drawRect(4f, 0f, 8f, size.toFloat(), white)
        canvas.drawRect((size - 8).toFloat(), 0f, (size - 4).toFloat(), size.toFloat(), white)
        canvas.drawRect(61f, 12f, 67f, 59f, white)
        canvas.drawRect(61f, 77f, 67f, 121f, white)
        return uploadTexture(bmp, repeat = true)
    }

    fun createTerrainTexture(): Int {
        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.rgb(232, 232, 236))
        val rng = Random(99)
        val p = Paint()
        for (i in 0 until 400) {
            val v = rng.nextInt(200, 255)
            p.color = Color.rgb(v, v, v)
            val x = rng.nextInt(size).toFloat()
            val y = rng.nextInt(size).toFloat()
            canvas.drawRect(x, y, x + rng.nextInt(4, 12), y + rng.nextInt(4, 12), p)
        }
        return uploadTexture(bmp, repeat = true)
    }

    fun createCheckeredTexture(): Int {
        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cells = 8
        val step = size / cells
        val paint = Paint()
        for (y in 0 until cells) {
            for (x in 0 until cells) {
                paint.color = if ((x + y) % 2 == 0) Color.WHITE else Color.rgb(20, 22, 28)
                canvas.drawRect((x * step).toFloat(), (y * step).toFloat(), ((x + 1) * step).toFloat(), ((y + 1) * step).toFloat(), paint)
            }
        }
        return uploadTexture(bmp, repeat = false)
    }

    fun createBoostPadTexture(): Int {
        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.argb(230, 8, 28, 48))
        val cyan = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(0, 238, 255)
            strokeWidth = 18f
            style = Paint.Style.STROKE
        }
        val path = android.graphics.Path()
        for (yOff in listOf(38f, 74f, 110f)) {
            path.reset()
            path.moveTo(16f, yOff + 18f)
            path.lineTo(64f, yOff - 18f)
            path.lineTo(112f, yOff + 18f)
            canvas.drawPath(path, cyan)
        }
        return uploadTexture(bmp, repeat = false)
    }

    fun createShadowTexture(): Int {
        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                size * 0.5f, size * 0.5f, size * 0.48f,
                intArrayOf(Color.argb(175, 0, 0, 0), Color.argb(95, 0, 0, 0), Color.TRANSPARENT),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(size * 0.5f, size * 0.5f, size * 0.48f, paint)
        return uploadTexture(bmp, repeat = false)
    }

    private fun uploadTexture(bmp: Bitmap, repeat: Boolean): Int {
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        val id = ids[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, id)
        val wrap = if (repeat) GLES20.GL_REPEAT else GLES20.GL_CLAMP_TO_EDGE
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, wrap)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, wrap)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
        bmp.recycle()
        return id
    }
}
