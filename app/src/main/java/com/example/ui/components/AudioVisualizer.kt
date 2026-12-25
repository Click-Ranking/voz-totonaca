package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.dp

@Composable
fun LiveWaveformCanvas(
    amplitudes: List<Float>,
    isRecording: Boolean,
    modifier: Modifier = Modifier,
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val accentColor = MaterialTheme.colorScheme.tertiary
    val idleColor = MaterialTheme.colorScheme.outline

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp),
    ) {
        if (amplitudes.isEmpty()) return@Canvas
        val barCount = amplitudes.size
        val slotWidth = size.width / barCount
        val barWidth = (slotWidth * 0.52f).coerceAtLeast(3f)
        val centerY = size.height / 2f
        val maxBarHeight = size.height * 0.88f

        amplitudes.forEachIndexed { index, rawAmp ->
            val clamped = rawAmp.coerceIn(0.08f, 1f)
            val barHeight = if (isRecording) {
                (maxBarHeight * clamped).coerceAtLeast(6f)
            } else {
                (size.height * 0.14f)
            }
            val left = index * slotWidth + (slotWidth - barWidth) / 2f
            val top = centerY - barHeight / 2f
            val color = when {
                !isRecording -> idleColor.copy(alpha = 0.6f)
                clamped > 0.62f -> activeColor
                clamped > 0.35f -> accentColor
                else -> activeColor.copy(alpha = 0.55f)
            }
            drawRoundRect(
                color = color,
                topLeft = Offset(left, top),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }
    }
}

@Composable
fun TotonacGeometricDivider(
    modifier: Modifier = Modifier,
) {
    val terracotta = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
    val jade = MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)
    val ochre = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.65f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(10.dp),
    ) {
        val diamondWidth = 14.dp.toPx()
        val halfH = size.height / 2f
        val count = (size.width / diamondWidth).toInt() + 1

        for (i in 0 until count) {
            val cx = i * diamondWidth + diamondWidth / 2f
            val hw = diamondWidth * 0.32f
            val path = Path().apply {
                moveTo(cx, halfH - halfH * 0.72f)
                lineTo(cx + hw, halfH)
                lineTo(cx, halfH + halfH * 0.72f)
                lineTo(cx - hw, halfH)
                close()
            }
            val color = when (i % 3) {
                0 -> terracotta
                1 -> jade
                else -> ochre
            }
            drawPath(path = path, color = color)
        }
    }
}
