package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auth.AuthScreen
import com.example.auth.authStateFlow
import com.example.data.AppThemeMode
import com.example.data.UserPreferencesRepository
import com.example.data.UserSettings
import com.example.i18n.AppLanguage
import com.example.i18n.LanguageSelectionScreen
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.i18n.stringsFor
import com.example.ui.PendingTaskDraft
import com.example.ui.OnboardingWalkthroughScreen
import com.example.ui.TaskManagerScreen
import com.example.ui.theme.AccentBlue500
import com.example.ui.theme.AccentCyan500
import com.example.ui.theme.TaskManagerTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current.applicationContext
            val prefsRepository = remember(context) { UserPreferencesRepository(context) }
            val scope = rememberCoroutineScope()
            val settings by prefsRepository.settingsFlow.collectAsStateWithLifecycle(
                initialValue = UserSettings()
            )
            val darkTheme = when (settings.themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }
            val appStrings = remember(settings.language) { stringsFor(settings.language) }

            CompositionLocalProvider(
                LocalAppLanguage provides settings.language,
                LocalAppStrings provides appStrings
            ) {
                TaskManagerTheme(darkTheme = darkTheme) {
                    AppContent(
                        settings = settings,
                        onSelectLanguage = { lang ->
                            scope.launch { prefsRepository.setLanguage(lang) }
                        },
                        onCompleteOnboarding = {
                            scope.launch { prefsRepository.setCompletedOnboarding(true) }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun AppContent(
    settings: UserSettings,
    onSelectLanguage: (AppLanguage) -> Unit,
    onCompleteOnboarding: () -> Unit,
    auth: FirebaseAuth = Firebase.auth
) {
    val currentUser by auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    var showStartupIntro by rememberSaveable { mutableStateOf(true) }
    var isGuestMode by rememberSaveable { mutableStateOf(false) }
    var pendingDraftAfterAuth by remember { mutableStateOf<PendingTaskDraft?>(null) }

    val screenStage = when {
        showStartupIntro -> "intro"
        !settings.hasCompletedOnboarding -> "onboarding"
        !settings.hasChosenLanguage -> "language"
        user != null -> "workspace_${user.uid}"
        isGuestMode -> "guest"
        else -> "auth"
    }

    AnimatedContent(
        targetState = screenStage,
        transitionSpec = {
            fadeIn(tween(350)) togetherWith fadeOut(tween(350))
        },
        label = "app_stage_transition"
    ) { stage ->
        when {
            stage == "intro" -> {
                StartupLogoWelcomeScreen(
                    onFinished = { showStartupIntro = false }
                )
            }
            stage == "onboarding" -> {
                OnboardingWalkthroughScreen(
                    onComplete = onCompleteOnboarding
                )
            }
            stage == "language" -> {
                LanguageSelectionScreen(
                    initialLanguage = settings.language,
                    onConfirmLanguage = onSelectLanguage
                )
            }
            user != null -> {
                key(user.uid) {
                    TaskManagerScreen(
                        currentUserId = user.uid,
                        initialPendingTask = pendingDraftAfterAuth,
                        onConsumePendingTask = { pendingDraftAfterAuth = null },
                        onAuthSuccessWithDraft = {},
                        onExitToWelcome = { isGuestMode = false }
                    )
                }
            }
            isGuestMode -> {
                key("guest") {
                    TaskManagerScreen(
                        currentUserId = null,
                        initialPendingTask = null,
                        onConsumePendingTask = {},
                        onAuthSuccessWithDraft = { draft ->
                            if (draft.title.isNotBlank()) {
                                pendingDraftAfterAuth = draft
                            }
                            isGuestMode = false
                        },
                        onExitToWelcome = { isGuestMode = false }
                    )
                }
            }
            else -> {
                AuthScreen(
                    onAuthSuccess = { isGuestMode = false },
                    onContinueWithoutAccount = { isGuestMode = true },
                    onChangeLanguage = onSelectLanguage
                )
            }
        }
    }
}

@Composable
private fun StartupLogoWelcomeScreen(
    onFinished: () -> Unit
) {
    val strings = LocalAppStrings.current
    var logoVisible by remember { mutableStateOf(false) }
    var welcomeVisible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        logoVisible = true
        delay(550L)
        welcomeVisible = true
        delay(1300L)
        onFinished()
    }

    val logoScale by animateFloatAsState(
        targetValue = if (logoVisible) 1f else 0.72f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "logo_scale"
    )
    val logoAlpha by animateFloatAsState(
        targetValue = if (logoVisible) 1f else 0f,
        animationSpec = tween(durationMillis = 450),
        label = "logo_alpha"
    )
    val barWidth by animateDpAsState(
        targetValue = if (welcomeVisible) 56.dp else 0.dp,
        animationSpec = tween(durationMillis = 500),
        label = "welcome_bar"
    )

    val haloBlue = AccentBlue500.copy(alpha = 0.16f)
    val haloCyan = AccentCyan500.copy(alpha = 0.08f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surfaceContainerLowest
                    )
                )
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(haloBlue, haloCyan, Color.Transparent),
                    center = center,
                    radius = size.maxDimension * 0.40f
                ),
                radius = size.maxDimension * 0.40f,
                center = center
            )
        }

        Column(
            modifier = Modifier.padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Surface(
                modifier = Modifier
                    .size(92.dp)
                    .scale(logoScale)
                    .alpha(logoAlpha),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                shadowElevation = 6.dp
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_launcher_mark),
                    contentDescription = stringResource(R.string.app_name),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            AnimatedVisibility(
                visible = welcomeVisible,
                enter = fadeIn(tween(500)) + slideInVertically(tween(500)) { it / 2 }
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = strings.welcomeTitle,
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )
                    Box(
                        modifier = Modifier
                            .width(barWidth)
                            .height(3.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Brush.horizontalGradient(listOf(AccentBlue500, AccentCyan500)))
                    )
                }
            }
        }
    }
}
