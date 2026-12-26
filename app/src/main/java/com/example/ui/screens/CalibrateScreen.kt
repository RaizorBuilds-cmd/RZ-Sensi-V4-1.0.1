package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Adjust
import androidx.compose.material.icons.rounded.AdsClick
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeveloperMode
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.engine.CalibrationEngine
import com.example.model.AiHeadshotRecommendation
import com.example.model.CalculationMode
import com.example.model.CalibrationPreset
import com.example.model.CalibrationResult
import com.example.model.DeviceOverride
import com.example.model.DpiOverrideSource
import com.example.model.FireButtonRecommendation
import com.example.model.LoggerBufferBucket
import com.example.model.Playstyle
import com.example.model.ScopeSensitivity
import com.example.model.SensiScale
import com.example.model.StabilityRating
import com.example.ui.components.CustomSectionDpiBar
import com.example.ui.components.DeviceAnalysisCard
import com.example.ui.components.FireButtonRecommendationBanner
import com.example.ui.components.GameLauncherBannerCard
import com.example.ui.components.HeadshotAnalysisCard
import com.example.ui.components.PlaystyleSelectorCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.RajdhaniFontFamily
import com.example.ui.theme.RzAmber
import com.example.ui.theme.RzCyan
import com.example.ui.theme.RzEmber
import com.example.ui.theme.RzEmerald
import com.example.ui.theme.RzOutline
import com.example.ui.theme.RzOutlineBright
import com.example.viewmodel.MainUiState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun CalibrateScreen(
    uiState: MainUiState,
    onSelectMode: (CalculationMode) -> Unit,
    onSelectScale: (SensiScale) -> Unit,
    onSelectPlaystyle: (Playstyle) -> Unit,
    onSelectLoggerBuffer: (LoggerBufferBucket) -> Unit,
    onResetLoggerBufferAuto: () -> Unit,
    onSetCustomPlaystyleDpi: (Playstyle, Int) -> Unit,
    onResetCustomPlaystyleDpi: (Playstyle) -> Unit,
    onSetCustomModeDpi: (CalculationMode, Int) -> Unit,
    onResetCustomModeDpi: (CalculationMode) -> Unit,
    onSensiTextChange: (String) -> Unit,
    onSensiSliderChange: (Int) -> Unit,
    onRedDotTextChange: (String) -> Unit,
    onRedDotSliderChange: (Int) -> Unit,
    onDpiTextChange: (String) -> Unit,
    onDpiSliderChange: (Int) -> Unit,
    onSliderDragFinished: () -> Unit,
    onNormalizeInputs: () -> Unit,
    onUpdateDeviceOverride: (Boolean, (DeviceOverride) -> DeviceOverride) -> Unit,
    onOverrideDragFinished: () -> Unit,
    onRescanHardware: () -> Unit,
    onRunHeadshotAnalysis: () -> Unit,
    onApplyAiRecommendation: (AiHeadshotRecommendation) -> Unit,
    onApplyPreset: (CalibrationPreset) -> Unit,
    onCopyProfile: () -> Unit,
    onOpenDeveloperOptions: () -> Unit,
    onLaunchGame: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val result = uiState.result

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "home_logo") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .testTag("home_brand_logo"),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_rz_sensi_v4_logo),
                    contentDescription = stringResource(R.string.app_name),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(128.dp),
                )
            }
        }

        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SectionHeader(
                    title = stringResource(R.string.section_buffer_control),
                    subtitle = stringResource(R.string.section_buffer_subtitle),
                    modifier = Modifier.weight(1f),
                )
                OutlinedButton(
                    onClick = onRescanHardware,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, RzOutlineBright),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onBackground,
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("quick_scan_device_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.btn_scan_device),
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.btn_scan_short),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }

        // 1. Optimal Logger Buffer Size Hero Card with live radial arc gauge
        item(key = "buffer_hero") {
            LoggerBufferHeroCard(
                result = result,
                onSelectBuffer = onSelectLoggerBuffer,
                onResetBufferAuto = onResetLoggerBufferAuto,
            )
        }

        // 2. Real Device-Telemetry Precision Headshot Analysis
        item(key = "headshot_ai") {
            HeadshotAnalysisCard(
                aiState = uiState.aiAnalysisState,
                onRunAnalysis = onRunHeadshotAnalysis,
                onApplyRecommendation = onApplyAiRecommendation,
            )
        }

        // 3. Playstyle Profile Selector (with per-playstyle customizable DPI)
        item(key = "playstyle_selector") {
            PlaystyleSelectorCard(
                selectedPlaystyle = uiState.playstyle,
                customDpiByPlaystyle = uiState.customDpiByPlaystyle,
                activeDpi = result.effectiveDpi,
                activeDpiSource = result.dpiSource,
                onSelectPlaystyle = onSelectPlaystyle,
                onSetCustomPlaystyleDpi = onSetCustomPlaystyleDpi,
                onResetCustomPlaystyleDpi = onResetCustomPlaystyleDpi,
            )
        }

        // 4. Calculation Mode Switcher (All 3 required input modes)
        item(key = "mode_selector") {
            CalculationModeSelector(
                selectedMode = uiState.mode,
                selectedScale = uiState.scale,
                onSelectMode = onSelectMode,
                onSelectScale = onSelectScale,
            )
        }

        // 5. Dynamic Input Panel (with per-mode customizable DPI across all 3 modes)
        item(key = "dynamic_inputs") {
            DynamicInputsCard(
                uiState = uiState,
                onSensiTextChange = onSensiTextChange,
                onSensiSliderChange = onSensiSliderChange,
                onRedDotTextChange = onRedDotTextChange,
                onRedDotSliderChange = onRedDotSliderChange,
                onDpiTextChange = onDpiTextChange,
                onDpiSliderChange = onDpiSliderChange,
                onSliderDragFinished = onSliderDragFinished,
                onNormalizeInputs = onNormalizeInputs,
                onSetCustomModeDpi = onSetCustomModeDpi,
                onResetCustomModeDpi = onResetCustomModeDpi,
            )
        }

        // 6. Device & Internal Display Analysis (+ optional manual override)
        item(key = "device_analysis") {
            DeviceAnalysisCard(
                analysis = uiState.deviceAnalysis,
                hardwareProfile = uiState.hardwareProfile,
                activeDpi = result.effectiveDpi,
                activeBufferBucket = result.bufferBucket,
                activeDpiSource = result.dpiSource,
                override = uiState.deviceOverride,
                onRescanHardware = onRescanHardware,
                onUpdateOverride = onUpdateDeviceOverride,
                onOverrideDragFinished = onOverrideDragFinished,
            )
        }

        // 7. Quick Pro Presets
        item(key = "presets") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.label_presets),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CalibrationEngine.presets.forEach { preset ->
                        val isSelected = uiState.activePresetId == preset.id
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onApplyPreset(preset) }
                                .testTag("preset_${preset.id}"),
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else RzOutline,
                            ),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = preset.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "${preset.tag} • ${preset.dpi} DPI",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 8. Full Sensitivity & Fire Button Profile Card
        item(key = "scope_breakdown") {
            ScopeBreakdownCard(
                scopes = result.scopes,
                fireButton = result.fireButton,
                playstyle = result.playstyle,
                maxScale = result.scale.max,
            )
        }

        // 9. Action Row: Copy Profile + Open Developer Options
        item(key = "actions") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onCopyProfile,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("copy_profile_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.btn_copy_profile),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Button(
                        onClick = onOpenDeveloperOptions,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("open_dev_options_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeveloperMode,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.btn_dev_options),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = stringResource(R.string.note_dev_options),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // 10. Compact Direct Game Launchers right on main screen
        item(key = "quick_launchers") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = stringResource(R.string.section_quick_launch))
                uiState.games.forEach { game ->
                    GameLauncherBannerCard(
                        game = game,
                        compact = true,
                        onActionClick = { onLaunchGame(game.packageName) },
                    )
                }
            }
        }
    }
}

@Composable
private fun LoggerBufferHeroCard(
    result: CalibrationResult,
    onSelectBuffer: (LoggerBufferBucket) -> Unit,
    onResetBufferAuto: () -> Unit,
) {
    val animatedSweep by animateFloatAsState(
        targetValue = result.normalizedLoad.coerceIn(0.06f, 1f),
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "bufferGaugeSweep",
    )
    val statusColor = when (result.stability) {
        StabilityRating.CONSERVATIVE -> RzCyan
        StabilityRating.OPTIMAL -> RzEmerald
        StabilityRating.AGGRESSIVE -> RzAmber
        StabilityRating.EXTREME -> RzEmber
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, RzOutline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("logger_buffer_hero_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Custom Canvas radial arc gauge
                Box(
                    modifier = Modifier.size(112.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    val tickColor = MaterialTheme.colorScheme.outlineVariant
                    Spacer(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawWithCache {
                                val strokePx = 7.dp.toPx()
                                val strokeStyle = Stroke(width = strokePx, cap = StrokeCap.Butt)
                                val pad = strokePx / 2f + 7.dp.toPx()
                                val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
                                val topLeft = Offset(pad, pad)
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val outerR = size.minDimension / 2f - 1.dp.toPx()
                                val innerR = outerR - 4.dp.toPx()
                                val minorTickWidth = 1.dp.toPx()
                                val majorTickWidth = 1.5.dp.toPx()
                                val minorTickColor = tickColor.copy(alpha = 0.45f)

                                // Precompute all dial tick segments once per layout size
                                val ticks = Array(25) { i ->
                                    val rad = (140f + (260f * i / 24f)) * (PI / 180.0)
                                    val isMajor = i % 6 == 0
                                    val r0 = if (isMajor) innerR - 1.5.dp.toPx() else innerR
                                    val cosR = cos(rad).toFloat()
                                    val sinR = sin(rad).toFloat()
                                    Triple(
                                        Offset(cx + r0 * cosR, cy + r0 * sinR),
                                        Offset(cx + outerR * cosR, cy + outerR * sinR),
                                        isMajor,
                                    )
                                }

                                onDrawBehind {
                                    for (t in ticks) {
                                        drawLine(
                                            color = if (t.third) tickColor else minorTickColor,
                                            start = t.first,
                                            end = t.second,
                                            strokeWidth = if (t.third) majorTickWidth else minorTickWidth,
                                            cap = StrokeCap.Butt,
                                        )
                                    }
                                    drawArc(
                                        color = trackColor,
                                        startAngle = 140f,
                                        sweepAngle = 260f,
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = strokeStyle,
                                    )
                                    drawArc(
                                        color = statusColor,
                                        startAngle = 140f,
                                        sweepAngle = 260f * animatedSweep,
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = strokeStyle,
                                    )
                                }
                            },
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = result.bufferBucket.displayLabel,
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp,
                            ),
                            color = statusColor,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.testTag("hero_buffer_value"),
                        )
                        Text(
                            text = if (result.isBufferLocked) "LOCKED" else "BUFFER",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }

                // Live Telemetry Readouts
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Surface(
                            color = statusColor.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text(
                                text = result.stability.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = statusColor,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }

                        if (result.isBufferLocked) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, RzOutline),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable(onClick = onResetBufferAuto)
                                    .testTag("buffer_reset_auto_button"),
                            ) {
                                Text(
                                    text = "AUTO",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        MetricMiniBlock(
                            label = "DPI",
                            value = result.effectiveDpi.toString(),
                            accent = if (result.mode == CalculationMode.FROM_SENSITIVITY) RzCyan else null,
                            modifier = Modifier.weight(1f),
                            testTag = "hero_dpi_value",
                        )
                        MetricMiniBlock(
                            label = "SENSI",
                            value = result.effectiveSensitivity.toString(),
                            accent = if (result.mode == CalculationMode.FROM_DPI) RzCyan else null,
                            modifier = Modifier.weight(1f),
                            testTag = "hero_sensi_value",
                        )
                        MetricMiniBlock(
                            label = "INDEX",
                            value = result.responseIndex.toString(),
                            accent = null,
                            modifier = Modifier.weight(1f),
                            testTag = "hero_index_value",
                        )
                    }

                    Text(
                        text = result.tip,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            HorizontalDivider(thickness = 1.dp, color = RzOutline)

            // Interactive Android Logger Buffer Bucket Selector (Off / 64K / 256K / 1M / 4M / 8M)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                LoggerBufferBucket.entries.forEach { bucket ->
                    val isOptimal = bucket == result.bufferBucket
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onSelectBuffer(bucket) }
                            .testTag("buffer_pill_${bucket.name.lowercase()}"),
                        shape = RoundedCornerShape(6.dp),
                        color = if (isOptimal) statusColor else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            1.dp,
                            if (isOptimal) statusColor else RzOutline,
                        ),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = bucket.displayLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp,
                                    fontWeight = if (isOptimal) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (isOptimal) MaterialTheme.colorScheme.background
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 2.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricMiniBlock(
    label: String,
    value: String,
    accent: Color?,
    modifier: Modifier = Modifier,
    testTag: String? = null,
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
            ),
            color = accent ?: MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            softWrap = false,
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier,
        )
    }
}

@Composable
private fun CalculationModeSelector(
    selectedMode: CalculationMode,
    selectedScale: SensiScale,
    onSelectMode: (CalculationMode) -> Unit,
    onSelectScale: (SensiScale) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Input Mode",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // Scale Toggle (0-100 vs 0-200)
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .padding(2.dp),
            ) {
                SensiScale.entries.forEach { scale ->
                    val active = scale == selectedScale
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                            .clickable { onSelectScale(scale) }
                            .testTag("scale_${scale.max}")
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = scale.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = if (active) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CalculationMode.entries.forEach { mode ->
                val active = mode == selectedMode
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSelectMode(mode) }
                        .testTag("mode_${mode.name.lowercase()}"),
                    shape = RoundedCornerShape(8.dp),
                    color = if (active) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        1.dp,
                        if (active) MaterialTheme.colorScheme.primary else RzOutline,
                    ),
                ) {
                    Text(
                        text = mode.label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 12.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (active) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 14.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun DynamicInputsCard(
    uiState: MainUiState,
    onSensiTextChange: (String) -> Unit,
    onSensiSliderChange: (Int) -> Unit,
    onRedDotTextChange: (String) -> Unit,
    onRedDotSliderChange: (Int) -> Unit,
    onDpiTextChange: (String) -> Unit,
    onDpiSliderChange: (Int) -> Unit,
    onSliderDragFinished: () -> Unit,
    onNormalizeInputs: () -> Unit,
    onSetCustomModeDpi: (CalculationMode, Int) -> Unit,
    onResetCustomModeDpi: (CalculationMode) -> Unit,
) {
    val mode = uiState.mode
    val showSensiInput = mode == CalculationMode.FROM_SENSITIVITY || mode == CalculationMode.BOTH_TO_BUFFER
    val showRedDotInput = mode == CalculationMode.FROM_SENSITIVITY || mode == CalculationMode.BOTH_TO_BUFFER
    val showDpiInput = mode == CalculationMode.FROM_DPI || mode == CalculationMode.BOTH_TO_BUFFER
    val result = uiState.result
    val minSensiRange = if (mode == CalculationMode.BOTH_TO_BUFFER) 0f else 1f
    val modeCustomDpi = uiState.customDpiByMode[mode]
    val isModeDrivingDpi = result.dpiSource == DpiOverrideSource.MODE && modeCustomDpi != null
    val modeDpiStatus = when {
        isModeDrivingDpi -> "Active"
        modeCustomDpi != null -> "Saved $modeCustomDpi • ${result.dpiSource.label}"
        else -> result.dpiSource.label
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, RzOutline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = mode.shortHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )

            AnimatedVisibility(visible = showSensiInput) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TouchApp,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(R.string.label_general_sensi),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        OutlinedTextField(
                            value = uiState.sensiInputText,
                            onValueChange = onSensiTextChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 15.sp,
                                textAlign = TextAlign.End,
                                color = MaterialTheme.colorScheme.onBackground,
                            ),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done,
                            ),
                            keyboardActions = KeyboardActions(onDone = { onNormalizeInputs() }),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = RzOutline,
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .width(104.dp)
                                .onFocusChanged { if (!it.isFocused) onNormalizeInputs() }
                                .testTag("sensi_input_field"),
                        )
                    }

                    Slider(
                        value = result.effectiveSensitivity.toFloat().coerceIn(minSensiRange, uiState.scale.max.toFloat()),
                        onValueChange = { onSensiSliderChange(it.roundToInt()) },
                        onValueChangeFinished = onSliderDragFinished,
                        valueRange = minSensiRange..uiState.scale.max.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                            inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ),
                        modifier = Modifier.testTag("sensi_slider"),
                    )
                }
            }

            AnimatedVisibility(visible = showRedDotInput) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AdsClick,
                                contentDescription = null,
                                tint = RzEmerald,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(R.string.label_red_dot_sensi),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        OutlinedTextField(
                            value = uiState.redDotInputText,
                            onValueChange = onRedDotTextChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 15.sp,
                                textAlign = TextAlign.End,
                                color = MaterialTheme.colorScheme.onBackground,
                            ),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done,
                            ),
                            keyboardActions = KeyboardActions(onDone = { onNormalizeInputs() }),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = RzEmerald,
                                unfocusedBorderColor = RzOutline,
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .width(104.dp)
                                .onFocusChanged { if (!it.isFocused) onNormalizeInputs() }
                                .testTag("red_dot_input_field"),
                        )
                    }

                    Slider(
                        value = result.scopes.redDot.toFloat().coerceIn(0f, uiState.scale.max.toFloat()),
                        onValueChange = { onRedDotSliderChange(it.roundToInt()) },
                        onValueChangeFinished = onSliderDragFinished,
                        valueRange = 0f..uiState.scale.max.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = RzEmerald,
                            activeTrackColor = RzEmerald,
                            inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ),
                        modifier = Modifier.testTag("red_dot_slider"),
                    )
                }
            }

            AnimatedVisibility(visible = showDpiInput) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Speed,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(R.string.label_device_dpi),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        OutlinedTextField(
                            value = uiState.dpiInputText,
                            onValueChange = onDpiTextChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 15.sp,
                                textAlign = TextAlign.End,
                                color = MaterialTheme.colorScheme.onBackground,
                            ),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done,
                            ),
                            keyboardActions = KeyboardActions(onDone = { onNormalizeInputs() }),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.secondary,
                                unfocusedBorderColor = RzOutline,
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .width(114.dp)
                                .onFocusChanged { if (!it.isFocused) onNormalizeInputs() }
                                .testTag("dpi_input_field"),
                        )
                    }

                    Slider(
                        value = result.effectiveDpi.toFloat().coerceIn(
                            CalibrationEngine.MIN_DPI.toFloat(),
                            CalibrationEngine.MAX_DPI.toFloat(),
                        ),
                        onValueChange = { onDpiSliderChange(it.roundToInt()) },
                        onValueChangeFinished = onSliderDragFinished,
                        valueRange = CalibrationEngine.MIN_DPI.toFloat()..CalibrationEngine.MAX_DPI.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.secondary,
                            activeTrackColor = MaterialTheme.colorScheme.secondary,
                            inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ),
                        modifier = Modifier.testTag("dpi_slider"),
                    )
                }
            }

            // Customizable DPI control available inside every mode section
            CustomSectionDpiBar(
                sectionLabel = "${mode.label} DPI",
                currentDpi = if (isModeDrivingDpi) modeCustomDpi!! else result.effectiveDpi,
                statusLabel = modeDpiStatus,
                isCustom = modeCustomDpi != null,
                onAdjust = { delta ->
                    val base = if (isModeDrivingDpi) modeCustomDpi!! else result.effectiveDpi
                    val next = (base + delta).coerceIn(CalibrationEngine.MIN_DPI, CalibrationEngine.MAX_DPI)
                    onSetCustomModeDpi(mode, next)
                },
                onResetAuto = { onResetCustomModeDpi(mode) },
                testTagPrefix = "mode_dpi",
            )

            // Show computed output badge for single-input modes
            if (mode != CalculationMode.BOTH_TO_BUFFER) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Adjust,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(
                                    if (mode == CalculationMode.FROM_SENSITIVITY) R.string.label_computed_dpi
                                    else R.string.label_computed_sensi,
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                        Text(
                            text = if (mode == CalculationMode.FROM_SENSITIVITY) {
                                "${result.effectiveDpi} DPI"
                            } else {
                                "${result.effectiveSensitivity} / ${result.scale.max}"
                            },
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScopeBreakdownCard(
    scopes: ScopeSensitivity,
    fireButton: FireButtonRecommendation,
    playstyle: Playstyle,
    maxScale: Int,
) {
    val rows = remember(scopes) {
        listOf(
            "General" to scopes.general,
            "Red Dot" to scopes.redDot,
            "2x Scope" to scopes.scope2x,
            "4x Scope" to scopes.scope4x,
            "AWM / Sniper" to scopes.sniperScope,
            "Free Look" to scopes.freeLook,
        )
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, RzOutline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.label_scope_breakdown),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = RajdhaniFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = playstyle.label.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                    ),
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            rows.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    pair.forEach { (label, value) ->
                        val fraction = (value.toFloat() / maxScale.toFloat()).coerceIn(0f, 1f)
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = value.toString(),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(1.5.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(fraction)
                                            .height(3.dp)
                                            .clip(RoundedCornerShape(1.5.dp))
                                            .background(MaterialTheme.colorScheme.primary),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            FireButtonRecommendationBanner(
                fireButton = fireButton,
                playstyle = playstyle,
            )
        }
    }
}
