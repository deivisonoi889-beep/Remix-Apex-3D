package com.example.engine3d

import android.content.res.AssetManager
import com.example.data.CarBodyStyle
import java.nio.ByteBuffer
import java.nio.ByteOrder

data class RealCarModel(
    val fileName: String,
    val bodyPaintMesh: GpuMesh,
    val glassMesh: GpuMesh,
    val bodyTrimMesh: GpuMesh,
    val wheelRimMesh: GpuMesh,
    val headlightsMesh: GpuMesh,
    val brakeLightsMesh: GpuMesh,
    val rearZ: Float,
    val halfWidth: Float,
    val height: Float
)

object AssetCarModelLoader {
    private const val MAGIC_APXM = 0x4D585041 // "APXM" in little-endian
    private const val FORMAT_VERSION = 1
    private const val SUBMESH_COUNT = 6

    private val carIdToFile = mapOf(
        "rosso_488" to "ferrari_458.apexm",
        "valkyrie_lm" to "ferrari_458.apexm",
        "f1_silver" to "ferrari_458.apexm",
        "apex_titan" to "ferrari_458.apexm",

        "strada_gt" to "aston_db11.apexm",

        "vortex_rs" to "audi_r8.apexm",
        "toro_svj" to "audi_r8.apexm",

        "porsche_gt3" to "bmw_m4.apexm",
        "nsx_type_r" to "bmw_m4.apexm",
        "monza_spyder" to "bmw_m4.apexm",

        "rx7_spirit" to "bmw_m3.apexm",
        "silvia_s15" to "bmw_m3.apexm",

        "mustang_gt" to "ford_mustang.apexm",
        "charger_rt" to "ford_mustang.apexm",
        "camaro_zl1" to "ford_mustang.apexm",

        "lancer_evo" to "lancer_evo6.apexm",
        "impreza_wrc" to "lancer_evo6.apexm",

        "kitsune_drift" to "honda_civic.apexm",
        "skyline_r34" to "honda_civic.apexm",
        "supra_mk4" to "honda_civic.apexm",

        "neon_evx" to "porsche_taycan.apexm",
        "audace_lmp1" to "porsche_taycan.apexm",

        "baja_raptor" to "ford_ranger.apexm",

        "delta_hf" to "vw_golf.apexm"
    )

    fun modelFileForCar(carId: String, style: CarBodyStyle): String {
        carIdToFile[carId]?.let { return it }
        return when (style) {
            CarBodyStyle.STRADA_GT -> "aston_db11.apexm"
            CarBodyStyle.VORTEX_RS -> "audi_r8.apexm"
            CarBodyStyle.KITSUNE_DRIFT -> "honda_civic.apexm"
            CarBodyStyle.APEX_TITAN, CarBodyStyle.LMP_PROTO -> "ferrari_458.apexm"
            CarBodyStyle.MUSCLE_V8 -> "ford_mustang.apexm"
            CarBodyStyle.RALLY_WRC -> "lancer_evo6.apexm"
            CarBodyStyle.ROADSTER_SPYDER -> "bmw_m4.apexm"
            CarBodyStyle.CYBER_EV -> "porsche_taycan.apexm"
            CarBodyStyle.TRUCK_BAJA -> "ford_ranger.apexm"
        }
    }

    /**
     * Loads a pre-optimized binary `.apexm` car asset from `assets/models/` into GPU-ready meshes.
     * Returns null if the asset cannot be opened or is malformed.
     */
    fun load(assets: AssetManager, fileName: String): RealCarModel? {
        val raw = runCatching {
            assets.open("models/$fileName").use { it.readBytes() }
        }.getOrNull() ?: return null

        if (raw.size < 12) return null
        val bb = ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN)
        val magic = bb.int
        val version = bb.int
        val submeshCount = bb.int
        if (magic != MAGIC_APXM || version != FORMAT_VERSION || submeshCount != SUBMESH_COUNT) {
            return null
        }

        val meshes = ArrayList<GpuMesh>(SUBMESH_COUNT)
        var maxZ = 2.25f
        var maxX = 0.95f
        var maxY = 1.35f
        var boundsInit = false

        for (s in 0 until SUBMESH_COUNT) {
            if (bb.remaining() < 8) return null
            val vertCount = bb.int
            val idxCount = bb.int
            val neededBytes = vertCount.toLong() * 20L + idxCount.toLong() * 2L
            if (vertCount < 0 || idxCount < 0 || neededBytes > bb.remaining()) return null

            val pos = FloatArray(vertCount * 3)
            val nrm = FloatArray(vertCount * 3)
            val col = FloatArray(vertCount * 3)

            for (v in 0 until vertCount) {
                val x = bb.float
                val y = bb.float
                val z = bb.float
                val nx = bb.get().toInt() / 127f
                val ny = bb.get().toInt() / 127f
                val nz = bb.get().toInt() / 127f
                bb.get() // pad
                val r = (bb.get().toInt() and 0xFF) / 255f
                val g = (bb.get().toInt() and 0xFF) / 255f
                val b = (bb.get().toInt() and 0xFF) / 255f
                bb.get() // pad

                val p3 = v * 3
                pos[p3] = x; pos[p3 + 1] = y; pos[p3 + 2] = z
                nrm[p3] = nx; nrm[p3 + 1] = ny; nrm[p3 + 2] = nz
                col[p3] = r; col[p3 + 1] = g; col[p3 + 2] = b

                if (s == 0 || s == 2) {
                    val ax = kotlin.math.abs(x)
                    if (!boundsInit) {
                        maxX = ax; maxY = y; maxZ = z
                        boundsInit = true
                    } else {
                        if (ax > maxX) maxX = ax
                        if (y > maxY) maxY = y
                        if (z > maxZ) maxZ = z
                    }
                }
            }

            val flat = FloatArray(idxCount * GpuMesh.FLOATS_PER_VERTEX)
            var w = 0
            for (k in 0 until idxCount) {
                val idx = bb.short.toInt() and 0xFFFF
                if (idx >= vertCount) {
                    w += GpuMesh.FLOATS_PER_VERTEX
                    continue
                }
                val p3 = idx * 3
                flat[w++] = pos[p3]
                flat[w++] = pos[p3 + 1]
                flat[w++] = pos[p3 + 2]
                flat[w++] = nrm[p3]
                flat[w++] = nrm[p3 + 1]
                flat[w++] = nrm[p3 + 2]
                flat[w++] = col[p3]
                flat[w++] = col[p3 + 1]
                flat[w++] = col[p3 + 2]
                flat[w++] = 0f
                flat[w++] = 0f
            }
            meshes.add(GpuMesh(flat, idxCount))
        }

        return RealCarModel(
            fileName = fileName,
            bodyPaintMesh = meshes[0],
            glassMesh = meshes[1],
            bodyTrimMesh = meshes[2],
            wheelRimMesh = meshes[3],
            headlightsMesh = meshes[4],
            brakeLightsMesh = meshes[5],
            rearZ = maxZ.coerceIn(1.8f, 2.6f),
            halfWidth = maxX.coerceIn(0.8f, 1.3f),
            height = maxY.coerceIn(1.1f, 2.0f)
        )
    }
}
