package com.example

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.configureAppCheck
import com.example.launcher.GameLauncher
import com.example.model.AppTab
import com.example.ui.components.RzTopHeader
import com.example.ui.screens.CalibrateScreen
import com.example.ui.screens.CrosshairScreen
import com.example.ui.screens.FullscreenCrosshairPreview
import com.example.ui.screens.LaunchScreen
import com.example.ui.theme.RzSensiTheme
import com.example.viewmodel.MainViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Must run before setContent, ViewModels, or any Firebase operation
        configureAppCheck(this, intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            RzSensiTheme {
                RzSensiApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun RzSensiApp(viewModel: MainViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        // Overlay still runs cleanly; notification shows only if granted on Android 13+
        if (!uiState.isOverlayActive) {
            if (!viewModel.toggleOverlay() && !Settings.canDrawOverlays(context)) {
                GameLauncher.openOverlayPermissionSettings(context)
            }
        }
    }

    // Refresh overlay permission & installed Free Fire status whenever returning to the app
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshSystemStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Return to primary Calibrate tab on back press from secondary tabs
    if (uiState.selectedTab != AppTab.CALIBRATE && !uiState.isFullscreenPreviewVisible) {
        BackHandler {
            viewModel.selectTab(AppTab.CALIBRATE)
        }
    }

    val handleOverlayToggle: () -> Unit = {
        if (uiState.isOverlayActive) {
            viewModel.toggleOverlay()
        } else if (!uiState.hasOverlayPermission) {
            GameLauncher.openOverlayPermissionSettings(context)
        } else if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            val started = viewModel.toggleOverlay()
            if (!started) {
                GameLauncher.openOverlayPermissionSettings(context)
            }
        }
    }

    val handleCopyProfile: () -> Unit = {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(
            ClipData.newPlainText("RZ Sensi Profile", viewModel.buildCopyableProfileText()),
        )
        coroutineScope.launch {
            snackbarHostState.showSnackbar(context.getString(R.string.msg_profile_copied))
        }
    }

    val handleOpenDevOptions: () -> Unit = {
        val opened = GameLauncher.openDeveloperOptions(context)
        if (!opened) {
            coroutineScope.launch {
                snackbarHostState.showSnackbar(context.getString(R.string.msg_dev_options_fallback))
            }
        }
    }

    val handleLaunchGame: (String) -> Unit = { packageName ->
        val ok = viewModel.launchGame(packageName)
        if (!ok) {
            coroutineScope.launch {
                snackbarHostState.showSnackbar(context.getString(R.string.msg_game_launch_failed))
            }
        }
    }

    if (uiState.isFullscreenPreviewVisible) {
        FullscreenCrosshairPreview(
            config = uiState.crosshair,
            onDismiss = { viewModel.setFullscreenPreview(false) },
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    RzBottomNavigationBar(
                        selectedTab = uiState.selectedTab,
                        onSelectTab = viewModel::selectTab,
                    )
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    RzNavigationRail(
                        selectedTab = uiState.selectedTab,
                        onSelectTab = viewModel::selectTab,
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.background),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 680.dp),
                    ) {
                        RzTopHeader(
                            isOverlayActive = uiState.isOverlayActive,
                            onToggleOverlay = handleOverlayToggle,
                            modifier = Modifier.background(MaterialTheme.colorScheme.surface),
                        )

                        AnimatedContent(
                            targetState = uiState.selectedTab,
                            transitionSpec = { fadeIn(tween(140)) togetherWith fadeOut(tween(140)) },
                            label = "tabTransition",
                            modifier = Modifier.weight(1f),
                        ) { tab ->
                            when (tab) {
                                AppTab.CALIBRATE -> CalibrateScreen(
                                    uiState = uiState,
                                    onSelectMode = viewModel::setMode,
                                    onSelectScale = viewModel::setScale,
                                    onSelectPlaystyle = viewModel::setPlaystyle,
                                    onSelectLoggerBuffer = viewModel::selectLoggerBuffer,
                                    onResetLoggerBufferAuto = viewModel::resetLoggerBufferAuto,
                                    onSetCustomPlaystyleDpi = viewModel::setCustomPlaystyleDpi,
                                    onResetCustomPlaystyleDpi = viewModel::resetCustomPlaystyleDpi,
                                    onSetCustomModeDpi = viewModel::setCustomModeDpi,
                                    onResetCustomModeDpi = viewModel::resetCustomModeDpi,
                                    onSensiTextChange = viewModel::onSensitivityTextChange,
                                    onSensiSliderChange = viewModel::onSensitivitySliderChange,
                                    onRedDotTextChange = viewModel::onRedDotTextChange,
                                    onRedDotSliderChange = viewModel::onRedDotSliderChange,
                                    onDpiTextChange = viewModel::onDpiTextChange,
                                    onDpiSliderChange = viewModel::onDpiSliderChange,
                                    onSliderDragFinished = viewModel::flushCalibrationPersistence,
                                    onNormalizeInputs = viewModel::normalizeEmptyTextFields,
                                    onUpdateDeviceOverride = { immediate, transform ->
                                        viewModel.updateDeviceOverride(immediate = immediate, transform = transform)
                                    },
                                    onOverrideDragFinished = viewModel::flushOverridePersistence,
                                    onRescanHardware = {
                                        viewModel.rescanHardware()
                                        coroutineScope.launch {
                                            snackbarHostState.showSnackbar(
                                                context.getString(R.string.msg_hardware_rescanned),
                                            )
                                        }
                                    },
                                    onRunHeadshotAnalysis = viewModel::runHeadshotAnalysis,
                                    onApplyAiRecommendation = { rec ->
                                        viewModel.applyAiRecommendation(rec)
                                        coroutineScope.launch {
                                            snackbarHostState.showSnackbar(
                                                context.getString(R.string.msg_analysis_applied),
                                            )
                                        }
                                    },
                                    onApplyPreset = viewModel::applyPreset,
                                    onCopyProfile = handleCopyProfile,
                                    onOpenDeveloperOptions = handleOpenDevOptions,
                                    onLaunchGame = handleLaunchGame,
                                )

                                AppTab.CROSSHAIR -> CrosshairScreen(
                                    uiState = uiState,
                                    onUpdateCrosshair = { immediate, transform ->
                                        viewModel.updateCrosshair(immediate = immediate, transform = transform)
                                    },
                                    onCrosshairDragFinished = viewModel::flushCrosshairPersistence,
                                    onResetCenter = viewModel::resetCrosshairCenter,
                                    onToggleOverlay = handleOverlayToggle,
                                    onRequestOverlayPermission = {
                                        GameLauncher.openOverlayPermissionSettings(context)
                                    },
                                    onOpenFullscreenPreview = {
                                        viewModel.setFullscreenPreview(true)
                                    },
                                )

                                AppTab.LAUNCH -> LaunchScreen(
                                    uiState = uiState,
                                    onLaunchGame = handleLaunchGame,
                                    onAutoOverlayChange = viewModel::setAutoOverlayOnLaunch,
                                    onOpenDeveloperOptions = handleOpenDevOptions,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RzBottomNavigationBar(
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
) {
    Column {
        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
        ) {
        AppTab.entries.forEach { tab ->
            val selected = tab == selectedTab
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = {
                    Icon(
                        imageVector = tabIcon(tab, selected),
                        contentDescription = stringResource(tabLabelRes(tab)),
                    )
                },
                label = {
                    Text(
                        text = stringResource(tabLabelRes(tab)),
                        style = MaterialTheme.typography.labelSmall,
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
                modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
            )
        }
    }
    }
}

@Composable
private fun RzNavigationRail(
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
) {
    Row {
        NavigationRail(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = Color.Unspecified,
        ) {
        AppTab.entries.forEach { tab ->
            val selected = tab == selectedTab
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = {
                    Icon(
                        imageVector = tabIcon(tab, selected),
                        contentDescription = stringResource(tabLabelRes(tab)),
                    )
                },
                label = {
                    Text(
                        text = stringResource(tabLabelRes(tab)),
                        style = MaterialTheme.typography.labelSmall,
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
                modifier = Modifier.testTag("rail_${tab.name.lowercase()}"),
            )
        }
    }
        VerticalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)
    }
}

private fun tabIcon(tab: AppTab, selected: Boolean) = when (tab) {
    AppTab.CALIBRATE -> if (selected) Icons.Rounded.Tune else Icons.Outlined.Tune
    AppTab.CROSSHAIR -> if (selected) Icons.Rounded.CenterFocusStrong else Icons.Outlined.CenterFocusStrong
    AppTab.LAUNCH -> if (selected) Icons.Rounded.RocketLaunch else Icons.Outlined.RocketLaunch
}

private fun tabLabelRes(tab: AppTab): Int = when (tab) {
    AppTab.CALIBRATE -> R.string.nav_calibrate
    AppTab.CROSSHAIR -> R.string.nav_crosshair
    AppTab.LAUNCH -> R.string.nav_launch
}
