package com.example.ui.screens

import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.example.data.GameCatalog
import com.example.data.PlayerProgress
import com.example.data.remote.GlobalLeaderboardEntry
import com.example.ui.formatRaceTime
import com.example.ui.theme.BrakeRed
import com.example.ui.theme.CockpitBorder
import com.example.ui.theme.CockpitGlass
import com.example.ui.theme.CockpitSurfaceHigh
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.RacingOrange
import com.example.ui.theme.SignalGreen
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TrophyGold
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

@Composable
fun GlobalLeaderboardOverlay(
    progress: PlayerProgress,
    selectedTrackId: String,
    entries: List<GlobalLeaderboardEntry>,
    isLoading: Boolean,
    errorMessage: String?,
    onSelectTrack: (String) -> Unit,
    onSignedIn: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val webClientId = remember(context) { context.getString(R.string.default_web_client_id) }

    var currentUid by remember { mutableStateOf(runCatching { Firebase.auth.currentUser?.uid }.getOrNull()) }
    var currentName by remember { mutableStateOf(runCatching { Firebase.auth.currentUser?.displayName }.getOrNull()) }
    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUid = auth.currentUser?.uid
            currentName = auth.currentUser?.displayName
        }
        val auth = runCatching { Firebase.auth }.getOrNull()
        auth?.addAuthStateListener(listener)
        onDispose {
            auth?.removeAuthStateListener(listener)
        }
    }

    LaunchedEffect(currentUid, selectedTrackId) {
        if (!currentUid.isNullOrBlank()) {
            onSignedIn()
        }
    }

    fun startGoogleSignIn() {
        if (isSigningIn) return
        val activity = context.findActivity()
        if (activity == null || webClientId.isBlank()) {
            authError = context.getString(R.string.auth_error_config)
            return
        }
        isSigningIn = true
        authError = null
        scope.launch {
            try {
                val credentialManager = CredentialManager.create(activity)
                val option = GetSignInWithGoogleOption.Builder(webClientId).build()
                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(option)
                    .build()
                val result = credentialManager.getCredential(activity, request)
                val cred = result.credential
                if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
                    val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
                    Firebase.auth.signInWithCredential(firebaseCred).await()
                    onSignedIn()
                } else {
                    authError = context.getString(R.string.auth_error_generic)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: GetCredentialCancellationException) {
                Log.w("Auth", "Leaderboard Google sign-in cancelled", e)
            } catch (e: Exception) {
                Log.e("Auth", "Leaderboard Google sign-in failed", e)
                authError = context.getString(R.string.auth_error_generic)
            } finally {
                isSigningIn = false
            }
        }
    }

    fun signOut() {
        scope.launch {
            withContext(NonCancellable) {
                runCatching { Firebase.auth.signOut() }
            }
        }
    }

    val activeTrack = GameCatalog.trackById(selectedTrackId)
    val localBestMs = progress.records[selectedTrackId]?.bestRaceMs ?: 0L
    val myCloudEntry = remember(entries, currentUid) {
        if (currentUid.isNullOrBlank()) null else entries.firstOrNull { it.userId == currentUid }
    }
    val myReferenceMs = remember(myCloudEntry, localBestMs) {
        when {
            myCloudEntry != null && localBestMs > 0L -> minOf(myCloudEntry.bestRaceMs, localBestMs)
            myCloudEntry != null -> myCloudEntry.bestRaceMs
            else -> localBestMs
        }
    }
    val fasterThanYou = remember(entries, currentUid, myReferenceMs) {
        if (myReferenceMs <= 0L) emptyList()
        else entries.filter { it.userId != currentUid && it.bestRaceMs < myReferenceMs }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD8060A12))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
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
                            modifier = Modifier.testTag("global_back_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = TextPrimary
                            )
                        }
                    }
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.Public, contentDescription = null, tint = TrophyGold, modifier = Modifier.size(20.dp))
                            Text(
                                text = stringResource(R.string.label_global_ranking_title),
                                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 20.sp),
                                color = TextPrimary
                            )
                        }
                        Text(
                            text = "${activeTrack.name} • Somente jogadores reais",
                            color = NitroCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (!currentUid.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = CockpitGlass,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, SignalGreen.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = currentName?.takeIf { it.isNotBlank() } ?: "Conectado",
                                color = SignalGreen,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                        Surface(
                            color = CockpitGlass,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, CockpitBorder)
                        ) {
                            IconButton(
                                onClick = ::signOut,
                                modifier = Modifier.testTag("global_sign_out_button")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = stringResource(R.string.cd_sign_out),
                                    tint = TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Track selector chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GameCatalog.tracks.forEach { track ->
                    val active = track.id == selectedTrackId
                    Surface(
                        onClick = { onSelectTrack(track.id) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (active) RacingOrange.copy(alpha = 0.25f) else CockpitSurfaceHigh,
                        border = BorderStroke(1.dp, if (active) RacingOrange else CockpitBorder),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("global_track_${track.id}")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = track.name,
                                color = if (active) TextPrimary else TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Body
            if (currentUid.isNullOrBlank()) {
                Surface(
                    color = CockpitGlass,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, TrophyGold.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth().weight(1f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Default.Leaderboard, contentDescription = null, tint = TrophyGold, modifier = Modifier.size(40.dp))
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.label_global_ranking_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.label_global_sign_in_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        if (localBestMs > 0L) {
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                color = CockpitSurfaceHigh,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, NitroCyan.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Default.Timer, contentDescription = null, tint = NitroCyan, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "Seu recorde local: ${formatRaceTime(localBestMs)}",
                                        color = NitroCyan,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        if (authError != null) {
                            Spacer(Modifier.height(8.dp))
                            Text(authError ?: "", color = BrakeRed, fontSize = 11.sp)
                        }
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = ::startGoogleSignIn,
                            enabled = !isSigningIn,
                            colors = ButtonDefaults.buttonColors(containerColor = RacingOrange, contentColor = TextPrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("global_google_sign_in_button")
                        ) {
                            if (isSigningIn) {
                                CircularProgressIndicator(color = TextPrimary, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.auth_signing_in))
                            } else {
                                Icon(Icons.Default.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.btn_google_sign_in), style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Left column: Your Best + Faster Than You highlight
                    Surface(
                        color = CockpitGlass,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, TrophyGold.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .weight(0.42f)
                            .fillMaxHeight()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.label_your_best),
                                color = TextSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.8.sp
                            )
                            Text(
                                text = if (myReferenceMs > 0L) formatRaceTime(myReferenceMs) else stringResource(R.string.label_no_record),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontSize = 24.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (myReferenceMs > 0L) NitroCyan else TextSecondary
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(CockpitBorder)
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = RacingOrange, modifier = Modifier.size(16.dp))
                                Text(
                                    text = stringResource(R.string.label_faster_than_you),
                                    color = RacingOrange,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }

                            when {
                                isLoading -> {
                                    CircularProgressIndicator(color = NitroCyan, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                }
                                myReferenceMs <= 0L -> {
                                    Text(
                                        text = "Termine esta pista para comparar seu tempo com jogadores reais.",
                                        color = TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                                fasterThanYou.isEmpty() -> {
                                    Surface(
                                        color = SignalGreen.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, SignalGreen.copy(alpha = 0.45f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = stringResource(R.string.label_you_are_first),
                                            color = SignalGreen,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }
                                else -> {
                                    fasterThanYou.forEach { entry ->
                                        val diffSec = (myReferenceMs - entry.bestRaceMs) / 1000.0
                                        Surface(
                                            color = CockpitSurfaceHigh,
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, RacingOrange.copy(alpha = 0.45f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = entry.displayName,
                                                        color = TextPrimary,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Black,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = entry.carName,
                                                        color = TextSecondary,
                                                        fontSize = 9.5.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Column(horizontalAlignment = Alignment.End) {
                                                    Text(
                                                        text = formatRaceTime(entry.bestRaceMs),
                                                        color = TrophyGold,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Black,
                                                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum")
                                                    )
                                                    Text(
                                                        text = "-%.2fs".format(diffSec),
                                                        color = BrakeRed,
                                                        fontSize = 9.5.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Right column: Full Real-Player Ranking
                    Surface(
                        color = CockpitGlass,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, CockpitBorder),
                        modifier = Modifier
                            .weight(0.58f)
                            .fillMaxHeight()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "TOP PILOTOS REAIS (${entries.size})",
                                    color = NitroCyan,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.6.sp
                                )
                                Text(
                                    text = "TEMPO TOTAL",
                                    color = TextSecondary,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            if (errorMessage != null) {
                                Surface(
                                    color = BrakeRed.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, BrakeRed.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = BrakeRed, modifier = Modifier.size(16.dp))
                                        Text(errorMessage, color = TextPrimary, fontSize = 11.sp)
                                    }
                                }
                            }

                            if (isLoading) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = NitroCyan)
                                }
                            } else if (entries.isEmpty()) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = stringResource(R.string.label_no_global_times),
                                        color = TextSecondary,
                                        fontSize = 12.sp
                                    )
                                }
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    entries.forEachIndexed { idx, entry ->
                                        val isMe = entry.userId == currentUid
                                        val rank = idx + 1
                                        val rankColor = when (rank) {
                                            1 -> TrophyGold
                                            2 -> Color(0xFFDDE3EE)
                                            3 -> Color(0xFFEB985C)
                                            else -> TextSecondary
                                        }
                                        Surface(
                                            color = if (isMe) NitroCyan.copy(alpha = 0.16f) else CockpitSurfaceHigh,
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(
                                                if (isMe) 1.5.dp else 1.dp,
                                                if (isMe) NitroCyan else CockpitBorder
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Text(
                                                    text = "#$rank",
                                                    color = rankColor,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Black,
                                                    modifier = Modifier.width(34.dp)
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = if (isMe) "${entry.displayName} (VOCÊ)" else entry.displayName,
                                                        color = if (isMe) NitroCyan else TextPrimary,
                                                        fontSize = 12.5.sp,
                                                        fontWeight = FontWeight.Black,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = "${entry.carName} • Melhor volta ${formatRaceTime(entry.bestLapMs)}",
                                                        color = TextSecondary,
                                                        fontSize = 9.5.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Text(
                                                    text = formatRaceTime(entry.bestRaceMs),
                                                    color = if (rank == 1) TrophyGold else TextPrimary,
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        fontSize = 14.sp,
                                                        fontFeatureSettings = "tnum"
                                                    )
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
