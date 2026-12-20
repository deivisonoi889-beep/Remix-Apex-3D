package com.example.engine3d

import com.example.data.TrackSpec
import com.example.data.TrackTheme
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

data class TrackCoin(
    val dist: Float,
    val lateral: Float,
    val pos: Vec3,
    var collected: Boolean = false
)

data class SpectatorNpc(
    val pos: Vec3,
    val yawDeg: Float,
    val shirtR: Float,
    val shirtG: Float,
    val shirtB: Float,
    val flagR: Float,
    val flagG: Float,
    val flagB: Float,
    val hasFlag: Boolean,
    val phaseOffset: Float
)

data class SkyBalloon(
    val center: Vec3,
    val radius: Float,
    val speed: Float,
    val phase: Float,
    val r: Float,
    val g: Float,
    val b: Float
)

data class MinimapPoint(val x: Float, val y: Float)

class TrackWorld(val spec: TrackSpec) {
    private val resolvedPoints = spec.assetGeoJson?.let { GeoJsonTrackLoader.getControlPoints(it) } ?: spec.controlPoints
    val spline = TrackSpline(resolvedPoints, segmentCount = maxOf(180, resolvedPoints.size * 7))
    val roadMesh: GpuMesh
    val curbsMesh: GpuMesh
    val railsMesh: GpuMesh
    val terrainMesh: GpuMesh
    val propsMesh: GpuMesh
    val emissivePropsMesh: GpuMesh
    val startLineMesh: GpuMesh
    val skyDomeMesh: GpuMesh
    val lightPositions: List<Vec3>

    val coins: List<TrackCoin>
    val spectators: List<SpectatorNpc>
    val balloons: List<SkyBalloon>
    val minimapPoints: List<MinimapPoint>
    val minX: Float
    val maxX: Float
    val minZ: Float
    val maxZ: Float

    init {
        val roadBuilder = MeshBuilder()
        val curbBuilder = MeshBuilder()
        val railBuilder = MeshBuilder()
        val terrainBuilder = MeshBuilder()
        val propsBuilder = MeshBuilder()
        val emissiveBuilder = MeshBuilder()
        val startLineBuilder = MeshBuilder()
        val spectatorList = mutableListOf<SpectatorNpc>()
        val balloonList = mutableListOf<SkyBalloon>()

        val halfRoad = spec.roadWidth * 0.5f
        val curbW = 1.15f
        val shoulderW = 5.5f
        val samples = spline.samples
        val count = samples.size

        var bx0 = Float.MAX_VALUE; var bx1 = -Float.MAX_VALUE
        var bz0 = Float.MAX_VALUE; var bz1 = -Float.MAX_VALUE
        for (s in samples) {
            if (s.pos.x < bx0) bx0 = s.pos.x
            if (s.pos.x > bx1) bx1 = s.pos.x
            if (s.pos.z < bz0) bz0 = s.pos.z
            if (s.pos.z > bz1) bz1 = s.pos.z
        }
        val span = maxOf(bx1 - bx0, bz1 - bz0).coerceAtLeast(1f)
        val pad = span * 0.12f
        minX = bx0 - pad; maxX = bx0 + span + pad
        minZ = bz0 - pad; maxZ = bz0 + span + pad

        minimapPoints = samples.filterIndexed { idx, _ -> idx % 3 == 0 }.map { s ->
            toMinimap(s.pos.x, s.pos.z)
        }

        val tc = spec.terrainColor
        val planeR = maxOf(680f, span * 1.45f)
        val planeY = -1.6f
        terrainBuilder.quadFlat(
            Vec3(-planeR, planeY, -planeR),
            Vec3(-planeR, planeY, planeR),
            Vec3(planeR, planeY, planeR),
            Vec3(planeR, planeY, -planeR),
            tc[0], tc[1], tc[2],
            0f, 0f, 0f, 24f, 24f, 24f, 24f, 0f
        )

        val sc = spec.shoulderColor
        val rc = spec.railColor
        val glowRails = spec.theme in setOf(
            TrackTheme.NEON_NIGHT, TrackTheme.OCEAN_BRIDGE, TrackTheme.STADIUM_ONLINE,
            TrackTheme.METRO_RAIN, TrackTheme.CITADEL_SUNSET
        )
        for (i in 0 until count) {
            val s0 = samples[i]
            val s1 = samples[(i + 1) % count]

            val l0 = offset(s0, -halfRoad); val r0 = offset(s0, halfRoad)
            val l1 = offset(s1, -halfRoad); val r1 = offset(s1, halfRoad)
            val v0 = i * 0.45f; val v1 = (i + 1) * 0.45f
            roadBuilder.quadSmooth(
                l0, r0, r1, l1, s0.up, s0.up, s1.up, s1.up,
                spec.asphaltColor[0], spec.asphaltColor[1], spec.asphaltColor[2],
                0f, v0, 1f, v0, 1f, v1, 0f, v1
            )

            val curbCol = if ((i / 2) % 2 == 0) spec.curbColorA else spec.curbColorB
            val lc0 = offset(s0, -(halfRoad + curbW), -0.02f); val lc1 = offset(s1, -(halfRoad + curbW), -0.02f)
            val rc0 = offset(s0, halfRoad + curbW, -0.02f); val rc1 = offset(s1, halfRoad + curbW, -0.02f)
            curbBuilder.quadFlat(lc0, l0, l1, lc1, curbCol[0], curbCol[1], curbCol[2])
            curbBuilder.quadFlat(r0, rc0, rc1, r1, curbCol[0], curbCol[1], curbCol[2])

            val ls0 = offset(s0, -(halfRoad + curbW + shoulderW), -1.35f)
            val ls1 = offset(s1, -(halfRoad + curbW + shoulderW), -1.35f)
            val rs0 = offset(s0, halfRoad + curbW + shoulderW, -1.35f)
            val rs1 = offset(s1, halfRoad + curbW + shoulderW, -1.35f)
            terrainBuilder.quadFlat(ls0, lc0, lc1, ls1, sc[0], sc[1], sc[2])
            terrainBuilder.quadFlat(rc0, rs0, rs1, rc1, sc[0], sc[1], sc[2])

            terrainBuilder.quadFlat(Vec3(ls0.x, planeY, ls0.z), ls0, ls1, Vec3(ls1.x, planeY, ls1.z), sc[0] * 0.72f, sc[1] * 0.72f, sc[2] * 0.72f)
            terrainBuilder.quadFlat(rs0, Vec3(rs0.x, planeY, rs0.z), Vec3(rs1.x, planeY, rs1.z), rs1, sc[0] * 0.72f, sc[1] * 0.72f, sc[2] * 0.72f)

            val railDist = halfRoad + curbW + 0.35f
            val rShade = if ((i / 2) % 2 == 0) 1.0f else 0.85f
            railBuilder.quadFlat(offset(s0, -railDist, 0.35f), offset(s0, -railDist, 1.05f), offset(s1, -railDist, 1.05f), offset(s1, -railDist, 0.35f), rc[0] * rShade, rc[1] * rShade, rc[2] * rShade)
            railBuilder.quadFlat(offset(s0, railDist, 1.05f), offset(s0, railDist, 0.35f), offset(s1, railDist, 0.35f), offset(s1, railDist, 1.05f), rc[0] * rShade, rc[1] * rShade, rc[2] * rShade)

            if (glowRails) {
                val gc = if ((i / 6) % 2 == 0) spec.curbColorA else spec.accentGlow
                emissiveBuilder.quadFlat(offset(s0, -railDist, 1.05f), offset(s0, -railDist, 1.25f), offset(s1, -railDist, 1.25f), offset(s1, -railDist, 1.05f), gc[0], gc[1], gc[2])
                emissiveBuilder.quadFlat(offset(s0, railDist, 1.25f), offset(s0, railDist, 1.05f), offset(s1, railDist, 1.05f), offset(s1, railDist, 1.25f), gc[0], gc[1], gc[2])
            }

            if (i % 4 == 0) {
                val pl = offset(s0, -railDist - 0.1f, 0f)
                val pr = offset(s0, railDist + 0.1f, 0f)
                railBuilder.box(pl.x, pl.y + 0.55f, pl.z, 0.25f, 1.1f, 0.25f, 0.45f, 0.48f, 0.54f)
                railBuilder.box(pr.x, pr.y + 0.55f, pr.z, 0.25f, 1.1f, 0.25f, 0.45f, 0.48f, 0.54f)
            }
        }

        // Start/finish strip & gantry arch
        val start0 = samples[0]; val start1 = samples[1]
        startLineBuilder.quadFlat(
            offset(start0, -halfRoad + 0.2f, 0.04f), offset(start0, halfRoad - 0.2f, 0.04f),
            offset(start1, halfRoad - 0.2f, 0.04f), offset(start1, -halfRoad + 0.2f, 0.04f),
            1f, 1f, 1f, 0f, 0f, 1f, 0f, 1f, 0.45f, 0f, 0.45f
        )

        val archHalf = halfRoad + curbW + 1.2f
        val leftPillar = offset(start0, -archHalf, 0f)
        val rightPillar = offset(start0, archHalf, 0f)
        propsBuilder.box(leftPillar.x, leftPillar.y + 4.8f, leftPillar.z, 1.3f, 9.6f, 1.6f, 0.85f, 0.87f, 0.92f)
        propsBuilder.box(rightPillar.x, rightPillar.y + 4.8f, rightPillar.z, 1.3f, 9.6f, 1.6f, 0.85f, 0.87f, 0.92f)
        val archMid = offset(start0, 0f, 8.8f)
        propsBuilder.box(archMid.x, archMid.y, archMid.z, archHalf * 2f + 1.4f, 1.6f, 1.8f, 0.14f, 0.17f, 0.24f)
        emissiveBuilder.box(archMid.x, archMid.y + 0.85f, archMid.z, archHalf * 2f + 1.2f, 0.35f, 1.9f, spec.accentGlow[0], spec.accentGlow[1], spec.accentGlow[2])
        val lightCenter = offset(start0, 0f, 7.2f)
        lightPositions = listOf(
            Vec3(lightCenter.x - 1.9f, lightCenter.y, lightCenter.z + 0.6f),
            Vec3(lightCenter.x, lightCenter.y, lightCenter.z + 0.6f),
            Vec3(lightCenter.x + 1.9f, lightCenter.y, lightCenter.z + 0.6f)
        )

        // Grandstands + cheering 3D spectators
        val rng = Random(spec.id.hashCode())
        val shirts = listOf(
            Triple(0.96f, 0.24f, 0.20f), Triple(0.14f, 0.62f, 0.98f), Triple(0.98f, 0.80f, 0.18f),
            Triple(0.18f, 0.88f, 0.46f), Triple(0.96f, 0.26f, 0.68f), Triple(0.96f, 0.96f, 0.98f)
        )
        addGrandstand(propsBuilder, emissiveBuilder, samples[count - 6], halfRoad + 13.5f, spec)
        addGrandstand(propsBuilder, emissiveBuilder, samples[10], -(halfRoad + 13.5f), spec)
        for (idx in listOf(count - 10, count - 6, count - 2, 4, 8, 12, 50, 96, 138)) {
            val s = samples[(idx + count) % count]
            for (side in listOf(-1f, 1f)) {
                val baseLat = side * (halfRoad + curbW + 2.8f)
                for (k in 0..2) {
                    val sh = shirts[rng.nextInt(shirts.size)]
                    val fl = shirts[rng.nextInt(shirts.size)]
                    val sp = offset(s, baseLat + side * (k * 1.15f), 0.1f)
                    spectatorList.add(
                        SpectatorNpc(
                            pos = sp,
                            yawDeg = if (side > 0f) -90f else 90f,
                            shirtR = sh.first, shirtG = sh.second, shirtB = sh.third,
                            flagR = fl.first, flagG = fl.second, flagB = fl.third,
                            hasFlag = k == 0 && rng.nextFloat() < 0.72f,
                            phaseOffset = rng.nextFloat() * 6.28f
                        )
                    )
                }
            }
        }

        // Floating hot air balloons for living skybox
        val cxMid = (minX + maxX) * 0.5f
        val czMid = (minZ + maxZ) * 0.5f
        val balloonPalette = listOf(
            Triple(1.0f, 0.36f, 0.12f), Triple(0.08f, 0.82f, 0.98f),
            Triple(0.98f, 0.78f, 0.16f), Triple(0.96f, 0.24f, 0.64f)
        )
        for (bIdx in 0 until 4) {
            val col = balloonPalette[bIdx]
            balloonList.add(
                SkyBalloon(
                    center = Vec3(cxMid + (bIdx - 1.5f) * 65f, 52f + bIdx * 9f, czMid + (if (bIdx % 2 == 0) -80f else 80f)),
                    radius = 28f + bIdx * 8f,
                    speed = 0.08f + bIdx * 0.02f,
                    phase = bIdx * 1.57f,
                    r = col.first, g = col.second, b = col.third
                )
            )
        }

        // Theme-specific rich 3D props
        for (i in 0 until count step 5) {
            val s = samples[i]
            val sideDist = halfRoad + curbW + 5.8f + rng.nextFloat() * 14f
            for (side in listOf(-1f, 1f)) {
                val p = offset(s, side * sideDist, -0.4f)
                if (isTooCloseToTrack(p, samples, i, halfRoad + curbW + 4.5f)) continue

                when (spec.theme) {
                    TrackTheme.COASTAL_DAY -> if (rng.nextFloat() < 0.7f) addPalmTree(propsBuilder, p, rng.nextFloat() * 3.5f + 5.5f) else addRock(propsBuilder, p, 3.2f, 0.72f, 0.68f, 0.58f)
                    TrackTheme.CANYON_SUNSET -> if (rng.nextFloat() < 0.62f) addCanyonSpire(propsBuilder, p, rng.nextFloat() * 8f + 6f, rng.nextFloat() * 18f + 10f) else addCactus(propsBuilder, p, rng.nextFloat() * 1.8f + 3.0f)
                    TrackTheme.ALPINE_SNOW -> {
                        val roll = rng.nextFloat()
                        if (roll < 0.64f) addPineTree(propsBuilder, p, rng.nextFloat() * 4f + 6.5f)
                        else if (roll < 0.84f) addRock(propsBuilder, p, 3.8f, 0.78f, 0.84f, 0.92f)
                        else addAlpineChalet(propsBuilder, emissiveBuilder, p)
                    }
                    TrackTheme.NEON_NIGHT, TrackTheme.METRO_RAIN -> addSkyscraper(propsBuilder, emissiveBuilder, p, rng.nextFloat() * 8f + 7f, rng.nextFloat() * 38f + 14f, rng)
                    TrackTheme.SAKURA_DAY -> addSakuraTree(propsBuilder, p, rng.nextFloat() * 2.5f + 5.5f)
                    TrackTheme.DESERT_OASIS -> if (rng.nextFloat() < 0.58f) addPalmTree(propsBuilder, p, rng.nextFloat() * 3f + 5f) else addRock(propsBuilder, p, 4.2f, 0.86f, 0.62f, 0.34f)
                    TrackTheme.OCEAN_BRIDGE -> {
                        // Suspension bridge pylons & cables
                        if (i % 15 == 0) {
                            propsBuilder.box(p.x, p.y + 18f, p.z, 2.2f, 38f, 2.2f, 0.86f, 0.90f, 0.95f)
                            emissiveBuilder.box(p.x, p.y + 37f, p.z, 1.4f, 1.4f, 1.4f, 0.0f, 0.94f, 1.0f)
                        }
                    }
                    TrackTheme.STADIUM_ONLINE -> addFloodlightTower(propsBuilder, emissiveBuilder, p, spec.accentGlow)
                    TrackTheme.HARBOR_NIGHT -> addCargoOrCrane(propsBuilder, emissiveBuilder, p, rng)
                    TrackTheme.CITADEL_SUNSET -> addCitadelTower(propsBuilder, emissiveBuilder, p, rng.nextFloat() * 14f + 14f)
                }
            }

            if (abs(s.curvature) > 0.14f) {
                val signSide = if (s.curvature > 0f) 1f else -1f
                val sp = offset(s, signSide * (halfRoad + curbW + 1.4f), 0f)
                propsBuilder.box(sp.x, sp.y + 1.25f, sp.z, 0.25f, 2.5f, 0.25f, 0.35f, 0.38f, 0.44f)
                emissiveBuilder.box(sp.x, sp.y + 2.2f, sp.z, 1.5f, 0.9f, 0.24f, 1.0f, 0.45f, 0.08f)
            }
        }

        // Overhead glowing arches for night/sakura/stadium circuits
        if (spec.theme in setOf(TrackTheme.NEON_NIGHT, TrackTheme.METRO_RAIN, TrackTheme.SAKURA_DAY, TrackTheme.STADIUM_ONLINE)) {
            for (i in 24 until count step 28) {
                val s = samples[i]
                val ah = halfRoad + curbW + 0.8f
                val lp = offset(s, -ah, 0f); val rp = offset(s, ah, 0f); val mp = offset(s, 0f, 8.2f)
                if (spec.theme == TrackTheme.SAKURA_DAY) {
                    // Red Torii gate
                    propsBuilder.box(lp.x, lp.y + 4.3f, lp.z, 0.9f, 8.6f, 0.9f, 0.82f, 0.16f, 0.14f)
                    propsBuilder.box(rp.x, rp.y + 4.3f, rp.z, 0.9f, 8.6f, 0.9f, 0.82f, 0.16f, 0.14f)
                    propsBuilder.box(mp.x, mp.y + 0.4f, mp.z, ah * 2f + 2.4f, 0.9f, 1.1f, 0.82f, 0.16f, 0.14f)
                } else {
                    val col = if ((i / 28) % 2 == 0) spec.curbColorA else spec.accentGlow
                    emissiveBuilder.box(lp.x, lp.y + 4.1f, lp.z, 0.45f, 8.2f, 0.45f, col[0], col[1], col[2])
                    emissiveBuilder.box(rp.x, rp.y + 4.1f, rp.z, 0.45f, 8.2f, 0.45f, col[0], col[1], col[2])
                    emissiveBuilder.box(mp.x, mp.y, mp.z, ah * 2f + 0.6f, 0.45f, 0.45f, col[0], col[1], col[2])
                }
            }
        }

        // Distant scenic mountain / skyline ring
        for (i in 0 until 18) {
            val angle = (i.toFloat() / 18f) * 6.28318f
            val dist = 340f + (i % 3) * 40f
            val cx = cxMid + cos(angle) * dist
            val cz = czMid + sin(angle) * dist
            val h = 42f + (i % 4) * 18f
            val mc = when (spec.theme) {
                TrackTheme.COASTAL_DAY, TrackTheme.OCEAN_BRIDGE -> floatArrayOf(0.28f, 0.52f, 0.52f)
                TrackTheme.CANYON_SUNSET, TrackTheme.DESERT_OASIS -> floatArrayOf(0.72f, 0.36f, 0.18f)
                TrackTheme.ALPINE_SNOW -> floatArrayOf(0.84f, 0.90f, 0.97f)
                TrackTheme.SAKURA_DAY -> floatArrayOf(0.56f, 0.52f, 0.68f)
                TrackTheme.CITADEL_SUNSET -> floatArrayOf(0.38f, 0.22f, 0.28f)
                else -> floatArrayOf(0.08f, 0.10f, 0.24f)
            }
            propsBuilder.cylinderY(cx, -2f, cz, h, 52f, 12f, 6, mc[0], mc[1], mc[2])
        }

        coins = emptyList()
        spectators = spectatorList
        balloons = balloonList

        roadMesh = roadBuilder.build()
        curbsMesh = curbBuilder.build()
        railsMesh = railBuilder.build()
        terrainMesh = terrainBuilder.build()
        propsMesh = propsBuilder.build()
        emissivePropsMesh = emissiveBuilder.build()
        startLineMesh = startLineBuilder.build()
        skyDomeMesh = CarMeshFactory.buildSkyDome(spec.skyTop, spec.skyBottom)
    }

    fun resetCoins() { for (c in coins) c.collected = false }

    fun toMinimap(wx: Float, wz: Float): MinimapPoint = MinimapPoint(
        ((wx - minX) / (maxX - minX)).coerceIn(0f, 1f),
        ((wz - minZ) / (maxZ - minZ)).coerceIn(0f, 1f)
    )

    private fun offset(s: SplineSample, lateral: Float, upOffset: Float = 0f): Vec3 = Vec3(
        s.pos.x + s.right.x * lateral + s.up.x * upOffset,
        s.pos.y + s.right.y * lateral + s.up.y * upOffset,
        s.pos.z + s.right.z * lateral + s.up.z * upOffset
    )

    private fun isTooCloseToTrack(p: Vec3, samples: List<SplineSample>, selfIdx: Int, minClear: Float): Boolean {
        val minSq = minClear * minClear
        for (j in samples.indices step 3) {
            if (abs(j - selfIdx) < 8 || abs(j - selfIdx) > samples.size - 8) continue
            val dx = p.x - samples[j].pos.x; val dz = p.z - samples[j].pos.z
            if (dx * dx + dz * dz < minSq) return true
        }
        return false
    }

    private fun addPalmTree(b: MeshBuilder, p: Vec3, h: Float) {
        b.cylinderY(p.x, p.y, p.z, h, 0.55f, 0.30f, 6, 0.52f, 0.34f, 0.18f)
        for (k in 0 until 6) {
            val a = k * (6.28318f / 6f)
            b.box(p.x + cos(a) * 2.2f, p.y + h - 0.3f, p.z + sin(a) * 2.2f, 2.2f, 0.25f, 0.9f, 0.18f, 0.72f, 0.24f)
        }
    }

    private fun addSakuraTree(b: MeshBuilder, p: Vec3, h: Float) {
        b.cylinderY(p.x, p.y, p.z, h * 0.65f, 0.50f, 0.28f, 6, 0.36f, 0.22f, 0.16f)
        b.cylinderY(p.x, p.y + h * 0.55f, p.z, h * 0.42f, 2.9f, 1.4f, 7, 0.98f, 0.62f, 0.78f)
    }

    private fun addRock(b: MeshBuilder, p: Vec3, size: Float, r: Float, g: Float, bl: Float) {
        b.cylinderY(p.x, p.y, p.z, size * 0.9f, size, size * 0.45f, 6, r, g, bl)
    }

    private fun addCanyonSpire(b: MeshBuilder, p: Vec3, w: Float, h: Float) {
        b.cylinderY(p.x, p.y - 2f, p.z, h, w, w * 0.52f, 6, 0.76f, 0.30f, 0.15f)
        b.cylinderY(p.x, p.y + h - 2f, p.z, h * 0.22f, w * 0.56f, w * 0.38f, 6, 0.88f, 0.46f, 0.22f)
    }

    private fun addCactus(b: MeshBuilder, p: Vec3, h: Float) {
        b.cylinderY(p.x, p.y, p.z, h, 0.40f, 0.36f, 6, 0.16f, 0.58f, 0.24f)
        b.box(p.x + 0.7f, p.y + h * 0.6f, p.z, 0.9f, 0.45f, 0.45f, 0.16f, 0.58f, 0.24f)
        b.box(p.x + 1.0f, p.y + h * 0.8f, p.z, 0.42f, 1.1f, 0.42f, 0.16f, 0.58f, 0.24f)
    }

    private fun addSkyscraper(b: MeshBuilder, e: MeshBuilder, p: Vec3, w: Float, h: Float, rng: Random) {
        b.box(p.x, p.y + h * 0.5f - 2f, p.z, w, h, w, 0.08f, 0.10f, 0.20f)
        val winCol = if (rng.nextBoolean()) floatArrayOf(0.0f, 0.88f, 1.0f) else floatArrayOf(1.0f, 0.20f, 0.72f)
        e.box(p.x, p.y + h - 2.3f, p.z, w + 0.25f, 0.6f, w + 0.25f, winCol[0], winCol[1], winCol[2])
        if (h > 24f) e.box(p.x, p.y + h * 0.62f - 2f, p.z, w + 0.2f, 0.45f, w + 0.2f, 0.96f, 0.82f, 0.30f)
    }

    private fun addFloodlightTower(b: MeshBuilder, e: MeshBuilder, p: Vec3, glow: FloatArray) {
        b.box(p.x, p.y + 8f, p.z, 1.1f, 16f, 1.1f, 0.30f, 0.34f, 0.44f)
        e.box(p.x, p.y + 16.2f, p.z, 4.4f, 1.4f, 0.8f, glow[0], glow[1], glow[2])
    }

    private fun addCargoOrCrane(b: MeshBuilder, e: MeshBuilder, p: Vec3, rng: Random) {
        if (rng.nextFloat() < 0.7f) {
            val c = if (rng.nextBoolean()) floatArrayOf(0.86f, 0.28f, 0.16f) else floatArrayOf(0.14f, 0.52f, 0.86f)
            b.box(p.x, p.y + 2.2f, p.z, 5.5f, 4.4f, 10.5f, c[0], c[1], c[2])
        } else {
            b.box(p.x, p.y + 10f, p.z, 1.4f, 20f, 1.4f, 0.96f, 0.68f, 0.12f)
            b.box(p.x + 5f, p.y + 19f, p.z, 11f, 1.2f, 1.2f, 0.96f, 0.68f, 0.12f)
            e.box(p.x, p.y + 21f, p.z, 1.0f, 0.8f, 1.0f, 1f, 0.28f, 0.12f)
        }
    }

    private fun addCitadelTower(b: MeshBuilder, e: MeshBuilder, p: Vec3, h: Float) {
        b.cylinderY(p.x, p.y, p.z, h, 4.5f, 3.6f, 8, 0.86f, 0.80f, 0.74f)
        e.box(p.x, p.y + h + 0.5f, p.z, 4.6f, 0.6f, 4.6f, 1.0f, 0.78f, 0.20f)
    }

    private fun addGrandstand(b: MeshBuilder, e: MeshBuilder, s: SplineSample, lat: Float, spec: TrackSpec) {
        val base = offset(s, lat, -0.5f)
        b.box(base.x, base.y + 3.0f, base.z, 8.5f, 6.0f, 22f, 0.22f, 0.26f, 0.34f)
        b.box(base.x, base.y + 7.2f, base.z, 9.8f, 0.8f, 23f, 0.92f, 0.94f, 0.96f)
        e.box(base.x, base.y + 7.7f, base.z, 10.0f, 0.35f, 23.2f, spec.accentGlow[0], spec.accentGlow[1], spec.accentGlow[2])
    }

    private fun addPineTree(b: MeshBuilder, p: Vec3, h: Float) {
        b.cylinderY(p.x, p.y, p.z, h * 0.28f, 0.45f, 0.30f, 6, 0.36f, 0.22f, 0.12f)
        b.cylinderY(p.x, p.y + h * 0.22f, p.z, h * 0.36f, 2.5f, 0.45f, 6, 0.12f, 0.38f, 0.24f)
        b.cylinderY(p.x, p.y + h * 0.48f, p.z, h * 0.32f, 1.95f, 0.35f, 6, 0.16f, 0.44f, 0.28f)
        b.cylinderY(p.x, p.y + h * 0.72f, p.z, h * 0.28f, 1.25f, 0.08f, 6, 0.92f, 0.96f, 1.0f)
    }

    private fun addAlpineChalet(b: MeshBuilder, e: MeshBuilder, p: Vec3) {
        b.box(p.x, p.y + 2.2f, p.z, 6.2f, 4.4f, 7.6f, 0.46f, 0.28f, 0.15f)
        b.prism(p.x, p.z, p.y + 4.4f, p.y + 6.9f, 7.2f, 8.6f, 1.2f, 8.6f, 0f, 0.94f, 0.97f, 1.0f)
        e.box(p.x - 3.16f, p.y + 2.2f, p.z - 1.5f, 0.18f, 1.4f, 1.5f, 1.0f, 0.78f, 0.28f)
        e.box(p.x - 3.16f, p.y + 2.2f, p.z + 1.5f, 0.18f, 1.4f, 1.5f, 1.0f, 0.78f, 0.28f)
        e.box(p.x + 3.16f, p.y + 2.2f, p.z, 0.18f, 1.4f, 1.8f, 1.0f, 0.78f, 0.28f)
    }
}
