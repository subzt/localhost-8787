package dev.periy.bridge.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.periy.bridge.music.Loudness
import dev.periy.bridge.music.PhonePlayer

/** Drawn outside the player panel's clip so its waveform has protected room above the shelf. */
@Composable
internal fun MiniPlayerTimeline(
    surfaceColor: androidx.compose.ui.graphics.Color,
    env: ByteArray?,
    state: PhonePlayer.State,
    tick: State<Long>,
    seek: State<Float?>,
    widthPx: Float,
    bounds: () -> Rect,
    visibility: () -> Float,
    modifier: Modifier,
) {
    val nc = Nm.c
    val density = LocalDensity.current
    val live = rememberUpdatedState(state)
    val seeking by remember(seek) { derivedStateOf { seek.value != null } }
    val reveal = animateFloatAsState(if (seeking) 1f else 0f, tween(180, easing = FastOutSlowInEasing), label = "mini-waveform")
    val pitch = with(density) { 2.5.dp.toPx() }
    val inset = with(density) { 12.dp.toPx() }
    val count = ((widthPx - inset * 2) / pitch).toInt().coerceAtLeast(8)
    // Identical aggregation and dynamic range to WaveSeek in the full player.
    val bars = remember(env, count) { spreadBars(Loudness.bars(env, count, average = true)) }
    val text = rememberTextMeasurer()
    val labelStyle = TextStyle(fontFamily = MusicType, fontSize = 11.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum")
    Box(modifier.drawBehind {
        val alpha = visibility().coerceIn(0f, 1f)
        if (alpha <= 0.001f) return@drawBehind
        tick.value
        val r = bounds()
        val left = r.left + inset
        val width = (r.width - inset * 2).coerceAtLeast(1f)
        val s = live.value
        val length = s.durationMs.takeIf { it > 0 } ?: s.current?.durationMs ?: 0L
        val fraction = (seek.value ?: if (length > 0) s.positionNow().toFloat() / length else 0f).coerceIn(0f, 1f)
        val grow = reveal.value
        // Until analysis is ready, retain an honest timeline instead of inventing a waveform.
        val morph = if (env == null || env.isEmpty()) 0f else grow
        val thin = 1.5.dp.toPx()
        val cy = r.top + 6.dp.toPx() - 18.dp.toPx() * morph
        val playedX = left + width * fraction
        if (grow > 0f) {
            val room = 54.dp.toPx() * grow
            drawRect(surfaceColor.copy(alpha = grow * alpha), Offset(r.left, r.top - room), Size(r.width, room + 10.dp.toPx()))
        }
        fun line(played: Boolean) {
            val color = nc.onSurface.copy(alpha = (if (played) 0.7f else 0.16f) * alpha)
            if (morph < 1f) drawRoundRect(color.copy(alpha = color.alpha * (1f - morph)),
                Offset(left, cy - thin / 2), Size(width, thin), CornerRadius(thin / 2))
            if (morph > 0f) {
                val barWidth = pitch * 0.54f
                val gap = (width - barWidth * bars.size) / (bars.size + 1)
                bars.forEachIndexed { i, level ->
                    val height = thin + (32.dp.toPx() - thin) * level * morph
                    drawRoundRect(color.copy(alpha = color.alpha * morph),
                        Offset(left + gap + i * (barWidth + gap), cy - height / 2), Size(barWidth, height), CornerRadius(barWidth / 2))
                }
            }
        }
        clipRect(left = playedX) { line(played = false) }
        clipRect(right = playedX) { line(played = true) }
        if (grow > 0f && length > 0) {
            val cursorHeight = 6.dp.toPx() + 28.dp.toPx() * morph
            drawLine(nc.onSurface.copy(alpha = grow * alpha), Offset(playedX, cy - cursorHeight / 2), Offset(playedX, cy + cursorHeight / 2), thin)
            val label = text.measure(miniClock((fraction * length).toLong()) + " / " + miniClock(length),
                labelStyle.copy(color = nc.onSurface.copy(alpha = grow * alpha)))
            val x = (playedX - label.size.width / 2f).coerceIn(left, (left + width - label.size.width).coerceAtLeast(left))
            drawText(label, topLeft = Offset(x, r.top - 50.dp.toPx()))
        }
    })
}

private fun miniClock(ms: Long): String {
    val seconds = (ms / 1000).coerceAtLeast(0)
    return if (seconds >= 3600) "%d:%02d:%02d".format(seconds / 3600, seconds / 60 % 60, seconds % 60)
    else "%02d:%02d".format(seconds / 60, seconds % 60)
}
