package com.example.engine3d

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

data class AabbCollider(
    val minX: Float,
    val maxX: Float,
    val minZ: Float,
    val maxZ: Float
)

data class CityRamp(
    val cx: Float,
    val cz: Float,
    val halfW: Float,
    val length: Float,
    val height: Float,
    val alongX: Boolean,
    val dirSign: Float // +1 or -1
)

data class SpeedTrap(
    val id: String,
    val x: Float,
    val z: Float,
    val radius: Float
)

data class CityBeacon(
    val id: Int,
    val x: Float,
    val z: Float,
    var collected: Boolean = false
)

data class CityRoadRect(
    val x0: Float,
    val z0: Float,
    val x1: Float,
    val z1: Float
)

/**
 * 560m x 560m open-world coastal metropolis for Free Roam Mode (unlocked after Story Mode):
 * Downtown skyscrapers, central park fountain, beach promenade, industrial harbor docks,
 * outer highway ring, 4 stunt ramps, 4 speed-trap radars, 10 collectible beacons, and AABB colliders.
 */
class CityFreeRoamWorld {
    val worldHalf = 280f
    val roadMesh: GpuMesh
    val groundMesh: GpuMesh
    val propsMesh: GpuMesh
    val emissiveMesh: GpuMesh
    val skyDomeMesh: GpuMesh
    val colliders: List<AabbCollider>
    val ramps: List<CityRamp>
    val speedTraps: List<SpeedTrap>
    val beacons: List<CityBeacon>
    val minimapRoads: List<CityRoadRect>

    init {
        val ground = MeshBuilder()
        val road = MeshBuilder()
        val props = MeshBuilder()
        val emissive = MeshBuilder()
        val colList = mutableListOf<AabbCollider>()
        val roadRects = mutableListOf<CityRoadRect>()

        // Base coastal city slab + surrounding ocean
        ground.quadFlat(
            Vec3(-640f, -1.8f, -640f), Vec3(-640f, -1.8f, 640f),
            Vec3(640f, -1.8f, 640f), Vec3(640f, -1.8f, -640f),
            0.06f, 0.44f, 0.72f
        )
        // Concrete/grass city island
        ground.box(0f, -0.9f, 0f, 540f, 1.8f, 540f, 0.22f, 0.28f, 0.24f)
        // Golden sandy beach promenade along west side (-X)
        ground.box(-235f, -0.82f, 0f, 70f, 1.82f, 520f, 0.90f, 0.80f, 0.56f)
        // Industrial harbor concrete along east side (+X)
        ground.box(232f, -0.82f, 0f, 76f, 1.82f, 520f, 0.30f, 0.32f, 0.36f)
        // Central Park green lawn
        ground.box(0f, 0.04f, 0f, 92f, 0.08f, 92f, 0.16f, 0.56f, 0.28f)
        // Central Park fountain pool & spire
        props.cylinderY(0f, 0.08f, 0f, 0.7f, 14f, 14f, 16, 0.78f, 0.82f, 0.88f)
        emissive.cylinderY(0f, 0.12f, 0f, 0.68f, 12.2f, 12.2f, 16, 0.08f, 0.86f, 1.0f)
        props.cylinderY(0f, 0.6f, 0f, 5.2f, 2.2f, 0.6f, 8, 0.90f, 0.92f, 0.96f)
        emissive.cylinderY(0f, 5.8f, 0f, 2.2f, 0.9f, 1.8f, 8, 0.30f, 0.94f, 1.0f)
        colList.add(AabbCollider(-14f, 14f, -14f, 14f))

        // Road grid (avenues + highway ring)
        fun addRoad(x0: Float, z0: Float, x1: Float, z1: Float, y: Float = 0.06f) {
            val w = x1 - x0
            val l = z1 - z0
            val uScale = (w / 14f).coerceAtLeast(1f)
            val vScale = (l / 14f).coerceAtLeast(1f)
            road.quadFlat(
                Vec3(x0, y, z0), Vec3(x0, y, z1),
                Vec3(x1, y, z1), Vec3(x1, y, z0),
                0.22f, 0.24f, 0.28f,
                0f, 0f, 0f, vScale, uScale, vScale, uScale, 0f
            )
            roadRects.add(CityRoadRect(x0, z0, x1, z1))
        }

        // Cross avenues around central park & districts
        val avCoords = listOf(-185f, -72f, 72f, 185f)
        for (c in avCoords) {
            addRoad(c - 12f, -245f, c + 12f, 245f)
            addRoad(-245f, c - 12f, 245f, c + 12f)
        }
        // Main center boulevard into park ring
        addRoad(-10f, -245f, 10f, -52f)
        addRoad(-10f, 52f, 10f, 245f)
        addRoad(-245f, -10f, -52f, 10f)
        addRoad(52f, -10f, 245f, 10f)

        // Outer neon-accented highway ring
        addRoad(-252f, -252f, 252f, -228f, 0.07f)
        addRoad(-252f, 228f, 252f, 252f, 0.07f)
        addRoad(-252f, -252f, -228f, 252f, 0.07f)
        addRoad(228f, -252f, 252f, 252f, 0.07f)

        // City blocks: downtown skyscrapers, harbor containers, beach palms
        val rng = Random(2026)
        val blockCenters = listOf(-128f, 128f)
        for (bx in listOf(-128f, 0f, 128f)) {
            for (bz in listOf(-128f, 0f, 128f)) {
                if (bx == 0f && bz == 0f) continue // Central Park stays open!
                if (bx in blockCenters && bz in blockCenters) {
                    // Downtown tall skyscrapers
                    val offsets = listOf(Pair(-20f, -20f), Pair(20f, -20f), Pair(-20f, 20f), Pair(20f, 20f))
                    for ((ox, oz) in offsets) {
                        val cx = bx + ox
                        val cz = bz + oz
                        val w = rng.nextFloat() * 8f + 16f
                        val h = rng.nextFloat() * 44f + 22f
                        val bodyCol = rng.nextFloat() * 0.14f + 0.10f
                        props.box(cx, h * 0.5f, cz, w, h, w, bodyCol, bodyCol + 0.03f, bodyCol + 0.08f)
                        val neon = if (rng.nextBoolean()) floatArrayOf(0.0f, 0.90f, 1.0f) else floatArrayOf(1.0f, 0.42f, 0.14f)
                        emissive.box(cx, h - 1.2f, cz, w + 0.4f, 0.9f, w + 0.4f, neon[0], neon[1], neon[2])
                        emissive.box(cx, h * 0.55f, cz, w + 0.3f, 0.5f, w + 0.3f, 0.96f, 0.86f, 0.42f)
                        colList.add(AabbCollider(cx - w * 0.5f, cx + w * 0.5f, cz - w * 0.5f, cz + w * 0.5f))
                    }
                } else {
                    // Low plaza / cafe buildings with wide drivable alleys
                    val cx = bx
                    val cz = bz
                    val w = 22f
                    val h = 16f + rng.nextFloat() * 14f
                    props.box(cx, h * 0.5f, cz, w, h, w, 0.24f, 0.28f, 0.36f)
                    emissive.box(cx, h - 0.8f, cz, w + 0.4f, 0.7f, w + 0.4f, 1.0f, 0.78f, 0.22f)
                    colList.add(AabbCollider(cx - w * 0.5f, cx + w * 0.5f, cz - w * 0.5f, cz + w * 0.5f))
                }
            }
        }

        // West Beach palm promenade
        for (z in -210..210 step 42) {
            val px = -212f
            props.cylinderY(px, 0f, z.toFloat(), 8f, 0.55f, 0.30f, 6, 0.52f, 0.34f, 0.18f)
            for (k in 0 until 5) {
                val a = k * (2f * PI.toFloat() / 5f)
                props.box(px + cos(a) * 2.2f, 7.8f, z + sin(a) * 2.2f, 2.2f, 0.3f, 0.9f, 0.18f, 0.74f, 0.26f)
            }
        }

        // East Industrial Harbor cargo containers & cranes
        val containerColors = listOf(
            floatArrayOf(0.86f, 0.24f, 0.18f),
            floatArrayOf(0.14f, 0.48f, 0.88f),
            floatArrayOf(0.94f, 0.72f, 0.14f)
        )
        for ((idx, z) in (-190..190 step 64).withIndex()) {
            val c = containerColors[idx % containerColors.size]
            val cx = 212f
            props.box(cx, 2.4f, z.toFloat(), 8f, 4.8f, 22f, c[0], c[1], c[2])
            colList.add(AabbCollider(cx - 4f, cx + 4f, z - 11f, z + 11f))
            // Yellow dock crane gantry
            props.box(cx + 38f, 14f, z.toFloat(), 2.2f, 28f, 2.2f, 0.98f, 0.72f, 0.10f)
            props.box(cx + 28f, 26f, z.toFloat(), 24f, 2.0f, 2.0f, 0.98f, 0.72f, 0.10f)
            emissive.box(cx + 38f, 28.4f, z.toFloat(), 1.4f, 1.0f, 1.4f, 1f, 0.2f, 0.1f)
        }

        // 4 Glowing Stunt Ramps
        ramps = listOf(
            CityRamp(cx = 0f, cz = -140f, halfW = 6.5f, length = 18f, height = 4.6f, alongX = false, dirSign = -1f),
            CityRamp(cx = 0f, cz = 140f, halfW = 6.5f, length = 18f, height = 4.6f, alongX = false, dirSign = 1f),
            CityRamp(cx = -140f, cz = 0f, halfW = 6.5f, length = 18f, height = 4.4f, alongX = true, dirSign = -1f),
            CityRamp(cx = 140f, cz = 0f, halfW = 6.5f, length = 18f, height = 4.4f, alongX = true, dirSign = 1f)
        )
        for (rmp in ramps) {
            if (rmp.alongX) {
                val xLow = rmp.cx - rmp.dirSign * rmp.length * 0.5f
                val xHigh = rmp.cx + rmp.dirSign * rmp.length * 0.5f
                val hw = rmp.halfW
                val a = Vec3(xLow, 0.08f, rmp.cz - hw)
                val b = Vec3(xLow, 0.08f, rmp.cz + hw)
                val c = Vec3(xHigh, rmp.height, rmp.cz + hw)
                val d = Vec3(xHigh, rmp.height, rmp.cz - hw)
                props.quadFlat(a, b, c, d, 0.18f, 0.22f, 0.30f)
                emissive.box(xHigh, rmp.height, rmp.cz, 0.5f, 0.35f, hw * 2f, 1.0f, 0.45f, 0.08f)
            } else {
                val zLow = rmp.cz - rmp.dirSign * rmp.length * 0.5f
                val zHigh = rmp.cz + rmp.dirSign * rmp.length * 0.5f
                val hw = rmp.halfW
                val a = Vec3(rmp.cx - hw, 0.08f, zLow)
                val b = Vec3(rmp.cx + hw, 0.08f, zLow)
                val c = Vec3(rmp.cx + hw, rmp.height, zHigh)
                val d = Vec3(rmp.cx - hw, rmp.height, zHigh)
                props.quadFlat(a, b, c, d, 0.18f, 0.22f, 0.30f)
                emissive.box(rmp.cx, rmp.height, zHigh, hw * 2f, 0.35f, 0.5f, 0.0f, 0.94f, 1.0f)
            }
        }

        // 4 Speed-Trap Radar Arches
        speedTraps = listOf(
            SpeedTrap("norte", 0f, -185f, 13f),
            SpeedTrap("sul", 0f, 185f, 13f),
            SpeedTrap("orla", -185f, 0f, 13f),
            SpeedTrap("porto", 185f, 0f, 13f)
        )
        for (st in speedTraps) {
            props.box(st.x - 10f, 4.5f, st.z, 0.8f, 9f, 0.8f, 0.34f, 0.38f, 0.44f)
            props.box(st.x + 10f, 4.5f, st.z, 0.8f, 9f, 0.8f, 0.34f, 0.38f, 0.44f)
            emissive.box(st.x, 8.8f, st.z, 21f, 0.7f, 0.9f, 0.12f, 0.96f, 0.48f)
        }

        // 10 Collectible Glowing City Beacons
        beacons = listOf(
            CityBeacon(0, 0f, -68f),
            CityBeacon(1, -72f, -185f),
            CityBeacon(2, 72f, -185f),
            CityBeacon(3, -185f, -120f),
            CityBeacon(4, -185f, 120f),
            CityBeacon(5, 185f, -120f),
            CityBeacon(6, 185f, 120f),
            CityBeacon(7, 0f, 70f),
            CityBeacon(8, -72f, 185f),
            CityBeacon(9, 72f, 185f)
        )

        groundMesh = ground.build()
        roadMesh = road.build()
        propsMesh = props.build()
        emissiveMesh = emissive.build()
        skyDomeMesh = CarMeshFactory.buildSkyDome(
            floatArrayOf(0.16f, 0.48f, 0.92f),
            floatArrayOf(0.72f, 0.88f, 0.99f)
        )
        colliders = colList
        minimapRoads = roadRects
    }

    fun resetBeacons() {
        for (b in beacons) b.collected = false
    }

    fun sampleRampHeight(x: Float, z: Float): Float {
        var maxH = 0f
        for (rmp in ramps) {
            if (rmp.alongX) {
                if (abs(z - rmp.cz) <= rmp.halfW && abs(x - rmp.cx) <= rmp.length * 0.5f) {
                    val t = ((x - (rmp.cx - rmp.dirSign * rmp.length * 0.5f)) * rmp.dirSign) / rmp.length
                    if (t in 0f..1f) maxH = maxOf(maxH, t * rmp.height)
                }
            } else {
                if (abs(x - rmp.cx) <= rmp.halfW && abs(z - rmp.cz) <= rmp.length * 0.5f) {
                    val t = ((z - (rmp.cz - rmp.dirSign * rmp.length * 0.5f)) * rmp.dirSign) / rmp.length
                    if (t in 0f..1f) maxH = maxOf(maxH, t * rmp.height)
                }
            }
        }
        return maxH
    }

    fun districtAt(x: Float, z: Float): String = when {
        abs(x) < 58f && abs(z) < 58f -> "PARQUE CENTRAL"
        x < -155f -> "ORLA DA PRAIA"
        x > 155f -> "DOCAS DO PORTO"
        z < -175f -> "ANEL NORTE"
        z > 175f -> "ANEL SUL"
        else -> "CENTRO METRÓPOLE"
    }

    fun toMinimapX(x: Float): Float = ((x + worldHalf) / (worldHalf * 2f)).coerceIn(0f, 1f)
    fun toMinimapZ(z: Float): Float = ((z + worldHalf) / (worldHalf * 2f)).coerceIn(0f, 1f)
}
