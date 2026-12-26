package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.GameInfo
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.RajdhaniFontFamily
import com.example.ui.theme.RzBackground
import com.example.ui.theme.RzCyan
import com.example.ui.theme.RzEmber
import com.example.ui.theme.RzEmerald
import com.example.ui.theme.RzEmeraldContainer
import com.example.ui.theme.RzOutline
import com.example.ui.theme.RzSurfaceVariant

@Composable
fun RzTopHeader(
    isOverlayActive: Boolean,
    onToggleOverlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pillBg by animateColorAsState(
        targetValue = if (isOverlayActive) RzEmeraldContainer else MaterialTheme.colorScheme.surfaceContainer,
        label = "overlayPillBg",
    )
    val pillAccent by animateColorAsState(
        targetValue = if (isOverlayActive) RzEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "overlayPillAccent",
    )

    val pillBorder by animateColorAsState(
        targetValue = if (isOverlayActive) RzEmerald.copy(alpha = 0.5f) else RzOutline,
        label = "overlayPillBorder",
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Official RZ Sensi V4 branded logo
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.size(48.dp),
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_rz_sensi_v4_badge),
                        contentDescription = stringResource(R.string.app_name),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                Column {
                    Text(
                        text = "RZ SENSI v4",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = com.example.ui.theme.PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                    )
                    Text(
                        text = stringResource(R.string.app_tagline),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Squared tactical live overlay toggle chip (48dp min touch target)
            Surface(
                color = pillBg,
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, pillBorder),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onToggleOverlay)
                    .testTag("header_overlay_status_pill"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(pillAccent),
                    )
                    Text(
                        text = stringResource(
                            if (isOverlayActive) R.string.status_overlay_active else R.string.status_overlay_off,
                        ),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = pillAccent,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = RzOutline)
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun GameLauncherBannerCard(
    game: GameInfo,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val accentColor = if (game.accentIsCyan) RzCyan else RzEmber
    val imageRes = if (game.accentIsCyan) {
        R.drawable.img_launcher_ff_max_1798265910947
    } else {
        R.drawable.img_launcher_ff_1798265910679
    }
    val previewPainter = if (LocalInspectionMode.current) painterResource(imageRes) else null
    val cardHeight = if (compact) 112.dp else 164.dp

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(cardHeight)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onActionClick)
            .testTag("launch_card_${game.id}"),
        shape = RoundedCornerShape(10.dp),
        color = RzSurfaceVariant,
        border = BorderStroke(1.dp, RzOutline),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = imageRes,
                contentDescription = game.title,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            // Moody horizontal scrim for crisp foreground legibility
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0.0f to RzBackground.copy(alpha = 0.94f),
                                0.56f to RzBackground.copy(alpha = 0.78f),
                                1.0f to Color.Transparent,
                            ),
                        ),
                    ),
            )

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = if (compact) 12.dp else 16.dp),
                verticalAlignment = if (compact) Alignment.CenterVertically else Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp),
                ) {
                    // Installed / Not Installed badge
                    Surface(
                        color = if (game.isInstalled) RzEmeraldContainer.copy(alpha = 0.9f)
                        else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(4.dp),
                        border = BorderStroke(
                            1.dp,
                            if (game.isInstalled) RzEmerald.copy(alpha = 0.5f) else RzOutline,
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (game.isInstalled) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = RzEmerald,
                                    modifier = Modifier.size(12.dp),
                                )
                            }
                            Text(
                                text = stringResource(
                                    if (game.isInstalled) R.string.status_installed
                                    else R.string.status_not_installed,
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (game.isInstalled) RzEmerald
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Text(
                        text = game.title,
                        style = if (compact) MaterialTheme.typography.titleLarge
                        else MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Text(
                        text = game.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    if (!compact) {
                        Text(
                            text = game.packageName,
                            style = MaterialTheme.typography.labelSmall,
                            color = accentColor.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Button(
                    onClick = onActionClick,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = RzBackground,
                    ),
                    modifier = Modifier.testTag("launch_button_${game.id}"),
                ) {
                    Icon(
                        imageVector = if (game.isInstalled) Icons.Rounded.PlayArrow else Icons.Rounded.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(
                            if (game.isInstalled) R.string.btn_launch_game else R.string.btn_get_game,
                        ),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}
