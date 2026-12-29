package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MonitorStatus
import com.example.data.RecDotSettings
import com.example.data.SegmentMode
import com.example.data.SingleDotTarget
import com.example.ui.theme.NothingBlack
import com.example.ui.theme.NothingChassisBody
import com.example.ui.theme.NothingChassisFrame
import com.example.ui.theme.NothingHairline
import com.example.ui.theme.NothingLedOff
import com.example.ui.theme.NothingMuted
import com.example.ui.theme.NothingRed
import com.example.ui.theme.NothingSubtle
import com.example.ui.theme.NothingSurface
import com.example.ui.theme.NothingSurfaceHigh
import com.example.ui.theme.NothingTraceLine
import com.example.ui.theme.NothingWhite
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Minimal architectural rear preview of the Nothing Phone (3a) (`24111`).
 * Displays Zones A & C locked OFF and Zone B split into 5 discrete segments (B1–B5)
 * synced 1:1 with the real blink waveform engine.
 */
@Composable
fun Phone3aPreviewCard(
    settings: RecDotSettings,
    segmentLevels: List<Float>,
    monitorStatus: MonitorStatus,
    isTesting: Boolean,
    isHardwareLinked: Boolean,
    onSelectDotTarget: (SingleDotTarget) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeDotMask = settings.activeSegmentMask()
    val peakLevel = segmentLevels.maxOrNull() ?: 0f
    val previewCd = stringResource(R.string.cd_phone_preview)

    val cardBorderColor by animateColorAsState(
        targetValue = when {
            monitorStatus == MonitorStatus.RECORDING -> NothingRed.copy(alpha = 0.55f)
            isTesting -> NothingWhite.copy(alpha = 0.4f)
            else -> NothingHairline
        },
        animationSpec = tween(220),
        label = "previewCardBorder"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("phone_preview_card"),
        shape = RoundedCornerShape(32.dp),
        color = NothingSurface,
        border = BorderStroke(1.dp, cardBorderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top telemetry bar inside the preview card
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val indicatorColor = when {
                        monitorStatus == MonitorStatus.RECORDING -> NothingRed
                        isTesting -> NothingWhite
                        monitorStatus == MonitorStatus.ARMED -> NothingWhite.copy(alpha = 0.65f)
                        else -> NothingSubtle
                    }
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(indicatorColor)
                    )
                    Text(
                        text = if (settings.segmentMode == SegmentMode.FULL_ZONE_B) {
                            "ZONE B · B1–B5"
                        } else {
                            "ZONE B · ${settings.singleDotTarget.codeName} ONLY"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = NothingWhite
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = NothingSurfaceHigh,
                    border = BorderStroke(
                        1.dp,
                        if (isHardwareLinked) NothingWhite.copy(alpha = 0.5f) else NothingHairline
                    )
                ) {
                    Text(
                        text = stringResource(
                            if (isHardwareLinked) R.string.hardware_mode_badge
                            else R.string.preview_mode_badge
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isHardwareLinked) NothingWhite else NothingMuted,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Subtle Phone (3a) rear silhouette canvas
            Box(
                modifier = Modifier
                    .widthIn(max = 216.dp)
                    .fillMaxWidth(0.62f)
                    .aspectRatio(0.49f)
                    .semantics { contentDescription = previewCd }
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("phone_3a_canvas")
                        .pointerInput(settings.segmentMode) {
                            detectTapGestures { tapOffset ->
                                val w = size.width.toFloat()
                                val h = size.height.toFloat()
                                val centers = computeZoneBCenters(w, h)
                                val b1Dist = hypot(tapOffset.x - centers[0].x, tapOffset.y - centers[0].y)
                                val b3Dist = hypot(tapOffset.x - centers[2].x, tapOffset.y - centers[2].y)
                                val hitRadius = w * 0.14f
                                when {
                                    b1Dist <= hitRadius -> onSelectDotTarget(SingleDotTarget.B1)
                                    b3Dist <= hitRadius -> onSelectDotTarget(SingleDotTarget.B3)
                                }
                            }
                        }
                ) {
                    drawNothingPhone3aRear(
                        segmentLevels = segmentLevels,
                        activeMask = activeDotMask,
                        peakLevel = peakLevel
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Zone policy footer chips (A & C locked OFF, B active)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${stringResource(R.string.zone_a_off)}  ·  ${stringResource(R.string.zone_c_off)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = NothingSubtle
                )
                Text(
                    text = stringResource(R.string.zone_b_tap_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = NothingMuted
                )
            }
        }
    }
}

/**
 * Computes normalized rear positions for Zone B segments B1..B5 (small bottom-left curved arc)
 * in the phone's own rear canvas coordinate space.
 */
private fun computeZoneBCenters(w: Float, h: Float): List<Offset> {
    // Arc hugging the lower-left side below the horizontal Phone (3a) camera bar
    val centerX = w * 0.50f
    val centerY = h * 0.36f
    val radius = w * 0.38f
    val startDeg = 166.0 // Upper end (B1)
    val endDeg = 122.0   // Lower-left curved end (B5)
    return List(5) { idx ->
        val t = idx / 4.0
        val angleRad = Math.toRadians(startDeg + (endDeg - startDeg) * t)
        Offset(
            x = centerX + (radius * cos(angleRad)).toFloat(),
            y = centerY + (radius * sin(angleRad)).toFloat()
        )
    }
}

private fun DrawScope.drawNothingPhone3aRear(
    segmentLevels: List<Float>,
    activeMask: List<Boolean>,
    peakLevel: Float
) {
    val w = size.width
    val h = size.height
    val corner = w * 0.145f
    val inset = 2.dp.toPx()

    // Soft ambient rear bloom behind Zone B when actively glowing
    if (peakLevel > 0.02f) {
        val zoneBCenter = computeZoneBCenters(w, h)[2]
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    NothingWhite.copy(alpha = 0.18f * peakLevel),
                    NothingWhite.copy(alpha = 0.04f * peakLevel),
                    Color.Transparent
                ),
                center = zoneBCenter,
                radius = w * 0.48f
            ),
            radius = w * 0.48f,
            center = zoneBCenter
        )
    }

    // Outer Phone (3a) body
    drawRoundRect(
        color = NothingChassisBody,
        topLeft = Offset(inset, inset),
        size = Size(w - inset * 2, h - inset * 2),
        cornerRadius = CornerRadius(corner, corner)
    )

    // Machined metallic hairline rim
    drawRoundRect(
        color = NothingChassisFrame,
        topLeft = Offset(inset, inset),
        size = Size(w - inset * 2, h - inset * 2),
        cornerRadius = CornerRadius(corner, corner),
        style = Stroke(width = 1.6.dp.toPx())
    )

    // Minimal transparent-back industrial accents (subtle ribbon & screws)
    drawLine(
        color = NothingTraceLine,
        start = Offset(w * 0.24f, h * 0.57f),
        end = Offset(w * 0.24f, h * 0.84f),
        strokeWidth = 1.dp.toPx()
    )
    drawLine(
        color = NothingTraceLine,
        start = Offset(w * 0.24f, h * 0.84f),
        end = Offset(w * 0.72f, h * 0.84f),
        strokeWidth = 1.dp.toPx()
    )
    drawLine(
        color = NothingTraceLine,
        start = Offset(w * 0.76f, h * 0.56f),
        end = Offset(w * 0.76f, h * 0.79f),
        strokeWidth = 1.dp.toPx()
    )
    // Lower geometric accent bar (Nothing internal battery shield silhouette)
    drawRoundRect(
        color = Color(0xFF131315),
        topLeft = Offset(w * 0.16f, h * 0.58f),
        size = Size(w * 0.68f, h * 0.24f),
        cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
        style = Stroke(width = 1.dp.toPx())
    )

    // Tiny chassis screws
    val screwColor = Color(0xFF2B2B2E)
    listOf(
        Offset(w * 0.17f, h * 0.08f),
        Offset(w * 0.83f, h * 0.08f),
        Offset(w * 0.17f, h * 0.92f),
        Offset(w * 0.83f, h * 0.92f)
    ).forEach { center ->
        drawCircle(color = screwColor, radius = 2.dp.toPx(), center = center)
    }

    // Horizontal Phone (3a) pill camera island
    val islandWidth = w * 0.66f
    val islandHeight = h * 0.135f
    val islandLeft = (w - islandWidth) * 0.5f
    val islandTop = h * 0.292f
    drawRoundRect(
        color = Color(0xFF161618),
        topLeft = Offset(islandLeft, islandTop),
        size = Size(islandWidth, islandHeight),
        cornerRadius = CornerRadius(islandHeight * 0.5f, islandHeight * 0.5f)
    )
    drawRoundRect(
        color = Color(0xFF343438),
        topLeft = Offset(islandLeft, islandTop),
        size = Size(islandWidth, islandHeight),
        cornerRadius = CornerRadius(islandHeight * 0.5f, islandHeight * 0.5f),
        style = Stroke(width = 1.2.dp.toPx())
    )

    // Three camera lenses inside pill
    val lensY = islandTop + islandHeight * 0.5f
    val lensR = islandHeight * 0.30f
    listOf(0.24f, 0.50f, 0.76f).forEachIndexed { idx, frac ->
        val lx = islandLeft + islandWidth * frac
        drawCircle(color = NothingBlack, radius = lensR, center = Offset(lx, lensY))
        drawCircle(
            color = Color(0xFF38383D),
            radius = lensR,
            center = Offset(lx, lensY),
            style = Stroke(width = 1.dp.toPx())
        )
        drawCircle(
            color = if (idx == 1) Color(0xFF1B1F29) else Color(0xFF151820),
            radius = lensR * 0.52f,
            center = Offset(lx, lensY)
        )
        drawCircle(
            color = Color(0xFF454A54).copy(alpha = 0.6f),
            radius = lensR * 0.18f,
            center = Offset(lx - lensR * 0.2f, lensY - lensR * 0.2f)
        )
    }

    // Small rear LED flash dot above camera bar
    drawCircle(
        color = Color(0xFF3C3C39),
        radius = 3.2.dp.toPx(),
        center = Offset(w * 0.74f, h * 0.245f)
    )

    // Upper curved arc — ZONE A (always strictly OFF)
    val arcCenter = Offset(w * 0.50f, h * 0.36f)
    val glyphRadius = w * 0.38f
    val glyphRect = Rect(
        left = arcCenter.x - glyphRadius,
        top = arcCenter.y - glyphRadius,
        right = arcCenter.x + glyphRadius,
        bottom = arcCenter.y + glyphRadius
    )
    drawArc(
        color = NothingLedOff,
        startAngle = 212f,
        sweepAngle = 112f,
        useCenter = false,
        topLeft = glyphRect.topLeft,
        size = glyphRect.size,
        style = Stroke(width = 5.5.dp.toPx(), cap = StrokeCap.Round)
    )

    // Right vertical/angled strip — ZONE C (always strictly OFF)
    val zoneCPath = Path().apply {
        moveTo(w * 0.855f, h * 0.335f)
        quadraticTo(
            w * 0.88f, h * 0.435f,
            w * 0.785f, h * 0.515f
        )
    }
    drawPath(
        path = zoneCPath,
        color = NothingLedOff,
        style = Stroke(width = 5.5.dp.toPx(), cap = StrokeCap.Round)
    )

    // Bottom-left strip — ZONE B (5 discrete addressable segments: B1–B5)
    val segmentRadius = w * 0.38f
    val startDeg = 166.0
    val endDeg = 122.0
    val segSpan = (startDeg - endDeg) / 5.0
    val gapDeg = 2.6

    for (i in 0 until 5) {
        val segStart = startDeg - (i * segSpan) - (gapDeg * 0.5)
        val segSweep = -(segSpan - gapDeg)
        val isTargeted = activeMask.getOrElse(i) { false }
        val level = segmentLevels.getOrElse(i) { 0f }.coerceIn(0f, 1f)

        val segRect = Rect(
            left = arcCenter.x - segmentRadius,
            top = arcCenter.y - segmentRadius,
            right = arcCenter.x + segmentRadius,
            bottom = arcCenter.y + segmentRadius
        )

        // Outer soft bloom glow when active
        if (level > 0.02f) {
            drawArc(
                color = NothingWhite.copy(alpha = 0.24f * level),
                startAngle = segStart.toFloat(),
                sweepAngle = segSweep.toFloat(),
                useCenter = false,
                topLeft = segRect.topLeft,
                size = segRect.size,
                style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
            )
            drawArc(
                color = NothingWhite.copy(alpha = 0.48f * level),
                startAngle = segStart.toFloat(),
                sweepAngle = segSweep.toFloat(),
                useCenter = false,
                topLeft = segRect.topLeft,
                size = segRect.size,
                style = Stroke(width = 9.5.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // Physical LED diffuser core
        val coreColor = when {
            level > 0.02f -> Color(
                red = 0.14f + 0.86f * level,
                green = 0.14f + 0.86f * level,
                blue = 0.15f + 0.85f * level,
                alpha = 1f
            )
            isTargeted -> Color(0xFF3E3E42)
            else -> NothingLedOff
        }

        drawArc(
            color = coreColor,
            startAngle = segStart.toFloat(),
            sweepAngle = segSweep.toFloat(),
            useCenter = false,
            topLeft = segRect.topLeft,
            size = segRect.size,
            style = Stroke(width = 5.8.dp.toPx(), cap = StrokeCap.Round)
        )

        // Tiny target marker dot beside B1 and B3 when active target
        if (isTargeted && level <= 0.02f && activeMask.count { it } == 1) {
            val midAngle = (segStart + segSweep * 0.5) * PI / 180.0
            val markerRadius = segmentRadius + 10.dp.toPx()
            val mx = arcCenter.x + (markerRadius * cos(midAngle)).toFloat()
            val my = arcCenter.y + (markerRadius * sin(midAngle)).toFloat()
            drawCircle(
                color = NothingRed,
                radius = 2.6.dp.toPx(),
                center = Offset(mx, my)
            )
        }
    }

    // Subtle bottom brand marker (5 micro dots evoking Nothing dot-matrix DNA)
    val dotY = h * 0.89f
    for (i in -2..2) {
        drawCircle(
            color = if (i == 0 && peakLevel > 0.1f) NothingWhite.copy(alpha = peakLevel) else Color(0xFF28282B),
            radius = 1.6.dp.toPx(),
            center = Offset(w * 0.5f + i * 7.dp.toPx(), dotY)
        )
    }
}
