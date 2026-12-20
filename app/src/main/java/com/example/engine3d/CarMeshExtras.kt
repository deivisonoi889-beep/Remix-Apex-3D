package com.example.engine3d

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Extra live-swappable 3D customization parts for all cars:
 * spoilers, liveries, body kits, hoods, exhausts, roofs, wheel styles,
 * brake calipers, aero mirrors, and underglow neon pad.
 */
object CarMeshExtras {
    fun buildAeroDetails(): GpuMesh {
        val b = MeshBuilder()
        // Side mirrors
        b.box(-1.08f, 0.90f, -0.35f, 0.22f, 0.10f, 0.16f, 0.12f, 0.13f, 0.16f)
        b.box(1.08f, 0.90f, -0.35f, 0.22f, 0.10f, 0.16f, 0.12f, 0.13f, 0.16f)
        // Rear bumper louver vents & diffuser fins
        for (fx in listOf(-0.56f, -0.28f, 0f, 0.28f, 0.56f)) {
            b.box(fx, 0.26f, 2.22f, 0.04f, 0.18f, 0.28f, 0.18f, 0.20f, 0.24f)
        }
        // Front canards
        b.box(-1.04f, 0.34f, -2.02f, 0.18f, 0.04f, 0.34f, 0.14f, 0.15f, 0.18f)
        b.box(1.04f, 0.34f, -2.02f, 0.18f, 0.04f, 0.34f, 0.14f, 0.15f, 0.18f)
        return b.build()
    }

    fun buildBrakeCaliper(): GpuMesh {
        val b = MeshBuilder()
        b.box(0f, 0.08f, -0.18f, 0.14f, 0.20f, 0.14f, 1f, 1f, 1f)
        return b.build()
    }

    fun buildUnderglowQuad(): GpuMesh {
        val b = MeshBuilder()
        val hw = 1.18f
        val hl = 2.25f
        b.quadFlat(
            Vec3(-hw, 0f, -hl), Vec3(-hw, 0f, hl),
            Vec3(hw, 0f, hl), Vec3(hw, 0f, -hl),
            1f, 1f, 1f,
            0f, 0f, 0f, 1f, 1f, 1f, 1f, 0f
        )
        return b.build()
    }

    fun buildSpoilerMap(): Map<String, GpuMesh> = mapOf(
        "gt_wing" to MeshBuilder().apply {
            box(-0.70f, 1.08f, 1.92f, 0.08f, 0.44f, 0.24f, 0.12f, 0.13f, 0.16f)
            box(0.70f, 1.08f, 1.92f, 0.08f, 0.44f, 0.24f, 0.12f, 0.13f, 0.16f)
            box(0f, 1.30f, 1.98f, 2.22f, 0.07f, 0.36f, 0.10f, 0.12f, 0.16f)
            box(-1.12f, 1.30f, 1.98f, 0.05f, 0.26f, 0.44f, 0.96f, 0.96f, 0.98f)
            box(1.12f, 1.30f, 1.98f, 0.05f, 0.26f, 0.44f, 0.96f, 0.96f, 0.98f)
        }.build(),
        "ducktail" to MeshBuilder().apply {
            prism(0f, 1.98f, 0.80f, 1.04f, 1.88f, 0.42f, 1.78f, 0.18f, 0.14f, 0.98f, 0.98f, 0.98f)
        }.build(),
        "drift_pro" to MeshBuilder().apply {
            box(-0.78f, 1.18f, 1.96f, 0.07f, 0.64f, 0.26f, 0.10f, 0.11f, 0.14f)
            box(0.78f, 1.18f, 1.96f, 0.07f, 0.64f, 0.26f, 0.10f, 0.11f, 0.14f)
            box(0f, 1.50f, 2.04f, 2.42f, 0.07f, 0.42f, 0.12f, 0.13f, 0.17f)
            box(-1.22f, 1.48f, 2.04f, 0.05f, 0.38f, 0.56f, 0.95f, 0.95f, 0.98f)
            box(1.22f, 1.48f, 2.04f, 0.05f, 0.38f, 0.56f, 0.95f, 0.95f, 0.98f)
        }.build()
    )

    fun buildLiveryMap(): Map<String, GpuMesh> = mapOf(
        "stripe" to MeshBuilder().apply {
            box(0f, 0.90f, -1.35f, 0.30f, 0.03f, 1.45f, 0.96f, 0.98f, 1.0f)
            box(0f, 1.25f, 0.34f, 0.30f, 0.03f, 1.08f, 0.96f, 0.98f, 1.0f)
        }.build(),
        "dual_stripe" to MeshBuilder().apply {
            for (sx in listOf(-0.24f, 0.24f)) {
                box(sx, 0.90f, -1.35f, 0.16f, 0.03f, 1.45f, 0.98f, 0.98f, 1.0f)
                box(sx, 1.25f, 0.34f, 0.16f, 0.03f, 1.08f, 0.98f, 0.98f, 1.0f)
            }
        }.build(),
        "side_flash" to MeshBuilder().apply {
            box(-1.02f, 0.58f, 0.0f, 0.04f, 0.14f, 3.1f, 0.98f, 0.86f, 0.22f)
            box(1.02f, 0.58f, 0.0f, 0.04f, 0.14f, 3.1f, 0.98f, 0.86f, 0.22f)
            box(-1.02f, 0.72f, 0.5f, 0.04f, 0.08f, 2.0f, 0.0f, 0.92f, 1.0f)
            box(1.02f, 0.72f, 0.5f, 0.04f, 0.08f, 2.0f, 0.0f, 0.92f, 1.0f)
        }.build(),
        "racing_num" to MeshBuilder().apply {
            box(-1.02f, 0.62f, 0.0f, 0.05f, 0.40f, 0.74f, 0.96f, 0.97f, 1.0f)
            box(1.02f, 0.62f, 0.0f, 0.05f, 0.40f, 0.74f, 0.96f, 0.97f, 1.0f)
            box(0f, 0.90f, -1.25f, 0.78f, 0.03f, 0.72f, 0.96f, 0.97f, 1.0f)
            box(0f, 0.92f, -1.25f, 0.36f, 0.02f, 0.08f, 0.10f, 0.12f, 0.18f)
        }.build()
    )

    fun buildBodyKitMap(): Map<String, GpuMesh> = mapOf(
        "street" to MeshBuilder().apply {
            box(-1.04f, 0.25f, 0f, 0.16f, 0.10f, 3.4f, 0.12f, 0.13f, 0.16f)
            box(1.04f, 0.25f, 0f, 0.16f, 0.10f, 3.4f, 0.12f, 0.13f, 0.16f)
            box(0f, 0.23f, -2.26f, 2.16f, 0.08f, 0.32f, 0.10f, 0.11f, 0.14f)
        }.build(),
        "widebody" to MeshBuilder().apply {
            box(-1.12f, 0.62f, -1.35f, 0.28f, 0.34f, 1.24f, 0.14f, 0.15f, 0.19f)
            box(1.12f, 0.62f, -1.35f, 0.28f, 0.34f, 1.24f, 0.14f, 0.15f, 0.19f)
            box(-1.16f, 0.64f, 1.32f, 0.32f, 0.36f, 1.34f, 0.14f, 0.15f, 0.19f)
            box(1.16f, 0.64f, 1.32f, 0.32f, 0.36f, 1.34f, 0.14f, 0.15f, 0.19f)
            box(-1.12f, 0.25f, 0f, 0.24f, 0.12f, 3.6f, 0.10f, 0.11f, 0.15f)
            box(1.12f, 0.25f, 0f, 0.24f, 0.12f, 3.6f, 0.10f, 0.11f, 0.15f)
        }.build(),
        "gt_aero" to MeshBuilder().apply {
            box(0f, 0.22f, -2.38f, 2.34f, 0.08f, 0.48f, 0.10f, 0.11f, 0.15f)
            box(-1.18f, 0.28f, -2.26f, 0.08f, 0.28f, 0.42f, 0.94f, 0.96f, 1.0f)
            box(1.18f, 0.28f, -2.26f, 0.08f, 0.28f, 0.42f, 0.94f, 0.96f, 1.0f)
            box(0f, 0.28f, 2.28f, 2.08f, 0.22f, 0.34f, 0.10f, 0.11f, 0.14f)
            box(-1.10f, 0.26f, 0f, 0.22f, 0.12f, 3.6f, 0.10f, 0.11f, 0.14f)
            box(1.10f, 0.26f, 0f, 0.22f, 0.12f, 3.6f, 0.10f, 0.11f, 0.14f)
        }.build()
    )

    fun buildHoodMap(): Map<String, GpuMesh> = mapOf(
        "carbon" to MeshBuilder().apply {
            prism(0f, -1.35f, 0.82f, 0.91f, 1.56f, 1.48f, 1.24f, 1.20f, 0.12f, 0.11f, 0.12f, 0.15f)
        }.build(),
        "vented" to MeshBuilder().apply {
            prism(0f, -1.35f, 0.82f, 0.91f, 1.56f, 1.48f, 1.24f, 1.20f, 0.12f, 0.13f, 0.14f, 0.18f)
            box(-0.34f, 0.92f, -1.32f, 0.34f, 0.05f, 0.48f, 0.04f, 0.05f, 0.07f)
            box(0.34f, 0.92f, -1.32f, 0.34f, 0.05f, 0.48f, 0.04f, 0.05f, 0.07f)
        }.build(),
        "blower" to MeshBuilder().apply {
            box(0f, 1.00f, -1.28f, 0.56f, 0.26f, 0.68f, 0.78f, 0.82f, 0.88f)
            box(0f, 1.15f, -1.42f, 0.62f, 0.10f, 0.26f, 0.92f, 0.16f, 0.18f)
        }.build()
    )

    fun buildExhaustMap(): Map<String, GpuMesh> = mapOf(
        "quad" to MeshBuilder().apply {
            for (sx in listOf(-0.62f, -0.44f, 0.44f, 0.62f)) {
                box(sx, 0.30f, 2.26f, 0.12f, 0.12f, 0.22f, 0.82f, 0.86f, 0.92f)
            }
        }.build(),
        "center" to MeshBuilder().apply {
            box(-0.14f, 0.31f, 2.28f, 0.18f, 0.14f, 0.24f, 0.88f, 0.90f, 0.96f)
            box(0.14f, 0.31f, 2.28f, 0.18f, 0.14f, 0.24f, 0.88f, 0.90f, 0.96f)
        }.build(),
        "titan" to MeshBuilder().apply {
            box(-0.48f, 0.31f, 2.30f, 0.24f, 0.18f, 0.28f, 0.28f, 0.66f, 0.98f)
            box(0.48f, 0.31f, 2.30f, 0.24f, 0.18f, 0.28f, 0.28f, 0.66f, 0.98f)
        }.build()
    )

    fun buildRoofMap(): Map<String, GpuMesh> = mapOf(
        "carbon" to MeshBuilder().apply {
            box(0f, 1.24f, 0.34f, 1.26f, 0.09f, 1.12f, 0.11f, 0.12f, 0.15f)
        }.build(),
        "scoop" to MeshBuilder().apply {
            box(0f, 1.24f, 0.34f, 1.24f, 0.08f, 1.10f, 0.12f, 0.13f, 0.16f)
            prism(0f, 0.14f, 1.28f, 1.44f, 0.42f, 0.56f, 0.34f, 0.38f, 0.10f, 0.14f, 0.15f, 0.19f)
        }.build(),
        "lightbar" to MeshBuilder().apply {
            box(0f, 1.28f, -0.02f, 1.10f, 0.10f, 0.16f, 0.14f, 0.15f, 0.18f)
            box(0f, 1.28f, -0.10f, 0.96f, 0.07f, 0.06f, 0.96f, 0.98f, 1.0f)
        }.build()
    )

    fun buildWheelStyleRimMap(): Map<String, GpuMesh> = mapOf(
        "deep_dish" to buildRimMesh(radius = 0.25f, width = 0.33f, spokes = 5, dish = true),
        "aero" to buildRimMesh(radius = 0.26f, width = 0.31f, spokes = 12, dish = false),
        "rally_mesh" to buildRimMesh(radius = 0.24f, width = 0.32f, spokes = 8, dish = false)
    )

    private fun buildRimMesh(radius: Float, width: Float, spokes: Int, dish: Boolean): GpuMesh {
        val b = MeshBuilder()
        val hw = width * 0.5f + 0.015f
        val step = (2.0 * PI / spokes).toFloat()
        for (i in 0 until spokes) {
            val a0 = i * step
            val a1 = a0 + step * (if (spokes >= 10) 0.85f else 0.42f)
            val y0 = cos(a0) * radius; val z0 = sin(a0) * radius
            val y1 = cos(a1) * radius; val z1 = sin(a1) * radius
            val innerX = if (dish) 0.04f else 0f
            b.triFlat(-hw + innerX, 0f, 0f, -hw, y0, z0, -hw, y1, z1, 1f, 1f, 1f)
            b.triFlat(hw - innerX, 0f, 0f, hw, y1, z1, hw, y0, z0, 1f, 1f, 1f)
        }
        return b.build()
    }
}
