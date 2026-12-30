package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.CompanionAction
import com.example.data.model.CompanionType
import com.example.data.model.LiveVoiceState
import com.example.ui.theme.AmberWarm
import com.example.ui.theme.CoralRed
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.IndigoPulse
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.MintCare
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.RoseBlush
import com.example.ui.theme.SoftMagenta
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private data class OrbPalette(val primary: Color, val secondary: Color, val tertiary: Color)

private fun paletteFor(action: CompanionAction, companion: CompanionType): OrbPalette {
    val mayaBoost = companion == CompanionType.MAYA
    return when (action) {
        CompanionAction.SMILE -> if (mayaBoost) {
            OrbPalette(NeonCyan, ElectricViolet, SoftMagenta)
        } else {
            OrbPalette(NeonCyan, IndigoPulse, ElectricViolet)
        }
        CompanionAction.LAUGH -> OrbPalette(NeonCyan, SoftMagenta, AmberWarm)
        CompanionAction.BLUSH -> OrbPalette(RoseBlush, SoftMagenta, ElectricViolet)
        CompanionAction.LISTEN -> OrbPalette(NeonCyan, IndigoPulse, SoftMagenta)
        CompanionAction.CARE -> OrbPalette(MintCare, NeonCyan, ElectricViolet)
        CompanionAction.POUT -> OrbPalette(CoralRed.copy(alpha = 0.9f), SoftMagenta, ElectricViolet)
        CompanionAction.WAVE -> OrbPalette(NeonCyan, ElectricViolet, RoseBlush)
    }
}

@Composable
fun SwirlingVoiceOrb(
    action: CompanionAction,
    companion: CompanionType,
    modifier: Modifier = Modifier,
    size: Dp = 216.dp,
    isThinking: Boolean = false
) {
    val targetPalette = paletteFor(action, companion)
    val c1 by animateColorAsState(targetPalette.primary, tween(650), label = "orb_c1")
    val c2 by animateColorAsState(targetPalette.secondary, tween(650), label = "orb_c2")
    val c3 by animateColorAsState(targetPalette.tertiary, tween(650), label = "orb_c3")

    val speedMs = when {
        isThinking -> 2400
        action == CompanionAction.LAUGH -> 3400
        action == CompanionAction.WAVE -> 3800
        action == CompanionAction.LISTEN -> 4200
        else -> 5800
    }

    val transition = rememberInfiniteTransition(label = "swirling_orb")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(speedMs, easing = LinearEasing)),
        label = "orb_rotation"
    )
    val breathe by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            tween(if (isThinking) 900 else 2200, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "orb_breathe"
    )
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing)),
        label = "orb_phase"
    )

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val baseRadius = (minOf(this.size.width, this.size.height) * 0.36f) * breathe

            // Outer ambient aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        c2.copy(alpha = 0.38f),
                        c1.copy(alpha = 0.16f),
                        c3.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = baseRadius * 1.65f
                ),
                radius = baseRadius * 1.65f,
                center = center
            )

            // Deep translucent sphere core
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        c1.copy(alpha = 0.25f),
                        c2.copy(alpha = 0.42f),
                        MidnightNavy.copy(alpha = 0.92f)
                    ),
                    center = Offset(center.x - baseRadius * 0.25f, center.y - baseRadius * 0.25f),
                    radius = baseRadius * 1.2f
                ),
                radius = baseRadius,
                center = center
            )

            // Swirling neon ribbons inside orb
            rotate(rotation, pivot = center) {
                val ribbonPath = Path()
                for (i in 0..72) {
                    val t = i / 72f * (2f * PI).toFloat()
                    val r = baseRadius * (0.72f + 0.16f * sin(t * 2f + phase))
                    val x = center.x + r * cos(t)
                    val y = center.y + r * sin(t) * 0.62f
                    if (i == 0) ribbonPath.moveTo(x, y) else ribbonPath.lineTo(x, y)
                }
                drawPath(
                    path = ribbonPath,
                    brush = Brush.linearGradient(listOf(c1, c2, c3, c1)),
                    style = Stroke(width = baseRadius * 0.11f, cap = StrokeCap.Round),
                    alpha = 0.72f
                )
            }

            rotate(-rotation * 0.7f + 58f, pivot = center) {
                val ribbonPath2 = Path()
                for (i in 0..72) {
                    val t = i / 72f * (2f * PI).toFloat()
                    val r = baseRadius * (0.68f + 0.14f * cos(t * 3f - phase))
                    val x = center.x + r * cos(t)
                    val y = center.y + r * sin(t) * 0.56f
                    if (i == 0) ribbonPath2.moveTo(x, y) else ribbonPath2.lineTo(x, y)
                }
                drawPath(
                    path = ribbonPath2,
                    brush = Brush.linearGradient(listOf(c3, c1, c2)),
                    style = Stroke(width = baseRadius * 0.085f, cap = StrokeCap.Round),
                    alpha = 0.85f
                )
            }

            rotate(rotation * 0.45f - 36f, pivot = center) {
                val ribbonPath3 = Path()
                for (i in 0..72) {
                    val t = i / 72f * (2f * PI).toFloat()
                    val r = baseRadius * (0.54f + 0.14f * sin(t * 2f - phase * 1.4f))
                    val x = center.x + r * cos(t)
                    val y = center.y + r * sin(t) * 0.78f
                    if (i == 0) ribbonPath3.moveTo(x, y) else ribbonPath3.lineTo(x, y)
                }
                drawPath(
                    path = ribbonPath3,
                    brush = Brush.linearGradient(listOf(Color.White.copy(alpha = 0.9f), c1, c3)),
                    style = Stroke(width = baseRadius * 0.045f, cap = StrokeCap.Round),
                    alpha = 0.68f
                )
            }

            // Inner star-like energy core
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.85f),
                        c1.copy(alpha = 0.45f),
                        c3.copy(alpha = 0.18f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = baseRadius * 0.42f
                ),
                radius = baseRadius * 0.42f,
                center = center
            )

            // Crisp specular glass rim
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.52f),
                        c1.copy(alpha = 0.36f),
                        c3.copy(alpha = 0.25f),
                        Color.Transparent
                    ),
                    start = Offset(center.x - baseRadius, center.y - baseRadius),
                    end = Offset(center.x + baseRadius, center.y + baseRadius)
                ),
                radius = baseRadius,
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )
        }
    }
}

@Composable
fun WaveVoiceSphere(
    voiceState: LiveVoiceState,
    amplitude: Float,
    modifier: Modifier = Modifier,
    size: Dp = 248.dp
) {
    val transition = rememberInfiniteTransition(label = "voice_wave_sphere")
    val wavePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            tween(
                durationMillis = when (voiceState) {
                    LiveVoiceState.LISTENING -> 1400
                    LiveVoiceState.SPEAKING -> 1150
                    LiveVoiceState.THINKING -> 2000
                    else -> 3600
                },
                easing = LinearEasing
            )
        ),
        label = "wave_phase"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            tween(1200, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "sphere_pulse"
    )

    val effectiveAmp = when (voiceState) {
        LiveVoiceState.MUTED -> 0.08f
        LiveVoiceState.IDLE -> 0.16f
        LiveVoiceState.THINKING -> 0.32f
        LiveVoiceState.LISTENING -> (0.35f + amplitude * 0.65f).coerceIn(0.3f, 1f)
        LiveVoiceState.SPEAKING -> (0.48f + amplitude * 0.5f).coerceIn(0.42f, 1f)
    }

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val radius = minOf(this.size.width, this.size.height) * 0.37f *
                (if (voiceState == LiveVoiceState.MUTED) 0.97f else pulse)

            val glowA = if (voiceState == LiveVoiceState.MUTED) IndigoPulse else NeonCyan
            val glowB = if (voiceState == LiveVoiceState.MUTED) ElectricViolet.copy(alpha = 0.5f) else SoftMagenta

            // Outer nebula halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ElectricViolet.copy(alpha = 0.42f),
                        glowA.copy(alpha = 0.18f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius * 1.55f
                ),
                radius = radius * 1.55f,
                center = center
            )

            // Sphere body
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        glowA.copy(alpha = 0.18f),
                        ElectricViolet.copy(alpha = 0.28f),
                        MidnightNavy.copy(alpha = 0.92f)
                    ),
                    center = center,
                    radius = radius
                ),
                radius = radius,
                center = center
            )

            // Three overlapping translucent sine waves clipped softly inside sphere width
            val waveConfigs = listOf(
                Triple(glowA, 2.2f, 0f),
                Triple(ElectricViolet, 2.8f, 1.4f),
                Triple(glowB, 3.4f, 2.8f)
            )
            waveConfigs.forEachIndexed { idx, (color, freq, offset) ->
                val path = Path()
                val steps = 80
                for (i in 0..steps) {
                    val normX = (i.toFloat() / steps) * 2f - 1f // -1..1
                    val envelope = (1f - normX * normX).coerceAtLeast(0f) // taper cleanly at sphere edges
                    val x = center.x + normX * radius * 0.95f
                    val yOffset = sin(normX * freq * PI.toFloat() + wavePhase + offset) *
                        (radius * 0.34f * effectiveAmp * envelope)
                    val y = center.y + yOffset
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(
                    path = path,
                    color = color.copy(alpha = 0.72f - idx * 0.1f),
                    style = Stroke(width = (3.5f - idx * 0.5f).dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Glass rim ring
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        NeonCyan.copy(alpha = 0.72f),
                        ElectricViolet.copy(alpha = 0.58f),
                        SoftMagenta.copy(alpha = 0.64f)
                    )
                ),
                radius = radius,
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )
        }
    }
}

@Composable
fun AudioEqualizerBars(
    voiceState: LiveVoiceState,
    amplitude: Float,
    modifier: Modifier = Modifier,
    barCount: Int = 21
) {
    val transition = rememberInfiniteTransition(label = "eq_bars")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing)),
        label = "eq_phase"
    )

    val activeMultiplier = when (voiceState) {
        LiveVoiceState.MUTED -> 0.12f
        LiveVoiceState.IDLE -> 0.22f
        LiveVoiceState.THINKING -> 0.48f
        LiveVoiceState.LISTENING -> (0.45f + amplitude * 0.6f).coerceIn(0.4f, 1f)
        LiveVoiceState.SPEAKING -> (0.65f + amplitude * 0.35f).coerceIn(0.6f, 1f)
    }

    Row(
        modifier = modifier.height(34.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0 until barCount) {
            val centerDist = 1f - abs(i - barCount / 2f) / (barCount / 2f)
            val wave = 0.35f + 0.65f * abs(sin(phase + i * 0.55f))
            val barFraction = (wave * centerDist * activeMultiplier).coerceIn(0.14f, 1f)

            Canvas(
                modifier = Modifier
                    .size(width = 4.dp, height = 34.dp)
            ) {
                val h = size.height * barFraction
                val top = (size.height - h) / 2f
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(NeonCyan, ElectricViolet, SoftMagenta)
                    ),
                    topLeft = Offset(0f, top),
                    size = Size(size.width, h),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    alpha = if (voiceState == LiveVoiceState.MUTED) 0.4f else 0.92f
                )
            }
        }
    }
}
