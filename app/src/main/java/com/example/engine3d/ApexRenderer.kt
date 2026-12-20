package com.example.engine3d

import android.content.res.AssetManager
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.data.CarBodyStyle
import com.example.data.GameCatalog
import com.example.data.RacePhase
import com.example.data.TrackTheme
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class ApexRenderer(
    initialEngine: RaceEngine,
    private val assets: AssetManager,
    @Volatile private var onHudUpdate: (com.example.data.HudSnapshot) -> Unit
) : GLSurfaceView.Renderer {
    private var engine: RaceEngine = initialEngine
    @Volatile private var pendingEngine: RaceEngine? = null

    fun bindEngine(newEngine: RaceEngine, hudListener: (com.example.data.HudSnapshot) -> Unit) {
        onHudUpdate = hudListener
        pendingEngine = newEngine
    }

    private lateinit var litShader: LitShaderProgram
    private lateinit var unlitShader: UnlitShaderProgram

    private val carMeshes = mutableMapOf<CarBodyStyle, CarMeshBundle>()
    private val realCarModels = mutableMapOf<String, RealCarModel?>()
    private lateinit var aeroDetailsMesh: GpuMesh
    private lateinit var caliperMesh: GpuMesh
    private lateinit var unitTireMesh: GpuMesh
    private lateinit var unitCaliperMesh: GpuMesh
    private lateinit var fallbackHeadlightsMesh: GpuMesh
    private lateinit var underglowMesh: GpuMesh
    private lateinit var spoilerMeshes: Map<String, GpuMesh>
    private lateinit var liveryMeshes: Map<String, GpuMesh>
    private lateinit var bodyKitMeshes: Map<String, GpuMesh>
    private lateinit var hoodMeshes: Map<String, GpuMesh>
    private lateinit var exhaustMeshes: Map<String, GpuMesh>
    private lateinit var roofMeshes: Map<String, GpuMesh>
    private lateinit var wheelStyleRimMeshes: Map<String, GpuMesh>
    private lateinit var defaultUnitRimMesh: GpuMesh

    private lateinit var spectatorMesh: SpectatorMeshBundle
    private lateinit var balloonMesh: GpuMesh
    private lateinit var coinMesh: GpuMesh
    private lateinit var flameMesh: GpuMesh
    private lateinit var shadowMesh: GpuMesh
    private lateinit var unitQuadMesh: GpuMesh
    private lateinit var particleBoxMesh: GpuMesh
    private lateinit var lightOrbMesh: GpuMesh
    private val frameRacersBuffer = ArrayList<RacerState>(6)
    private val flameOffsets = floatArrayOf(-0.36f, 0.36f)

    private var asphaltTex = 0
    private var terrainTex = 0
    private var checkeredTex = 0
    private var shadowTex = 0

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val normalMatrix = FloatArray(9)
    private val wheelMatrix = FloatArray(16)

    private var camX = 0f; private var camY = 6f; private var camZ = 18f
    private var lookX = 0f; private var lookY = 1.5f; private var lookZ = 0f
    private var currentFov = 58f
    private var aspectRatio = 16f / 9f
    private var camInitialized = false
    private var lastCameraMode = -1
    private var lastCinemaShot = -1
    private var lastFrameNs = 0L
    private var hudAccumSecCheck = 0f

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthFunc(GLES20.GL_LEQUAL)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDisable(GLES20.GL_CULL_FACE)

        litShader = LitShaderProgram()
        unlitShader = UnlitShaderProgram()

        carMeshes.clear()
        realCarModels.clear()
        val initialModelFile = AssetCarModelLoader.modelFileForCar(engine.playerCar.id, engine.playerCar.style)
        realCarModels[initialModelFile] = AssetCarModelLoader.load(assets, initialModelFile)
        carMeshes[engine.playerCar.style] = CarMeshFactory.buildCar(engine.playerCar.style)
        aeroDetailsMesh = CarMeshExtras.buildAeroDetails()
        caliperMesh = CarMeshExtras.buildBrakeCaliper()
        unitTireMesh = CarMeshExtras.buildUnitTire()
        unitCaliperMesh = CarMeshExtras.buildUnitCaliper()
        fallbackHeadlightsMesh = CarMeshExtras.buildFallbackHeadlights()
        underglowMesh = CarMeshExtras.buildUnderglowQuad()
        spoilerMeshes = CarMeshExtras.buildSpoilerMap()
        liveryMeshes = CarMeshExtras.buildLiveryMap()
        bodyKitMeshes = CarMeshExtras.buildBodyKitMap()
        hoodMeshes = CarMeshExtras.buildHoodMap()
        exhaustMeshes = CarMeshExtras.buildExhaustMap()
        roofMeshes = CarMeshExtras.buildRoofMap()
        wheelStyleRimMeshes = CarMeshExtras.buildWheelStyleRimMap()
        defaultUnitRimMesh = wheelStyleRimMeshes.getValue("spoke")

        spectatorMesh = CarMeshFactory.buildSpectatorMesh()
        balloonMesh = CarMeshFactory.buildBalloonMesh()
        coinMesh = CarMeshFactory.buildCoinMesh()
        flameMesh = CarMeshFactory.buildFlameCone()
        shadowMesh = CarMeshFactory.buildShadowQuad()
        unitQuadMesh = CarMeshFactory.buildUnitQuadY()
        particleBoxMesh = MeshBuilder().apply { box(0f, 0f, 0f, 1f, 1f, 1f, 1f, 1f, 1f) }.build()
        lightOrbMesh = MeshBuilder().apply { cylinderY(0f, -0.45f, 0f, 0.9f, 0.55f, 0.55f, 10, 1f, 1f, 1f) }.build()

        asphaltTex = ProceduralTextures.createAsphaltTexture()
        terrainTex = ProceduralTextures.createTerrainTexture()
        checkeredTex = ProceduralTextures.createCheckeredTexture()
        shadowTex = ProceduralTextures.createShadowTexture()

        lastFrameNs = System.nanoTime()
        camInitialized = false
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        aspectRatio = width.toFloat() / height.coerceAtLeast(1).toFloat()
        Matrix.perspectiveM(projMatrix, 0, currentFov, aspectRatio, 0.4f, 950f)
    }

    override fun onDrawFrame(gl: GL10?) {
        pendingEngine?.let { next ->
            if (next !== engine) {
                engine = next
                camInitialized = false
                lastCameraMode = -1
                lastCinemaShot = -1
            }
            pendingEngine = null
        }
        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000.0).toFloat().coerceIn(0.001f, 0.05f)
        lastFrameNs = now

        val frameWorld: TrackWorld
        val frameCity: CityFreeRoamWorld?
        val hudSnap: com.example.data.HudSnapshot?
        synchronized(engine) {
            engine.step(dt)
            frameWorld = engine.world
            frameCity = if (engine.phase == RacePhase.FREE_ROAM) engine.cityWorld else null
            frameRacersBuffer.clear()
            for (i in 0 until engine.racers.size) {
                val r = engine.racers[i]
                frameRacersBuffer.add(r.copy(worldPos = r.worldPos, forward = r.forward, right = r.right, up = r.up))
            }
            hudAccumSecCheck += dt
            if (hudAccumSecCheck >= 0.05f) { hudAccumSecCheck = 0f; hudSnap = engine.lastHudSnapshot } else hudSnap = null
        }

        if (frameCity != null) renderCityFreeRoam(dt, frameCity, frameRacersBuffer)
        else renderTrackScene(dt, frameWorld, frameRacersBuffer)

        if (hudSnap != null) onHudUpdate(hudSnap)
    }

    private fun renderCityFreeRoam(dt: Float, city: CityFreeRoamWorld, racers: List<RacerState>) {
        val gfx = engine.graphicsQuality
        val farPlane = (560f * gfx.fogScale).coerceIn(320f, 980f)
        GLES20.glClearColor(0.58f, 0.80f, 0.96f, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        updateCamera(dt, racers)
        Matrix.perspectiveM(projMatrix, 0, currentFov, aspectRatio, 0.4f, farPlane)
        Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, lookX, lookY, lookZ, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        GLES20.glDepthMask(false)
        unlitShader.use()
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, camX, camY - 25f, camZ)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniform4f(unlitShader.uColor, 1f, 1f, 1f, 1f)
        GLES20.glUniform1f(unlitShader.uUseTexture, 0f)
        city.skyDomeMesh.drawUnlit(unlitShader)
        GLES20.glDepthMask(true)

        litShader.use()
        GLES20.glUniform3f(litShader.uCameraPos, camX, camY, camZ)
        GLES20.glUniform3f(litShader.uSunDir, 0.45f, 0.82f, 0.35f)
        GLES20.glUniform3f(litShader.uSunColor, 1f, 0.96f, 0.88f)
        GLES20.glUniform3f(litShader.uAmbientSky, 0.56f, 0.72f, 0.92f)
        GLES20.glUniform3f(litShader.uAmbientGround, 0.30f, 0.34f, 0.28f)
        GLES20.glUniform3f(litShader.uFogColor, 0.62f, 0.82f, 0.97f)
        GLES20.glUniform1f(litShader.uFogStart, 180f * gfx.fogScale)
        GLES20.glUniform1f(litShader.uFogEnd, 520f * gfx.fogScale)
        GLES20.glUniform3f(litShader.uEmissive, 0f, 0f, 0f)
        Matrix.setIdentityM(modelMatrix, 0)
        setModelUniforms(modelMatrix)
        GLES20.glUniform4f(litShader.uColorTint, 1f, 1f, 1f, 1f)
        GLES20.glUniform1f(litShader.uUseTexture, 0f)
        GLES20.glUniform1f(litShader.uSpecularStrength, if (gfx.enableSpecular) 0.12f else 0f)
        GLES20.glUniform1f(litShader.uShininess, 10f)
        city.groundMesh.drawLit(litShader)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, asphaltTex)
        GLES20.glUniform1i(litShader.uTex, 0)
        GLES20.glUniform1f(litShader.uUseTexture, 1f)
        city.roadMesh.drawLit(litShader)
        GLES20.glUniform1f(litShader.uUseTexture, 0f)
        city.propsMesh.drawLit(litShader)

        unlitShader.use()
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniform4f(unlitShader.uColor, 1f, 1f, 1f, 1f)
        GLES20.glUniform1f(unlitShader.uUseTexture, 0f)
        city.emissiveMesh.drawUnlit(unlitShader)

        // Glowing city beacons
        for (i in 0 until city.beacons.size) {
            val b = city.beacons[i]
            if (b.collected) continue
            val pulse = 0.85f + sin(engine.elapsedTimeSec * 4.5f + b.id) * 0.2f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, b.x, 3.5f + sin(engine.elapsedTimeSec * 3f + b.id) * 0.5f, b.z)
            Matrix.scaleM(modelMatrix, 0, 1.4f * pulse, 7.0f, 1.4f * pulse)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
            GLES20.glUniform4f(unlitShader.uColor, 0.0f, 0.94f, 1.0f, 0.62f)
            lightOrbMesh.drawUnlit(unlitShader)
        }

        if (gfx.maxSkidMarks > 0) drawSkidMarks()
        if (gfx.showShadows) for (i in 0 until racers.size) drawCarShadow(racers[i])
        for (i in 0 until racers.size) drawCar(racers[i])
        drawParticles()
        if (gfx.speedStreakCount > 0) racers.firstOrNull { it.isPlayer }?.let { drawSpeedStreaks3D(it) }
    }

    private fun renderTrackScene(dt: Float, world: TrackWorld, racers: List<RacerState>) {
        val spec = world.spec
        val gfx = engine.graphicsQuality
        val farPlane = (760f * gfx.fogScale).coerceIn(380f, 1250f)
        GLES20.glClearColor(spec.fogColor[0], spec.fogColor[1], spec.fogColor[2], 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        updateCamera(dt, racers)

        Matrix.perspectiveM(projMatrix, 0, currentFov, aspectRatio, 0.4f, farPlane)
        Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, lookX, lookY, lookZ, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        GLES20.glDepthMask(false)
        unlitShader.use()
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, camX, camY - 25f, camZ)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniform4f(unlitShader.uColor, 1f, 1f, 1f, 1f)
        GLES20.glUniform1f(unlitShader.uUseTexture, 0f)
        world.skyDomeMesh.drawUnlit(unlitShader)
        GLES20.glDepthMask(true)

        litShader.use()
        GLES20.glUniform3f(litShader.uCameraPos, camX, camY, camZ)
        GLES20.glUniform3fv(litShader.uSunDir, 1, spec.sunDir, 0)
        GLES20.glUniform3fv(litShader.uSunColor, 1, spec.sunColor, 0)
        GLES20.glUniform3fv(litShader.uAmbientSky, 1, spec.ambientSky, 0)
        GLES20.glUniform3fv(litShader.uAmbientGround, 1, spec.ambientGround, 0)
        GLES20.glUniform3fv(litShader.uFogColor, 1, spec.fogColor, 0)
        GLES20.glUniform1f(litShader.uFogStart, spec.fogStart * gfx.fogScale)
        GLES20.glUniform1f(litShader.uFogEnd, spec.fogEnd * gfx.fogScale)
        GLES20.glUniform3f(litShader.uEmissive, 0f, 0f, 0f)
        Matrix.setIdentityM(modelMatrix, 0)
        setModelUniforms(modelMatrix)

        // Procedural textured terrain
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, terrainTex)
        GLES20.glUniform1i(litShader.uTex, 0)
        GLES20.glUniform1f(litShader.uUseTexture, 1f)
        GLES20.glUniform4f(litShader.uColorTint, 1f, 1f, 1f, 1f)
        GLES20.glUniform1f(litShader.uSpecularStrength, if (gfx.enableSpecular) 0.08f else 0f)
        GLES20.glUniform1f(litShader.uShininess, 8f)
        world.terrainMesh.drawLit(litShader)

        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, asphaltTex)
        GLES20.glUniform1f(litShader.uSpecularStrength, if (gfx.enableSpecular) 0.24f else 0f)
        GLES20.glUniform1f(litShader.uShininess, 26f)
        world.roadMesh.drawLit(litShader)

        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, checkeredTex)
        world.startLineMesh.drawLit(litShader)

        GLES20.glUniform1f(litShader.uUseTexture, 0f)
        GLES20.glUniform1f(litShader.uSpecularStrength, if (gfx.enableSpecular) 0.14f else 0f)
        GLES20.glUniform1f(litShader.uShininess, 14f)
        world.curbsMesh.drawLit(litShader)
        world.railsMesh.drawLit(litShader)
        world.propsMesh.drawLit(litShader)

        // Cheering 3D spectator NPCs & floating sky balloons (gated by graphics tier + distance culled)
        if (gfx.showSpectators) drawSpectators(world, racers.firstOrNull { it.isPlayer }, gfx.cullDistanceSq)
        if (gfx.showBalloons) drawBalloons(world, gfx.cullDistanceSq)

        unlitShader.use()
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniform4f(unlitShader.uColor, 1f, 1f, 1f, 1f)
        GLES20.glUniform1f(unlitShader.uUseTexture, 0f)
        world.emissivePropsMesh.drawUnlit(unlitShader)
        drawTrafficLights(world)

        val orbitSingle = engine.phase == RacePhase.MENU_ORBIT || engine.phase == RacePhase.GARAGE_ORBIT
        if (gfx.maxSkidMarks > 0 && !orbitSingle) drawSkidMarks()
        if (gfx.showShadows) {
            for (i in 0 until racers.size) {
                val r = racers[i]
                if (orbitSingle && !r.isPlayer) continue
                drawCarShadow(r)
            }
        }

        litShader.use()
        GLES20.glUniform1f(litShader.uUseTexture, 0f)
        GLES20.glUniform4f(litShader.uColorTint, 1f, 1f, 1f, 1f)
        GLES20.glUniform3f(litShader.uEmissive, 0f, 0f, 0f)

        for (i in 0 until racers.size) {
            val r = racers[i]
            if (orbitSingle && !r.isPlayer) continue
            drawCar(r)
        }

        if (gfx.weatherCount > 0) drawAmbientWeather(spec.theme, gfx.weatherCount)
        drawParticles()
        if (gfx.speedStreakCount > 0) racers.firstOrNull { it.isPlayer }?.let { drawSpeedStreaks3D(it, gfx.speedStreakCount) }
    }

    private fun drawSpectators(world: TrackWorld, player: RacerState?, cullDistSq: Float) {
        val t = engine.elapsedTimeSec
        val excite = if (engine.phase == RacePhase.FINISHED) 1.5f else 1.0f
        for (i in 0 until world.spectators.size) {
            val sp = world.spectators[i]
            val cdx = sp.pos.x - camX
            val cdz = sp.pos.z - camZ
            if (cdx * cdx + cdz * cdz > cullDistSq) continue
            val distSq = if (player != null) {
                val dx = sp.pos.x - player.worldPos.x; val dz = sp.pos.z - player.worldPos.z
                dx * dx + dz * dz
            } else 999f
            val nearBoost = if (distSq < 900f) 1.6f else 1.0f
            val jump = abs(sin(t * 4.2f * excite + sp.phaseOffset)) * 0.28f * nearBoost
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, sp.pos.x, sp.pos.y + jump, sp.pos.z)
            Matrix.rotateM(modelMatrix, 0, sp.yawDeg, 0f, 1f, 0f)
            setModelUniforms(modelMatrix)
            GLES20.glUniform4f(litShader.uColorTint, sp.shirtR, sp.shirtG, sp.shirtB, 1f)
            spectatorMesh.torsoMesh.drawLit(litShader)
            GLES20.glUniform4f(litShader.uColorTint, 1f, 1f, 1f, 1f)
            spectatorMesh.limbsMesh.drawLit(litShader)
            if (sp.hasFlag) {
                Matrix.rotateM(modelMatrix, 0, sin(t * 6.5f + sp.phaseOffset) * 18f, 0f, 0f, 1f)
                setModelUniforms(modelMatrix)
                GLES20.glUniform4f(litShader.uColorTint, sp.flagR, sp.flagG, sp.flagB, 1f)
                spectatorMesh.flagMesh.drawLit(litShader)
            }
        }
    }

    private fun drawBalloons(world: TrackWorld, cullDistSq: Float) {
        val t = engine.elapsedTimeSec
        val maxB = cullDistSq * 2.4f
        for (i in 0 until world.balloons.size) {
            val bl = world.balloons[i]
            val ang = t * bl.speed + bl.phase
            val bx = bl.center.x + cos(ang) * bl.radius
            val bz = bl.center.z + sin(ang) * bl.radius
            val cdx = bx - camX
            val cdz = bz - camZ
            if (cdx * cdx + cdz * cdz > maxB) continue
            val by = bl.center.y + sin(t * 0.7f + bl.phase) * 3.5f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, bx, by, bz)
            setModelUniforms(modelMatrix)
            GLES20.glUniform4f(litShader.uColorTint, bl.r, bl.g, bl.b, 1f)
            balloonMesh.drawLit(litShader)
        }
    }

    private fun drawSkidMarks() {
        val cullSq = engine.graphicsQuality.cullDistanceSq * 0.55f
        unlitShader.use()
        GLES20.glUniform1f(unlitShader.uUseTexture, 0f)
        GLES20.glDepthMask(false)
        for (i in 0 until engine.skidMarks.size) {
            val s = engine.skidMarks[i]
            if (!s.active) continue
            val cdx = s.x - camX; val cdz = s.z - camZ
            if (cdx * cdx + cdz * cdz > cullSq) continue
            val alpha = (s.life / s.maxLife).coerceIn(0f, 1f) * 0.56f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, s.x, s.y, s.z)
            Matrix.rotateM(modelMatrix, 0, s.yawDeg, 0f, 1f, 0f)
            Matrix.scaleM(modelMatrix, 0, 0.34f, 1f, 1.05f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
            GLES20.glUniform4f(unlitShader.uColor, 0.05f, 0.05f, 0.06f, alpha)
            unitQuadMesh.drawUnlit(unlitShader)
        }
        GLES20.glDepthMask(true)
    }

    private fun drawCarShadow(r: RacerState) {
        unlitShader.use()
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, shadowTex)
        GLES20.glUniform1i(unlitShader.uTex, 0)
        GLES20.glUniform1f(unlitShader.uUseTexture, 1f)
        GLES20.glUniform4f(unlitShader.uColor, 1f, 1f, 1f, 0.85f)
        GLES20.glDepthMask(false)
        Matrix.setIdentityM(modelMatrix, 0)
        // Flush directly under tires on road plane so shadow NEVER cuts through tire bottoms
        Matrix.translateM(modelMatrix, 0, r.worldPos.x, r.worldPos.y + 0.014f, r.worldPos.z)
        Matrix.rotateM(modelMatrix, 0, Math.toDegrees(r.yawRad.toDouble()).toFloat(), 0f, 1f, 0f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
        shadowMesh.drawUnlit(unlitShader)
        GLES20.glDepthMask(true)
    }

    private fun drawTrafficLights(world: TrackWorld) {
        val cInt = engine.lastCountdownInt
        val phase = engine.phase
        world.lightPositions.forEachIndexed { idx, lp ->
            val (lr, lg, lb) = when {
                phase == RacePhase.RACING || (phase == RacePhase.COUNTDOWN && cInt == 0) -> Triple(0.10f, 1.0f, 0.45f)
                phase == RacePhase.COUNTDOWN && (3 - idx) >= cInt -> Triple(1.0f, 0.16f, 0.14f)
                else -> Triple(0.24f, 0.26f, 0.30f)
            }
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, lp.x, lp.y, lp.z)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
            GLES20.glUniform4f(unlitShader.uColor, lr, lg, lb, 1f)
            lightOrbMesh.drawUnlit(unlitShader)
        }
    }

    private fun drawCar(r: RacerState) {
        val gfx = engine.graphicsQuality
        val specMult = if (gfx.enableSpecular) 1.0f else 0.0f
        val modelFile = AssetCarModelLoader.modelFileForCar(r.carId, r.carStyle)
        val realModel = realCarModels.getOrPut(modelFile) { AssetCarModelLoader.load(assets, modelFile) }
        val custom = if (r.isPlayer) engine.playerCustomization else com.example.data.CarCustomization()
        val finish = GameCatalog.finishById(custom.finishId)
        val rim = GameCatalog.rimById(custom.rimId)
        val underglow = GameCatalog.underglowById(custom.underglowId)
        val tint = GameCatalog.tintById(custom.tintId)
        val stance = GameCatalog.stanceById(custom.stanceId)
        val headlight = GameCatalog.headlightById(custom.headlightId)
        val flame = GameCatalog.nitroFlameById(custom.nitroFlameId)
        val caliper = GameCatalog.caliperById(custom.caliperId)
        val camberDeg = if (r.isPlayer) GameCatalog.camberById(custom.camberId).value else 0f
        val camberRad = Math.toRadians(camberDeg.toDouble()).toFloat()

        val yawDeg = Math.toDegrees(r.yawRad.toDouble()).toFloat()
        val rollDeg = Math.toDegrees(r.bodyRoll.toDouble()).toFloat()
        val pitchDeg = Math.toDegrees(r.bodyPitch.toDouble()).toFloat()
        val steerDeg = Math.toDegrees(r.steerVisual.toDouble()).toFloat()
        val spinDeg = Math.toDegrees(r.wheelSpin.toDouble()).toFloat()

        // Underglow pad flush on road directly beneath chassis (never slicing tires)
        if (r.isPlayer && gfx.showUnderglow && underglow.id != "none") {
            unlitShader.use()
            GLES20.glUniform1f(unlitShader.uUseTexture, 0f)
            GLES20.glDepthMask(false)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, r.worldPos.x, r.worldPos.y + 0.024f, r.worldPos.z)
            Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
            GLES20.glUniform4f(unlitShader.uColor, underglow.r, underglow.g, underglow.b, 0.50f)
            underglowMesh.drawUnlit(unlitShader)
            GLES20.glDepthMask(true)
        }

        // Apply stance drop ONLY to the car body/chassis (clamped so skirts never clip into road)
        val safeBodyDrop = if (realModel != null) {
            stance.value.coerceIn(realModel.wheels.maxBodyDrop, 0.08f)
        } else {
            stance.value.coerceIn(-0.08f, 0.08f)
        }

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, r.worldPos.x, r.worldPos.y + safeBodyDrop, r.worldPos.z)
        Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        Matrix.rotateM(modelMatrix, 0, rollDeg, 0f, 0f, 1f)
        Matrix.rotateM(modelMatrix, 0, pitchDeg, 1f, 0f, 0f)

        val customRimMesh = if (r.isPlayer) wheelStyleRimMeshes[custom.wheelStyleId] ?: defaultUnitRimMesh else defaultUnitRimMesh

        val flameZ: Float
        if (realModel != null) {
            litShader.use()
            setModelUniforms(modelMatrix)
            GLES20.glUniform1f(litShader.uUseTexture, 0f)
            val ts = finish.tintScale
            GLES20.glUniform4f(litShader.uColorTint, (r.paintR * ts).coerceAtMost(1f), (r.paintG * ts).coerceAtMost(1f), (r.paintB * ts).coerceAtMost(1f), 1f)
            GLES20.glUniform1f(litShader.uSpecularStrength, finish.specStrength.coerceAtLeast(0.68f) * specMult)
            GLES20.glUniform1f(litShader.uShininess, finish.shininess.coerceAtLeast(44f))
            GLES20.glUniform3f(litShader.uEmissive, 0f, 0f, 0f)
            realModel.bodyPaintMesh.drawLit(litShader)

            // Crisp dark trim (grilles, carbon, mirrors, diffuser, interior pillars)
            GLES20.glUniform4f(litShader.uColorTint, 1f, 1f, 1f, 1f)
            GLES20.glUniform1f(litShader.uSpecularStrength, 0.38f * specMult)
            GLES20.glUniform1f(litShader.uShininess, 24f)
            realModel.bodyTrimMesh.drawLit(litShader)

            // Glossy tinted windows
            if (realModel.glassMesh.vertexCount > 0) {
                GLES20.glUniform4f(litShader.uColorTint, tint.r, tint.g, tint.b, 1f)
                GLES20.glUniform1f(litShader.uSpecularStrength, 0.96f * specMult)
                GLES20.glUniform1f(litShader.uShininess, 76f)
                realModel.glassMesh.drawLit(litShader)
            }

            // 4 brand-new perfectly round, closed-sidewall, spinning & steerable 3D wheels planted strictly on y=0!
            val w = realModel.wheels
            val hubY = w.radius * cos(camberRad) + w.width * 0.45f * abs(sin(camberRad))
            drawMountedWheel(r, yawDeg, -w.frontX, hubY, w.frontZ, w.radius, w.width, true, 1f, steerDeg, camberDeg, spinDeg, customRimMesh, rim, caliper, specMult)
            drawMountedWheel(r, yawDeg, w.frontX, hubY, w.frontZ, w.radius, w.width, true, -1f, steerDeg, camberDeg, spinDeg, customRimMesh, rim, caliper, specMult)
            drawMountedWheel(r, yawDeg, -w.rearX, hubY, w.rearZ, w.radius, w.width, false, 1f, 0f, camberDeg, spinDeg, customRimMesh, rim, caliper, specMult)
            drawMountedWheel(r, yawDeg, w.rearX, hubY, w.rearZ, w.radius, w.width, false, -1f, 0f, camberDeg, spinDeg, customRimMesh, rim, caliper, specMult)

            // Unlit LED headlights (with fallback bar if model asset had empty s4) & glowing brake/tail lights
            unlitShader.use()
            GLES20.glUniform1f(unlitShader.uUseTexture, 0f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
            GLES20.glUniform4f(unlitShader.uColor, headlight.r, headlight.g, headlight.b, 1f)
            if (realModel.headlightsMesh.vertexCount > 0) {
                realModel.headlightsMesh.drawUnlit(unlitShader)
            } else {
                fallbackHeadlightsMesh.drawUnlit(unlitShader)
            }
            if (realModel.brakeLightsMesh.vertexCount > 0) {
                val brakeBright = if (r.braking || r.drifting) 1.0f else 0.56f
                GLES20.glUniform4f(unlitShader.uColor, brakeBright, 0.08f * brakeBright, 0.12f * brakeBright, 1f)
                realModel.brakeLightsMesh.drawUnlit(unlitShader)
            }
            flameZ = realModel.rearZ + 0.08f
        } else {
            // Fallback procedural car with upgraded 20-segment closed-sidewall wheels
            val bundle = carMeshes.getOrPut(r.carStyle) { CarMeshFactory.buildCar(r.carStyle) }
            val wRadius = if (r.carStyle == CarBodyStyle.TRUCK_BAJA) 0.50f else 0.37f
            val wWidth = if (r.carStyle == CarBodyStyle.TRUCK_BAJA) 0.42f else 0.30f

            litShader.use()
            setModelUniforms(modelMatrix)
            GLES20.glUniform1f(litShader.uUseTexture, 0f)
            val ts = finish.tintScale
            GLES20.glUniform4f(litShader.uColorTint, (r.paintR * ts).coerceAtMost(1f), (r.paintG * ts).coerceAtMost(1f), (r.paintB * ts).coerceAtMost(1f), 1f)
            GLES20.glUniform1f(litShader.uSpecularStrength, finish.specStrength * specMult)
            GLES20.glUniform1f(litShader.uShininess, finish.shininess)
            GLES20.glUniform3f(litShader.uEmissive, 0f, 0f, 0f)
            bundle.bodyPaintMesh.drawLit(litShader)

            GLES20.glUniform4f(litShader.uColorTint, 1f, 1f, 1f, 1f)
            GLES20.glUniform1f(litShader.uSpecularStrength, 0.42f * specMult)
            GLES20.glUniform1f(litShader.uShininess, 26f)
            bundle.bodyTrimMesh.drawLit(litShader)
            aeroDetailsMesh.drawLit(litShader)

            GLES20.glUniform4f(litShader.uColorTint, tint.r, tint.g, tint.b, 1f)
            GLES20.glUniform1f(litShader.uSpecularStrength, 0.90f * specMult)
            GLES20.glUniform1f(litShader.uShininess, 64f)
            bundle.glassMesh.drawLit(litShader)

            if (r.isPlayer) {
                GLES20.glUniform4f(litShader.uColorTint, 1f, 1f, 1f, 1f)
                spoilerMeshes[custom.spoilerId]?.drawLit(litShader)
                liveryMeshes[custom.liveryId]?.drawLit(litShader)
                bodyKitMeshes[custom.bodyKitId]?.drawLit(litShader)
                hoodMeshes[custom.hoodId]?.drawLit(litShader)
                exhaustMeshes[custom.exhaustId]?.drawLit(litShader)
                roofMeshes[custom.roofId]?.drawLit(litShader)
            }

            val hubY = wRadius * cos(camberRad) + wWidth * 0.45f * abs(sin(camberRad))
            for (idx in 0 until bundle.wheelOffsets.size) {
                val offset = bundle.wheelOffsets[idx]
                val sideSign = if (idx % 2 == 0) 1f else -1f
                drawMountedWheel(r, yawDeg, offset.x, hubY, offset.z, wRadius, wWidth, idx < 2, sideSign, steerDeg, camberDeg, spinDeg, customRimMesh, rim, caliper, specMult)
            }

            unlitShader.use()
            GLES20.glUniform1f(unlitShader.uUseTexture, 0f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
            GLES20.glUniform4f(unlitShader.uColor, headlight.r, headlight.g, headlight.b, 1f)
            bundle.headlightsMesh.drawUnlit(unlitShader)

            val brakeBright = if (r.braking || r.drifting) 1.0f else 0.52f
            GLES20.glUniform4f(unlitShader.uColor, brakeBright, 0.10f * brakeBright, 0.14f * brakeBright, 1f)
            bundle.brakeLightsMesh.drawUnlit(unlitShader)
            flameZ = 2.25f
        }

        if (r.nitroActive || r.boostTimer > 0f) {
            val pulse = 0.85f + sin(engine.elapsedTimeSec * 45f) * 0.25f
            for (i in 0 until flameOffsets.size) {
                val sx = flameOffsets[i]
                Matrix.setIdentityM(wheelMatrix, 0)
                Matrix.translateM(wheelMatrix, 0, r.worldPos.x, r.worldPos.y + safeBodyDrop, r.worldPos.z)
                Matrix.rotateM(wheelMatrix, 0, yawDeg, 0f, 1f, 0f)
                Matrix.translateM(wheelMatrix, 0, sx, 0.34f, flameZ)
                Matrix.scaleM(wheelMatrix, 0, 1.0f, 1.0f, pulse * 1.45f)
                Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, wheelMatrix, 0)
                GLES20.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
                GLES20.glUniform4f(unlitShader.uColor, flame.r, flame.g, flame.b, 0.88f)
                flameMesh.drawUnlit(unlitShader)
            }
        }
    }

    private fun drawMountedWheel(
        r: RacerState,
        yawDeg: Float,
        lx: Float,
        ly: Float,
        lz: Float,
        radius: Float,
        width: Float,
        isFront: Boolean,
        sideSign: Float,
        steerDeg: Float,
        camberDeg: Float,
        spinDeg: Float,
        rimMesh: GpuMesh,
        rimColor: com.example.data.ColorOption,
        caliperColor: com.example.data.ColorOption,
        specMult: Float
    ) {
        Matrix.setIdentityM(wheelMatrix, 0)
        Matrix.translateM(wheelMatrix, 0, r.worldPos.x, r.worldPos.y, r.worldPos.z)
        Matrix.rotateM(wheelMatrix, 0, yawDeg, 0f, 1f, 0f)
        Matrix.translateM(wheelMatrix, 0, lx, ly, lz)
        if (isFront) Matrix.rotateM(wheelMatrix, 0, -steerDeg, 0f, 1f, 0f)
        Matrix.rotateM(wheelMatrix, 0, sideSign * camberDeg, 0f, 0f, 1f)
        Matrix.scaleM(wheelMatrix, 0, width, radius, radius)
        setModelUniforms(wheelMatrix)
        // Stationary painted brake caliper tucked cleanly inside alloy rim
        GLES20.glUniform4f(litShader.uColorTint, caliperColor.r, caliperColor.g, caliperColor.b, 1f)
        GLES20.glUniform1f(litShader.uSpecularStrength, 0.45f * specMult)
        GLES20.glUniform1f(litShader.uShininess, 28f)
        unitCaliperMesh.drawLit(litShader)

        // Rotating closed-sidewall rubber tire + sculpted 3D alloy rim
        Matrix.rotateM(wheelMatrix, 0, -spinDeg, 1f, 0f, 0f)
        setModelUniforms(wheelMatrix)
        GLES20.glUniform4f(litShader.uColorTint, 1f, 1f, 1f, 1f)
        GLES20.glUniform1f(litShader.uSpecularStrength, 0.08f * specMult)
        GLES20.glUniform1f(litShader.uShininess, 8f)
        unitTireMesh.drawLit(litShader)

        GLES20.glUniform4f(litShader.uColorTint, rimColor.r, rimColor.g, rimColor.b, 1f)
        GLES20.glUniform1f(litShader.uSpecularStrength, 0.88f * specMult)
        GLES20.glUniform1f(litShader.uShininess, 64f)
        rimMesh.drawLit(litShader)
    }

    private fun drawAmbientWeather(theme: TrackTheme, count: Int) {
        val r: Float; val g: Float; val b: Float; val fall: Float
        when (theme) {
            TrackTheme.SAKURA_DAY -> { r = 1.0f; g = 0.72f; b = 0.84f; fall = 1.6f }
            TrackTheme.ALPINE_SNOW -> { r = 0.96f; g = 0.98f; b = 1.0f; fall = 2.4f }
            TrackTheme.METRO_RAIN -> { r = 0.55f; g = 0.82f; b = 1.0f; fall = 12.0f }
            TrackTheme.DESERT_OASIS, TrackTheme.CANYON_SUNSET -> { r = 0.96f; g = 0.72f; b = 0.38f; fall = 0.8f }
            else -> return
        }
        unlitShader.use()
        GLES20.glUniform1f(unlitShader.uUseTexture, 0f)
        GLES20.glDepthMask(false)
        val t = engine.elapsedTimeSec
        val sy = if (theme == TrackTheme.METRO_RAIN) 0.65f else 0.16f
        for (i in 0 until count) {
            val px = camX + (((i * 37f + t * 4f) % 46f) - 23f)
            val pz = camZ + (((i * 23f + t * 6f) % 46f) - 23f)
            val py = camY + 12f - ((t * fall + i * 2.1f) % 18f)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, px, py, pz)
            Matrix.scaleM(modelMatrix, 0, 0.10f, sy, 0.10f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
            GLES20.glUniform4f(unlitShader.uColor, r, g, b, 0.65f)
            particleBoxMesh.drawUnlit(unlitShader)
        }
        GLES20.glDepthMask(true)
    }

    private fun drawParticles() {
        val cullSq = engine.graphicsQuality.cullDistanceSq * 0.65f
        unlitShader.use()
        GLES20.glUniform1f(unlitShader.uUseTexture, 0f)
        GLES20.glDepthMask(false)
        for (i in 0 until engine.particles.size) {
            val p = engine.particles[i]
            if (!p.active) continue
            val cdx = p.x - camX; val cdz = p.z - camZ
            if (cdx * cdx + cdz * cdz > cullSq) continue
            val t = (p.life / p.maxLife).coerceIn(0f, 1f)
            val s = p.size * (0.4f + (1f - t) * 1.1f)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, p.x, p.y, p.z)
            Matrix.scaleM(modelMatrix, 0, s, s, s)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
            GLES20.glUniform4f(unlitShader.uColor, p.r, p.g, p.b, t * 0.85f)
            particleBoxMesh.drawUnlit(unlitShader)
        }
        GLES20.glDepthMask(true)
    }

    private fun drawSpeedStreaks3D(player: RacerState, streakCount: Int = engine.graphicsQuality.speedStreakCount) {
        if (streakCount <= 0) return
        if (engine.phase != RacePhase.RACING && engine.phase != RacePhase.FREE_ROAM) return
        val kmh = abs(player.speed) * 3.85f
        val isNitro = player.nitroActive || player.boostTimer > 0f
        if (kmh < 100f && !isNitro) return
        val intensity = ((kmh - 90f) / 150f).coerceIn(if (isNitro) 0.55f else 0.14f, 1.0f)

        unlitShader.use()
        GLES20.glUniform1f(unlitShader.uUseTexture, 0f)
        GLES20.glDepthMask(false)
        val t = engine.elapsedTimeSec
        val yawDeg = Math.toDegrees(player.yawRad.toDouble()).toFloat()
        for (i in 0 until streakCount) {
            val seed = (i * 0.6180339f) % 1f
            val angle = seed * 2f * PI.toFloat()
            val radius = 3.6f + (i % 4) * 1.45f
            val lateralOff = cos(angle) * radius
            val upOff = (sin(angle) * 0.55f + 0.62f) * radius
            val cycle = (t * (2.6f + intensity * 2.8f) + i * 0.37f) % 1f
            val alongFwd = 18f - cycle * 30f
            val wx = player.worldPos.x + player.forward.x * alongFwd + player.right.x * lateralOff
            val wy = player.worldPos.y + upOff.coerceAtLeast(0.45f)
            val wz = player.worldPos.z + player.forward.z * alongFwd + player.right.z * lateralOff
            val fade = sin(cycle * PI.toFloat()).coerceIn(0f, 1f)
            val alpha = fade * intensity * (if (isNitro) 0.72f else 0.44f)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, wx, wy, wz)
            Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
            Matrix.scaleM(modelMatrix, 0, 0.055f, 0.045f, 3.6f + intensity * 4.8f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(unlitShader.uMvp, 1, false, mvpMatrix, 0)
            if (isNitro && i % 2 == 0) {
                GLES20.glUniform4f(unlitShader.uColor, 0.08f, 0.96f, 1.0f, alpha)
            } else if (kmh > 200f && i % 4 == 0) {
                GLES20.glUniform4f(unlitShader.uColor, 1.0f, 0.56f, 0.16f, alpha)
            } else {
                GLES20.glUniform4f(unlitShader.uColor, 0.94f, 0.97f, 1.0f, alpha * 0.85f)
            }
            particleBoxMesh.drawUnlit(unlitShader)
        }
        GLES20.glDepthMask(true)
    }

    private fun clampToTrackCorridor(
        world: TrackWorld,
        dist: Float,
        lat: Float,
        heightAboveRoad: Float
    ): Vec3 {
        val len = world.spline.totalLength
        val wrapped = ((dist % len) + len) % len
        val s = world.spline.sampleAtDistance(wrapped)
        val halfRoad = world.spec.roadWidth * 0.5f
        val safeLatLimit = (halfRoad - 1.3f).coerceAtLeast(1.8f)
        val clampedLat = lat.coerceIn(-safeLatLimit, safeLatLimit)
        // Stay strictly above asphalt/cars and safely below 8.0m+ arches & start gantry
        val clampedH = heightAboveRoad.coerceIn(1.40f, 5.95f)
        val wx = (s.pos.x + s.right.x * clampedLat).coerceIn(world.minX + 2f, world.maxX - 2f)
        val wz = (s.pos.z + s.right.z * clampedLat).coerceIn(world.minZ + 2f, world.maxZ - 2f)
        return Vec3(wx, s.pos.y + clampedH, wz)
    }

    /**
     * Slab ray-vs-AABB pullback against all CityFreeRoamWorld buildings & fountain
     * so the camera never passes through geometry or leaves the city island.
     */
    private fun resolveCityCamera(
        originX: Float,
        originY: Float,
        originZ: Float,
        desiredX: Float,
        desiredY: Float,
        desiredZ: Float,
        city: CityFreeRoamWorld
    ): Vec3 {
        val limit = (city.worldHalf - 20f).coerceAtLeast(40f)
        var tx = desiredX.coerceIn(-limit, limit)
        var tz = desiredZ.coerceIn(-limit, limit)
        val ty = desiredY.coerceAtLeast(1.45f)

        val dx = tx - originX
        val dz = tz - originZ
        var bestT = 1.0f
        val pad = 1.8f

        for (box in city.colliders) {
            val minX = box.minX - pad
            val maxX = box.maxX + pad
            val minZ = box.minZ - pad
            val maxZ = box.maxZ + pad

            var tMin = 0f
            var tMax = bestT

            if (abs(dx) < 0.0001f) {
                if (originX < minX || originX > maxX) continue
            } else {
                var t1 = (minX - originX) / dx
                var t2 = (maxX - originX) / dx
                if (t1 > t2) { val tmp = t1; t1 = t2; t2 = tmp }
                tMin = maxOf(tMin, t1)
                tMax = minOf(tMax, t2)
                if (tMin > tMax) continue
            }

            if (abs(dz) < 0.0001f) {
                if (originZ < minZ || originZ > maxZ) continue
            } else {
                var t1 = (minZ - originZ) / dz
                var t2 = (maxZ - originZ) / dz
                if (t1 > t2) { val tmp = t1; t1 = t2; t2 = tmp }
                tMin = maxOf(tMin, t1)
                tMax = minOf(tMax, t2)
                if (tMin > tMax) continue
            }

            if (tMin in 0f..bestT) {
                bestT = (tMin - 0.06f).coerceAtLeast(0.18f)
            }
        }

        if (bestT < 1f) {
            tx = (originX + dx * bestT).coerceIn(-limit, limit)
            tz = (originZ + dz * bestT).coerceIn(-limit, limit)
        }
        return Vec3(tx, ty, tz)
    }

    private fun updateCamera(dt: Float, racers: List<RacerState>) {
        val player = racers.firstOrNull { it.isPlayer } ?: return
        val phase = engine.phase
        val world = engine.world
        val camMode = engine.cameraMode
        val targetX: Float; val targetY: Float; val targetZ: Float
        val tlX: Float; val tlY: Float; val tlZ: Float
        var targetFov = 58f
        var snapCut = false
        var activeShot = -1

        when (phase) {
            RacePhase.MENU_ORBIT -> {
                val angle = engine.elapsedTimeSec * 0.28f + 0.55f
                val safeR = minOf(10.5f, (world.spec.roadWidth * 0.5f - 1.2f).coerceAtLeast(6.0f))
                targetX = player.worldPos.x + sin(angle) * safeR
                targetY = player.worldPos.y + 3.2f
                targetZ = player.worldPos.z + cos(angle) * safeR
                tlX = player.worldPos.x + 1.2f; tlY = player.worldPos.y + 1.0f; tlZ = player.worldPos.z
                targetFov = 50f
            }
            RacePhase.GARAGE_ORBIT -> {
                val r = 7.4f; val p = engine.garagePitch; val y = engine.garageYawOffset
                targetX = player.worldPos.x + sin(y) * cos(p) * r
                targetY = player.worldPos.y + 1.15f + sin(p) * r
                targetZ = player.worldPos.z + cos(y) * cos(p) * r
                tlX = player.worldPos.x + 1.1f; tlY = player.worldPos.y + 0.8f; tlZ = player.worldPos.z
                targetFov = 48f
            }
            RacePhase.FINISHED -> {
                val angle = engine.elapsedTimeSec * 0.52f
                val p = clampToTrackCorridor(
                    world = world,
                    dist = player.splineDist + cos(angle) * 9.0f,
                    lat = player.lateral * 0.2f + sin(angle) * (world.spec.roadWidth * 0.38f),
                    heightAboveRoad = 3.2f
                )
                targetX = p.x; targetY = p.y; targetZ = p.z
                tlX = player.worldPos.x; tlY = player.worldPos.y + 0.9f; tlZ = player.worldPos.z
                targetFov = 52f
            }
            RacePhase.FREE_ROAM -> {
                val city = engine.cityWorld
                val kmh = abs(player.speed) * 3.85f
                val rush = ((kmh - 100f) / 160f).coerceIn(0f, 1f)
                val rawCam: Vec3
                if (camMode == 1) {
                    // City Cinema: cycles 3 mirrored, map-aligned angles with strict building/bounds collision
                    activeShot = ((engine.elapsedTimeSec / 5.5f).toInt() % 3 + 3) % 3
                    val sideSign = if ((engine.elapsedTimeSec / 11f).toInt() % 2 == 0) 1f else -1f
                    rawCam = when (activeShot) {
                        0 -> { // Low mirrored side tracking
                            targetFov = 54f + rush * 6f
                            tlX = player.worldPos.x + player.forward.x * 6f
                            tlY = player.worldPos.y + 1.1f
                            tlZ = player.worldPos.z + player.forward.z * 6f
                            Vec3(
                                player.worldPos.x - player.forward.x * 7.0f + player.right.x * (sideSign * 5.2f),
                                player.worldPos.y + 2.3f,
                                player.worldPos.z - player.forward.z * 7.0f + player.right.z * (sideSign * 5.2f)
                            )
                        }
                        1 -> { // Low front hero angle looking back at the car
                            targetFov = 51f + rush * 6f
                            tlX = player.worldPos.x
                            tlY = player.worldPos.y + 1.0f
                            tlZ = player.worldPos.z
                            Vec3(
                                player.worldPos.x + player.forward.x * 11.5f + player.right.x * (-sideSign * 3.0f),
                                player.worldPos.y + 1.8f,
                                player.worldPos.z + player.forward.z * 11.5f + player.right.z * (-sideSign * 3.0f)
                            )
                        }
                        else -> { // Elevated crane swept around car
                            val sweep = sin(engine.elapsedTimeSec * 0.7f) * 3.8f
                            targetFov = 60f + rush * 6f
                            tlX = player.worldPos.x + player.forward.x * 8f
                            tlY = player.worldPos.y + 1.0f
                            tlZ = player.worldPos.z + player.forward.z * 8f
                            Vec3(
                                player.worldPos.x - player.forward.x * 11.0f + player.right.x * sweep,
                                player.worldPos.y + 6.2f,
                                player.worldPos.z - player.forward.z * 11.0f + player.right.z * sweep
                            )
                        }
                    }
                    if (lastCameraMode != camMode || lastCinemaShot != activeShot) snapCut = true
                } else {
                    // Terceira Pessoa (principal)
                    tlX = player.worldPos.x + player.forward.x * 14f
                    tlY = player.worldPos.y + 1.25f
                    tlZ = player.worldPos.z + player.forward.z * 14f
                    targetFov = 58f + rush * 22f + (if (player.nitroActive) 9f else 0f)
                    rawCam = Vec3(
                        player.worldPos.x - player.forward.x * (8.6f + rush * 1.1f),
                        player.worldPos.y + 3.65f - rush * 0.55f,
                        player.worldPos.z - player.forward.z * (8.6f + rush * 1.1f)
                    )
                    if (lastCameraMode != camMode) snapCut = true
                }
                val safe = if (city != null) {
                    resolveCityCamera(player.worldPos.x, player.worldPos.y + 1.2f, player.worldPos.z, rawCam.x, rawCam.y, rawCam.z, city)
                } else rawCam
                targetX = safe.x; targetY = safe.y; targetZ = safe.z
            }
            else -> {
                val kmh = player.speed * 3.85f
                val rush = ((kmh - 100f) / 140f).coerceIn(0f, 1f)
                val nitroBoost = if (player.nitroActive || player.boostTimer > 0f) 1f else 0f
                val halfRoad = world.spec.roadWidth * 0.5f
                val safeLatLimit = (halfRoad - 1.3f).coerceAtLeast(1.8f)

                if (camMode == 1) {
                    // Track Cinema: 4 spline-aligned, map-mirrored angles strictly inside road guardrails & below arches
                    val sector = (player.splineDist / 58f).toInt()
                    activeShot = ((sector % 4) + 4) % 4
                    val sideSign = if ((sector / 2) % 2 == 0) 1f else -1f

                    val camPos = when (activeShot) {
                        0 -> { // Lateral espelhada com a curva do mapa
                            tlX = player.worldPos.x + player.forward.x * 10f
                            tlY = player.worldPos.y + 1.15f
                            tlZ = player.worldPos.z + player.forward.z * 10f
                            targetFov = (55f + rush * 8f + nitroBoost * 5f).coerceAtMost(70f)
                            val mirroredLat = -player.lateral * 0.45f + sideSign * (safeLatLimit * 0.65f)
                            clampToTrackCorridor(world, player.splineDist - 7.5f, mirroredLat, 2.55f)
                        }
                        1 -> { // Baixa frontal espelhada no traçado
                            tlX = player.worldPos.x
                            tlY = player.worldPos.y + 0.95f
                            tlZ = player.worldPos.z
                            targetFov = (51f + rush * 6f).coerceAtMost(64f)
                            val mirroredLat = -player.lateral * 0.72f
                            clampToTrackCorridor(world, player.splineDist + 13.5f, mirroredLat, 1.65f)
                        }
                        2 -> { // Grua cinematográfica seguindo o eixo da pista (abaixo dos pórticos)
                            tlX = player.worldPos.x + player.forward.x * 14f
                            tlY = player.worldPos.y + 1.0f
                            tlZ = player.worldPos.z + player.forward.z * 14f
                            targetFov = (60f + rush * 9f + nitroBoost * 5f).coerceAtMost(76f)
                            val sweepLat = sin(player.splineDist * 0.032f) * (safeLatLimit * 0.52f)
                            clampToTrackCorridor(world, player.splineDist - 11.5f, sweepLat, 5.45f)
                        }
                        else -> { // Câmera de ápice TV na borda segura interna/externa
                            tlX = player.worldPos.x + player.forward.x * 2.5f
                            tlY = player.worldPos.y + 1.0f
                            tlZ = player.worldPos.z + player.forward.z * 2.5f
                            targetFov = (48f + rush * 6f).coerceAtMost(60f)
                            clampToTrackCorridor(world, player.splineDist + 10.5f, sideSign * (safeLatLimit * 0.85f), 3.65f)
                        }
                    }
                    targetX = camPos.x; targetY = camPos.y; targetZ = camPos.z
                    if (lastCameraMode != camMode || lastCinemaShot != activeShot) snapCut = true
                } else {
                    // Terceira Pessoa (principal / padrão) — alinhada à pista e contida entre as barreiras
                    val chaseDist = 8.1f + rush * 1.05f + nitroBoost * 0.65f
                    val chaseHeight = 3.45f - rush * 0.50f
                    val safeLat = (player.lateral - player.slipAngle * 1.8f).coerceIn(-safeLatLimit, safeLatLimit)
                    val camPos = clampToTrackCorridor(world, player.splineDist - chaseDist, safeLat, chaseHeight)
                    targetX = camPos.x; targetY = camPos.y; targetZ = camPos.z
                    tlX = player.worldPos.x + player.forward.x * 14f
                    tlY = player.worldPos.y + 1.28f
                    tlZ = player.worldPos.z + player.forward.z * 14f
                    targetFov = (58f + rush * 22f + nitroBoost * 11f).coerceAtMost(92f)
                    if (lastCameraMode != camMode) snapCut = true
                }
            }
        }

        lastCameraMode = camMode
        lastCinemaShot = activeShot

        val jumpDistSq = (targetX - camX) * (targetX - camX) + (targetZ - camZ) * (targetZ - camZ)
        if (!camInitialized || snapCut || (camMode == 1 && jumpDistSq > 16f * 16f)) {
            camX = targetX; camY = targetY; camZ = targetZ
            lookX = tlX; lookY = tlY; lookZ = tlZ
            currentFov = targetFov; camInitialized = true
        } else {
            val followRate = when {
                phase == RacePhase.GARAGE_ORBIT -> 10f
                camMode == 1 -> 8.2f
                else -> 6.8f
            }
            val k = (dt * followRate).coerceIn(0f, 1f)
            camX += (targetX - camX) * k; camY += (targetY - camY) * k; camZ += (targetZ - camZ) * k
            lookX += (tlX - lookX) * (dt * 10.5f).coerceIn(0f, 1f)
            lookY += (tlY - lookY) * (dt * 10.5f).coerceIn(0f, 1f)
            lookZ += (tlZ - lookZ) * (dt * 10.5f).coerceIn(0f, 1f)
            currentFov += (targetFov - currentFov) * (dt * 6f).coerceIn(0f, 1f)
        }

        // Subtle impact/speed shake kept gentle in Cinema mode for smooth film look
        val kmhNow = abs(player.speed) * 3.85f
        val shakeMult = if (camMode == 1) 0.4f else 1f
        val speedShake = if ((phase == RacePhase.RACING || phase == RacePhase.FREE_ROAM) && kmhNow > 145f) {
            ((kmhNow - 145f) / 140f).coerceIn(0f, 0.24f) + (if (player.nitroActive) 0.14f else 0f)
        } else 0f
        val totalShake = maxOf(engine.cameraShake, speedShake) * shakeMult
        if (totalShake > 0.01f && (phase == RacePhase.RACING || phase == RacePhase.FREE_ROAM)) {
            val s = totalShake * 0.22f
            camX += sin(engine.elapsedTimeSec * 61f) * s
            camY += cos(engine.elapsedTimeSec * 53f) * s
        }
    }

    private fun setModelUniforms(model: FloatArray) {
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, model, 0)
        GLES20.glUniformMatrix4fv(litShader.uMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(litShader.uModel, 1, false, model, 0)
        normalMatrix[0] = model[0]; normalMatrix[1] = model[1]; normalMatrix[2] = model[2]
        normalMatrix[3] = model[4]; normalMatrix[4] = model[5]; normalMatrix[5] = model[6]
        normalMatrix[6] = model[8]; normalMatrix[7] = model[9]; normalMatrix[8] = model[10]
        GLES20.glUniformMatrix3fv(litShader.uNormalMat, 1, false, normalMatrix, 0)
    }
}
