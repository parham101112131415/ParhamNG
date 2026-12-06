package com.v2ray.ang.ui.mobile.compose

import android.os.SystemClock
import androidx.compose.animation.core.CubicBezierEasing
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import kotlin.random.Random

/**
 * ParhamNG: the app's own backdrop — a near-black field with a blood-red glow that slowly
 * breathes and drifts, and a burst of nine sparks wherever the screen is touched.
 *
 * The burst is the click-spark effect Parham asked for: nine particles around the tap point,
 * each flying 28–70 dp outwards and fading as it shrinks, every one carrying a radial gradient
 * from a white-hot core through orange-red to transparent blood-red. Taps are read on the initial
 * pass and never consumed, so every control under the backdrop still gets its own click.
 *
 * The glow is deliberately cheap: while no burst is running it is redrawn about 15 times a
 * second, so swiping between the config tabs stays smooth.
 */
private val BloodRed = Color(0xFFEE3A3A)
private val SparkMid = Color(0xFFFF6E50)
private val VoidBlack = Color(0xFF0B0B0F)

private const val SPARK_LIFE_MS = 550L
private const val SPARK_COUNT = 9
private const val VEIN_COUNT = 3
private const val EMBER_COUNT = 26
private const val IDLE_STEP_MS = 400L
private const val BURST_STEP_MS = 16L

private val SparkEase = CubicBezierEasing(0.1f, 0.7f, 0.3f, 1f)

private class TapSpark(val x: Float, val y: Float, val born: Long, val dx: Float, val dy: Float)

@Composable
fun NeoBackdrop(
    modifier: Modifier = Modifier,
    backdrop: LayerBackdrop? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val sparks = remember { mutableStateListOf<TapSpark>() }
    val clock = remember { mutableLongStateOf(SystemClock.uptimeMillis()) }

    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameNanos { }
            val now = SystemClock.uptimeMillis()
            val bursting = sparks.isNotEmpty()
            val step = if (bursting) BURST_STEP_MS else IDLE_STEP_MS
            if (now - last >= step) {
                last = now
                clock.longValue = now
            }
            if (bursting) {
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
                                val born = SystemClock.uptimeMillis()
                                for (i in 0 until SPARK_COUNT) {
                                    val angle =
                                        (2.0 * PI * i / SPARK_COUNT) + Random.nextDouble() * 0.5
                                    val distance = 28f + Random.nextFloat() * 42f
                                    sparks.add(
                                        TapSpark(
                                            x = change.position.x,
                                            y = change.position.y,
                                            born = born,
                                            dx = (cos(angle) * distance).toFloat(),
                                            dy = (sin(angle) * distance).toFloat()
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier)
        ) {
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
                BloodRed.copy(alpha = 0.26f + 0.12f * breathe),
                BloodRed.copy(alpha = 0.09f + 0.05f * breathe),
                Color.Transparent
            ),
            center = Offset(w * (0.5f + 0.16f * cos(t * 0.21f)), h * (0.30f + 0.10f * sin(t * 0.29f))),
            radius = w.coerceAtLeast(h) * (0.62f + 0.05f * breathe)
        )
    )
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(BloodRed.copy(alpha = 0.09f + 0.04f * breathe), Color.Transparent),
            center = Offset(
                w * (0.85f - 0.12f * sin(t * 0.17f)),
                h * (0.85f - 0.08f * cos(t * 0.23f))
            ),
            radius = w * (0.55f + 0.04f * breathe)
        )
    )

    // ParhamNG: molten veins creeping through the black — three slow sine paths, no allocations
    // beyond the path objects themselves, so the effect stays cheap.
    for (i in 0 until VEIN_COUNT) {
        val phase = i * 1.9f
        val baseY = h * (0.18f + 0.26f * i)
        val path = Path()
        var x = -20f
        path.moveTo(x, baseY)
        while (x < w + 20f) {
            x += 26f
            val y = baseY +
                sin(x / (90f + i * 40f) + t * (0.22f + 0.05f * i) + phase) * (18f + i * 7f) +
                sin(x / 33f + t * 0.4f + phase) * 3.5f
            path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = BloodRed.copy(alpha = 0.10f + 0.05f * sin(t * 0.6f + phase).coerceAtLeast(0f)),
            style = Stroke(width = (1.1f + i * 0.5f) * density)
        )
    }

    // embers drifting up through the dark
    for (i in 0 until EMBER_COUNT) {
        val laneX = ((i * 73) % 100) / 100f
        val speed = 9f + ((i * 31) % 13)
        val travel = (t * speed + i * 41f) % (h + 120f)
        val y = h + 40f - travel
        val sway = sin(t * 0.7f + i) * 14f
        val fade = (1f - y / (h + 40f)).coerceIn(0f, 1f)
        val radius = (1.1f + ((i * 17) % 10) / 10f * 1.1f) * density
        drawCircle(
            color = BloodRed.copy(alpha = 0.30f * fade),
            radius = radius,
            center = Offset(laneX * w + sway * density, y)
        )
    }
}

private fun DrawScope.drawTapSparks(sparks: List<TapSpark>, now: Long) {
    for (spark in sparks) {
        val life = ((now - spark.born).toFloat() / SPARK_LIFE_MS).coerceIn(0f, 1f)
        val eased = SparkEase.transform(life)
        val fade = 1f - eased
        if (fade <= 0.02f) continue

        val scale = 1f - 0.85f * eased
        val radius = 3f * scale * density
        if (radius < 0.3f) continue

        val center = Offset(
            spark.x + spark.dx * eased * density,
            spark.y + spark.dy * eased * density
        )
        // white-hot core, orange-red middle, transparent blood-red edge
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White, SparkMid.copy(alpha = 0.95f), BloodRed.copy(alpha = 0f)),
                center = center,
                radius = radius
            ),
            radius = radius,
            center = center,
            alpha = fade
        )
    }
}
