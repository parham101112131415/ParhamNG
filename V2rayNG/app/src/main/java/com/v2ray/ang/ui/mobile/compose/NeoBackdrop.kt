package com.v2ray.ang.ui.mobile.compose

import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * ParhamNG: the app's own backdrop — a near-black field with a blood-red glow that slowly
 * breathes and drifts, embers rising through it, and a red spark burst wherever the screen is
 * touched. Taps are watched on the initial pass and never consumed, so every control under it
 * still gets its click.
 */
private val EmberRed = Color(0xFFEE3A3A)
private val VoidBlack = Color(0xFF0B0B0F)
private val SparkCore = Color(0xFFFFE3E3)

private const val SPARK_LIFE_MS = 850L
private const val EMBER_COUNT = 26

private class TapSpark(val x: Float, val y: Float, val born: Long, val seed: Int)

@Composable
fun NeoBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val sparks = remember { mutableStateListOf<TapSpark>() }
    val clock = remember { mutableLongStateOf(SystemClock.uptimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            withFrameNanos { }
            val now = SystemClock.uptimeMillis()
            clock.longValue = now
            if (sparks.isNotEmpty()) {
                sparks.removeAll { now - it.born > SPARK_LIFE_MS }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.type == PointerEventType.Press) {
                            val change = event.changes.firstOrNull()
                            if (change != null) {
                                sparks.add(
                                    TapSpark(
                                        x = change.position.x,
                                        y = change.position.y,
                                        born = SystemClock.uptimeMillis(),
                                        seed = sparks.size * 37 + 11
                                    )
                                )
                            }
                        }
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawNeoBackdrop(clock.longValue)
        }
        content()
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawTapSparks(sparks, clock.longValue)
        }
    }
}

private fun DrawScope.drawNeoBackdrop(now: Long) {
    val t = now / 1000f
    val w = size.width
    val h = size.height
    val breathe = 0.5f + 0.5f * sin(t * 1.05f)

    drawRect(color = VoidBlack)

    // the glow that breathes and drifts behind everything
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                EmberRed.copy(alpha = 0.20f + 0.10f * breathe),
                EmberRed.copy(alpha = 0.06f + 0.03f * breathe),
                Color.Transparent
            ),
            center = Offset(w * (0.5f + 0.16f * cos(t * 0.21f)), h * (0.30f + 0.10f * sin(t * 0.29f))),
            radius = w.coerceAtLeast(h) * (0.62f + 0.05f * breathe)
        )
    )
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(EmberRed.copy(alpha = 0.10f + 0.05f * breathe), Color.Transparent),
            center = Offset(
                w * (0.85f - 0.12f * sin(t * 0.17f)),
                h * (0.85f - 0.08f * cos(t * 0.23f))
            ),
            radius = w * (0.55f + 0.04f * breathe)
        )
    )

    // embers drifting up through the dark
    for (i in 0 until EMBER_COUNT) {
        val laneX = ((i * 73) % 100) / 100f
        val speed = 9f + ((i * 31) % 13)
        val travel = (t * speed + i * 41f) % (h + 120f)
        val y = h + 40f - travel
        val sway = sin(t * 0.7f + i) * 14f
        val fade = (1f - y / (h + 40f)).coerceIn(0f, 1f)
        val radius = (1.1f + ((i * 17) % 10) / 10f * 1.4f) * density
        drawCircle(
            color = EmberRed.copy(alpha = 0.35f * fade),
            radius = radius,
            center = Offset(laneX * w + sway * density, y)
        )
    }
}

private fun DrawScope.drawTapSparks(sparks: List<TapSpark>, now: Long) {
    for (spark in sparks) {
        val life = ((now - spark.born).toFloat() / SPARK_LIFE_MS).coerceIn(0f, 1f)
        val fade = 1f - life
        val center = Offset(spark.x, spark.y)

        drawCircle(
            color = EmberRed.copy(alpha = 0.75f * fade),
            radius = (10f + 62f * life) * density,
            center = center,
            style = Stroke(width = (3.5f * fade + 0.6f) * density)
        )
        drawCircle(
            color = SparkCore.copy(alpha = 0.9f * fade),
            radius = (7f * fade + 1f) * density,
            center = center
        )
        for (ray in 0 until 8) {
            val angle = (PI / 4.0 * ray + spark.seed * 0.13).toFloat()
            val dx = cos(angle)
            val dy = sin(angle)
            val inner = (14f + 40f * life) * density
            val outer = (26f + 76f * life) * density
            drawLine(
                color = EmberRed.copy(alpha = 0.85f * fade),
                start = Offset(center.x + dx * inner, center.y + dy * inner),
                end = Offset(center.x + dx * outer, center.y + dy * outer),
                strokeWidth = (2.6f * fade + 0.4f) * density,
                cap = StrokeCap.Round
            )
        }
    }
}
