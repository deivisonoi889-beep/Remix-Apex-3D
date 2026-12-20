package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ControlMode
import com.example.data.HudSnapshot
import com.example.engine3d.CityBeacon
import com.example.engine3d.CityRoadRect
import com.example.engine3d.RaceInput
import com.example.ui.theme.BrakeRed
import com.example.ui.theme.CockpitBorder
import com.example.ui.theme.CockpitGlass
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.RacingOrange
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TrophyGold
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun FreeRoamHudOverlay(
    hud: HudSnapshot,
    controlMode: ControlMode,
    input: RaceInput,
    cityRoads: List<CityRoadRect>,
    cityBeacons: List<CityBeacon>,
    worldHalf: Float,
    onCycleCamera: () -> Unit,
    onResetCar: () -> Unit,
    onExit: () -> Unit
) {
    BackHandler { onExit() }

    Box(modifier = Modifier.fillMaxSize()) {
        // High-speed sensation radial streaks, tunnel vignette & Nitro warp arcs above 100 km/h
        SpeedRushOverlay(
            speedKmh = hud.speedKmh,
            isNitroActive = hud.isNitroActive
        )

        if (hud.cameraMode == 1) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(26.dp)
                    .background(Color(0xB8000000))
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(26.dp)
                    .background(Color(0xB8000000))
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar: exit + district/beacons/radar on left, minimap + camera/reset on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onExit,
                        modifier = Modifier
                            .testTag("free_roam_exit_button")
                            .background(CockpitGlass, CircleShape)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_exit_free_roam),
                            tint = TextPrimary
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CockpitGlass,
                        border = BorderStroke(1.dp, NitroCyan.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                            Text(
                                text = hud.districtName.ifBlank { "MODO LIVRE" },
                                color = NitroCyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Icon(Icons.Filled.LocationOn, contentDescription = null, tint = TrophyGold, modifier = Modifier.size(13.dp))
                                    Text(
                                        text = "${hud.beaconsCollected}/${hud.beaconsTotal}",
                                        color = TrophyGold,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Icon(Icons.Filled.Speed, contentDescription = null, tint = SignalGreen, modifier = Modifier.size(13.dp))
                                    Text(
                                        text = "RADAR ${hud.bestTrapKmh} km/h",
                                        color = SignalGreen,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // Right: Minimap + camera/reset controls
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        val isCinema = hud.cameraMode == 1
                        Surface(
                            onClick = onCycleCamera,
                            shape = RoundedCornerShape(14.dp),
                            color = if (isCinema) NitroCyan.copy(alpha = 0.24f) else CockpitGlass,
                            border = BorderStroke(1.dp, if (isCinema) NitroCyan else CockpitBorder),
                            modifier = Modifier.testTag("free_roam_camera_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = if (isCinema) Icons.Filled.Movie else Icons.Filled.Videocam,
                                    contentDescription = stringResource(R.string.cd_camera),
                                    tint = if (isCinema) NitroCyan else TextPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(if (isCinema) R.string.label_camera_cinema else R.string.label_camera_third_person),
                                    color = if (isCinema) NitroCyan else TextPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                        IconButton(
                            onClick = onResetCar,
                            modifier = Modifier
                                .testTag("free_roam_reset_button")
                                .background(CockpitGlass, CircleShape)
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.cd_reset_car), tint = TextPrimary)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xCC07101C),
                        border = BorderStroke(1.dp, CockpitBorder),
                        modifier = Modifier.size(104.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                            val span = worldHalf * 2f
                            fun nx(x: Float) = ((x + worldHalf) / span).coerceIn(0f, 1f) * size.width
                            fun nz(z: Float) = ((z + worldHalf) / span).coerceIn(0f, 1f) * size.height

                            // Central park circle
                            drawCircle(
                                color = Color(0xFF1F6F3D),
                                radius = size.width * 0.10f,
                                center = Offset(size.width * 0.5f, size.height * 0.5f)
                            )
                            // Road grid
                            for (r in cityRoads) {
                                val x0 = nx(r.x0)
                                val z0 = nz(r.z0)
                                val x1 = nx(r.x1)
                                val z1 = nz(r.z1)
                                drawRect(
                                    color = Color(0xFF5A6B82),
                                    topLeft = Offset(x0, z0),
                                    size = Size((x1 - x0).coerceAtLeast(2f), (z1 - z0).coerceAtLeast(2f))
                                )
                            }
                            // Uncollected beacons
                            for (b in cityBeacons) {
                                if (!b.collected) {
                                    drawCircle(
                                        color = TrophyGold,
                                        radius = 3.2f,
                                        center = Offset(nx(b.x), nz(b.z))
                                    )
                                }
                            }
                            // Player chevron rotated by yaw
                            val px = hud.playerNormX * size.width
                            val pz = hud.playerNormZ * size.height
                            rotate(
                                degrees = Math.toDegrees((-hud.playerYawRad).toDouble()).toFloat(),
                                pivot = Offset(px, pz)
                            ) {
                                val path = Path().apply {
                                    moveTo(px, pz - 7f)
                                    lineTo(px + 5f, pz + 6f)
                                    lineTo(px, pz + 3f)
                                    lineTo(px - 5f, pz + 6f)
                                    close()
                                }
                                drawPath(path, NitroCyan)
                            }
                        }
                    }
                }
            }

            // Center callout / drift meter
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                hud.calloutText?.let { msg ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = RacingOrange.copy(alpha = 0.9f)
                    ) {
                        Text(
                            text = msg,
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
                if (hud.isDrifting || hud.driftPoints > 0) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CockpitGlass,
                        border = BorderStroke(1.dp, TrophyGold.copy(alpha = 0.7f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "DRIFT x${hud.driftCombo}",
                                color = TrophyGold,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = "+${hud.driftPoints}",
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
            }

            // Bottom driving controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                // Left: Steer + Reverse
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    if (controlMode == ControlMode.BUTTONS) {
                        FreeHoldPad(
                            modifier = Modifier
                                .size(74.dp)
                                .testTag("freeroam_left_pad"),
                            color = CockpitGlass,
                            border = CockpitBorder,
                            onPressedChange = { input.steerLeft = it }
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = stringResource(R.string.cd_steer_left),
                                tint = TextPrimary,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        FreeHoldPad(
                            modifier = Modifier
                                .size(74.dp)
                                .testTag("freeroam_right_pad"),
                            color = CockpitGlass,
                            border = CockpitBorder,
                            onPressedChange = { input.steerRight = it }
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = stringResource(R.string.cd_steer_right),
                                tint = TextPrimary,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CockpitGlass
                        ) {
                            Text(
                                text = stringResource(R.string.hint_tilt_active),
                                color = TextSecondary,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    FreeHoldPad(
                        modifier = Modifier
                            .size(width = 62.dp, height = 62.dp)
                            .testTag("freeroam_reverse_pad"),
                        color = BrakeRed.copy(alpha = 0.25f),
                        border = BrakeRed.copy(alpha = 0.7f),
                        onPressedChange = { input.reversePressed = it }
                    ) {
                        Text(
                            text = stringResource(R.string.label_reverse),
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }

                // Center: Speedometer + Nitro bar
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${hud.speedKmh}",
                        color = if (hud.isNitroActive) NitroCyan else TextPrimary,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "KM/H",
                        color = TextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .width(120.dp)
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0x55FFFFFF))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(hud.nitro.coerceIn(0f, 1f))
                                .height(8.dp)
                                .background(
                                    Brush.horizontalGradient(listOf(NitroCyan, SignalGreen))
                                )
                        )
                    }
                }

                // Right: Drift + Nitro + ACELERAR
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    FreeHoldPad(
                        modifier = Modifier
                            .size(width = 68.dp, height = 62.dp)
                            .testTag("freeroam_drift_pad"),
                        color = TrophyGold.copy(alpha = 0.24f),
                        border = TrophyGold.copy(alpha = 0.75f),
                        onPressedChange = { input.brakeDrift = it }
                    ) {
                        Text(
                            text = stringResource(R.string.label_drift),
                            color = TrophyGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                    FreeHoldPad(
                        modifier = Modifier
                            .size(width = 68.dp, height = 68.dp)
                            .testTag("freeroam_nitro_pad"),
                        color = NitroCyan.copy(alpha = 0.26f),
                        border = NitroCyan,
                        onPressedChange = { input.nitroPressed = it }
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Filled.Bolt, contentDescription = stringResource(R.string.cd_nitro), tint = NitroCyan, modifier = Modifier.size(20.dp))
                            Text(stringResource(R.string.label_nitro), color = TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Black)
                        }
                    }
                    FreeHoldPad(
                        modifier = Modifier
                            .size(width = 88.dp, height = 96.dp)
                            .testTag("freeroam_accelerate_pad"),
                        color = SignalGreen.copy(alpha = 0.30f),
                        border = SignalGreen,
                        onPressedChange = { input.throttlePressed = it }
                    ) {
                        Text(
                            text = stringResource(R.string.label_accelerate),
                            color = TextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FreeHoldPad(
    modifier: Modifier,
    color: Color,
    border: Color,
    onPressedChange: (Boolean) -> Unit,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier.pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                onPressedChange(true)
                try {
                    waitForUpOrCancellation()
                } finally {
                    onPressedChange(false)
                }
            }
        },
        shape = RoundedCornerShape(16.dp),
        color = color,
        border = BorderStroke(1.5.dp, border)
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}
