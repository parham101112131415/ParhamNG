package com.v2ray.ang.ui.mobile.compose

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
 * ParhamNG: Apple's Liquid Glass, the real optical effect.
 *
 * The rounding is applied to the effect itself, not to a wrapper: the same [Shape] goes into
 * `drawBackdrop`, so the sampled background, the lens refraction, the blur and the tint are all
 * drawn *inside* the rounded shape. Nothing rectangular is ever painted behind the glass — no clip
 * container, no border, no shadow — which is exactly what used to leave sharp corners cutting into
 * the animated background.
 *
 * Performance rules this file is built around:
 *  - glass only on the control layer (bottom bar, round buttons, floating menus), never on lists;
 *  - one [LayerBackdrop] per screen, shared through [LocalGlassBackdrop];
 *  - blur stays at 2 dp; the lens and vibrancy do the visual work;
 *  - below Android 13 (no AGSL RuntimeShader) it degrades to a plain translucent surface.
 */
val LocalGlassBackdrop = compositionLocalOf<LayerBackdrop?> { null }

val GlassCapsuleShape = RoundedCornerShape(percent = 50)
val GlassPanelShape = RoundedCornerShape(24.dp)

/** True when the device can run the lens shader at all. */
val glassSupported: Boolean
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

/**
 * A glass control: [shape] is applied to the backdrop draw itself, so corners are round everywhere
 * and no rectangle shows through. Falls back to [fallbackColor] when the shader is unavailable.
 */
fun Modifier.glassControl(
    backdrop: LayerBackdrop?,
    shape: Shape = GlassCapsuleShape,
    tintAlpha: Float = 0.14f,
    fallbackColor: Color = Color(0xFF1A1113),
    blurRadius: Dp = 2.dp,
    lensDepth: Dp = 12.dp,
    lensCurve: Dp = 24.dp
): Modifier = if (backdrop != null && glassSupported) {
    drawBackdrop(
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
} else {
    clip(shape).background(fallbackColor)
}

/** Capsule glass — the bottom bar and round buttons. */
fun Modifier.glassCapsule(
    backdrop: LayerBackdrop?,
    tintAlpha: Float = 0.14f,
    fallbackColor: Color = Color(0xFF1A1113)
): Modifier = glassControl(
    backdrop = backdrop,
    shape = GlassCapsuleShape,
    tintAlpha = tintAlpha,
    fallbackColor = fallbackColor,
    blurRadius = 2.dp,
    lensDepth = 12.dp,
    lensCurve = 24.dp
)

/** Panel glass — floating sheets and menus, never list rows. */
fun Modifier.glassPanel(
    backdrop: LayerBackdrop?,
    shape: Shape = GlassPanelShape,
    tintAlpha: Float = 0.12f,
    fallbackColor: Color = Color(0xFF17131A)
): Modifier = glassControl(
    backdrop = backdrop,
    shape = shape,
    tintAlpha = tintAlpha,
    fallbackColor = fallbackColor,
    blurRadius = 3.dp,
    lensDepth = 16.dp,
    lensCurve = 32.dp
)