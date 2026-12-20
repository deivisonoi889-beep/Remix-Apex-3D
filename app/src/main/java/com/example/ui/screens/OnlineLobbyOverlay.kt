package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.SportsScore
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.GameCatalog
import com.example.data.GameServerRegion
import com.example.data.OnlinePresenceStats
import com.example.data.OnlineRoomData
import com.example.data.PlayerProgress
import com.example.ui.theme.BrakeRed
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

@Composable
fun OnlineLobbyOverlay(
    userId: String,
    progress: PlayerProgress,
    presenceStats: OnlinePresenceStats,
    appearOffline: Boolean,
    selectedRegion: GameServerRegion,
    activeRoom: OnlineRoomData?,
    onlineError: String?,
    onlineBusy: Boolean,
    onToggleAppearOffline: () -> Unit,
    onSelectRegion: (GameServerRegion) -> Unit,
    onCreateRoom: (trackId: String, laps: Int) -> Unit,
    onJoinRoom: (roomCode: String) -> Unit,
    onUpdateRoomConfig: (trackId: String, laps: Int) -> Unit,
    onToggleReady: () -> Unit,
    onStartRace: () -> Unit,
    onLeaveRoom: () -> Unit,
    onDismissError: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler {
        if (activeRoom != null) onLeaveRoom() else onBack()
    }

    var joinCodeInput by remember { mutableStateOf("") }
    var draftTrackId by remember { mutableStateOf("ponte_atlantica") }
    var draftLaps by remember { mutableIntStateOf(3) }

    val availableTracks = remember(progress.isStoryComplete) {
        GameCatalog.tracks.filter { !it.storyOnly || progress.isStoryComplete }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xD9070B14), Color(0xB80B1220), Color(0xE6070B14))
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
                        onClick = { if (activeRoom != null) onLeaveRoom() else onBack() },
                        modifier = Modifier
                            .testTag("online_back_button")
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
                            text = stringResource(R.string.label_online_title),
                            color = TextPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "${stringResource(R.string.label_servers)} • ${selectedRegion.flag} ${selectedRegion.label}",
                            color = NitroCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Visibility toggle & live real players counter
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = onToggleAppearOffline,
                        shape = RoundedCornerShape(24.dp),
                        color = if (appearOffline) CockpitSurfaceHigh else SignalGreen.copy(alpha = 0.16f),
                        border = BorderStroke(
                            1.dp,
                            if (appearOffline) CockpitBorder else SignalGreen.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier.testTag("toggle_appear_offline_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (appearOffline) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = stringResource(R.string.cd_toggle_appear_offline),
                                tint = if (appearOffline) TextSecondary else SignalGreen,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(
                                    if (appearOffline) R.string.label_status_offline else R.string.label_status_online
                                ),
                                color = if (appearOffline) TextSecondary else SignalGreen,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = CockpitGlass,
                        border = BorderStroke(1.dp, SignalGreen.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(SignalGreen)
                            )
                            Icon(
                                imageVector = Icons.Filled.Groups,
                                contentDescription = null,
                                tint = SignalGreen,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${presenceStats.totalOnline} ONLINE",
                                color = TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (appearOffline) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CockpitSurfaceHigh.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, CockpitBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VisibilityOff,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.label_offline_banner),
                            color = TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Server region selector chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GameServerRegion.entries.forEach { region ->
                    val count = presenceStats.byRegion[region.code] ?: 0
                    val selected = region == selectedRegion
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) RacingOrange.copy(alpha = 0.25f) else CockpitSurface,
                        border = BorderStroke(
                            1.dp,
                            if (selected) RacingOrange else CockpitBorder
                        ),
                        modifier = Modifier
                            .testTag("server_chip_${region.code}")
                            .clickable { onSelectRegion(region) }
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(text = region.flag, fontSize = 15.sp)
                            Column {
                                Text(
                                    text = region.label,
                                    color = if (selected) TextPrimary else TextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "$count online",
                                    color = if (count > 0) SignalGreen else TextSecondary.copy(alpha = 0.7f),
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }
            }

            if (onlineError != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = BrakeRed.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, BrakeRed.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = onlineError,
                            color = TextPrimary,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDismissError) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(R.string.cd_dismiss_error),
                                tint = TextPrimary
                            )
                        }
                    }
                }
            }

            // Body: either room creation/join or active room waiting lobby
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                if (activeRoom == null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 960.dp)
                            .verticalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Left Card: Create Room
                        Surface(
                            modifier = Modifier.weight(1.2f),
                            shape = RoundedCornerShape(18.dp),
                            color = CockpitGlass,
                            border = BorderStroke(1.dp, CockpitBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, tint = RacingOrange)
                                    Text(
                                        text = "CRIAR SALA 1v1",
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 15.sp
                                    )
                                }
                                Text(
                                    text = "Escolha a pista (inclui pistas exclusivas Online):",
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    availableTracks.forEach { t ->
                                        val isSel = draftTrackId == t.id
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isSel) NitroCyan.copy(alpha = 0.22f) else CockpitSurfaceHigh,
                                            border = BorderStroke(
                                                if (isSel) 2.dp else 1.dp,
                                                if (isSel) NitroCyan else CockpitBorder
                                            ),
                                            modifier = Modifier
                                                .width(126.dp)
                                                .clickable { draftTrackId = t.id }
                                        ) {
                                            Column {
                                                Image(
                                                    painter = painterResource(t.bannerRes),
                                                    contentDescription = t.name,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(50.dp)
                                                )
                                                Column(modifier = Modifier.padding(6.dp)) {
                                                    Text(
                                                        text = t.name,
                                                        color = TextPrimary,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (t.onlineOnly) {
                                                        Text(
                                                            text = "ONLINE",
                                                            color = NitroCyan,
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.Black
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Laps selector
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "VOLTAS:",
                                        color = TextSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    listOf(1, 2, 3, 4, 5).forEach { lap ->
                                        val sel = draftLaps == lap
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (sel) RacingOrange else CockpitSurfaceHigh,
                                            modifier = Modifier
                                                .clickable { draftLaps = lap }
                                                .padding(0.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(width = 48.dp, height = 40.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "$lap",
                                                    color = TextPrimary,
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = 13.sp
                                                )
                                            }
                                        }
                                    }
                                }

                                Button(
                                    onClick = { onCreateRoom(draftTrackId, draftLaps) },
                                    enabled = !onlineBusy,
                                    colors = ButtonDefaults.buttonColors(containerColor = RacingOrange),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("create_room_button")
                                ) {
                                    if (onlineBusy) {
                                        CircularProgressIndicator(
                                            color = TextPrimary,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    } else {
                                        Icon(Icons.Filled.Add, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.btn_create_room),
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                }
                            }
                        }

                        // Right Card: Join Room + active pilots ticker
                        Surface(
                            modifier = Modifier.weight(0.95f),
                            shape = RoundedCornerShape(18.dp),
                            color = CockpitGlass,
                            border = BorderStroke(1.dp, CockpitBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Filled.Login, contentDescription = null, tint = NitroCyan)
                                    Text(
                                        text = "ENTRAR COM CÓDIGO",
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 15.sp
                                    )
                                }
                                OutlinedTextField(
                                    value = joinCodeInput,
                                    onValueChange = { raw ->
                                        joinCodeInput = raw.uppercase()
                                            .filter { it.isLetterOrDigit() }
                                            .take(6)
                                    },
                                    label = { Text("Código da Sala (6 letras/números)") },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = NitroCyan,
                                        unfocusedBorderColor = CockpitBorder,
                                        focusedTextColor = TextPrimary,
                                        unfocusedTextColor = TextPrimary,
                                        focusedLabelColor = NitroCyan,
                                        unfocusedLabelColor = TextSecondary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("join_room_input")
                                )
                                Button(
                                    onClick = { onJoinRoom(joinCodeInput) },
                                    enabled = !onlineBusy && joinCodeInput.length == 6,
                                    colors = ButtonDefaults.buttonColors(containerColor = NitroCyan, contentColor = Color(0xFF06101B)),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("join_room_button")
                                ) {
                                    Icon(Icons.Filled.Login, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.btn_join_room),
                                        fontWeight = FontWeight.Black
                                    )
                                }

                                Spacer(Modifier.height(4.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Public,
                                        contentDescription = null,
                                        tint = SignalGreen,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Pilotos ativos agora",
                                        color = TextSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (presenceStats.activePlayers.isEmpty()) {
                                    Text(
                                        text = "Aguardando outros pilotos entrarem...",
                                        color = TextSecondary.copy(alpha = 0.7f),
                                        fontSize = 11.sp
                                    )
                                } else {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        presenceStats.activePlayers.forEach { name ->
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = CockpitSurfaceHigh
                                            ) {
                                                Text(
                                                    text = name,
                                                    color = TextPrimary,
                                                    fontSize = 11.sp,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // ACTIVE WAITING ROOM
                    val isHost = activeRoom.hostUid == userId
                    val myReady = if (isHost) activeRoom.hostState.ready else activeRoom.guestState?.ready == true
                    val hasGuest = !activeRoom.guestUid.isNullOrBlank()
                    val roomTrack = GameCatalog.trackById(activeRoom.trackId)
                    val roomRegion = GameCatalog.regionByCode(activeRoom.region)

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 860.dp)
                            .verticalScroll(rememberScrollState()),
                        shape = RoundedCornerShape(20.dp),
                        color = CockpitGlass,
                        border = BorderStroke(1.dp, NitroCyan.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "CÓDIGO DA SALA • ${roomRegion.flag} ${roomRegion.label}",
                                        color = TextSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = activeRoom.roomCode,
                                        color = TrophyGold,
                                        fontSize = 32.sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 5.sp,
                                        modifier = Modifier.testTag("room_code_text")
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = CockpitSurfaceHigh
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Filled.SportsScore, contentDescription = null, tint = NitroCyan)
                                        Column {
                                            Text(roomTrack.name, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                            Text("${activeRoom.laps} voltas", color = TextSecondary, fontSize = 11.sp)
                                        }
                                    }
                                }
                            }

                            // VS Player cards
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RoomPlayerCard(
                                    modifier = Modifier.weight(1f),
                                    role = "ANFITRIÃO",
                                    name = activeRoom.hostName,
                                    carName = GameCatalog.carById(activeRoom.hostState.carId).name,
                                    ready = activeRoom.hostState.ready,
                                    accent = RacingOrange
                                )
                                Text(
                                    text = "VS",
                                    color = TrophyGold,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 20.sp
                                )
                                RoomPlayerCard(
                                    modifier = Modifier.weight(1f),
                                    role = "DESAFIANTE",
                                    name = activeRoom.guestName ?: "Aguardando amigo...",
                                    carName = activeRoom.guestState?.let { GameCatalog.carById(it.carId).name } ?: "Compartilhe ${activeRoom.roomCode}",
                                    ready = activeRoom.guestState?.ready == true,
                                    accent = NitroCyan
                                )
                            }

                            // Host can tweak track & laps
                            if (isHost) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    availableTracks.forEach { t ->
                                        val isSel = activeRoom.trackId == t.id
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isSel) NitroCyan.copy(alpha = 0.24f) else CockpitSurfaceHigh,
                                            border = BorderStroke(1.dp, if (isSel) NitroCyan else CockpitBorder),
                                            modifier = Modifier.clickable {
                                                onUpdateRoomConfig(t.id, activeRoom.laps)
                                            }
                                        ) {
                                            Text(
                                                text = if (t.onlineOnly) "★ ${t.name}" else t.name,
                                                color = TextPrimary,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onLeaveRoom,
                                    border = BorderStroke(1.dp, BrakeRed.copy(alpha = 0.7f)),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .height(50.dp)
                                        .testTag("leave_room_button")
                                ) {
                                    Text(
                                        text = stringResource(R.string.btn_leave_room),
                                        color = BrakeRed,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                if (!isHost) {
                                    Button(
                                        onClick = onToggleReady,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (myReady) SignalGreen else NitroCyan,
                                            contentColor = Color(0xFF06121C)
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(50.dp)
                                            .testTag("ready_toggle_button")
                                    ) {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (myReady) stringResource(R.string.btn_ready) else "MARCAR PRONTO",
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                } else {
                                    Button(
                                        onClick = onStartRace,
                                        enabled = hasGuest && !onlineBusy,
                                        colors = ButtonDefaults.buttonColors(containerColor = SignalGreen, contentColor = Color(0xFF06140E)),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(50.dp)
                                            .testTag("start_online_race_button")
                                    ) {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (hasGuest) stringResource(R.string.btn_start_online) else "AGUARDANDO AMIGO...",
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

@Composable
private fun RoomPlayerCard(
    modifier: Modifier,
    role: String,
    name: String,
    carName: String,
    ready: Boolean,
    accent: Color
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = CockpitSurfaceHigh,
        border = BorderStroke(1.5.dp, if (ready) SignalGreen else accent.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(text = role, color = accent, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
            Text(text = name, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(text = carName, color = TextSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (ready) SignalGreen else TextSecondary.copy(alpha = 0.4f))
                )
                Text(
                    text = if (ready) stringResource(R.string.btn_ready) else stringResource(R.string.btn_not_ready),
                    color = if (ready) SignalGreen else TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
