package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ControlMode
import com.example.data.GameCatalog
import com.example.data.HudSnapshot
import com.example.data.RacePhase
import com.example.engine3d.MinimapPoint
import com.example.engine3d.RaceInput
import com.example.ui.formatRaceTime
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
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun RaceHudOverlay(
    hud: HudSnapshot,
    controlMode: ControlMode,
    minimapTrack: List<MinimapPoint>,
    input: RaceInput,
    interiorStyleId: String = "carbon_dark",
    onCycleCamera: () -> Unit,
    onPause: () -> Unit
) {
    BackHandler(onBack = onPause)

    Box(modifier = Modifier.fillMaxSize()) {
        // High-speed sensation radial streaks, tunnel vignette & Nitro warp arcs above 100 km/h
        if (hud.phase == RacePhase.RACING) {
            SpeedRushOverlay(
                speedKmh = hud.speedKmh,
                isNitroActive = hud.isNitroActive
            )
        }

        // Subtle widescreen letterbox bars in Cinema mode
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

        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            // Top-left: Position, Lap, Minimap, and Story/Online pills
            Column(
                modifier = Modifier.align(Alignment.TopStart),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Surface(
                        color = CockpitGlass,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CockpitBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(stringResource(R.string.label_position), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                Row(verticalAlignment = Alignment.Bottom) {
                                    Text(
                                        text = "${hud.position}º",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = if (hud.position == 1) TrophyGold else TextPrimary
                                    )
                                    Text(
                                        text = "/${hud.totalRacers}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary,
                                        modifier = Modifier.padding(bottom = 2.dp)
                                    )
                                }
                            }

                            Box(modifier = Modifier.width(1.dp).height(28.dp).background(CockpitBorder))

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(stringResource(R.string.label_lap), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                Text(
                                    text = "${hud.lap}/${hud.totalLaps}",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = NitroCyan
                                )
                            }
                        }
                    }

                    // Live Circuit Minimap
                    Surface(
                        color = CockpitGlass,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CockpitBorder),
                        modifier = Modifier.size(72.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize().padding(7.dp)) {
                            if (minimapTrack.size > 2) {
                                val path = Path()
                                minimapTrack.forEachIndexed { idx, pt ->
                                    val px = pt.x * size.width
                                    val py = pt.y * size.height
                                    if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
                                }
                                path.close()
                                drawPath(path = path, color = Color.White.copy(alpha = 0.36f), style = Stroke(width = 3.5f, cap = StrokeCap.Round))
                                val st = minimapTrack.first()
                                drawCircle(color = Color.White, radius = 3f, center = Offset(st.x * size.width, st.y * size.height))
                            }
                            for (r in hud.minimapRacers) {
                                drawCircle(
                                    color = if (r.isPlayer) RacingOrange else Color(r.r, r.g, r.b),
                                    radius = if (r.isPlayer) 6f else 4f,
                                    center = Offset(r.x * size.width, r.y * size.height)
                                )
                            }
                        }
                    }
                }

                // Online VS opponent gap badge
                if (hud.isOnlineRace && hud.onlineOpponentName != null) {
                    val gapStr = if (hud.onlineGapMeters >= 0) "+${hud.onlineGapMeters}m" else "${hud.onlineGapMeters}m"
                    Surface(
                        color = CockpitGlass,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (hud.onlineGapMeters >= 0) SignalGreen else BrakeRed)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("VS ${hud.onlineOpponentName}", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Black)
                            Text(gapStr, color = if (hud.onlineGapMeters >= 0) SignalGreen else BrakeRed, fontSize = 11.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }

                // Story objective pill
                if (hud.storyObjectiveLabel != null) {
                    Surface(
                        color = CockpitGlass,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (hud.storyObjectiveDone) SignalGreen else TrophyGold.copy(alpha = 0.7f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (hud.storyObjectiveDone) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SignalGreen, modifier = Modifier.size(13.dp))
                            }
                            Text(
                                text = hud.storyObjectiveLabel,
                                color = if (hud.storyObjectiveDone) SignalGreen else TrophyGold,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Top-right: Camera toggle (3ª Pessoa / Cinema), Timer, and Pause button
            Row(
                modifier = Modifier.align(Alignment.TopEnd),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val isCinema = hud.cameraMode == 1
                Surface(
                    onClick = onCycleCamera,
                    color = if (isCinema) NitroCyan.copy(alpha = 0.24f) else CockpitGlass,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, if (isCinema) NitroCyan else CockpitBorder),
                    modifier = Modifier.testTag("race_camera_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isCinema) Icons.Default.Movie else Icons.Default.Videocam,
                            contentDescription = stringResource(R.string.cd_camera),
                            tint = if (isCinema) NitroCyan else TextPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(if (isCinema) R.string.label_camera_cinema else R.string.label_camera_third_person),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                            color = if (isCinema) NitroCyan else TextPrimary
                        )
                    }
                }

                Surface(
                    color = CockpitGlass,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CockpitBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = stringResource(R.string.label_race_timer),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                color = TextSecondary
                            )
                            Text(
                                text = formatRaceTime(hud.raceTimeMs),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 14.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = TextPrimary
                            )
                        }
                        Box(modifier = Modifier.width(1.dp).height(24.dp).background(CockpitBorder))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (hud.bestLapMs > 0L) "VOLTA • REC ${formatRaceTime(hud.bestLapMs)}" else stringResource(R.string.label_current_lap),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontFeatureSettings = "tnum"),
                                color = if (hud.bestLapMs > 0L) NitroCyan else TextSecondary
                            )
                            Text(
                                text = formatRaceTime(hud.currentLapMs),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 13.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = NitroCyan
                            )
                        }
                    }
                }

                Surface(
                    color = CockpitGlass,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, CockpitBorder)
                ) {
                    IconButton(onClick = onPause, modifier = Modifier.testTag("pause_button")) {
                        Icon(Icons.Default.Pause, contentDescription = stringResource(R.string.cd_pause), tint = TextPrimary)
                    }
                }
            }

            // Center Countdown, Callouts & Drift Charge Combo Pill
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnimatedVisibility(
                    visible = hud.phase == RacePhase.COUNTDOWN && hud.countdownValue in 1..3,
                    enter = scaleIn() + fadeIn(),
                    exit = fadeOut()
                ) {
                    val cColor = when (hud.countdownValue) {
                        3 -> BrakeRed
                        2 -> TrophyGold
                        else -> SignalGreen
                    }
                    Text(
                        text = hud.countdownValue.toString(),
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 84.sp),
                        color = cColor
                    )
                }

                AnimatedVisibility(
                    visible = hud.calloutText != null && hud.phase == RacePhase.RACING,
                    enter = scaleIn() + fadeIn(),
                    exit = fadeOut()
                ) {
                    val text = hud.calloutText ?: ""
                    Surface(
                        color = CockpitGlass,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.5.dp, NitroCyan.copy(alpha = 0.75f))
                    ) {
                        Text(
                            text = text,
                            style = MaterialTheme.typography.headlineMedium,
                            color = if (text.contains("MOEDA")) TrophyGold else NitroCyan,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                        )
                    }
                }

                if ((hud.isDrifting || hud.driftPoints > 0) && hud.phase == RacePhase.RACING) {
                    Surface(
                        color = CockpitGlass,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, TrophyGold.copy(alpha = 0.8f))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("DRIFT x${hud.driftCombo}", color = TrophyGold, fontSize = 11.sp, fontWeight = FontWeight.Black)
                                Text("+${hud.driftPoints}", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Black)
                            }
                            Box(
                                modifier = Modifier
                                    .width(108.dp)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(Color(0x55FFFFFF))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(hud.driftCharge.coerceIn(0f, 1f))
                                        .height(5.dp)
                                        .background(if (hud.driftCharge > 0.72f) NitroCyan else RacingOrange)
                                )
                            }
                        }
                    }
                }
            }

            // Bottom-left: Steering pads + Reverse
            Row(
                modifier = Modifier.align(Alignment.BottomStart),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                if (controlMode == ControlMode.BUTTONS) {
                    HoldControlPad(
                        contentDesc = stringResource(R.string.cd_steer_left),
                        tag = "steer_left_button",
                        accentColor = TextPrimary,
                        modifier = Modifier.size(width = 76.dp, height = 70.dp),
                        onPressedChange = { input.steerLeft = it }
                    ) { pressed ->
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = null,
                            tint = if (pressed) RacingOrange else TextPrimary,
                            modifier = Modifier.size(40.dp)
                        )
                    }

                    HoldControlPad(
                        contentDesc = stringResource(R.string.cd_steer_right),
                        tag = "steer_right_button",
                        accentColor = TextPrimary,
                        modifier = Modifier.size(width = 76.dp, height = 70.dp),
                        onPressedChange = { input.steerRight = it }
                    ) { pressed ->
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = if (pressed) RacingOrange else TextPrimary,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                } else {
                    Surface(
                        color = CockpitGlass,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, NitroCyan.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Default.ScreenRotation, contentDescription = null, tint = NitroCyan, modifier = Modifier.size(16.dp))
                            Text(stringResource(R.string.hint_tilt_active), style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                        }
                    }
                }

                HoldControlPad(
                    contentDesc = stringResource(R.string.cd_reverse),
                    tag = "reverse_button",
                    accentColor = BrakeRed,
                    modifier = Modifier.size(width = 56.dp, height = 60.dp),
                    onPressedChange = { input.reversePressed = it }
                ) { pressed ->
                    Text(
                        text = stringResource(R.string.label_reverse),
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                        color = if (pressed) BrakeRed else TextSecondary
                    )
                }
            }

            // Bottom-right: Speedometer + Drift + Nitro + MANUAL ACELERAR pedal
            Row(
                modifier = Modifier.align(Alignment.BottomEnd),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                // Compact Speedometer arc with subtle stylish cockpit trim accent
                val interiorOpt = GameCatalog.interiorStyleById(interiorStyleId)
                val interiorAccent = Color(interiorOpt.r, interiorOpt.g, interiorOpt.b)
                Box(modifier = Modifier.size(74.dp), contentAlignment = Alignment.Center) {
                    val speedRatio = (hud.speedKmh / 340f).coerceIn(0f, 1f)
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawArc(color = Color(0xAA0B0F17), startAngle = 0f, sweepAngle = 360f, useCenter = true)
                        drawArc(
                            color = interiorAccent.copy(alpha = 0.55f),
                            startAngle = 0f, sweepAngle = 360f, useCenter = false,
                            topLeft = Offset(2f, 2f), size = Size(size.width - 4f, size.height - 4f),
                            style = Stroke(width = 2.5f)
                        )
                        drawArc(
                            color = Color.White.copy(alpha = 0.16f),
                            startAngle = 140f, sweepAngle = 260f, useCenter = false,
                            topLeft = Offset(7f, 7f), size = Size(size.width - 14f, size.height - 14f),
                            style = Stroke(width = 7f, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = if (hud.isNitroActive) NitroCyan else RacingOrange,
                            startAngle = 140f, sweepAngle = 260f * speedRatio, useCenter = false,
                            topLeft = Offset(7f, 7f), size = Size(size.width - 14f, size.height - 14f),
                            style = Stroke(width = 7f, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = hud.speedKmh.toString(),
                            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 20.sp, fontFeatureSettings = "tnum"),
                            color = if (hud.isNitroActive) NitroCyan else TextPrimary
                        )
                        Text("KM/H", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = TextSecondary)
                    }
                }

                // Drift pad
                HoldControlPad(
                    contentDesc = stringResource(R.string.cd_brake_drift),
                    tag = "drift_button",
                    accentColor = TrophyGold,
                    modifier = Modifier.size(width = 66.dp, height = 64.dp),
                    onPressedChange = { input.brakeDrift = it }
                ) { pressed ->
                    Text(
                        text = stringResource(R.string.label_drift),
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                        color = if (pressed) TrophyGold else TextPrimary
                    )
                }

                // Nitro pad
                HoldControlPad(
                    contentDesc = stringResource(R.string.cd_nitro),
                    tag = "nitro_button",
                    accentColor = NitroCyan,
                    modifier = Modifier.size(70.dp),
                    circle = true,
                    onPressedChange = { input.nitroPressed = it }
                ) { pressed ->
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
                            drawArc(color = Color.White.copy(alpha = 0.16f), startAngle = -90f, sweepAngle = 360f, useCenter = false, style = Stroke(width = 6f))
                            drawArc(
                                color = if (hud.nitro > 0.12f) NitroCyan else Color.Gray,
                                startAngle = -90f, sweepAngle = 360f * hud.nitro, useCenter = false,
                                style = Stroke(width = 6f, cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Bolt, contentDescription = null, tint = if (pressed && hud.nitro > 0.06f) Color.White else NitroCyan, modifier = Modifier.size(22.dp))
                            Text(stringResource(R.string.label_nitro), style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = if (hud.nitro > 0.06f) NitroCyan else TextSecondary)
                        }
                    }
                }

                // MANUAL ACELERAR PEDAL
                HoldControlPad(
                    contentDesc = stringResource(R.string.cd_accelerate),
                    tag = "accelerate_button",
                    accentColor = SignalGreen,
                    modifier = Modifier.size(width = 88.dp, height = 98.dp),
                    onPressedChange = { input.throttlePressed = it }
                ) { pressed ->
                    Text(
                        text = stringResource(R.string.label_accelerate),
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp, fontWeight = FontWeight.Black),
                        color = if (pressed) SignalGreen else TextPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun HoldControlPad(
    contentDesc: String,
    tag: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    circle: Boolean = false,
    onPressedChange: (Boolean) -> Unit,
    content: @Composable (Boolean) -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    val shape = if (circle) CircleShape else RoundedCornerShape(16.dp)

    Box(
        modifier = modifier
            .clip(shape)
            .background(if (pressed) accentColor.copy(alpha = 0.30f) else CockpitGlass)
            .border(
                width = if (pressed) 2.dp else 1.5.dp,
                color = if (pressed) accentColor else accentColor.copy(alpha = 0.48f),
                shape = shape
            )
            .semantics { contentDescription = contentDesc }
            .testTag(tag)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    onPressedChange(true)
                    try {
                        waitForUpOrCancellation()
                    } finally {
                        pressed = false
                        onPressedChange(false)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        content(pressed)
    }
}
