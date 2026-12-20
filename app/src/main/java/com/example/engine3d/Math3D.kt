package com.example.engine3d

import com.example.data.TrackPoint3D
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class Vec3(val x: Float, val y: Float, val z: Float)

data class SplineSample(
    val pos: Vec3,
    val forward: Vec3,
    val right: Vec3,
    val up: Vec3,
    val bankRad: Float,
    val dist: Float,
    val curvature: Float
)

/**
 * Closed Catmull-Rom 3D spline with precomputed arc-length table for constant-speed
 * queries, elevation hills, banking, curvature, and smooth AI/camera look-ahead.
 */
class TrackSpline(
    controlPoints: List<TrackPoint3D>,
    val segmentCount: Int = 260
) {
    val samples: List<SplineSample>
    val totalLength: Float

    init {
        val n = controlPoints.size
        val rawPos = Array(segmentCount) { i ->
            val tGlobal = (i.toFloat() / segmentCount) * n
            val seg = tGlobal.toInt() % n
            val t = tGlobal - tGlobal.toInt()
            val p0 = controlPoints[(seg - 1 + n) % n]
            val p1 = controlPoints[seg]
            val p2 = controlPoints[(seg + 1) % n]
            val p3 = controlPoints[(seg + 2) % n]
            Triple(
                catmullRom(p0.x, p1.x, p2.x, p3.x, t),
                catmullRom(p0.y, p1.y, p2.y, p3.y, t),
                catmullRom(p0.z, p1.z, p2.z, p3.z, t)
            )
        }
        val rawBank = FloatArray(segmentCount) { i ->
            val tGlobal = (i.toFloat() / segmentCount) * n
            val seg = tGlobal.toInt() % n
            val t = tGlobal - tGlobal.toInt()
            val p0 = controlPoints[(seg - 1 + n) % n]
            val p1 = controlPoints[seg]
            val p2 = controlPoints[(seg + 1) % n]
            val p3 = controlPoints[(seg + 2) % n]
            catmullRom(p0.bankDeg, p1.bankDeg, p2.bankDeg, p3.bankDeg, t) * (PI.toFloat() / 180f)
        }

        val cumDist = FloatArray(segmentCount)
        var acc = 0f
        for (i in 1 until segmentCount) {
            val dx = rawPos[i].first - rawPos[i - 1].first
            val dy = rawPos[i].second - rawPos[i - 1].second
            val dz = rawPos[i].third - rawPos[i - 1].third
            acc += sqrt(dx * dx + dy * dy + dz * dz)
            cumDist[i] = acc
        }
        val closeDx = rawPos[0].first - rawPos[segmentCount - 1].first
        val closeDy = rawPos[0].second - rawPos[segmentCount - 1].second
        val closeDz = rawPos[0].third - rawPos[segmentCount - 1].third
        totalLength = acc + sqrt(closeDx * closeDx + closeDy * closeDy + closeDz * closeDz)

        samples = List(segmentCount) { i ->
            val prev = rawPos[(i - 1 + segmentCount) % segmentCount]
            val curr = rawPos[i]
            val next = rawPos[(i + 1) % segmentCount]
            val fwd = normalize(next.first - prev.first, next.second - prev.second, next.third - prev.third)
            val worldUp = Vec3(0f, 1f, 0f)
            val flatRight = normalize(cross(fwd, worldUp))
            val bank = rawBank[i]
            val cb = cos(bank)
            val sb = sin(bank)
            val rawUp = normalize(cross(flatRight, fwd))
            val right = normalize(
                flatRight.x * cb + rawUp.x * sb,
                flatRight.y * cb + rawUp.y * sb,
                flatRight.z * cb + rawUp.z * sb
            )
            val up = normalize(cross(right, fwd))

            // Curvature estimate for chevron signs and AI corner braking
            val prev2 = rawPos[(i - 4 + segmentCount) % segmentCount]
            val next2 = rawPos[(i + 4) % segmentCount]
            val f1 = normalize(curr.first - prev2.first, 0f, curr.third - prev2.third)
            val f2 = normalize(next2.first - curr.first, 0f, next2.third - curr.third)
            val turnCross = f1.x * f2.z - f1.z * f2.x
            SplineSample(
                pos = Vec3(curr.first, curr.second, curr.third),
                forward = fwd,
                right = right,
                up = up,
                bankRad = bank,
                dist = cumDist[i],
                curvature = turnCross
            )
        }
    }

    fun sampleAtDistance(distance: Float): SplineSample {
        var d = distance % totalLength
        if (d < 0f) d += totalLength

        var lo = 0
        var hi = segmentCount - 1
        while (lo < hi) {
            val mid = (lo + hi + 1) ushr 1
            if (samples[mid].dist <= d) lo = mid else hi = mid - 1
        }
        val a = samples[lo]
        val b = samples[(lo + 1) % segmentCount]
        val segLen = if (lo == segmentCount - 1) totalLength - a.dist else b.dist - a.dist
        val t = if (segLen > 0.0001f) ((d - a.dist) / segLen).coerceIn(0f, 1f) else 0f

        val pos = Vec3(
            a.pos.x + (b.pos.x - a.pos.x) * t,
            a.pos.y + (b.pos.y - a.pos.y) * t,
            a.pos.z + (b.pos.z - a.pos.z) * t
        )
        val fwd = normalize(
            a.forward.x + (b.forward.x - a.forward.x) * t,
            a.forward.y + (b.forward.y - a.forward.y) * t,
            a.forward.z + (b.forward.z - a.forward.z) * t
        )
        val right = normalize(
            a.right.x + (b.right.x - a.right.x) * t,
            a.right.y + (b.right.y - a.right.y) * t,
            a.right.z + (b.right.z - a.right.z) * t
        )
        val up = normalize(cross(right, fwd))
        return SplineSample(
            pos = pos,
            forward = fwd,
            right = right,
            up = up,
            bankRad = a.bankRad + (b.bankRad - a.bankRad) * t,
            dist = d,
            curvature = a.curvature + (b.curvature - a.curvature) * t
        )
    }

    companion object {
        fun catmullRom(p0: Float, p1: Float, p2: Float, p3: Float, t: Float): Float {
            val t2 = t * t
            val t3 = t2 * t
            return 0.5f * (
                (2f * p1) +
                    (-p0 + p2) * t +
                    (2f * p0 - 5f * p1 + 4f * p2 - p3) * t2 +
                    (-p0 + 3f * p1 - 3f * p2 + p3) * t3
                )
        }

        fun normalize(x: Float, y: Float, z: Float): Vec3 {
            val len = sqrt(x * x + y * y + z * z)
            return if (len > 0.00001f) Vec3(x / len, y / len, z / len) else Vec3(0f, 1f, 0f)
        }

        fun normalize(v: Vec3): Vec3 = normalize(v.x, v.y, v.z)

        fun cross(a: Vec3, b: Vec3): Vec3 = Vec3(
            a.y * b.z - a.z * b.y,
            a.z * b.x - a.x * b.z,
            a.x * b.y - a.y * b.x
        )

        fun dot(a: Vec3, b: Vec3): Float = a.x * b.x + a.y * b.y + a.z * b.z
    }
}

fun lerpFloat(a: Float, b: Float, t: Float): Float = a + (b - a) * t
