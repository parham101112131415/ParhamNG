package com.v2ray.ang.ui.mobile.compose

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy

/**
 * ParhamNG: Apple's Liquid Glass, the real thing — the backdrop behind the element is recorded to
 * a texture and bent per pixel by a signed-distance-field lens, with vibrancy and a white specular
 * tint on top. The stack is the one the library's own catalog components use:
 *
 *  - capsule (buttons, bars): vibrancy → blur 2 dp → lens(12 dp, 24 dp)
 *  - card / panel (26 dp):    vibrancy → blur 4 dp → lens(16 dp, 32 dp)
 *
 * One backdrop per screen: [LocalGlassBackdrop] carries it down to every control, so all glass on
 * the screen samples the same recording. On devices without the AGSL shader the library degrades
 * to blur + vibrancy rather than crashing.
 */
val LocalGlassBackdrop = compositionLocalOf<LayerBackdrop?> { null }

val GlassCardShape = RoundedCornerShape(26.dp)
val GlassCapsuleShape = RoundedCornerShape(percent = 50)

/** Card / panel glass — the one the config rows and sheets wear. */
fun Modifier.liquidGlassCard(
    backdrop: LayerBackdrop,
    shape: Shape = GlassCardShape,
    tintAlpha: Float = 0.12f
): Modifier = liquidGlass(backdrop, shape, tintAlpha, blurRadius = 4.dp, lensDepth = 16.dp, lensCurve = 32.dp)

/** Capsule glass — buttons and bars. */
fun Modifier.liquidGlassCapsule(
    backdrop: LayerBackdrop,
    shape: Shape = GlassCapsuleShape,
    tintAlpha: Float = 0.14f
): Modifier = liquidGlass(backdrop, shape, tintAlpha, blurRadius = 2.dp, lensDepth = 12.dp, lensCurve = 24.dp)

/**
 * Row glass — the config list wears this. Vibrancy and blur only: the frosted look without the
 * refracting lens, which is what made a long list stutter. Cheap enough for every row on screen.
 */
fun Modifier.liquidGlassRow(
    backdrop: LayerBackdrop,
    shape: Shape = RoundedCornerShape(22.dp),
    tintAlpha: Float = 0.10f,
    blurRadius: Dp = 6.dp
): Modifier = drawBackdrop(
    backdrop = backdrop,
    shape = { shape },
    effects = {
        vibrancy()
        blur(blurRadius.toPx())
    },
    onDrawSurface = {
        drawRect(Color.White.copy(alpha = tintAlpha))
    }
)

fun Modifier.liquidGlass(
    backdrop: LayerBackdrop,
    shape: Shape,
    tintAlpha: Float = 0.12f,
    blurRadius: Dp = 4.dp,
    lensDepth: Dp = 16.dp,
    lensCurve: Dp = 32.dp
): Modifier = drawBackdrop(
    backdrop = backdrop,
    shape = { shape },
    effects = {
        vibrancy()
        blur(blurRadius.toPx())
        lens(lensDepth.toPx(), lensCurve.toPx())
    },
    onDrawSurface = {
        drawRect(Color.White.copy(alpha = tintAlpha))
    }
)