package com.yudot.ai

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

@Composable
fun AiOrb(state: AiState, lowPower: Boolean) {
    val color by animateColorAsState(when (state) {
        AiState.Success -> Color(0xFF3DFFA0); AiState.Off -> Color.Gray; else -> Cyan
    }, label = "color")
    val phase = remember { Animatable(0f) }
    val moving = state != AiState.Off && !lowPower
    LaunchedEffect(state, lowPower) {
        phase.snapTo(0f)
        if (moving) phase.animateTo(1f, infiniteRepeatable(tween(
            when (state) { AiState.Listening -> 600; AiState.Processing -> 900; else -> 2400 }, easing = LinearEasing)))
    }
    Canvas(Modifier.size(170.dp)) {
        val wave = kotlin.math.sin(phase.value * 2 * Math.PI).toFloat()
        val amount = if (state == AiState.Listening) .14f else .06f
        val r = size.minDimension * .36f * (1 + wave * amount)
        drawCircle(color.copy(alpha = .10f), r * 1.2f)
        drawCircle(color.copy(alpha = .22f), r * .65f)
        drawCircle(color, r, style = Stroke(3.dp.toPx()))
        val start = if (state == AiState.Processing) phase.value * 360 else -90f
        repeat(3) {
            drawArc(Electric, start + it * 120, 55f, false, style = Stroke(9.dp.toPx()))
        }
    }
}
