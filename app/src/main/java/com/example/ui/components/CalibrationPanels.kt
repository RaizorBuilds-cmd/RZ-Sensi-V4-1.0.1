package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.engine.CalibrationEngine
import com.example.model.AiAnalysisUiState
import com.example.model.AiHeadshotRecommendation
import com.example.model.DeviceAnalysis
import com.example.model.DeviceOverride
import com.example.model.DpiOverrideSource
import com.example.model.FireButtonRecommendation
import com.example.model.HardwareCalibrationProfile
import com.example.model.InternalSettingTweak
import com.example.model.LoggerBufferBucket
import com.example.model.Playstyle
import com.example.model.TweakStatus
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.RajdhaniFontFamily
import com.example.ui.theme.RzAmber
import com.example.ui.theme.RzCyan
import com.example.ui.theme.RzEmber
import com.example.ui.theme.RzEmerald
import com.example.ui.theme.RzOutline
import com.example.ui.theme.RzOutlineBright
import com.example.ui.theme.RzTextSecondary
import kotlin.math.roundToInt

@Composable
fun HeadshotAnalysisCard(
    aiState: AiAnalysisUiState,
    onRunAnalysis: () -> Unit,
    onApplyRecommendation: (AiHeadshotRecommendation) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, RzOutline),
        modifier = modifier
            .fillMaxWidth()
            .testTag("headshot_analysis_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Analytics,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp),
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.label_headshot_analysis),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = RajdhaniFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = stringResource(R.string.label_headshot_analysis_sub),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            when (aiState) {
                AiAnalysisUiState.Idle -> {
                    Button(
                        onClick = onRunAnalysis,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("run_headshot_analysis_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Analytics,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.btn_run_analysis),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }

                AiAnalysisUiState.Loading -> {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Computing calibrated curve…",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                is AiAnalysisUiState.Error -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = aiState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                        OutlinedButton(
                            onClick = onRunAnalysis,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, RzOutlineBright),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("retry_analysis_button"),
                        ) {
                            Text(text = stringResource(R.string.btn_reanalyze))
                        }
                    }
                }

                is AiAnalysisUiState.Success -> {
                    val rec = aiState.recommendation
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            AnalysisStatCell("DPI", "${rec.recommendedDpi}", Modifier.weight(1f))
                            AnalysisStatCell("BUFFER", rec.bufferBucket.displayLabel, Modifier.weight(1f), RzEmerald)
                            AnalysisStatCell("FIRE BTN", "${rec.fireButtonPercent}%", Modifier.weight(1f))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            AnalysisStatCell("GEN", "${rec.general}", Modifier.weight(1f))
                            AnalysisStatCell("RED DOT", "${rec.redDot}", Modifier.weight(1f))
                            AnalysisStatCell("2X / 4X", "${rec.scope2x}/${rec.scope4x}", Modifier.weight(1f))
                            AnalysisStatCell("AWM", "${rec.sniperScope}", Modifier.weight(1f))
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = rec.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Drag Note: ${rec.dragTechnique}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = onRunAnalysis,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, RzOutlineBright),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("reanalyze_button"),
                            ) {
                                Text(
                                    text = stringResource(R.string.btn_reanalyze),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Button(
                                onClick = { onApplyRecommendation(rec) },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .height(48.dp)
                                    .testTag("apply_analysis_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.btn_apply_analysis),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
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
private fun AnalysisStatCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    accent: Color? = null,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = accent ?: MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun PlaystyleSelectorCard(
    selectedPlaystyle: Playstyle,
    customDpiByPlaystyle: Map<Playstyle, Int>,
    activeDpi: Int,
    activeDpiSource: DpiOverrideSource,
    onSelectPlaystyle: (Playstyle) -> Unit,
    onSetCustomPlaystyleDpi: (Playstyle, Int) -> Unit,
    onResetCustomPlaystyleDpi: (Playstyle) -> Unit,
    modifier: Modifier = Modifier,
) {
    val savedForPlaystyle = customDpiByPlaystyle[selectedPlaystyle]
    val isPlaystyleDrivingDpi = activeDpiSource == DpiOverrideSource.PLAYSTYLE && savedForPlaystyle != null
    val statusText = when {
        isPlaystyleDrivingDpi -> "Active"
        savedForPlaystyle != null -> "Saved $savedForPlaystyle • ${activeDpiSource.label}"
        else -> activeDpiSource.label
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, RzOutline),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.label_playstyle),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = RajdhaniFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = selectedPlaystyle.shortTag.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = playstyleAccent(selectedPlaystyle),
                )
            }

            Playstyle.entries.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    pair.forEach { style ->
                        val active = style == selectedPlaystyle
                        val accent = playstyleAccent(style)
                        val customForTile = customDpiByPlaystyle[style]
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onSelectPlaystyle(style) }
                                .testTag("playstyle_${style.name.lowercase()}"),
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(
                                1.dp,
                                if (active) accent else RzOutline,
                            ),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = playstyleIcon(style),
                                    contentDescription = null,
                                    tint = if (active) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                                Column {
                                    Text(
                                        text = style.label,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        color = if (active) MaterialTheme.colorScheme.onBackground
                                        else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = customForTile?.let { "$it DPI" } ?: style.shortTag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (customForTile != null) RzEmerald
                                        else if (active) accent
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Per-section customizable DPI inline control for the active playstyle
            CustomSectionDpiBar(
                sectionLabel = "${selectedPlaystyle.label} DPI",
                currentDpi = if (isPlaystyleDrivingDpi) savedForPlaystyle!! else activeDpi,
                statusLabel = statusText,
                isCustom = savedForPlaystyle != null,
                onAdjust = { delta ->
                    val base = if (isPlaystyleDrivingDpi) savedForPlaystyle!! else activeDpi
                    val next = (base + delta).coerceIn(CalibrationEngine.MIN_DPI, CalibrationEngine.MAX_DPI)
                    onSetCustomPlaystyleDpi(selectedPlaystyle, next)
                },
                onResetAuto = { onResetCustomPlaystyleDpi(selectedPlaystyle) },
                testTagPrefix = "playstyle_dpi",
            )

            Text(
                text = selectedPlaystyle.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun CustomSectionDpiBar(
    sectionLabel: String,
    currentDpi: Int,
    statusLabel: String,
    isCustom: Boolean,
    onAdjust: (Int) -> Unit,
    onResetAuto: () -> Unit,
    testTagPrefix: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, if (isCustom) RzEmerald.copy(alpha = 0.45f) else RzOutline),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = sectionLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "$currentDpi DPI • $statusLabel",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = if (isCustom) RzEmerald else MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { onAdjust(-10) },
                    modifier = Modifier.testTag("${testTagPrefix}_dec"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Decrease $sectionLabel",
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(
                    onClick = { onAdjust(10) },
                    modifier = Modifier.testTag("${testTagPrefix}_inc"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Increase $sectionLabel",
                        modifier = Modifier.size(18.dp),
                    )
                }
                if (isCustom) {
                    TextButton(
                        onClick = onResetAuto,
                        modifier = Modifier.testTag("${testTagPrefix}_auto"),
                    ) {
                        Text(
                            text = stringResource(R.string.btn_reset_auto),
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DeviceAnalysisCard(
    analysis: DeviceAnalysis,
    hardwareProfile: HardwareCalibrationProfile,
    activeDpi: Int,
    activeBufferBucket: LoggerBufferBucket,
    activeDpiSource: DpiOverrideSource,
    override: DeviceOverride,
    onRescanHardware: () -> Unit,
    onUpdateOverride: (Boolean, (DeviceOverride) -> DeviceOverride) -> Unit,
    onOverrideDragFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isHostModified = analysis.isHostDpiModified
    val isInAppAltered = activeDpi != hardwareProfile.hostCurrentDpi && activeDpi != hardwareProfile.originalDefaultDpi
    val hostDeltaLabel = when {
        analysis.hostDpiDelta > 0 -> "+${analysis.hostDpiDelta}"
        analysis.hostDpiDelta < 0 -> "${analysis.hostDpiDelta}"
        else -> "0"
    }
    val badgeLabel = when {
        override.enabled -> "MANUAL"
        isInAppAltered -> "CUSTOM DPI"
        isHostModified -> "HOST MODIFIED"
        else -> "DEFAULT DPI"
    }
    val badgeColor = when {
        override.enabled -> MaterialTheme.colorScheme.secondary
        isInAppAltered -> RzCyan
        isHostModified -> RzAmber
        else -> RzEmerald
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (override.enabled) RzOutlineBright else RzOutline,
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("device_analysis_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhoneAndroid,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.label_device_analysis),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = RajdhaniFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                        )
                        Text(
                            text = "${analysis.brandModel} • Android ${analysis.androidVersion}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(1.dp, RzOutline),
                ) {
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = badgeColor,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                            .testTag("device_dpi_status_badge"),
                    )
                }
            }

            // Tier & Hardware Score bar
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "${hardwareProfile.tierLabel.uppercase()} • ${analysis.formFactor.uppercase()}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "SCORE ${hardwareProfile.hardwareScore}/100",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = RzCyan,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.testTag("hardware_score_value"),
                    )
                }
            }

            Button(
                onClick = onRescanHardware,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("rescan_hardware_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.btn_scan_device),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    softWrap = false,
                )
            }

            // Real measured Default DPI vs live Host/Modified DPI + synced Buffer Size
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DeviceMetricPill(
                    label = "Default DPI",
                    value = "${hardwareProfile.originalDefaultDpi} dp",
                    modifier = Modifier.weight(1f).testTag("scan_default_dpi_pill"),
                    accent = RzEmerald,
                )
                DeviceMetricPill(
                    label = if (isHostModified) "Host ($hostDeltaLabel)" else "Host DPI",
                    value = "${hardwareProfile.hostCurrentDpi} dp",
                    modifier = Modifier.weight(1f).testTag("scan_host_dpi_pill"),
                    accent = if (isHostModified) RzAmber else RzEmerald,
                )
                DeviceMetricPill(
                    label = "Buffer",
                    value = activeBufferBucket.displayLabel,
                    modifier = Modifier.weight(1f).testTag("scan_active_buffer_pill"),
                    accent = RzCyan,
                )
            }

            // Aligned live output summary matching Hero & Scope cards verbatim
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DeviceMetricPill(
                    label = "Active DPI",
                    value = "$activeDpi dp",
                    modifier = Modifier.weight(1f).testTag("scan_active_dpi_pill"),
                    accent = if (isInAppAltered) RzCyan else null,
                )
                DeviceMetricPill(
                    label = "Gen / RD",
                    value = "${hardwareProfile.alignedGeneral} / ${hardwareProfile.alignedRedDot}",
                    modifier = Modifier.weight(1f).testTag("scan_aligned_sensi_pill"),
                )
                DeviceMetricPill(
                    label = "Fire Btn",
                    value = "${hardwareProfile.alignedFireButtonPercent}% (${hardwareProfile.alignedFireButtonDp}dp)",
                    modifier = Modifier.weight(1.1f).testTag("scan_aligned_fire_pill"),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DeviceMetricPill("Refresh", "${analysis.effectiveRefreshRateHz} Hz", Modifier.weight(0.9f))
                DeviceMetricPill("Resolution", analysis.resolutionLabel, Modifier.weight(1.25f))
                DeviceMetricPill("Anim / Ptr", buildInternalSettingsLabel(analysis), Modifier.weight(1f))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DeviceMetricPill("Panel", "${analysis.screenInches}\" • ${analysis.physicalPpi} ppi", Modifier.weight(1.2f))
                DeviceMetricPill("CPU / RAM", "${analysis.cpuCores}C • ${analysis.totalRamGb}G", Modifier.weight(1.05f))
                DeviceMetricPill("Max Hz", "${analysis.maxSupportedRefreshRateHz} Hz", Modifier.weight(0.75f))
            }

            if (isInAppAltered) {
                Text(
                    text = "In-app DPI ($activeDpi dp) differs from host (${hardwareProfile.hostCurrentDpi} dp) • Tap Rescan to sync to device.",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("scan_default_dpi_note"),
                )
            }

            // Prioritized list of required internal settings tweaks for headshots
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.label_hardware_tweaks),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val tweakCount = hardwareProfile.tweaks.count { it.status == TweakStatus.NEEDS_TWEAK }
                    Text(
                        text = if (tweakCount > 0) "$tweakCount REQUIRED" else "ALL OPTIMAL",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                        ),
                        color = if (tweakCount > 0) RzAmber else RzEmerald,
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    hardwareProfile.tweaks.forEach { tweak ->
                        InternalTweakRow(tweak = tweak)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.label_manual_override),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Switch(
                    checked = override.enabled,
                    onCheckedChange = { enabled ->
                        onUpdateOverride(true) {
                            it.copy(
                                enabled = enabled,
                                baseDpi = if (enabled) it.baseDpi else analysis.detectedSmallestWidthDp.coerceIn(320, 600),
                                refreshRateHz = if (enabled) it.refreshRateHz else analysis.detectedRefreshRateHz.coerceIn(60, 144),
                            )
                        }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier.testTag("switch_device_override"),
                )
            }

            AnimatedVisibility(visible = override.enabled) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.label_override_base_dpi),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "${override.baseDpi} dp",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Slider(
                            value = override.baseDpi.toFloat().coerceIn(320f, 600f),
                            onValueChange = { v ->
                                onUpdateOverride(false) { it.copy(baseDpi = v.roundToInt()) }
                            },
                            onValueChangeFinished = onOverrideDragFinished,
                            valueRange = 320f..600f,
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            ),
                            modifier = Modifier.testTag("override_base_dpi_slider"),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.label_override_refresh_rate),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(60, 90, 120, 144).forEach { hz ->
                                val active = override.refreshRateHz == hz
                                Surface(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable {
                                            onUpdateOverride(true) { it.copy(refreshRateHz = hz) }
                                        }
                                        .testTag("override_hz_$hz"),
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (active) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(
                                        1.dp,
                                        if (active) MaterialTheme.colorScheme.primary else RzOutline,
                                    ),
                                ) {
                                    Text(
                                        text = "${hz}Hz",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = if (active) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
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

@Composable
fun FireButtonRecommendationBanner(
    fireButton: FireButtonRecommendation,
    playstyle: Playstyle,
    modifier: Modifier = Modifier,
) {
    val accent = playstyleAccent(playstyle)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .background(accent),
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.RadioButtonChecked,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp),
                )
                Column {
                    Text(
                        text = stringResource(R.string.label_fire_button_size),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Calibrated for ${playstyle.label} drag travel",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = fireButton.formattedLabel,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = accent,
            )
        }
        }
    }
}

@Composable
private fun DeviceMetricPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    accent: Color? = null,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = accent ?: MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun InternalTweakRow(tweak: InternalSettingTweak) {
    val (tagText, accent) = when (tweak.status) {
        TweakStatus.NEEDS_TWEAK -> "TWEAK" to RzAmber
        TweakStatus.OPTIMAL -> "OK" to RzEmerald
        TweakStatus.INFO -> "TARGET" to RzCyan
    }
    val stripeColor = when (tweak.status) {
        TweakStatus.NEEDS_TWEAK -> accent
        TweakStatus.OPTIMAL -> RzEmerald.copy(alpha = 0.7f)
        TweakStatus.INFO -> RzOutlineBright
    }
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tweak_row_${tweak.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .background(stripeColor),
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = tweak.title,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = tagText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                        ),
                        color = accent,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                Text(
                    text = "${tweak.currentValue} → ${tweak.targetValue}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                    ),
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = tweak.reason,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun buildInternalSettingsLabel(analysis: DeviceAnalysis): String {
    val anim = analysis.animationScale?.let { "${it}x" } ?: "—"
    val ptr = analysis.pointerSpeed?.toString() ?: "—"
    return "$anim / $ptr"
}

private fun playstyleIcon(playstyle: Playstyle): ImageVector = when (playstyle) {
    Playstyle.ONE_TAP -> Icons.Rounded.GpsFixed
    Playstyle.RUSHER -> Icons.Rounded.Bolt
    Playstyle.BALANCED -> Icons.Rounded.Memory
    Playstyle.SNIPER -> Icons.Rounded.Visibility
}

private fun playstyleAccent(playstyle: Playstyle): Color = when (playstyle) {
    Playstyle.ONE_TAP -> RzEmber
    Playstyle.RUSHER -> RzCyan
    Playstyle.BALANCED -> RzCyan
    Playstyle.SNIPER -> RzTextSecondary
}
