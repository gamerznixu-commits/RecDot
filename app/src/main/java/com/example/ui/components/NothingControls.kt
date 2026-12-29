package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.RadioButtonChecked
import androidx.compose.material.icons.outlined.Waves
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BlinkStyle
import com.example.data.GlyphDiagnostics
import com.example.data.GlyphRuntimeStatus
import com.example.data.MonitorStatus
import com.example.data.RecDotSettings
import com.example.data.SegmentMode
import com.example.data.SingleDotTarget
import com.example.ui.theme.NothingBlack
import com.example.ui.theme.NothingHairline
import com.example.ui.theme.NothingMuted
import com.example.ui.theme.NothingRed
import com.example.ui.theme.NothingRedContainer
import com.example.ui.theme.NothingSubtle
import com.example.ui.theme.NothingSurface
import com.example.ui.theme.NothingSurfaceHigh
import com.example.ui.theme.NothingWhite
import kotlin.math.roundToInt

/**
 * Prominent foreground monitor toggle card labeled "Rec Light" showing ARMED / OFF / RECORDING.
 */
@Composable
fun RecLightToggleCard(
    isArmed: Boolean,
    monitorStatus: MonitorStatus,
    isSimulatedCamActive: Boolean,
    onToggleArmed: (Boolean) -> Unit,
    onToggleSimulatedCamera: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor by animateColorAsState(
        targetValue = when (monitorStatus) {
            MonitorStatus.RECORDING -> NothingRed
            MonitorStatus.ARMED -> NothingWhite.copy(alpha = 0.65f)
            MonitorStatus.OFF -> NothingHairline
        },
        animationSpec = tween(220),
        label = "recLightBorder"
    )
    val statusText = when (monitorStatus) {
        MonitorStatus.OFF -> stringResource(R.string.rec_light_status_off)
        MonitorStatus.ARMED -> stringResource(R.string.rec_light_status_armed)
        MonitorStatus.RECORDING -> stringResource(R.string.rec_light_status_recording)
    }
    val statusDesc = when (monitorStatus) {
        MonitorStatus.OFF -> stringResource(R.string.rec_light_desc_off)
        MonitorStatus.ARMED -> stringResource(R.string.rec_light_desc_armed)
        MonitorStatus.RECORDING -> stringResource(R.string.rec_light_desc_recording)
    }
    val dotColor = when (monitorStatus) {
        MonitorStatus.RECORDING -> NothingRed
        MonitorStatus.ARMED -> NothingWhite
        MonitorStatus.OFF -> NothingSubtle
    }
    val toggleCd = stringResource(R.string.cd_toggle_monitor)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("rec_light_card"),
        shape = RoundedCornerShape(28.dp),
        color = if (monitorStatus == MonitorStatus.RECORDING) NothingRedContainer else NothingSurface,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                        Text(
                            text = stringResource(R.string.rec_light_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = NothingWhite
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.headlineMedium,
                        color = if (monitorStatus == MonitorStatus.RECORDING) NothingRed else NothingWhite
                    )
                }

                Switch(
                    checked = isArmed,
                    onCheckedChange = onToggleArmed,
                    modifier = Modifier
                        .semantics { contentDescription = toggleCd }
                        .testTag("rec_light_switch"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = NothingBlack,
                        checkedTrackColor = NothingWhite,
                        checkedBorderColor = NothingWhite,
                        uncheckedThumbColor = NothingMuted,
                        uncheckedTrackColor = NothingSurfaceHigh,
                        uncheckedBorderColor = NothingHairline
                    )
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = statusDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = NothingMuted,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = NothingSurfaceHigh,
                    border = BorderStroke(1.dp, NothingHairline)
                ) {
                    Text(
                        text = stringResource(R.string.badge_zero_drain),
                        style = MaterialTheme.typography.labelSmall,
                        color = NothingMuted,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Handy preview trigger while ARMED so users can test full camera-active state without leaving app
            AnimatedVisibility(
                visible = isArmed,
                enter = fadeIn(tween(180)) + expandVertically(),
                exit = fadeOut(tween(150)) + shrinkVertically()
            ) {
                Column {
                    Spacer(modifier = Modifier.height(14.dp))
                    OutlinedButton(
                        onClick = onToggleSimulatedCamera,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("simulate_camera_button"),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(
                            1.dp,
                            if (isSimulatedCamActive) NothingRed else NothingHairline
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = if (isSimulatedCamActive) NothingRed else NothingWhite
                        )
                    ) {
                        Icon(
                            imageVector = if (isSimulatedCamActive) Icons.Rounded.VideocamOff else Icons.Rounded.Videocam,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(
                                if (isSimulatedCamActive) R.string.sim_camera_close else R.string.sim_camera_open
                            ),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

/**
 * Primary action pill button for triggering / stopping a live blink test on Zone B.
 */
@Composable
fun TestBlinkButton(
    isTesting: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .testTag("test_blink_button"),
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (isTesting) NothingRed else NothingWhite,
            contentColor = if (isTesting) NothingWhite else NothingBlack
        )
    ) {
        Icon(
            imageVector = if (isTesting) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(if (isTesting) R.string.btn_stop_test else R.string.btn_test_blink),
            style = MaterialTheme.typography.labelLarge
        )
    }
}

/**
 * Pill card selecting "Full Zone B (5 LEDs)" vs "Single Dot (B1 or B3)".
 */
@Composable
fun ZoneSegmentSelectorCard(
    segmentMode: SegmentMode,
    singleDotTarget: SingleDotTarget,
    onSelectMode: (SegmentMode) -> Unit,
    onSelectDotTarget: (SingleDotTarget) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = NothingSurface,
        border = BorderStroke(1.dp, NothingHairline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Text(
                text = stringResource(R.string.section_target),
                style = MaterialTheme.typography.titleSmall,
                color = NothingMuted
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SegmentOptionPill(
                    title = stringResource(R.string.mode_full_zone_b),
                    subtitle = stringResource(R.string.mode_full_zone_b_sub),
                    selected = segmentMode == SegmentMode.FULL_ZONE_B,
                    dotCount = 5,
                    onClick = { onSelectMode(SegmentMode.FULL_ZONE_B) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mode_full_zone_b_button")
                )
                SegmentOptionPill(
                    title = stringResource(R.string.mode_single_dot),
                    subtitle = stringResource(R.string.mode_single_dot_sub),
                    selected = segmentMode == SegmentMode.SINGLE_DOT,
                    dotCount = 1,
                    onClick = { onSelectMode(SegmentMode.SINGLE_DOT) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mode_single_dot_button")
                )
            }

            AnimatedVisibility(
                visible = segmentMode == SegmentMode.SINGLE_DOT,
                enter = fadeIn(tween(180)) + expandVertically(),
                exit = fadeOut(tween(140)) + shrinkVertically()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DotChip(
                        label = stringResource(R.string.dot_target_b1),
                        selected = singleDotTarget == SingleDotTarget.B1,
                        onClick = { onSelectDotTarget(SingleDotTarget.B1) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dot_target_b1_chip")
                    )
                    DotChip(
                        label = stringResource(R.string.dot_target_b3),
                        selected = singleDotTarget == SingleDotTarget.B3,
                        onClick = { onSelectDotTarget(SingleDotTarget.B3) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dot_target_b3_chip")
                    )
                }
            }
        }
    }
}

@Composable
private fun SegmentOptionPill(
    title: String,
    subtitle: String,
    selected: Boolean,
    dotCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) NothingWhite else NothingSurfaceHigh,
        animationSpec = tween(180),
        label = "segBg"
    )
    val contentColor = if (selected) NothingBlack else NothingWhite
    val subColor = if (selected) NothingBlack.copy(alpha = 0.65f) else NothingMuted

    Surface(
        modifier = modifier
            .heightIn(min = 72.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = bgColor,
        border = BorderStroke(1.dp, if (selected) NothingWhite else NothingHairline)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Minimal visual LED strip indicator (5 vs 1 dot)
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (dotCount == 5) {
                    repeat(5) {
                        Box(
                            modifier = Modifier
                                .size(width = 8.dp, height = 4.dp)
                                .clip(RoundedCornerShape(50))
                                .background(contentColor)
                        )
                    }
                } else {
                    repeat(5) { idx ->
                        Box(
                            modifier = Modifier
                                .size(width = 8.dp, height = 4.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (idx == 2) contentColor
                                    else contentColor.copy(alpha = 0.22f)
                                )
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = MaterialTheme.typography.bodyMedium.fontSize
                ),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = subColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DotChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = if (selected) NothingRedContainer else NothingSurfaceHigh,
        border = BorderStroke(1.dp, if (selected) NothingRed else NothingHairline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.FiberManualRecord,
                contentDescription = null,
                tint = if (selected) NothingRed else NothingSubtle,
                modifier = Modifier.size(10.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) NothingWhite else NothingMuted
            )
        }
    }
}

/**
 * Blink style selector chips: "Sharp Blink", "Smooth Pulse", "Solid On".
 */
@Composable
fun BlinkStyleCard(
    selectedStyle: BlinkStyle,
    onSelectStyle: (BlinkStyle) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = NothingSurface,
        border = BorderStroke(1.dp, NothingHairline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Text(
                text = stringResource(R.string.section_pattern),
                style = MaterialTheme.typography.titleSmall,
                color = NothingMuted
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StyleChip(
                    label = stringResource(R.string.style_sharp_blink),
                    icon = Icons.Outlined.Bolt,
                    selected = selectedStyle == BlinkStyle.SHARP_BLINK,
                    onClick = { onSelectStyle(BlinkStyle.SHARP_BLINK) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("style_sharp_blink_chip")
                )
                StyleChip(
                    label = stringResource(R.string.style_smooth_pulse),
                    icon = Icons.Outlined.Waves,
                    selected = selectedStyle == BlinkStyle.SMOOTH_PULSE,
                    onClick = { onSelectStyle(BlinkStyle.SMOOTH_PULSE) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("style_smooth_pulse_chip")
                )
                StyleChip(
                    label = stringResource(R.string.style_solid_on),
                    icon = Icons.Outlined.RadioButtonChecked,
                    selected = selectedStyle == BlinkStyle.SOLID_ON,
                    onClick = { onSelectStyle(BlinkStyle.SOLID_ON) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("style_solid_on_chip")
                )
            }
        }
    }
}

@Composable
private fun StyleChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) NothingWhite else NothingSurfaceHigh,
        animationSpec = tween(180),
        label = "styleChipBg"
    )
    val fgColor = if (selected) NothingBlack else NothingOffWhiteCompat

    Surface(
        modifier = modifier
            .heightIn(min = 68.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = bgColor,
        border = BorderStroke(1.dp, if (selected) NothingWhite else NothingHairline)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private val NothingOffWhiteCompat = Color(0xFFE0E0E4)

/**
 * Blink speed slider (Slow / Normal / Fast) and Brightness slider card.
 */
@Composable
fun TuningSlidersCard(
    settings: RecDotSettings,
    onSpeedChange: (Float) -> Unit,
    onBrightnessChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val speedLabel = when (settings.speedTier) {
        0 -> stringResource(R.string.speed_slow)
        1 -> stringResource(R.string.speed_normal)
        else -> stringResource(R.string.speed_fast)
    }
    val brightnessPercent = (settings.brightnessNormalized * 100f).roundToInt()

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = NothingSurface,
        border = BorderStroke(1.dp, NothingHairline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Text(
                text = stringResource(R.string.section_tuning),
                style = MaterialTheme.typography.titleSmall,
                color = NothingMuted
            )
            Spacer(modifier = Modifier.height(14.dp))

            // Blink speed
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Speed,
                        contentDescription = null,
                        tint = NothingMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.label_blink_speed),
                        style = MaterialTheme.typography.bodyMedium,
                        color = NothingWhite
                    )
                }
                Text(
                    text = "${speedLabel.uppercase()} · ${settings.cycleDurationMs}ms",
                    style = MaterialTheme.typography.labelMedium,
                    color = NothingMuted
                )
            }
            Slider(
                value = settings.speedNormalized,
                onValueChange = onSpeedChange,
                valueRange = 0f..1f,
                enabled = settings.blinkStyle != BlinkStyle.SOLID_ON,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("speed_slider"),
                colors = nothingSliderColors()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.speed_slow),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (settings.speedTier == 0) NothingWhite else NothingSubtle
                )
                Text(
                    text = stringResource(R.string.speed_normal),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (settings.speedTier == 1) NothingWhite else NothingSubtle
                )
                Text(
                    text = stringResource(R.string.speed_fast),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (settings.speedTier == 2) NothingWhite else NothingSubtle
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = NothingHairline, thickness = 1.dp)
            Spacer(modifier = Modifier.height(16.dp))

            // Brightness
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Brightness6,
                        contentDescription = null,
                        tint = NothingMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.label_brightness),
                        style = MaterialTheme.typography.bodyMedium,
                        color = NothingWhite
                    )
                }
                Text(
                    text = "$brightnessPercent% · LVL ${settings.sdkBrightnessLevel}",
                    style = MaterialTheme.typography.labelMedium,
                    color = NothingMuted
                )
            }
            Slider(
                value = settings.brightnessNormalized,
                onValueChange = onBrightnessChange,
                valueRange = 0.1f..1.0f,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("brightness_slider"),
                colors = nothingSliderColors()
            )
        }
    }
}

@Composable
private fun nothingSliderColors() = SliderDefaults.colors(
    thumbColor = NothingWhite,
    activeTrackColor = NothingWhite,
    inactiveTrackColor = NothingSurfaceHigh,
    disabledThumbColor = NothingSubtle,
    disabledActiveTrackColor = NothingSubtle,
    disabledInactiveTrackColor = NothingSurfaceHigh
)

/**
 * Diagnostics bottom sheet exposing Phone (3a) `Common.is24111()`, SDK AAR status,
 * manifest key check, and CameraManager callback status.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiagnosticsBottomSheet(
    diagnostics: GlyphDiagnostics,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = NothingSurface,
        contentColor = NothingWhite,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .size(width = 40.dp, height = 4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(NothingHairline)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = stringResource(R.string.diag_title),
                style = MaterialTheme.typography.headlineSmall,
                color = NothingWhite
            )
            Spacer(modifier = Modifier.height(16.dp))

            DiagnosticRow(
                label = stringResource(R.string.diag_device_model),
                value = diagnostics.deviceModel.ifBlank { "Android" }
            )
            DiagnosticRow(
                label = stringResource(R.string.diag_code_24111),
                value = if (diagnostics.isPhone3a24111) "true (Phone 3a)" else "false"
            )
            DiagnosticRow(
                label = stringResource(R.string.diag_glyph_sdk),
                value = when (diagnostics.runtimeStatus) {
                    GlyphRuntimeStatus.LINKED_PHONE_3A -> stringResource(R.string.diag_sdk_linked)
                    else -> stringResource(R.string.diag_sdk_fallback)
                }
            )
            DiagnosticRow(
                label = stringResource(R.string.diag_manifest_key),
                value = if (diagnostics.manifestKeyPresent) {
                    "\"${diagnostics.manifestKeyValue}\""
                } else {
                    "missing"
                }
            )
            DiagnosticRow(
                label = stringResource(R.string.diag_zones_locked),
                value = stringResource(R.string.diag_zones_policy_value)
            )
            DiagnosticRow(
                label = stringResource(R.string.diag_camera_callback),
                value = diagnostics.lastCameraEventText
            )
            DiagnosticRow(
                label = stringResource(R.string.diag_active_cameras),
                value = if (diagnostics.activeCameraIds.isEmpty()) "None" else diagnostics.activeCameraIds.joinToString(", ")
            )
            DiagnosticRow(
                label = stringResource(R.string.diag_notif_perm),
                value = if (diagnostics.notificationPermissionGranted) "Granted" else "Optional / Denied"
            )

            Spacer(modifier = Modifier.height(14.dp))
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = NothingSurfaceHigh,
                border = BorderStroke(1.dp, NothingHairline)
            ) {
                Text(
                    text = stringResource(R.string.diag_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = NothingMuted,
                    modifier = Modifier.padding(14.dp)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("diag_close_button"),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NothingWhite,
                    contentColor = NothingBlack
                )
            ) {
                Text(
                    text = stringResource(R.string.diag_close),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun DiagnosticRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = NothingMuted
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = NothingWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
    HorizontalDivider(color = NothingHairline.copy(alpha = 0.6f), thickness = 1.dp)
}
