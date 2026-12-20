package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ControlMode
import com.example.data.GameCatalog
import com.example.data.PlayerProgress
import com.example.ui.theme.CockpitBorder
import com.example.ui.theme.CockpitGlass
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.RacingOrange
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TrophyGold

@Composable
fun MainMenuOverlay(
    progress: PlayerProgress,
    onCareerClick: () -> Unit,
    onStoryClick: () -> Unit,
    onFreeRoamClick: () -> Unit,
    onPlayClick: () -> Unit,
    onGarageClick: () -> Unit,
    onTracksClick: () -> Unit,
    onGlobalRankingClick: () -> Unit = {},
    onCycleGraphics: () -> Unit = {},
    onToggleSound: () -> Unit,
    onToggleControls: () -> Unit
) {
    val activeTrack = GameCatalog.trackById(progress.selectedTrackId)
    val activeCar = GameCatalog.carById(progress.selectedCarId)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    0f to Color(0xCC080C14),
                    0.50f to Color(0x66080C14),
                    1f to Color.Transparent
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        // Top-right currency & quick settings
        Row(
            modifier = Modifier.align(Alignment.TopEnd),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = CockpitGlass,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, TrophyGold.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MonetizationOn,
                        contentDescription = null,
                        tint = TrophyGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = progress.coins.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        color = TrophyGold
                    )
                }
            }

            Surface(
                onClick = onGlobalRankingClick,
                color = CockpitGlass,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, NitroCyan.copy(alpha = 0.60f)),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("global_ranking_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Public,
                        contentDescription = stringResource(R.string.label_global_ranking_title),
                        tint = NitroCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.btn_global_ranking),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                        color = NitroCyan
                    )
                }
            }

            Surface(
                onClick = onCycleGraphics,
                color = CockpitGlass,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, TrophyGold.copy(alpha = 0.45f)),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("graphics_quality_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = stringResource(R.string.cd_graphics),
                        tint = TrophyGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = progress.graphicsQuality.shortLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                        color = TextPrimary
                    )
                }
            }

            Surface(
                onClick = onToggleControls,
                color = CockpitGlass,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, CockpitBorder),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("toggle_controls_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = if (progress.controlMode == ControlMode.TILT) {
                            Icons.Default.ScreenRotation
                        } else {
                            Icons.Default.SportsEsports
                        },
                        contentDescription = stringResource(R.string.cd_controls),
                        tint = NitroCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (progress.controlMode == ControlMode.TILT) {
                            stringResource(R.string.controls_tilt)
                        } else {
                            stringResource(R.string.controls_buttons)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary
                    )
                }
            }

            Surface(
                color = CockpitGlass,
                shape = CircleShape,
                border = BorderStroke(1.dp, CockpitBorder)
            ) {
                IconButton(
                    onClick = onToggleSound,
                    modifier = Modifier.testTag("toggle_sound_button")
                ) {
                    Icon(
                        imageVector = if (progress.soundEnabled) {
                            Icons.AutoMirrored.Filled.VolumeUp
                        } else {
                            Icons.AutoMirrored.Filled.VolumeOff
                        },
                        contentDescription = stringResource(R.string.cd_sound),
                        tint = if (progress.soundEnabled) TextPrimary else TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Left hero title & action deck leaving live 3D car visible on the right
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth(0.49f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                color = RacingOrange.copy(alpha = 0.2f),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, RacingOrange.copy(alpha = 0.65f))
            ) {
                Text(
                    text = stringResource(R.string.tagline),
                    style = MaterialTheme.typography.labelSmall,
                    color = RacingOrange,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "APEX 3D",
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 42.sp),
                color = TextPrimary
            )

            Text(
                text = "${activeTrack.name} • ${activeCar.name}",
                style = MaterialTheme.typography.bodyMedium,
                color = NitroCyan,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Primary action: CARREIRA
            Button(
                onClick = onCareerClick,
                colors = ButtonDefaults.buttonColors(containerColor = RacingOrange, contentColor = TextPrimary),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .height(52.dp)
                    .testTag("career_button")
            ) {
                Icon(Icons.Default.EmojiEvents, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.btn_career),
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.Black)
                )
                Spacer(Modifier.width(8.dp))
                Icon(Icons.Default.Star, contentDescription = null, tint = TrophyGold, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(2.dp))
                Text(
                    text = "${progress.totalCareerStars}",
                    style = MaterialTheme.typography.labelLarge,
                    color = TrophyGold
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Second row: MODO HISTÓRIA + MODO LIVRE (unlocked after story complete)
            Row(
                modifier = Modifier.fillMaxWidth(0.95f),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = onStoryClick,
                    color = CockpitGlass,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, TrophyGold.copy(alpha = 0.72f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("story_button")
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, tint = TrophyGold, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "${stringResource(R.string.btn_story)} ${progress.completedStoryChapters}/${GameCatalog.storyChapters.size}",
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                            color = TrophyGold,
                            maxLines = 1
                        )
                    }
                }

                Surface(
                    onClick = { if (progress.isFreeRoamUnlocked) onFreeRoamClick() else onStoryClick() },
                    color = CockpitGlass,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        1.dp,
                        if (progress.isFreeRoamUnlocked) NitroCyan else CockpitBorder
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("free_roam_button")
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (progress.isFreeRoamUnlocked) Icons.Default.Explore else Icons.Default.Lock,
                            contentDescription = null,
                            tint = if (progress.isFreeRoamUnlocked) NitroCyan else TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = stringResource(R.string.btn_free_roam),
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                            color = if (progress.isFreeRoamUnlocked) TextPrimary else TextSecondary,
                            maxLines = 1
                        )
                    }
                }
            }

            if (!progress.isFreeRoamUnlocked) {
                Text(
                    text = stringResource(R.string.label_free_roam_locked),
                    color = TextSecondary.copy(alpha = 0.85f),
                    fontSize = 10.sp,
                    modifier = Modifier.padding(top = 3.dp, start = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Third row: CORRER + GARAGEM + PISTAS
            Row(
                modifier = Modifier.fillMaxWidth(0.95f),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = onPlayClick,
                    color = CockpitGlass,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, NitroCyan.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("play_button")
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = NitroCyan, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(stringResource(R.string.btn_quick_race), style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp), color = TextPrimary)
                    }
                }

                Surface(
                    onClick = onGarageClick,
                    color = CockpitGlass,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CockpitBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("garage_button")
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Default.Storefront, contentDescription = null, tint = TrophyGold, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(stringResource(R.string.btn_shop), style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp), color = TextPrimary)
                    }
                }

                Surface(
                    onClick = onTracksClick,
                    color = CockpitGlass,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CockpitBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("tracks_button")
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Default.Map, contentDescription = null, tint = NitroCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(stringResource(R.string.btn_tracks), style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp), color = TextPrimary)
                    }
                }
            }
        }
    }
}
