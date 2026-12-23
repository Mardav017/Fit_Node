package com.example.ui.components

import android.app.ActivityManager
import android.content.Context
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.ui.theme.DropsetCyan
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class OrbitalParticle(
    val baseRadiusFrac: Float,
    val baseAngle: Float,
    val angularVelocity: Float,
    val radialDriftSpeed: Float,
    val radialPhase: Float,
    val eccentricity: Float,
    val sizeDp: Float,
    val depthAlpha: Float,
    val isSecondaryTint: Boolean
)

/**
 * Checks Android reduced-motion and power/performance settings so the decorative
 * gravity field gracefully degrades or pauses when appropriate.
 */
@Composable
fun rememberGravityMotionTier(): GravityMotionTier {
    val context = LocalContext.current
    return remember(context) {
        val animScale = try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
        } catch (_: Exception) {
            1f
        }
        val powerSave = try {
            (context.getSystemService(Context.POWER_SERVICE) as? PowerManager)?.isPowerSaveMode == true
        } catch (_: Exception) {
            false
        }
        val lowRam = try {
            (context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager)?.isLowRamDevice == true
        } catch (_: Exception) {
            false
        }
        when {
            animScale == 0f || powerSave -> GravityMotionTier.STATIC
            lowRam -> GravityMotionTier.REDUCED
            else -> GravityMotionTier.FULL
        }
    }
}

enum class GravityMotionTier { FULL, REDUCED, STATIC }

/**
 * Lightweight, theme-matched gravitational particle field.
 * Pure passive Canvas layer: never intercepts touches, scrolling, or accessibility focus.
 * Automatically stops its coroutine frame loop on unmount and honors reduced-motion settings.
 */
@Composable
fun GravityFieldBackground(
    modifier: Modifier = Modifier,
    focalOffsetX: Float = 0.78f,
    focalOffsetY: Float = 0.20f,
    intensity: Float = 1f
) {
    val motionTier = rememberGravityMotionTier()
    val primaryColor = MaterialTheme.colorScheme.primary
    val surfaceBg = MaterialTheme.colorScheme.background
    val isDark = surfaceBg.luminance() < 0.5f

    val particleCount = when (motionTier) {
        GravityMotionTier.FULL -> 28
        GravityMotionTier.REDUCED -> 14
        GravityMotionTier.STATIC -> 12
    }

    // Deterministic seeded particle set so layout never flickers across recompositions
    val particles = remember(particleCount) {
        List(particleCount) { i ->
            val t = i.toFloat() / particleCount.toFloat()
            val goldenAngle = (i * 2.399963f) % (2f * PI.toFloat())
            OrbitalParticle(
                baseRadiusFrac = 0.14f + (t * 0.72f),
                baseAngle = goldenAngle,
                angularVelocity = (0.14f + (1f - t) * 0.28f) * if (i % 5 == 0) -0.75f else 1f,
                radialDriftSpeed = 0.35f + (i % 4) * 0.14f,
                radialPhase = i * 1.13f,
                eccentricity = 0.72f + (i % 3) * 0.11f,
                sizeDp = 1.6f + (i % 4) * 0.85f,
                depthAlpha = 0.22f + ((i * 7) % 10) * 0.055f,
                isSecondaryTint = i % 4 == 0
            )
        }
    }

    var elapsedSec by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(motionTier) {
        if (motionTier == GravityMotionTier.STATIC) return@LaunchedEffect
        var lastNanos = 0L
        val speedScale = if (motionTier == GravityMotionTier.REDUCED) 0.55f else 1f
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    elapsedSec += dt * speedScale
                }
                lastNanos = frameNanos
            }
        }
    }

    val themeAlphaScale = (if (isDark) 1.0f else 0.78f) * intensity.coerceIn(0.3f, 1.3f)

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val maxDim = maxOf(w, h)
        val cx = w * focalOffsetX
        val cy = h * focalOffsetY
        val center = Offset(cx, cy)

        // Subtle gravitational distortion aura around the focal orb
        val wellRadius = maxDim * 0.42f
        val pulse = if (motionTier == GravityMotionTier.STATIC) 1f else 1f + 0.045f * sin(elapsedSec * 0.85f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    primaryColor.copy(alpha = 0.14f * themeAlphaScale),
                    primaryColor.copy(alpha = 0.05f * themeAlphaScale),
                    Color.Transparent
                ),
                center = center,
                radius = wellRadius * pulse
            ),
            radius = wellRadius * pulse,
            center = center
        )

        // Secondary deep cyan counter-well on opposite corner for spatial depth
        val counterCenter = Offset(w * (1f - focalOffsetX * 0.85f), h * 0.84f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    DropsetCyan.copy(alpha = 0.06f * themeAlphaScale),
                    Color.Transparent
                ),
                center = counterCenter,
                radius = maxDim * 0.34f
            ),
            radius = maxDim * 0.34f,
            center = counterCenter
        )

        // Subtle concentric gravity rings
        val ringFracs = floatArrayOf(0.11f, 0.21f, 0.34f)
        ringFracs.forEachIndexed { idx, frac ->
            val r = maxDim * frac * (1f + 0.015f * sin(elapsedSec * 0.6f + idx))
            drawCircle(
                color = primaryColor.copy(alpha = (0.09f - idx * 0.022f).coerceAtLeast(0.02f) * themeAlphaScale),
                radius = r,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
        }

        // Core gravitational singularity orb
        drawCircle(
            color = primaryColor.copy(alpha = 0.32f * themeAlphaScale),
            radius = 5.dp.toPx() * pulse,
            center = center
        )
        drawCircle(
            color = primaryColor.copy(alpha = 0.12f * themeAlphaScale),
            radius = 16.dp.toPx() * pulse,
            center = center
        )

        // Orbiting & gravitationally drawn particles
        val strokePx = 0.8.dp.toPx()
        particles.forEach { p ->
            // Gentle inward gravitational breathing cycle
            val radialOsc = 0.84f + 0.16f * sin(elapsedSec * p.radialDriftSpeed + p.radialPhase)
            val orbitRadius = maxDim * 0.56f * p.baseRadiusFrac * radialOsc
            // Faster orbital velocity closer to the well (Kepler-like feel)
            val angle = p.baseAngle + elapsedSec * p.angularVelocity * (1.25f - 0.4f * radialOsc)

            val px = cx + cos(angle) * orbitRadius
            val py = cy + sin(angle) * orbitRadius * p.eccentricity
            val pos = Offset(px, py)

            // Skip off-screen particles cheaply
            if (px < -24f || px > w + 24f || py < -24f || py > h + 24f) return@forEach

            val tint = if (p.isSecondaryTint) DropsetCyan else primaryColor
            // Brighten slightly when pulled closer to the gravity well
            val proximityBoost = (1.15f - p.baseRadiusFrac * 0.45f).coerceIn(0.6f, 1.2f)
            val alpha = (p.depthAlpha * proximityBoost * themeAlphaScale).coerceIn(0.06f, 0.65f)
            val radiusPx = p.sizeDp.dp.toPx() * (0.85f + 0.2f * (1f - radialOsc))

            // Faint gravitational pull filament for inner-orbit particles
            if (p.baseRadiusFrac < 0.34f) {
                drawLine(
                    color = tint.copy(alpha = alpha * 0.22f),
                    start = center,
                    end = pos,
                    strokeWidth = strokePx
                )
            }

            // Soft particle halo
            drawCircle(
                color = tint.copy(alpha = alpha * 0.30f),
                radius = radiusPx * 2.4f,
                center = pos
            )
            // Crisp particle core
            drawCircle(
                color = tint.copy(alpha = alpha),
                radius = radiusPx,
                center = pos
            )
        }
    }
}
