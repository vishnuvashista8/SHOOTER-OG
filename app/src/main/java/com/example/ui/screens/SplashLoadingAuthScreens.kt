package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.R
import com.example.data.GameCatalog
import com.example.data.attemptAutoSignIn
import com.example.data.onGoogleSignInClicked
import com.example.ui.components.CameraShooterLogo
import com.example.ui.components.GlassPanel
import com.example.ui.components.NeonButton
import com.example.ui.components.NeonProgressBar
import com.example.ui.components.PlayerAvatar
import com.example.ui.components.SciFiBackdrop
import com.example.ui.theme.CrimsonOrange
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PlasmaGreen
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val previewBg = if (LocalInspectionMode.current) painterResource(R.drawable.img_splash_bg_1798378224419) else null
    val transition = rememberInfiniteTransition(label = "splashPulse")
    val pulse by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(tween(950, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulseScale"
    )
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        visible = true
        delay(1750L)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        AsyncImage(
            model = R.drawable.img_splash_bg_1798378224419,
            contentDescription = null,
            placeholder = previewBg,
            error = previewBg,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().alpha(0.75f)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xAA04070E), Color(0x4404070E), Color(0xDD04070E))
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .scale(pulse)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CameraShooterLogo()
            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.game_tagline),
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun LoadingScreen(onComplete: () -> Unit) {
    var progress by remember { mutableFloatStateOf(0.12f) }
    val checklist = listOf(
        "Core AR tracking module" to 0.25f,
        "Plasma rendering pipeline" to 0.5f,
        "Multiplayer sync channel" to 0.78f,
        "Arena ready" to 1.0f
    )

    LaunchedEffect(Unit) {
        val steps = listOf(0.28f, 0.56f, 0.82f, 1f)
        for (s in steps) {
            delay(320L)
            progress = s
        }
        delay(260L)
        onComplete()
    }

    SciFiBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            CameraShooterLogo(compact = true)
            Spacer(Modifier.height(32.dp))
            GlassPanel(modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.loading_initializing),
                    style = MaterialTheme.typography.labelLarge,
                    color = ElectricBlue
                )
                Spacer(Modifier.height(12.dp))
                NeonProgressBar(progress = progress, color = ElectricBlue, height = 10.dp)
                Spacer(Modifier.height(16.dp))
                checklist.forEach { (label, threshold) ->
                    val done = progress >= threshold
                    Row(
                        modifier = Modifier.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = if (done) PlasmaGreen else TextSecondary.copy(alpha = 0.3f),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (done) TextPrimary else TextSecondary.copy(alpha = 0.55f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AuthScreen(
    isFirebaseConfigured: Boolean = true,
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember(isFirebaseConfigured) {
        mutableStateOf(
            if (isFirebaseConfigured) null
            else "Firebase is not configured in this build (missing app/google-services.json). Add google-services.json to enable Google Sign-In and online multiplayer."
        )
    }
    val previewBg = if (LocalInspectionMode.current) painterResource(R.drawable.img_splash_bg_1798378224419) else null

    LaunchedEffect(isFirebaseConfigured) {
        if (!isFirebaseConfigured) return@LaunchedEffect
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {}
        )
    }

    Box(modifier = Modifier.fillMaxSize().background(ObsidianBlack)) {
        AsyncImage(
            model = R.drawable.img_splash_bg_1798378224419,
            contentDescription = null,
            placeholder = previewBg,
            error = previewBg,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().alpha(0.42f)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(listOf(Color(0xBB04070E), Color(0xCC04070E), Color(0xEE04070E)))
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            CameraShooterLogo()
            Spacer(Modifier.height(28.dp))
            GlassPanel(
                modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
                accentColor = ElectricBlue
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.VerifiedUser,
                        contentDescription = null,
                        tint = ElectricBlue,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "PLAYER ACCESS",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.auth_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(Modifier.height(20.dp))

                if (isLoading) {
                    Box(modifier = Modifier.fillMaxWidth().height(52.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = ElectricBlue, modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
                    }
                } else {
                    NeonButton(
                        text = stringResource(R.string.sign_in_google).uppercase(),
                        icon = Icons.Default.Login,
                        accentColor = ElectricBlue,
                        filled = true,
                        testTag = "google_sign_in_button",
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            errorMessage = null
                            isLoading = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                scope = scope,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    errorMessage = msg
                                },
                                onAuthCancelled = {
                                    isLoading = false
                                }
                            )
                        }
                    )
                }

                if (errorMessage != null) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = errorMessage ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ErrorRed
                    )
                }

                Spacer(Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.auth_provider_note),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary.copy(alpha = 0.78f)
                )
            }
        }
    }
}

@Composable
fun RegistrationScreen(
    suggestedName: String,
    isBusy: Boolean,
    onRegister: (username: String, avatarKey: String) -> Unit
) {
    var username by remember { mutableStateOf(suggestedName.take(20)) }
    var selectedAvatar by remember { mutableStateOf("blue_pilot") }
    var localError by remember { mutableStateOf<String?>(null) }

    SciFiBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "PILOT REGISTRATION",
                style = MaterialTheme.typography.displayMedium,
                color = ElectricBlue,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Set your callsign and choose your tactical avatar",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))
            GlassPanel(modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth()) {
                OutlinedTextField(
                    value = username,
                    onValueChange = {
                        username = it.take(24)
                        localError = null
                    },
                    label = { Text("CALLSIGN (2–24 chars)") },
                    leadingIcon = { Icon(Icons.Default.AccountCircle, contentDescription = null, tint = ElectricBlue) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricBlue,
                        unfocusedBorderColor = ElectricBlue.copy(alpha = 0.4f),
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedLabelColor = ElectricBlue,
                        unfocusedLabelColor = TextSecondary
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("registration_username_input")
                )
                if (localError != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(localError ?: "", color = ErrorRed, style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(Modifier.height(18.dp))
                Text("SELECT AVATAR", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    GameCatalog.avatars.forEach { option ->
                        val selected = selectedAvatar == option.key
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) CrimsonOrange else Color.Transparent,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { selectedAvatar = option.key }
                                .padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            PlayerAvatar(
                                avatarKey = option.key,
                                size = 56.dp,
                                borderColor = if (selected) CrimsonOrange else ElectricBlue.copy(alpha = 0.4f)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = option.label.substringBefore(" "),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) CrimsonOrange else TextSecondary
                            )
                        }
                    }
                }
                Spacer(Modifier.height(22.dp))
                NeonButton(
                    text = if (isBusy) "SAVING..." else "ENTER ARENA",
                    enabled = !isBusy,
                    accentColor = ElectricBlue,
                    testTag = "registration_submit_button",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val trimmed = username.trim()
                        if (trimmed.length < 2) {
                            localError = "Callsign must be at least 2 characters"
                        } else {
                            onRegister(trimmed, selectedAvatar)
                        }
                    }
                )
            }
        }
    }
}
