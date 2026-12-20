package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.GameCatalog
import com.example.data.GraphicsQuality
import com.example.data.RaceResult
import com.example.data.StoryMovieScript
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
fun PauseOverlay(
    graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
    onCycleGraphics: () -> Unit = {},
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onMenu: () -> Unit
) {
    BackHandler(onBack = onResume)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xAA060910)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = CockpitGlass,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, CockpitBorder),
            modifier = Modifier.width(320.dp)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(stringResource(R.string.label_paused), style = MaterialTheme.typography.displayMedium, color = TextPrimary)

                Button(
                    onClick = onResume,
                    colors = ButtonDefaults.buttonColors(containerColor = RacingOrange),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("resume_button")
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.btn_resume), style = MaterialTheme.typography.labelLarge)
                }

                Surface(
                    onClick = onCycleGraphics,
                    color = Color(0xFF182236),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, TrophyGold.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_graphics_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Tune, contentDescription = stringResource(R.string.cd_graphics), tint = TrophyGold, modifier = Modifier.size(18.dp))
                            Text(stringResource(R.string.label_graphics), style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        }
                        Text(
                            text = graphicsQuality.label,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                            color = TrophyGold
                        )
                    }
                }

                Surface(
                    onClick = onRestart,
                    color = Color(0xFF1E273B),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CockpitBorder),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("restart_button")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = NitroCyan)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.btn_restart), style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                    }
                }

                Surface(
                    onClick = onMenu,
                    color = Color(0xFF141B29),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CockpitBorder),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_menu_button")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                        Icon(Icons.Default.Home, contentDescription = null, tint = TextSecondary)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.btn_menu), style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                    }
                }
            }
        }
    }
}

@Composable
fun ResultOverlay(
    result: RaceResult,
    onRaceAgain: () -> Unit,
    onNextStage: ((String) -> Unit)? = null,
    onNextChapter: ((String) -> Unit)? = null,
    onOpenFreeRoam: (() -> Unit)? = null,
    onCareer: () -> Unit,
    onStory: () -> Unit,
    onGarage: () -> Unit,
    onOpenGlobalRanking: (String) -> Unit = {},
    onMenu: () -> Unit
) {
    BackHandler(onBack = onMenu)

    val rankColor = when {
        result.isOnlineRace && result.onlineWon -> SignalGreen
        result.isOnlineRace && !result.onlineWon -> BrakeRed
        result.position == 1 -> TrophyGold
        result.position == 2 -> Color(0xFFDDE3EE)
        result.position == 3 -> Color(0xFFEB985C)
        else -> NitroCyan
    }
    val hasNextStage = result.careerStageId != null &&
        result.starsEarned >= 1 &&
        GameCatalog.nextCareerStage(result.careerStageId) != null
    val hasNextChapter = result.storyChapterId != null &&
        result.storyObjectiveMet &&
        GameCatalog.nextStoryChapter(result.storyChapterId) != null
    val wonStoryChapter = remember(result.storyChapterId, result.storyObjectiveMet) {
        if (result.storyChapterId != null && result.storyObjectiveMet) {
            GameCatalog.storyChapterById(result.storyChapterId)
        } else null
    }
    var showingOutroCutscene by remember(result.storyChapterId, result.storyCompletedNow) {
        mutableStateOf(result.storyCompletedNow && wonStoryChapter != null)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x88060910))
            .padding(16.dp),
        contentAlignment = Alignment.CenterEnd
    ) {
        Surface(
            color = CockpitGlass,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.5.dp, rankColor.copy(alpha = 0.65f)),
            modifier = Modifier.width(390.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = rankColor, modifier = Modifier.size(30.dp))
                    Text(
                        text = when {
                            result.isOnlineRace && result.onlineWon -> "VITÓRIA ONLINE!"
                            result.isOnlineRace -> "DERROTA ONLINE"
                            else -> "${result.position}º LUGAR"
                        },
                        style = MaterialTheme.typography.displayMedium.copy(fontSize = 24.sp),
                        color = rankColor
                    )
                }

                Text(
                    text = when {
                        result.isOnlineRace && result.onlineOpponentName != null -> "vs ${result.onlineOpponentName} • ${result.trackName}"
                        else -> result.storyChapterTitle ?: result.careerStageTitle ?: result.trackName
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )

                if (result.careerStageId != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (s in 1..3) {
                            Icon(
                                Icons.Default.Star,
                                contentDescription = null,
                                tint = if (s <= result.starsEarned) TrophyGold else Color.White.copy(alpha = 0.2f),
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }

                if (result.storyChapterId != null) {
                    Surface(
                        color = if (result.storyObjectiveMet) SignalGreen.copy(alpha = 0.18f) else BrakeRed.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, if (result.storyObjectiveMet) SignalGreen else BrakeRed)
                    ) {
                        Text(
                            text = if (result.storyObjectiveMet) "OBJETIVO CONCLUÍDO!" else "TENTE NOVAMENTE",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                            color = if (result.storyObjectiveMet) SignalGreen else BrakeRed,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }

                if (result.storyCompletedNow) {
                    Surface(
                        color = NitroCyan.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.5.dp, NitroCyan),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.label_story_unlocked_freeroam),
                            style = MaterialTheme.typography.labelLarge,
                            color = NitroCyan,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                if (result.unlockedNextStageName != null) {
                    Surface(color = NitroCyan.copy(alpha = 0.16f), shape = RoundedCornerShape(50), border = BorderStroke(1.dp, NitroCyan)) {
                        Text(
                            "${stringResource(R.string.label_next_stage_unlocked)}: ${result.unlockedNextStageName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = NitroCyan,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }

                if (result.unlockedCarNames.isNotEmpty()) {
                    Surface(color = SignalGreen.copy(alpha = 0.2f), shape = RoundedCornerShape(50), border = BorderStroke(1.dp, SignalGreen)) {
                        Text(
                            "${stringResource(R.string.label_new_car_unlocked)}: ${result.unlockedCarNames.joinToString()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SignalGreen,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }

                if (result.isNewRaceRecord || result.isNewLapRecord) {
                    Surface(color = SignalGreen.copy(alpha = 0.16f), shape = RoundedCornerShape(50), border = BorderStroke(1.dp, SignalGreen)) {
                        Text(
                            stringResource(R.string.label_new_record),
                            style = MaterialTheme.typography.labelSmall,
                            color = SignalGreen,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp)
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    ResultStat(stringResource(R.string.label_total_time), formatRaceTime(result.totalTimeMs), TextPrimary)
                    ResultStat(stringResource(R.string.label_best_lap), formatRaceTime(result.bestLapMs), NitroCyan)
                    if (result.driftPoints > 0) {
                        ResultStat("DRIFT", "${result.driftPoints}", TrophyGold)
                    }
                }

                if (result.previousBestRaceMs > 0L) {
                    val deltaMs = result.totalTimeMs - result.previousBestRaceMs
                    val isFaster = deltaMs < 0L
                    val deltaText = (if (isFaster) "" else "+") + "%.2fs vs seu recorde".format(deltaMs / 1000.0)
                    Text(
                        text = deltaText,
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum", fontWeight = FontWeight.Bold),
                        color = if (isFaster) SignalGreen else TextSecondary
                    )
                }

                Surface(
                    onClick = { onOpenGlobalRanking(result.trackId) },
                    color = NitroCyan.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NitroCyan.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("result_global_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        Icon(Icons.Default.Public, contentDescription = null, tint = NitroCyan, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "VER MAIS RÁPIDOS NO GLOBAL",
                            color = NitroCyan,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }

                if (result.position == 1 && result.totalCoinsEarned > 0) {
                    Surface(
                        color = TrophyGold.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, TrophyGold.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(stringResource(R.string.label_coins_earned), style = MaterialTheme.typography.labelSmall, color = TrophyGold)
                                if (result.driftBonusCoins > 0) {
                                    Text("+${result.driftBonusCoins} bônus drift", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = NitroCyan)
                                }
                                if (result.careerBonusCoins > 0) {
                                    Text("+${result.careerBonusCoins} ${stringResource(R.string.label_career_bonus)}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = SignalGreen)
                                }
                                if (result.storyRewardCoins > 0) {
                                    Text("+${result.storyRewardCoins} recompensa história", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TrophyGold)
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = TrophyGold, modifier = Modifier.size(18.dp))
                                Text("+${result.totalCoinsEarned}", style = MaterialTheme.typography.headlineMedium, color = TrophyGold)
                            }
                        }
                    }
                } else {
                    Surface(
                        color = Color(0xFF1A2233),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CockpitBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Vença em 1º lugar para ganhar moedas",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "0",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }

                if (wonStoryChapter != null) {
                    Surface(
                        onClick = { showingOutroCutscene = true },
                        color = TrophyGold.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, TrophyGold.copy(alpha = 0.75f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("result_watch_outro_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Icon(Icons.Default.Movie, contentDescription = null, tint = TrophyGold, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (wonStoryChapter.id == "ch_3_3") "ASSISTIR FINAL E CRÉDITOS" else "VER CENA DE ENCERRAMENTO",
                                color = TrophyGold,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }

                when {
                    result.storyCompletedNow && onOpenFreeRoam != null -> {
                        Button(
                            onClick = onOpenFreeRoam,
                            colors = ButtonDefaults.buttonColors(containerColor = NitroCyan, contentColor = Color(0xFF06131C)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("result_open_freeroam_button")
                        ) {
                            Icon(Icons.Default.Explore, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.btn_open_free_roam), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    hasNextChapter && onNextChapter != null && result.storyChapterId != null -> {
                        Button(
                            onClick = { onNextChapter(result.storyChapterId) },
                            colors = ButtonDefaults.buttonColors(containerColor = SignalGreen, contentColor = Color(0xFF0B0F17)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("next_chapter_button")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.btn_next_chapter), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    hasNextStage && onNextStage != null && result.careerStageId != null -> {
                        Button(
                            onClick = { onNextStage(result.careerStageId) },
                            colors = ButtonDefaults.buttonColors(containerColor = SignalGreen, contentColor = Color(0xFF0B0F17)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("next_stage_button")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.btn_next_stage), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    else -> {
                        Button(
                            onClick = onRaceAgain,
                            colors = ButtonDefaults.buttonColors(containerColor = RacingOrange),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("race_again_button")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.btn_race_again), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        onClick = when {
                            result.storyChapterId != null -> onStory
                            result.careerStageId != null -> onCareer
                            else -> onGarage
                        },
                        color = Color(0xFF1E273B),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CockpitBorder),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("result_secondary_button")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                            Icon(
                                if (result.careerStageId != null) Icons.Default.EmojiEvents else Icons.Default.DirectionsCar,
                                contentDescription = null, tint = TextPrimary, modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                stringResource(
                                    when {
                                        result.storyChapterId != null -> R.string.btn_story
                                        result.careerStageId != null -> R.string.btn_career
                                        else -> R.string.btn_garage
                                    }
                                ),
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                color = TextPrimary
                            )
                        }
                    }

                    Surface(
                        onClick = onMenu,
                        color = Color(0xFF141B29),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CockpitBorder),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("result_menu_button")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                            Icon(Icons.Default.Home, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(stringResource(R.string.btn_menu), style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp), color = TextSecondary)
                        }
                    }
                }
            }
        }

        if (showingOutroCutscene && wonStoryChapter != null) {
            StoryCutscenePlayer(
                scenes = StoryMovieScript.chapterOutroScenes(wonStoryChapter),
                showCreditsAtEnd = wonStoryChapter.id == "ch_3_3",
                onOpenFreeRoam = if (result.storyCompletedNow || wonStoryChapter.id == "ch_3_3") onOpenFreeRoam else null,
                onDismiss = { showingOutroCutscene = false }
            )
        }
    }
}

@Composable
private fun ResultStat(label: String, value: String, valueColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Text(text = value, style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp), color = valueColor)
    }
}
