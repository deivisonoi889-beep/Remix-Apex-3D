package com.example.engine3d

import android.content.res.AssetManager
import com.example.data.TrackPoint3D
import org.json.JSONObject
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

object GeoJsonTrackLoader {
    private val cache = mutableMapOf<String, List<TrackPoint3D>>()

    @Volatile
    private var loaded = false

    fun preloadAll(assets: AssetManager) {
        if (loaded) return
        val configs = listOf(
            GeoTrackCfg("interlagos.geojson", targetLen = 1480f, numPts = 32, smoothPasses = 2, elevAmp = 7.5f, elevPhase = 0.8f),
            GeoTrackCfg("monaco.geojson", targetLen = 1420f, numPts = 34, smoothPasses = 2, elevAmp = 5.5f, elevPhase = 0.2f),
            GeoTrackCfg("monza.geojson", targetLen = 1560f, numPts = 30, smoothPasses = 2, elevAmp = 2.2f, elevPhase = 0.0f),
            GeoTrackCfg("spa.geojson", targetLen = 1600f, numPts = 32, smoothPasses = 2, elevAmp = 10.5f, elevPhase = 1.4f),
            GeoTrackCfg("marina_bay.geojson", targetLen = 1480f, numPts = 32, smoothPasses = 2, elevAmp = 1.8f, elevPhase = 0.4f),
            GeoTrackCfg("yas_marina.geojson", targetLen = 1480f, numPts = 32, smoothPasses = 2, elevAmp = 2.4f, elevPhase = 0.6f)
        )
        synchronized(cache) {
            if (loaded) return
            for (cfg in configs) {
                loadFromAsset(assets, cfg)?.let { cache[cfg.fileName] = it }
            }
            loaded = true
        }
    }

    fun getControlPoints(fileName: String): List<TrackPoint3D>? = synchronized(cache) {
        cache[fileName]
    }

    private data class GeoTrackCfg(
        val fileName: String,
        val targetLen: Float,
        val numPts: Int,
        val smoothPasses: Int,
        val elevAmp: Float,
        val elevPhase: Float
    )

    private fun loadFromAsset(assets: AssetManager, cfg: GeoTrackCfg): List<TrackPoint3D>? {
        return runCatching {
            val raw = assets.open("tracks/${cfg.fileName}").bufferedReader().use { it.readText() }
            val root = JSONObject(raw)
            val coords = root.getJSONArray("features")
                .getJSONObject(0)
                .getJSONObject("geometry")
                .getJSONArray("coordinates")

            val rawCount = coords.length()
            if (rawCount < 8) return null

            var latSum = 0.0
            var lonSum = 0.0
            val lons = DoubleArray(rawCount)
            val lats = DoubleArray(rawCount)
            for (i in 0 until rawCount) {
                val pair = coords.getJSONArray(i)
                val lon = pair.getDouble(0)
                val lat = pair.getDouble(1)
                lons[i] = lon
                lats[i] = lat
                lonSum += lon
                latSum += lat
            }
            val lat0 = latSum / rawCount
            val lon0 = lonSum / rawCount
            val cosLat = cos(lat0 * PI / 180.0)

            val mx = ArrayList<Double>(rawCount)
            val mz = ArrayList<Double>(rawCount)
            for (i in 0 until rawCount) {
                val x = (lons[i] - lon0) * 111320.0 * cosLat
                val z = -(lats[i] - lat0) * 110540.0
                mx.add(x)
                mz.add(z)
            }
            // Drop duplicate closing point if identical to start
            if (mx.size > 4 && hypot(mx.first() - mx.last(), mz.first() - mz.last()) < 1.0) {
                mx.removeAt(mx.lastIndex)
                mz.removeAt(mz.lastIndex)
            }

            val n = mx.size
            val cum = DoubleArray(n + 1)
            for (i in 1..n) {
                val a = i - 1
                val b = i % n
                cum[i] = cum[i - 1] + hypot(mx[b] - mx[a], mz[b] - mz[a])
            }
            val rawLen = cum[n]
            if (rawLen < 50.0) return null
            val scale = cfg.targetLen / rawLen

            // Resample uniformly around circuit loop
            var px = DoubleArray(cfg.numPts)
            var pz = DoubleArray(cfg.numPts)
            for (k in 0 until cfg.numPts) {
                val d = (k.toDouble() / cfg.numPts) * rawLen
                var idx = 0
                while (idx < n - 1 && cum[idx + 1] < d) idx++
                val seg = (cum[idx + 1] - cum[idx]).coerceAtLeast(1e-6)
                val t = (d - cum[idx]) / seg
                val b = (idx + 1) % n
                px[k] = (mx[idx] + (mx[b] - mx[idx]) * t) * scale
                pz[k] = (mz[idx] + (mz[b] - mz[idx]) * t) * scale
            }

            // Gentle Laplacian smoothing so ultra-tight hairpins stay drivable on a wide arcade road
            repeat(cfg.smoothPasses) {
                val nx = DoubleArray(cfg.numPts)
                val nz = DoubleArray(cfg.numPts)
                for (i in 0 until cfg.numPts) {
                    val prev = (i - 1 + cfg.numPts) % cfg.numPts
                    val next = (i + 1) % cfg.numPts
                    nx[i] = px[i] * 0.60 + (px[prev] + px[next]) * 0.20
                    nz[i] = pz[i] * 0.60 + (pz[prev] + pz[next]) * 0.20
                }
                px = nx
                pz = nz
            }

            // Align start straight along -Z and origin at (0,0)
            val dx0 = px[1] - px[0]
            val dz0 = pz[1] - pz[0]
            val ang = atan2(dx0, -dz0)
            val ca = cos(ang)
            val sa = sin(ang)
            val x0 = px[0]
            val z0 = pz[0]

            val out = ArrayList<TrackPoint3D>(cfg.numPts)
            for (i in 0 until cfg.numPts) {
                val rx = px[i] - x0
                val rz = pz[i] - z0
                val fx = (rx * ca + rz * sa).toFloat()
                val fz = (-rx * sa + rz * ca).toFloat()

                // Smooth realistic elevation + subtle corner banking derived from local turn curvature
                val theta = (i.toDouble() / cfg.numPts) * (2.0 * PI) + cfg.elevPhase
                val elev = ((sin(theta) * 0.65 + sin(theta * 2.0 + 0.5) * 0.35) * cfg.elevAmp + cfg.elevAmp * 0.55f)
                    .toFloat().coerceAtLeast(0f)

                val prev = (i - 1 + cfg.numPts) % cfg.numPts
                val next = (i + 1) % cfg.numPts
                val v1x = px[i] - px[prev]
                val v1z = pz[i] - pz[prev]
                val v2x = px[next] - px[i]
                val v2z = pz[next] - pz[i]
                val cross = (v1x * v2z - v1z * v2x)
                val denom = (hypot(v1x, v1z) * hypot(v2x, v2z)).coerceAtLeast(1e-4)
                val bankDeg = ((cross / denom) * 9.5).toFloat().coerceIn(-7.5f, 7.5f)

                out.add(TrackPoint3D(fx, elev, fz, bankDeg))
            }
            out
        }.getOrNull()
    }
}
