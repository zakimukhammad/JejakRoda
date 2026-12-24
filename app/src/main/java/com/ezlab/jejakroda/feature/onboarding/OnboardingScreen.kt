package com.ezlab.jejakroda.feature.onboarding

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BuildCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ezlab.jejakroda.R
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaPrimaryButton
import com.ezlab.jejakroda.core.designsystem.component.JejakRodaTextButton
import com.ezlab.jejakroda.core.designsystem.theme.JejakRodaTheme
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

private data class OnboardingSlide(
    val icon: ImageVector,
    @StringRes val titleRes: Int,
    @StringRes val descRes: Int
)

private val OnboardingSlides = listOf(
    OnboardingSlide(
        icon = Icons.Rounded.BuildCircle,
        titleRes = R.string.onboarding_slide1_title,
        descRes = R.string.onboarding_slide1_desc
    ),
    OnboardingSlide(
        icon = Icons.Rounded.NotificationsActive,
        titleRes = R.string.onboarding_slide2_title,
        descRes = R.string.onboarding_slide2_desc
    ),
    OnboardingSlide(
        icon = Icons.Rounded.Shield,
        titleRes = R.string.onboarding_slide3_title,
        descRes = R.string.onboarding_slide3_desc
    )
)

@Composable
fun OnboardingScreen(
    onNavigateToDashboard: () -> Unit,
    onNavigateToRestoreBackup: () -> Unit = {},
    viewModel: OnboardingViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                OnboardingUiEffect.NavigateToDashboard -> onNavigateToDashboard()
            }
        }
    }

    OnboardingScreenContent(
        uiState = uiState,
        onFinish = viewModel::onFinishOnboarding,
        onRestoreBackupClick = onNavigateToRestoreBackup,
        onErrorDismissed = viewModel::clearError
    )
}

@Composable
fun OnboardingScreenContent(
    uiState: OnboardingUiState,
    onFinish: () -> Unit,
    onRestoreBackupClick: () -> Unit = {},
    onErrorDismissed: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { OnboardingSlides.size })
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val backupComingSoonText = stringResource(R.string.onboarding_backup_coming_soon)

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        onFinish()
    }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            onErrorDismissed()
        }
    }

    val isLastPage = pagerState.currentPage == OnboardingSlides.lastIndex

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = JejakRodaTheme.spacing.lg, vertical = JejakRodaTheme.spacing.md),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.app_name).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = JejakRodaTheme.colors.textPrimary
                )
                if (!isLastPage) {
                    JejakRodaTextButton(
                        text = stringResource(R.string.onboarding_skip),
                        onClick = onFinish
                    )
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { page ->
                val slide = OnboardingSlides[page]
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = JejakRodaTheme.spacing.sm),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(112.dp)
                            .clip(CircleShape)
                            .background(JejakRodaTheme.colors.brandAccentSubtle),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = slide.icon,
                            contentDescription = null,
                            tint = JejakRodaTheme.colors.onBrandAccentSubtle,
                            modifier = Modifier.size(56.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(JejakRodaTheme.spacing.xl))
                    Text(
                        text = stringResource(slide.titleRes),
                        style = MaterialTheme.typography.headlineLarge,
                        color = JejakRodaTheme.colors.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(JejakRodaTheme.spacing.sm))
                    Text(
                        text = stringResource(slide.descRes),
                        style = MaterialTheme.typography.bodyLarge,
                        color = JejakRodaTheme.colors.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Indicator Dots
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(OnboardingSlides.size) { index ->
                    val active = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .height(8.dp)
                            .width(if (active) 24.dp else 8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (active) JejakRodaTheme.colors.brandAccent
                                else JejakRodaTheme.colors.borderStrong
                            )
                    )
                }
            }

            Spacer(modifier = Modifier.height(JejakRodaTheme.spacing.xl))

            JejakRodaPrimaryButton(
                text = if (isLastPage) {
                    stringResource(R.string.onboarding_start)
                } else {
                    stringResource(R.string.onboarding_next)
                },
                onClick = {
                    if (isLastPage) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            onFinish()
                        }
                    } else {
                        scope.launch {
                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                isLoading = uiState.isSubmitting
            )

            Spacer(modifier = Modifier.height(JejakRodaTheme.spacing.xs))

            JejakRodaTextButton(
                text = stringResource(R.string.onboarding_restore_backup),
                onClick = onRestoreBackupClick
            )
        }
    }
}
