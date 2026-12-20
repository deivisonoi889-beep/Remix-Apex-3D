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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AiDifficultyTier
import com.example.data.GameCatalog
import com.example.data.PlayerProgress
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

@Composable
fun CareerOverlay(
    progress: PlayerProgress,
    onStartStage: (String) -> Unit,
    onOpenGarage: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val maxStars = GameCatalog.careerStages.size * 3
    val nextLockedCar = GameCatalog.cars.firstOrNull {
        it.id !in progress.unlockedCarIds && it.unlockStars > 0
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xC8090D16))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 18.dp, vertical = 12.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Championship Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = CockpitGlass,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, CockpitBorder)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("career_back_button")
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
                            text = stringResource(R.string.label_career_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = progress.careerRankLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = NitroCyan
                        )
                    }
                }

                // Right milestone pills: Stars, Next Car unlock, Coins
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (nextLockedCar != null) {
                        Surface(
                            onClick = onOpenGarage,
                            color = CockpitGlass,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, NitroCyan.copy(alpha = 0.5f)),
                            modifier = Modifier.testTag("career_next_car_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DirectionsCar,
                                    contentDescription = null,
                                    tint = NitroCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${nextLockedCar.name}: ${nextLockedCar.unlockStars}★",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextPrimary
                                )
                            }
                        }
                    }

                    Surface(
                        color = CockpitGlass,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, TrophyGold.copy(alpha = 0.65f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = TrophyGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${progress.totalCareerStars}/$maxStars",
                                style = MaterialTheme.typography.titleMedium,
                                color = TrophyGold
                            )
                        }
                    }

                    Surface(
                        color = CockpitGlass,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, CockpitBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MonetizationOn,
                                contentDescription = null,
                                tint = TrophyGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${progress.coins}",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 4 Sequential Career Event Cards (different 3D environments + AI difficulty progression)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GameCatalog.careerStages.forEach { stage ->
                    val track = GameCatalog.trackById(stage.trackId)
                    val stageProg = progress.careerProgress[stage.id]
                    val unlocked = progress.isStageUnlocked(stage)
                    val earnedStars = stageProg?.stars ?: 0
                    val tierColor = when (stage.aiTier) {
                        AiDifficultyTier.ROOKIE -> SignalGreen
                        AiDifficultyTier.AMATEUR -> TrophyGold
                        AiDifficultyTier.PRO -> RacingOrange
                        AiDifficultyTier.CHAMPION -> BrakeRed
                    }

                    Surface(
                        color = CockpitGlass,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            width = if (unlocked && earnedStars == 0) 2.dp else 1.dp,
                            color = when {
                                !unlocked -> Color(0x33FFFFFF)
                                earnedStars == 3 -> TrophyGold.copy(alpha = 0.85f)
                                unlocked && earnedStars == 0 -> RacingOrange
                                else -> CockpitBorder
                            }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("career_stage_${stage.id}")
                    ) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            // Top 3D environment banner
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            ) {
                                Image(
                                    painter = painterResource(id = track.bannerRes),
                                    contentDescription = stage.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                    alpha = if (unlocked) 1f else 0.35f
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

                                // Stage badge
                                Surface(
                                    color = Color(0xCC0B0F17),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(8.dp)
                                ) {
                                    Text(
                                        text = "ETAPA ${stage.order}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = TextPrimary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }

                                // AI Difficulty tier chip
                                Surface(
                                    color = Color(0xCC0B0F17),
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, tierColor.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(8.dp)
                                ) {
                                    Text(
                                        text = stage.aiTier.label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                        color = tierColor,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }

                                if (!unlocked) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color(0x66060910)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = null,
                                            tint = Color.White.copy(alpha = 0.8f),
                                            modifier = Modifier.size(36.dp)
                                        )
                                    }
                                } else {
                                    // 3-Star rating overlay bottom-left of image
                                    Row(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        for (s in 1..3) {
                                            Icon(
                                                imageVector = Icons.Default.Star,
                                                contentDescription = null,
                                                tint = if (s <= earnedStars) TrophyGold else Color.White.copy(alpha = 0.25f),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Stage details & launch
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = stage.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp),
                                    color = if (unlocked) TextPrimary else TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${track.name} • ${stage.laps}V",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = NitroCyan.copy(alpha = if (unlocked) 1f else 0.5f),
                                    maxLines = 1
                                )

                                // AI Difficulty pip meter (1..4)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.label_ai_level),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = TextSecondary
                                    )
                                    for (lvl in 1..4) {
                                        Box(
                                            modifier = Modifier
                                                .width(12.dp)
                                                .height(5.dp)
                                                .background(
                                                    color = if (lvl <= stage.aiTier.level) tierColor else Color(0x33FFFFFF),
                                                    shape = RoundedCornerShape(3.dp)
                                                )
                                        )
                                    }
                                }

                                // Best time or bonus reward
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (stageProg != null && stageProg.completed) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.EmojiEvents,
                                                contentDescription = null,
                                                tint = TrophyGold,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = "${stageProg.bestPosition}º • ${formatRaceTime(stageProg.bestRaceMs)}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                color = TrophyGold,
                                                maxLines = 1
                                            )
                                        }
                                    } else {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.MonetizationOn,
                                                contentDescription = null,
                                                tint = TrophyGold,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = "+${stage.firstClearBonusCoins}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                color = TrophyGold
                                            )
                                        }
                                    }
                                }

                                Button(
                                    onClick = { onStartStage(stage.id) },
                                    enabled = unlocked,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (earnedStars == 0) RacingOrange else Color(0xFF222D45),
                                        contentColor = TextPrimary,
                                        disabledContainerColor = Color(0xFF1A2233),
                                        disabledContentColor = TextSecondary
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("start_stage_${stage.id}")
                                ) {
                                    if (!unlocked) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "BLOQUEADA",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Spacer(Modifier.width(3.dp))
                                        Text(
                                            text = if (earnedStars > 0) "CORRER" else "INICIAR",
                                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp)
                                        )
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
