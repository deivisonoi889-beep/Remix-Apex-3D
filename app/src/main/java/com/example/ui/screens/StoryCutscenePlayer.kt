package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.MovieSceneBeat
import com.example.data.StoryChapter
import com.example.data.StoryChoiceOption
import com.example.data.StoryMovieScript
import com.example.ui.theme.CockpitBorder
import com.example.ui.theme.CockpitSurface
import com.example.ui.theme.CockpitSurfaceHigh
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.RacingOrange
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TrophyGold
import kotlinx.coroutines.delay

@Composable
fun StoryCutscenePlayer(
    scenes: List<MovieSceneBeat>,
    chapterForChoice: StoryChapter? = null,
    initialChoice: StoryChoiceOption? = null,
    showCreditsAtEnd: Boolean = false,
    onStartChapterWithChoice: ((StoryChoiceOption?) -> Unit)? = null,
    onOpenFreeRoam: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    if (scenes.isEmpty()) {
        LaunchedEffect(Unit) { onDismiss() }
        return
    }

    var beatIndex by remember { mutableIntStateOf(0) }
    var visibleChars by remember { mutableIntStateOf(0) }
    var autoPlay by remember { mutableStateOf(true) }
    var showingChoice by remember { mutableStateOf(false) }
    var showingCredits by remember { mutableStateOf(false) }
    var selectedChoice by remember {
        mutableStateOf(initialChoice ?: chapterForChoice?.choices?.firstOrNull())
    }

    BackHandler(onBack = onDismiss)

    val beat = scenes[beatIndex.coerceIn(0, scenes.lastIndex)]
    val accent = Color(beat.accentR, beat.accentG, beat.accentB)
    val isTextComplete = visibleChars >= beat.text.length

    // Ken Burns subtle cinematic zoom animation
    val infiniteTransition = rememberInfiniteTransition(label = "kenBurns")
    val kbScale by infiniteTransition.animateFloat(
        initialValue = 1.02f,
        targetValue = 1.13f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "kbScale"
    )
    val kbPan by infiniteTransition.animateFloat(
        initialValue = -18f,
        targetValue = 18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "kbPan"
    )

    // Smooth typewriter effect per scene
    LaunchedEffect(beatIndex, showingChoice, showingCredits) {
        if (showingChoice || showingCredits) return@LaunchedEffect
        visibleChars = 0
        val total = beat.text.length
        while (visibleChars < total) {
            delay(18L)
            visibleChars = (visibleChars + 2).coerceAtMost(total)
        }
        if (autoPlay) {
            delay(if (beat.isTitleCard) 2600L else 2800L)
            if (beatIndex < scenes.lastIndex) {
                beatIndex++
            } else if (chapterForChoice != null && onStartChapterWithChoice != null) {
                showingChoice = true
            } else if (showCreditsAtEnd) {
                showingCredits = true
            } else {
                onDismiss()
            }
        }
    }

    fun advanceOrFinish() {
        when {
            showingCredits -> onDismiss()
            showingChoice -> Unit
            !isTextComplete -> visibleChars = beat.text.length
            beatIndex < scenes.lastIndex -> beatIndex++
            chapterForChoice != null && onStartChapterWithChoice != null -> showingChoice = true
            showCreditsAtEnd -> showingCredits = true
            else -> onDismiss()
        }
    }

    fun skipAll() {
        when {
            chapterForChoice != null && onStartChapterWithChoice != null && !showingChoice -> showingChoice = true
            showCreditsAtEnd && !showingCredits -> showingCredits = true
            else -> onDismiss()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                enabled = !showingChoice && !showingCredits
            ) { advanceOrFinish() }
            .testTag("cutscene_player_root")
    ) {
        // Animated cinematic backdrop
        AnimatedContent(
            targetState = if (showingCredits) R.drawable.img_story_poster else beat.backdropRes,
            transitionSpec = { fadeIn(tween(500)) togetherWith fadeOut(tween(500)) },
            label = "sceneBackdrop"
        ) { resId ->
            Image(
                painter = painterResource(resId),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = kbScale
                        scaleY = kbScale
                        translationX = kbPan
                    }
            )
        }

        // Dramatic film color grade + bottom scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xB804060C),
                            Color(0x5504060C),
                            Color(0xC8050811),
                            Color(0xF5030509)
                        )
                    )
                )
        )

        // Top letterbox bar + progress timeline + controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(Color.Black.copy(alpha = 0.86f))
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (!showingCredits) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    scenes.forEachIndexed { idx, _ ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    when {
                                        idx < beatIndex || showingChoice -> accent
                                        idx == beatIndex -> Color.White
                                        else -> Color.White.copy(alpha = 0.25f)
                                    }
                                )
                        )
                    }
                }
            }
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
                        onClick = onDismiss,
                        modifier = Modifier.testTag("cutscene_close_button")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Fechar cena", tint = TextPrimary)
                    }
                    Column {
                        Text(
                            text = if (showingCredits) "CRÉDITOS FINAIS" else beat.sceneTag,
                            color = if (showingCredits) TrophyGold else accent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.6.sp
                        )
                        Text(
                            text = StoryMovieScript.MOVIE_TITLE,
                            color = TextSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                if (!showingChoice && !showingCredits) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = { autoPlay = !autoPlay },
                            modifier = Modifier.testTag("cutscene_autoplay_toggle")
                        ) {
                            Icon(
                                imageVector = if (autoPlay) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (autoPlay) "Pausar reprodução automática" else "Ativar reprodução automática",
                                tint = if (autoPlay) NitroCyan else TextSecondary
                            )
                        }
                        Surface(
                            onClick = { skipAll() },
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                            modifier = Modifier.testTag("cutscene_skip_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "PULAR",
                                    color = TextPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black
                                )
                                Icon(Icons.Filled.FastForward, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }
        }

        // Center content: Credits / Choice Finale / Title Card / Dialogue
        when {
            showingCredits -> {
                EndCreditsOverlay(
                    onOpenFreeRoam = onOpenFreeRoam,
                    onDone = onDismiss
                )
            }

            showingChoice && chapterForChoice != null && onStartChapterWithChoice != null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 74.dp, bottom = 20.dp, start = 20.dp, end = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = CockpitSurface.copy(alpha = 0.94f),
                        border = BorderStroke(1.5.dp, RacingOrange.copy(alpha = 0.75f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 640.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "DECISÃO DO DIRETOR • ${chapterForChoice.title.uppercase()}",
                                color = TrophyGold,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.4.sp
                            )
                            Text(
                                text = "Meta: ${chapterForChoice.objectiveLabel}",
                                color = NitroCyan,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                chapterForChoice.choices.forEach { choice ->
                                    val isSel = selectedChoice?.id == choice.id
                                    Surface(
                                        onClick = { selectedChoice = choice },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isSel) RacingOrange.copy(alpha = 0.25f) else CockpitSurfaceHigh,
                                        border = BorderStroke(
                                            if (isSel) 2.dp else 1.dp,
                                            if (isSel) RacingOrange else CockpitBorder
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("story_choice_${choice.id}")
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(
                                                text = choice.label,
                                                color = TextPrimary,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Black
                                            )
                                            Text(
                                                text = choice.consequence,
                                                color = SignalGreen,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { showingChoice = false; beatIndex = 0 },
                                    colors = ButtonDefaults.buttonColors(containerColor = CockpitSurfaceHigh),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.height(50.dp)
                                ) {
                                    Text("REVER CENA", color = TextSecondary, fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = { onStartChapterWithChoice(selectedChoice) },
                                    colors = ButtonDefaults.buttonColors(containerColor = RacingOrange),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("start_story_chapter_button")
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("AÇÃO! CORRER CAPÍTULO", fontWeight = FontWeight.Black)
                                }
                            }
                        }
                    }
                }
            }

            beat.isTitleCard -> {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = beat.titleCardSub,
                        color = accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 2.4.sp,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = beat.titleCardHeading,
                        color = Color.White,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 2.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 36.sp
                    )
                    Box(
                        modifier = Modifier
                            .width(120.dp)
                            .height(3.dp)
                            .background(Brush.horizontalGradient(listOf(Color.Transparent, accent, Color.Transparent)))
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = beat.text.take(visibleChars),
                        color = TextPrimary.copy(alpha = 0.94f),
                        fontSize = 14.sp,
                        fontStyle = FontStyle.Italic,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(max = 580.dp)
                    )
                }
            }

            else -> {
                // Cinema dialogue bar inside lower letterbox zone with slide-in portrait
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.88f))
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AnimatedContent(
                        targetState = beat.portraitRes,
                        transitionSpec = {
                            (fadeIn(tween(260)) + slideInHorizontally { -30 }) togetherWith fadeOut(tween(180))
                        },
                        label = "portrait"
                    ) { pRes ->
                        if (pRes != null) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(2.dp, accent),
                                color = CockpitSurface,
                                modifier = Modifier.size(92.dp)
                            ) {
                                Image(
                                    painter = painterResource(pRes),
                                    contentDescription = beat.speaker,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = beat.speaker.uppercase(),
                                color = accent,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = "• ${beat.role}",
                                color = TextSecondary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (beat.emotion.isNotBlank()) {
                                Surface(
                                    color = accent.copy(alpha = 0.18f),
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(0.8.dp, accent.copy(alpha = 0.55f))
                                ) {
                                    Text(
                                        text = beat.emotion,
                                        color = accent,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = beat.text.take(visibleChars),
                            color = Color.White,
                            fontSize = 15.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.Medium,
                            minLines = 2
                        )
                    }

                    Surface(
                        onClick = { advanceOrFinish() },
                        shape = CircleShape,
                        color = accent.copy(alpha = 0.22f),
                        border = BorderStroke(1.2.dp, accent),
                        modifier = Modifier.size(48.dp).testTag("cutscene_next_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.SkipNext,
                                contentDescription = "Próxima cena",
                                tint = accent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }

        // Bottom tap hint on title cards
        if (beat.isTitleCard && !showingChoice && !showingCredits) {
            Text(
                text = "TOQUE PARA CONTINUAR (${beatIndex + 1}/${scenes.size})",
                color = Color.White.copy(alpha = 0.68f),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.6.sp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 22.dp)
            )
        }
    }
}

@Composable
private fun EndCreditsOverlay(
    onOpenFreeRoam: (() -> Unit)?,
    onDone: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "creditsScroll")
    val scrollOffset by infiniteTransition.animateFloat(
        initialValue = 160f,
        targetValue = -190f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 15000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "scrollOffset"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(top = 64.dp, bottom = 20.dp, start = 24.dp, end = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .graphicsLayer { translationY = scrollOffset },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = StoryMovieScript.MOVIE_TITLE,
                color = TrophyGold,
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 2.sp,
                textAlign = TextAlign.Center
            )
            Text(
                text = "OBRIGADO POR ASSISTIR E CORRER",
                color = NitroCyan,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )
            Spacer(Modifier.height(6.dp))
            StoryMovieScript.endCredits.forEach { (role, name) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = role,
                        color = TextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp
                    )
                    Text(
                        text = name,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .widthIn(max = 520.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = onDone,
                colors = ButtonDefaults.buttonColors(containerColor = CockpitSurfaceHigh),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("credits_close_button")
            ) {
                Text("VOLTAR À HISTÓRIA", color = TextPrimary, fontWeight = FontWeight.Bold)
            }
            if (onOpenFreeRoam != null) {
                Button(
                    onClick = onOpenFreeRoam,
                    colors = ButtonDefaults.buttonColors(containerColor = SignalGreen, contentColor = Color(0xFF04150D)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("credits_freeroam_button")
                ) {
                    Icon(Icons.Filled.Explore, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("MODO LIVRE", fontWeight = FontWeight.Black)
                }
            }
        }
    }
}
