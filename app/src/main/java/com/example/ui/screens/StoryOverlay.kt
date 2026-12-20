package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Theaters
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.GameCatalog
import com.example.data.MovieSceneBeat
import com.example.data.PlayerProgress
import com.example.data.StoryChapter
import com.example.data.StoryChoiceOption
import com.example.data.StoryMovieScript
import com.example.ui.theme.CockpitBorder
import com.example.ui.theme.CockpitGlass
import com.example.ui.theme.CockpitSurface
import com.example.ui.theme.CockpitSurfaceHigh
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.RacingOrange
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TrophyGold

private data class ActiveCutscene(
    val scenes: List<MovieSceneBeat>,
    val chapter: StoryChapter? = null,
    val initialChoice: StoryChoiceOption? = null,
    val showCreditsAtEnd: Boolean = false
)

@Composable
fun StoryOverlay(
    progress: PlayerProgress,
    onStartChapter: (StoryChapter, StoryChoiceOption?) -> Unit,
    onOpenFreeRoam: () -> Unit,
    onBack: () -> Unit
) {
    var activeCutscene by remember { mutableStateOf<ActiveCutscene?>(null) }
    var showCastModal by remember { mutableStateOf(false) }

    BackHandler {
        when {
            activeCutscene != null -> activeCutscene = null
            showCastModal -> showCastModal = false
            else -> onBack()
        }
    }

    val groupedActs = remember {
        GameCatalog.storyChapters.groupBy { it.act }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xE8070B14), Color(0xD40B1220), Color(0xF0070B14))
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .testTag("story_back_button")
                            .background(CockpitGlass, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = TextPrimary
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.label_story_title),
                            color = TextPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "${progress.completedStoryChapters}/${GameCatalog.storyChapters.size} capítulos • 3 Atos",
                            color = TrophyGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Free Roam reward chip
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (progress.isFreeRoamUnlocked) SignalGreen.copy(alpha = 0.22f) else CockpitGlass,
                    border = BorderStroke(
                        1.dp,
                        if (progress.isFreeRoamUnlocked) SignalGreen else TrophyGold.copy(alpha = 0.55f)
                    ),
                    modifier = if (progress.isFreeRoamUnlocked) {
                        Modifier
                            .clickable { onOpenFreeRoam() }
                            .testTag("story_open_free_roam_chip")
                    } else Modifier
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (progress.isFreeRoamUnlocked) Icons.Filled.DirectionsCar else Icons.Filled.Lock,
                            contentDescription = null,
                            tint = if (progress.isFreeRoamUnlocked) SignalGreen else TrophyGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (progress.isFreeRoamUnlocked) stringResource(R.string.btn_open_free_roam) else "MODO LIVRE BLOQUEADO",
                            color = TextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Blockbuster Movie Poster Hero Banner
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = CockpitGlass,
                        border = BorderStroke(1.5.dp, TrophyGold.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(modifier = Modifier.height(142.dp)) {
                            Image(
                                painter = painterResource(R.drawable.img_story_poster),
                                contentDescription = StoryMovieScript.MOVIE_TITLE,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(Color(0xEE050811), Color(0xB8060B15), Color(0x40060B15))
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "FILME INTERATIVO • INÍCIO, MEIO E FIM",
                                        color = TrophyGold,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 1.6.sp
                                    )
                                    Text(
                                        text = StoryMovieScript.MOVIE_TITLE,
                                        color = Color.White,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 0.8.sp
                                    )
                                    Text(
                                        text = "Elenco completo, cenas cinematográficas, escolhas e epílogo final",
                                        color = TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Button(
                                        onClick = {
                                            activeCutscene = ActiveCutscene(
                                                scenes = StoryMovieScript.prologueScenes,
                                                showCreditsAtEnd = false
                                            )
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = RacingOrange),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("story_watch_prologue_button")
                                    ) {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("ASSISTIR INÍCIO", fontSize = 11.sp, fontWeight = FontWeight.Black)
                                    }

                                    Surface(
                                        onClick = { showCastModal = true },
                                        color = CockpitSurfaceHigh.copy(alpha = 0.9f),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, NitroCyan.copy(alpha = 0.65f)),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("story_cast_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(Icons.Filled.Groups, contentDescription = null, tint = NitroCyan, modifier = Modifier.size(18.dp))
                                            Text("ELENCO (${StoryMovieScript.cast.size})", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Black)
                                        }
                                    }

                                    Surface(
                                        onClick = {
                                            if (progress.isStoryComplete) {
                                                activeCutscene = ActiveCutscene(
                                                    scenes = StoryMovieScript.epilogueScenes,
                                                    showCreditsAtEnd = true
                                                )
                                            }
                                        },
                                        color = if (progress.isStoryComplete) SignalGreen.copy(alpha = 0.25f) else CockpitSurface.copy(alpha = 0.72f),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (progress.isStoryComplete) SignalGreen else CockpitBorder
                                        ),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("story_finale_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (progress.isStoryComplete) Icons.Filled.Theaters else Icons.Filled.Lock,
                                                contentDescription = null,
                                                tint = if (progress.isStoryComplete) SignalGreen else TextSecondary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = if (progress.isStoryComplete) "VER FINAL" else "FINAL",
                                                color = if (progress.isStoryComplete) TextPrimary else TextSecondary,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Black
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 3-Act Chapter Timeline
                groupedActs.forEach { (actNumber, chapters) ->
                    val actPhaseLabel = when (actNumber) {
                        1 -> "INÍCIO"
                        2 -> "MEIO • VIRADA"
                        else -> "FIM • CLÍMAX"
                    }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = when (actNumber) {
                                        1 -> NitroCyan.copy(alpha = 0.2f)
                                        2 -> Color(0x33A855F7)
                                        else -> TrophyGold.copy(alpha = 0.2f)
                                    }
                                ) {
                                    Text(
                                        text = actPhaseLabel,
                                        color = when (actNumber) {
                                            1 -> NitroCyan
                                            2 -> Color(0xFFC084FC)
                                            else -> TrophyGold
                                        },
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                                Text(
                                    text = chapters.first().actTitle,
                                    color = TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.2.sp
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                chapters.forEach { ch ->
                                    val unlocked = progress.isStoryChapterUnlocked(ch)
                                    val chProg = progress.storyProgress[ch.id]
                                    val completed = chProg?.completed == true
                                    val track = GameCatalog.trackById(ch.trackId)

                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("story_chapter_${ch.id}")
                                            .clickable(enabled = unlocked) {
                                                val savedChoice = ch.choices.firstOrNull { it.id == chProg?.choiceId }
                                                activeCutscene = ActiveCutscene(
                                                    scenes = StoryMovieScript.chapterIntroScenes(ch),
                                                    chapter = ch,
                                                    initialChoice = savedChoice ?: ch.choices.firstOrNull()
                                                )
                                            },
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (unlocked) CockpitSurface else CockpitSurface.copy(alpha = 0.55f),
                                        border = BorderStroke(
                                            1.5.dp,
                                            when {
                                                completed -> SignalGreen
                                                unlocked -> RacingOrange.copy(alpha = 0.72f)
                                                else -> CockpitBorder
                                            }
                                        )
                                    ) {
                                        Column {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(68.dp)
                                            ) {
                                                Image(
                                                    painter = painterResource(track.bannerRes),
                                                    contentDescription = track.name,
                                                    contentScale = ContentScale.Crop,
                                                    alpha = if (unlocked) 0.92f else 0.35f,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .background(
                                                            Brush.verticalGradient(
                                                                listOf(Color.Transparent, Color(0xCC0A0F1A))
                                                            )
                                                        )
                                                )
                                                Row(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(6.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    if (completed) {
                                                        Icon(Icons.Filled.CheckCircle, contentDescription = "Concluído", tint = SignalGreen, modifier = Modifier.size(18.dp))
                                                    } else if (!unlocked) {
                                                        Icon(Icons.Filled.Lock, contentDescription = "Bloqueado", tint = TextSecondary, modifier = Modifier.size(16.dp))
                                                    }
                                                }
                                                Row(
                                                    modifier = Modifier
                                                        .align(Alignment.BottomStart)
                                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(Icons.Filled.Movie, contentDescription = null, tint = TrophyGold, modifier = Modifier.size(12.dp))
                                                    Text(
                                                        text = "CAP. ${ch.order}",
                                                        color = TrophyGold,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Black
                                                    )
                                                }
                                            }
                                            Column(
                                                modifier = Modifier.padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Text(
                                                    text = ch.title,
                                                    color = if (unlocked) TextPrimary else TextSecondary,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Black,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${ch.rivalName} • ${ch.rivalCarLabel}",
                                                    color = NitroCyan,
                                                    fontSize = 10.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = ch.objectiveLabel,
                                                    color = TextSecondary,
                                                    fontSize = 10.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                    ) {
                                                        Icon(Icons.Filled.MonetizationOn, contentDescription = null, tint = TrophyGold, modifier = Modifier.size(13.dp))
                                                        Text(
                                                            text = "+${ch.rewardCoins}",
                                                            color = TrophyGold,
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                    if (unlocked) {
                                                        Text(
                                                            text = if (completed) "REVER" else "CENA",
                                                            color = RacingOrange,
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.Black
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
            }
        }

        // Cast / Characters Dossier Modal
        if (showCastModal) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xD904070D))
                    .clickable(enabled = true) { showCastModal = false },
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = CockpitSurface,
                    border = BorderStroke(1.5.dp, NitroCyan.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .padding(16.dp)
                        .fillMaxWidth()
                        .widthIn(max = 720.dp)
                        .clickable(enabled = true) {}
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "ELENCO DO FILME",
                                    color = NitroCyan,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.2.sp
                                )
                                Text(
                                    text = StoryMovieScript.MOVIE_TITLE,
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                            IconButton(
                                onClick = { showCastModal = false },
                                modifier = Modifier.testTag("cast_close_button")
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Fechar elenco", tint = TextPrimary)
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(290.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StoryMovieScript.cast.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    pair.forEach { character ->
                                        val cAccent = Color(character.accentR, character.accentG, character.accentB)
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = CockpitSurfaceHigh,
                                            border = BorderStroke(1.dp, cAccent.copy(alpha = 0.55f)),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                if (character.portraitRes != null) {
                                                    Surface(
                                                        shape = RoundedCornerShape(12.dp),
                                                        border = BorderStroke(1.5.dp, cAccent),
                                                        modifier = Modifier.size(60.dp)
                                                    ) {
                                                        Image(
                                                            painter = painterResource(character.portraitRes),
                                                            contentDescription = character.name,
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier.fillMaxSize()
                                                        )
                                                    }
                                                }
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Text(
                                                        text = character.arcLabel,
                                                        color = cAccent,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Black
                                                    )
                                                    Text(
                                                        text = character.name,
                                                        color = TextPrimary,
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Black
                                                    )
                                                    Text(
                                                        text = "${character.role} • ${character.carLabel}",
                                                        color = TextSecondary,
                                                        fontSize = 10.sp
                                                    )
                                                    Text(
                                                        text = character.bio,
                                                        color = TextPrimary.copy(alpha = 0.85f),
                                                        fontSize = 10.sp,
                                                        lineHeight = 13.sp
                                                    )
                                                    Text(
                                                        text = "\"${character.quote}\"",
                                                        color = cAccent,
                                                        fontSize = 10.sp,
                                                        fontStyle = FontStyle.Italic
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Fullscreen interactive movie cutscene player
        activeCutscene?.let { cs ->
            StoryCutscenePlayer(
                scenes = cs.scenes,
                chapterForChoice = cs.chapter,
                initialChoice = cs.initialChoice,
                showCreditsAtEnd = cs.showCreditsAtEnd,
                onStartChapterWithChoice = if (cs.chapter != null) { choice ->
                    val target = cs.chapter
                    activeCutscene = null
                    onStartChapter(target, choice)
                } else null,
                onOpenFreeRoam = if (progress.isFreeRoamUnlocked) {
                    {
                        activeCutscene = null
                        onOpenFreeRoam()
                    }
                } else null,
                onDismiss = { activeCutscene = null }
            )
        }
    }
}
