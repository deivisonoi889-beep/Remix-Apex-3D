package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GameCatalog
import com.example.data.PlayerProgress
import com.example.ui.formatRaceTime
import com.example.ui.theme.CockpitBorder
import com.example.ui.theme.CockpitGlass
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.RacingOrange
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TrophyGold

@Composable
fun TrackSelectOverlay(
    progress: PlayerProgress,
    onSelectTrack: (String) -> Unit,
    onLaunchTrack: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xC2090D16))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = CockpitGlass,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, CockpitBorder)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("tracks_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = TextPrimary
                        )
                    }
                }
                Column {
                    Text(
                        text = "${stringResource(R.string.btn_tracks)} (${GameCatalog.tracks.size})",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Circuitos Solo, História e 6 Circuitos Reais (f1-circuits • MIT)",
                        style = MaterialTheme.typography.labelSmall,
                        color = NitroCyan
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Horizontal scrollable carousel for all 11 circuits
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(GameCatalog.tracks, key = { it.id }) { track ->
                    val isSelected = progress.selectedTrackId == track.id
                    val record = progress.records[track.id]
                    val storyLocked = track.storyOnly && !progress.isStoryComplete
                    val diffColor = when {
                        track.assetGeoJson != null -> SignalGreen
                        track.onlineOnly -> NitroCyan
                        track.storyOnly -> TrophyGold
                        track.difficulty == "FÁCIL" -> SignalGreen
                        track.difficulty == "MÉDIO" -> TrophyGold
                        track.difficulty == "AVANÇADO" -> NitroCyan
                        else -> RacingOrange
                    }

                    Surface(
                        onClick = { if (!storyLocked) onSelectTrack(track.id) },
                        color = CockpitGlass,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(
                            width = if (isSelected && !storyLocked) 2.dp else 1.dp,
                            color = when {
                                storyLocked -> CockpitBorder
                                isSelected -> RacingOrange
                                track.assetGeoJson != null -> SignalGreen.copy(alpha = 0.7f)
                                track.onlineOnly -> NitroCyan.copy(alpha = 0.6f)
                                else -> CockpitBorder
                            }
                        ),
                        modifier = Modifier
                            .width(236.dp)
                            .fillMaxHeight()
                            .testTag("track_card_${track.id}")
                    ) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            ) {
                                Image(
                                    painter = painterResource(id = track.bannerRes),
                                    contentDescription = track.name,
                                    contentScale = ContentScale.Crop,
                                    alpha = if (storyLocked) 0.35f else 1f,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                0.35f to Color.Transparent,
                                                1f to Color(0xE00D1320)
                                            )
                                        )
                                )
                                Surface(
                                    color = Color(0xCC0B0F17),
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, diffColor.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(8.dp)
                                ) {
                                    Text(
                                        text = when {
                                            track.onlineOnly -> "ESPECIAL"
                                            track.storyOnly -> stringResource(R.string.label_track_story_only)
                                            else -> track.difficulty
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = diffColor,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                                if (storyLocked) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.Center)
                                            .background(Color(0xBB0B0F17), CircleShape)
                                            .padding(12.dp)
                                    ) {
                                        Icon(Icons.Default.Lock, contentDescription = "Bloqueada", tint = TrophyGold, modifier = Modifier.size(28.dp))
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = track.name,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                    color = if (storyLocked) TextSecondary else TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = track.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = TrophyGold, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = if (record != null && record.bestRaceMs > 0L) {
                                            formatRaceTime(record.bestRaceMs)
                                        } else {
                                            stringResource(R.string.label_no_record)
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (record != null && record.bestRaceMs > 0L) TrophyGold else TextSecondary
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                when {
                                    storyLocked -> {
                                        Button(
                                            onClick = {},
                                            enabled = false,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth().height(48.dp)
                                        ) {
                                            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("CONCLUA A HISTÓRIA", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    else -> {
                                        Button(
                                            onClick = { onLaunchTrack(track.id) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (isSelected) RacingOrange else Color(0xFF222D45),
                                                contentColor = TextPrimary
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("launch_track_${track.id}")
                                        ) {
                                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(stringResource(R.string.btn_race_track), style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
