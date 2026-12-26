package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.CrosshairColorOption
import com.example.model.CrosshairConfig
import com.example.model.CrosshairStyle
import com.example.overlay.CrosshairRenderer
import com.example.ui.components.SectionHeader
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.RzBackground
import com.example.ui.theme.RzEmerald
import com.example.ui.theme.RzOutline
import com.example.viewmodel.MainUiState
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun CrosshairScreen(
    uiState: MainUiState,
    onUpdateCrosshair: (Boolean, (CrosshairConfig) -> CrosshairConfig) -> Unit,
    onCrosshairDragFinished: () -> Unit,
    onResetCenter: () -> Unit,
    onToggleOverlay: () -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onOpenFullscreenPreview: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val config = uiState.crosshair
    val density = LocalDensity.current.density

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "header") {
            SectionHeader(
                title = stringResource(R.string.section_crosshair_studio),
                subtitle = stringResource(R.string.section_crosshair_subtitle),
            )
        }

        // Live simulated arena preview
        item(key = "preview") {
            CrosshairLivePreviewCard(
                config = config,
                density = density,
                onFullscreenClick = onOpenFullscreenPreview,
            )
        }

        // Overlay Permission card OR Primary Toggle button
        item(key = "overlay_action") {
            if (!uiState.hasOverlayPermission && !uiState.isOverlayActive) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Security,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = stringResource(R.string.overlay_perm_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                        Text(
                            text = stringResource(R.string.overlay_perm_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = onRequestOverlayPermission,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("grant_overlay_permission_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Layers,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = stringResource(R.string.btn_grant_permission))
                        }
                    }
                }
            } else {
                Button(
                    onClick = onToggleOverlay,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (uiState.isOverlayActive) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary,
                        contentColor = if (uiState.isOverlayActive) MaterialTheme.colorScheme.onError
                        else MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("toggle_overlay_button"),
                ) {
                    Icon(
                        imageVector = if (uiState.isOverlayActive) Icons.Rounded.StopCircle
                        else Icons.Rounded.CenterFocusStrong,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(
                            if (uiState.isOverlayActive) R.string.btn_disable_overlay
                            else R.string.btn_enable_overlay,
                        ),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
        }

        // Reticle Style Picker
        item(key = "style_picker") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.label_reticle_style),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CrosshairStyle.entries.forEach { style ->
                        val selected = config.style == style
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onUpdateCrosshair(true) { it.copy(style = style) } }
                                .testTag("reticle_style_${style.name.lowercase()}"),
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else RzOutline,
                            ),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Canvas(modifier = Modifier.size(34.dp)) {
                                    CrosshairRenderer.drawCompose(
                                        scope = this,
                                        config = config.copy(
                                            style = style,
                                            sizeDp = 24f,
                                            thicknessDp = 2f,
                                            gapDp = 4f,
                                            opacity = 1f,
                                        ),
                                        center = Offset(size.width / 2f, size.height / 2f),
                                        density = density,
                                    )
                                }
                                Text(
                                    text = style.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Color Palette Swatches (48dp touch targets)
        item(key = "color_palette") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.label_reticle_color),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    CrosshairColorOption.entries.forEach { option ->
                        val selected = config.colorOption == option
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { onUpdateCrosshair(true) { it.copy(colorOption = option) } }
                                .testTag("reticle_color_${option.name.lowercase()}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (selected) 36.dp else 30.dp)
                                    .clip(CircleShape)
                                    .background(option.color)
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) Color.White else RzOutline,
                                        shape = CircleShape,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = option.label,
                                        tint = RzBackground,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Precision Geometry Sliders & Toggles
        item(key = "geometry") {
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
                    CalibrationSliderRow(
                        label = stringResource(R.string.label_reticle_size),
                        valueText = "${config.sizeDp.roundToInt()} dp",
                        value = config.sizeDp,
                        range = 12f..68f,
                        onValueChange = { v -> onUpdateCrosshair(false) { it.copy(sizeDp = v) } },
                        onValueChangeFinished = onCrosshairDragFinished,
                    )
                    CalibrationSliderRow(
                        label = stringResource(R.string.label_reticle_thickness),
                        valueText = String.format(Locale.US, "%.1f dp", config.thicknessDp),
                        value = config.thicknessDp,
                        range = 1f..6f,
                        onValueChange = { v -> onUpdateCrosshair(false) { it.copy(thicknessDp = v) } },
                        onValueChangeFinished = onCrosshairDragFinished,
                    )
                    CalibrationSliderRow(
                        label = stringResource(R.string.label_reticle_gap),
                        valueText = "${config.gapDp.roundToInt()} dp",
                        value = config.gapDp,
                        range = 0f..18f,
                        onValueChange = { v -> onUpdateCrosshair(false) { it.copy(gapDp = v) } },
                        onValueChangeFinished = onCrosshairDragFinished,
                    )
                    CalibrationSliderRow(
                        label = stringResource(R.string.label_reticle_opacity),
                        valueText = "${(config.opacity * 100).roundToInt()}%",
                        value = config.opacity,
                        range = 0.25f..1f,
                        onValueChange = { v -> onUpdateCrosshair(false) { it.copy(opacity = v) } },
                        onValueChangeFinished = onCrosshairDragFinished,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.label_reticle_outline),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Switch(
                            checked = config.showOutline,
                            onCheckedChange = { checked ->
                                onUpdateCrosshair(true) { it.copy(showOutline = checked) }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                            ),
                            modifier = Modifier.testTag("switch_outline"),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.label_reticle_rotate),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Switch(
                            checked = config.rotate45,
                            onCheckedChange = { checked ->
                                onUpdateCrosshair(true) { it.copy(rotate45 = checked) }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                            ),
                            modifier = Modifier.testTag("switch_rotate"),
                        )
                    }
                }
            }
        }

        // Exact Center Calibration X/Y Nudge Card
        item(key = "center_nudge") {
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
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.label_center_calibration),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        TextButton(
                            onClick = onResetCenter,
                            modifier = Modifier.testTag("reset_center_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = stringResource(R.string.btn_reset_center))
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AxisNudgeControl(
                            axisLabel = "X Offset",
                            valuePx = config.offsetXPx,
                            onDecrement = {
                                onUpdateCrosshair(true) {
                                    it.copy(offsetXPx = (it.offsetXPx - 1).coerceIn(-30, 30))
                                }
                            },
                            onIncrement = {
                                onUpdateCrosshair(true) {
                                    it.copy(offsetXPx = (it.offsetXPx + 1).coerceIn(-30, 30))
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                        AxisNudgeControl(
                            axisLabel = "Y Offset",
                            valuePx = config.offsetYPx,
                            onDecrement = {
                                onUpdateCrosshair(true) {
                                    it.copy(offsetYPx = (it.offsetYPx - 1).coerceIn(-30, 30))
                                }
                            },
                            onIncrement = {
                                onUpdateCrosshair(true) {
                                    it.copy(offsetYPx = (it.offsetYPx + 1).coerceIn(-30, 30))
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CrosshairLivePreviewCard(
    config: CrosshairConfig,
    density: Float,
    onFullscreenClick: () -> Unit,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_crosshair_arena_1798265909062)
    } else null

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp)),
                contentAlignment = Alignment.Center,
            ) {
                AsyncImage(
                    model = R.drawable.img_crosshair_arena_1798265909062,
                    contentDescription = stringResource(R.string.label_preview_hint),
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )

                // Hairline calibration grid & live reticle preview
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val guideColor = Color.White.copy(alpha = 0.16f)
                    drawLine(guideColor, Offset(cx, 0f), Offset(cx, size.height), strokeWidth = 1f)
                    drawLine(guideColor, Offset(0f, cy), Offset(size.width, cy), strokeWidth = 1f)

                    CrosshairRenderer.drawCompose(
                        scope = this,
                        config = config,
                        center = Offset(cx + config.offsetXPx, cy + config.offsetYPx),
                        density = density,
                    )
                }

                // Exact coordinates badge
                Surface(
                    color = RzBackground.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                ) {
                    Text(
                        text = "X:${config.offsetXPx} Y:${config.offsetYPx}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                        ),
                        color = RzEmerald,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.label_preview_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = onFullscreenClick,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, RzOutline),
                    modifier = Modifier.testTag("fullscreen_preview_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Fullscreen,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.btn_fullscreen_preview),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }
    }
}

@Composable
private fun CalibrationSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
        )
    }
}

@Composable
private fun AxisNudgeControl(
    axisLabel: String,
    valuePx: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, RzOutline),
    ) {
        Column(
            modifier = Modifier.padding(top = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "$axisLabel (${valuePx}px)",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onDecrement) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Decrease $axisLabel",
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(onClick = onIncrement) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Increase $axisLabel",
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun FullscreenCrosshairPreview(
    config: CrosshairConfig,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)
    val density = LocalDensity.current.density
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_crosshair_arena_1798265909062)
    } else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RzBackground)
            .clickable(onClick = onDismiss)
            .testTag("fullscreen_calibration_modal"),
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = R.drawable.img_crosshair_arena_1798265909062,
            contentDescription = stringResource(R.string.label_preview_close_hint),
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val guideColor = Color.White.copy(alpha = 0.22f)
            drawLine(guideColor, Offset(cx, 0f), Offset(cx, size.height), 1f)
            drawLine(guideColor, Offset(0f, cy), Offset(size.width, cy), 1f)

            CrosshairRenderer.drawCompose(
                scope = this,
                config = config,
                center = Offset(cx + config.offsetXPx, cy + config.offsetYPx),
                density = density,
            )
        }
        Surface(
            color = RzBackground.copy(alpha = 0.8f),
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 48.dp),
        ) {
            Text(
                text = stringResource(R.string.label_preview_close_hint),
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
            )
        }
    }
}
