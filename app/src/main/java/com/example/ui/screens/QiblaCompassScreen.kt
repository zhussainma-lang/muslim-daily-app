package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.UserSettings
import com.example.ui.theme.AlignedEmerald
import com.example.ui.theme.DisplayCinzelFamily
import com.example.ui.theme.MonoClockFamily
import com.example.ui.theme.WarmGold
import com.example.ui.util.TimeFormatters
import com.example.ui.viewmodel.QiblaUiState
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun QiblaCompassScreen(
    qiblaState: QiblaUiState,
    settings: UserSettings,
    onCalibrationChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val calibratedAzimuth = (qiblaState.azimuthDegrees + settings.qiblaCalibrationOffsetDeg + 360f) % 360f
    val targetRotation = ((qiblaState.qiblaBearingDegrees - calibratedAzimuth) + 360f) % 360f
    val shortestDelta = ((qiblaState.qiblaBearingDegrees - calibratedAzimuth + 540f) % 360f) - 180f
    val isAligned = qiblaState.isCompassSupported && abs(shortestDelta) <= 4f

    val animatedNeedleAngle by animateFloatAsState(
        targetValue = if (qiblaState.isCompassSupported) targetRotation else qiblaState.qiblaBearingDegrees,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "qibla_needle_angle"
    )
    val animatedDialAngle by animateFloatAsState(
        targetValue = if (qiblaState.isCompassSupported) -calibratedAzimuth else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "qibla_dial_angle"
    )

    val haptics = LocalHapticFeedback.current
    var wasAligned by remember { mutableStateOf(false) }
    LaunchedEffect(isAligned) {
        if (isAligned && !wasAligned) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        wasAligned = isAligned
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.qibla_compass_title),
                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = DisplayCinzelFamily)
                )
                Text(
                    text = settings.locationLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(50),
                color = if (isAligned) AlignedEmerald.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(
                    1.dp,
                    if (isAligned) AlignedEmerald else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (isAligned) Icons.Filled.CheckCircle else Icons.Filled.Explore,
                        contentDescription = null,
                        tint = if (isAligned) AlignedEmerald else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isAligned) {
                            stringResource(R.string.qibla_aligned)
                        } else if (qiblaState.isCompassSupported) {
                            stringResource(R.string.qibla_turn_hint)
                        } else {
                            stringResource(R.string.sensor_unavailable)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isAligned) AlignedEmerald else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 360.dp)
                    .aspectRatio(1f)
                    .padding(8.dp)
                    .testTag("qibla_compass_dial"),
                contentAlignment = Alignment.Center
            ) {
                QiblaCompassCanvas(
                    dialRotationDeg = animatedDialAngle,
                    needleRotationDeg = animatedNeedleAngle,
                    isAligned = isAligned,
                    primaryColor = MaterialTheme.colorScheme.primary,
                    surfaceColor = MaterialTheme.colorScheme.surfaceContainer,
                    onSurfaceColor = MaterialTheme.colorScheme.onSurface,
                    outlineColor = MaterialTheme.colorScheme.outline
                )
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QiblaMetricCard(
                    title = stringResource(R.string.qibla_bearing),
                    value = "${qiblaState.qiblaBearingDegrees.roundToInt()}° ${TimeFormatters.cardinalDirection(qiblaState.qiblaBearingDegrees)}",
                    modifier = Modifier.weight(1f)
                )
                QiblaMetricCard(
                    title = stringResource(R.string.distance_to_makkah),
                    value = "${qiblaState.distanceToMakkahKm} km",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.30f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.calibration_offset),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${if (settings.qiblaCalibrationOffsetDeg >= 0) "+" else ""}${settings.qiblaCalibrationOffsetDeg.roundToInt()}°",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoClockFamily),
                                color = MaterialTheme.colorScheme.primary
                            )
                            TextButton(
                                onClick = { onCalibrationChange(0f) },
                                modifier = Modifier.testTag("reset_qibla_calibration")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.RestartAlt,
                                    contentDescription = "Reset calibration",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Slider(
                        value = settings.qiblaCalibrationOffsetDeg,
                        onValueChange = onCalibrationChange,
                        valueRange = -30f..30f,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.testTag("qibla_calibration_slider")
                    )

                    Text(
                        text = "Adjust if nearby metal or magnetic interference shifts your phone's compass heading.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Start
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun QiblaMetricCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = MonoClockFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun QiblaCompassCanvas(
    dialRotationDeg: Float,
    needleRotationDeg: Float,
    isAligned: Boolean,
    primaryColor: Color,
    surfaceColor: Color,
    onSurfaceColor: Color,
    outlineColor: Color
) {
    val textMeasurer = rememberTextMeasurer()
    val ringHighlight = if (isAligned) AlignedEmerald else primaryColor

    Canvas(modifier = Modifier.fillMaxSize()) {
        val radius = size.minDimension / 2f * 0.90f
        val center = Offset(size.width / 2f, size.height / 2f)

        // Outer glow ring
        drawCircle(
            color = ringHighlight.copy(alpha = if (isAligned) 0.22f else 0.08f),
            radius = radius * 1.07f,
            center = center
        )
        drawCircle(
            color = surfaceColor,
            radius = radius,
            center = center
        )
        drawCircle(
            color = ringHighlight,
            radius = radius,
            center = center,
            style = Stroke(width = if (isAligned) 5.dp.toPx() else 2.5.dp.toPx())
        )

        // Rotating Compass Rose
        rotate(degrees = dialRotationDeg, pivot = center) {
            for (deg in 0 until 360 step 5) {
                val isMajor = deg % 30 == 0
                val isCardinal = deg % 90 == 0
                val tickLen = when {
                    isCardinal -> 16.dp.toPx()
                    isMajor -> 11.dp.toPx()
                    else -> 5.dp.toPx()
                }
                val rad = Math.toRadians((deg - 90).toDouble())
                val startR = radius - tickLen - 4.dp.toPx()
                val endR = radius - 4.dp.toPx()
                val start = Offset(
                    center.x + (startR * cos(rad)).toFloat(),
                    center.y + (startR * sin(rad)).toFloat()
                )
                val end = Offset(
                    center.x + (endR * cos(rad)).toFloat(),
                    center.y + (endR * sin(rad)).toFloat()
                )
                drawLine(
                    color = when {
                        deg == 0 -> Color(0xFFE55353)
                        isMajor -> onSurfaceColor.copy(alpha = 0.7f)
                        else -> outlineColor.copy(alpha = 0.45f)
                    },
                    start = start,
                    end = end,
                    strokeWidth = if (isCardinal) 2.5.dp.toPx() else 1.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            val cardinals = listOf(0 to "N", 90 to "E", 180 to "S", 270 to "W")
            cardinals.forEach { (deg, label) ->
                val rad = Math.toRadians((deg - 90).toDouble())
                val labelRadius = radius - 34.dp.toPx()
                val textResult = textMeasurer.measure(
                    text = label,
                    style = TextStyle(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (deg == 0) Color(0xFFE55353) else onSurfaceColor
                    )
                )
                val x = center.x + (labelRadius * cos(rad)).toFloat() - textResult.size.width / 2f
                val y = center.y + (labelRadius * sin(rad)).toFloat() - textResult.size.height / 2f
                drawText(textResult, topLeft = Offset(x, y))
            }
        }

        // Inner sacred ring
        drawCircle(
            color = outlineColor.copy(alpha = 0.25f),
            radius = radius * 0.56f,
            center = center,
            style = Stroke(width = 1.dp.toPx())
        )

        // Golden Kaaba Needle pointing toward Qibla
        rotate(degrees = needleRotationDeg, pivot = center) {
            val needleTip = Offset(center.x, center.y - radius * 0.72f)
            val needleLeft = Offset(center.x - 13.dp.toPx(), center.y)
            val needleRight = Offset(center.x + 13.dp.toPx(), center.y)
            val needleTail = Offset(center.x, center.y + radius * 0.42f)

            val pointerPath = Path().apply {
                moveTo(needleTip.x, needleTip.y)
                lineTo(needleRight.x, needleRight.y)
                lineTo(center.x, center.y - 6.dp.toPx())
                lineTo(needleLeft.x, needleLeft.y)
                close()
            }
            drawPath(
                path = pointerPath,
                color = if (isAligned) AlignedEmerald else WarmGold
            )

            val tailPath = Path().apply {
                moveTo(needleTail.x, needleTail.y)
                lineTo(needleRight.x, needleRight.y)
                lineTo(center.x, center.y + 6.dp.toPx())
                lineTo(needleLeft.x, needleLeft.y)
                close()
            }
            drawPath(
                path = tailPath,
                color = outlineColor.copy(alpha = 0.4f)
            )

            // Stylized Kaaba cube icon at the tip
            val kaabaSize = 16.dp.toPx()
            drawRect(
                color = Color(0xFF1A1A1A),
                topLeft = Offset(center.x - kaabaSize / 2f, needleTip.y - kaabaSize - 4.dp.toPx()),
                size = androidx.compose.ui.geometry.Size(kaabaSize, kaabaSize)
            )
            drawLine(
                color = WarmGold,
                start = Offset(center.x - kaabaSize / 2f, needleTip.y - kaabaSize + 1.dp.toPx()),
                end = Offset(center.x + kaabaSize / 2f, needleTip.y - kaabaSize + 1.dp.toPx()),
                strokeWidth = 2.5.dp.toPx()
            )
        }

        // Center pivot
        drawCircle(
            color = ringHighlight,
            radius = 9.dp.toPx(),
            center = center
        )
        drawCircle(
            color = surfaceColor,
            radius = 4.dp.toPx(),
            center = center
        )
    }
}
