package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MuscleImpactEntry
import com.example.domain.AnalyticsEngine
import com.example.domain.TrackedMuscle
import com.example.ui.theme.DropsetCyan
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WarmupAmber
import kotlin.math.hypot
import kotlin.math.min

enum class BodyViewMode(val label: String) {
    FRONT("Front"),
    BACK("Back"),
    BOTH("Front & Back")
}

private data class MuscleHitZone(
    val muscle: TrackedMuscle,
    val nx: Float, // normalized 0..1 within figure width
    val ny: Float, // normalized 0..1 within figure height
    val rx: Float,
    val ry: Float
)

private val FRONT_HIT_ZONES = listOf(
    MuscleHitZone(TrackedMuscle.TRAPS, 0.50f, 0.175f, 0.16f, 0.045f),
    MuscleHitZone(TrackedMuscle.FRONT_DELTS, 0.29f, 0.215f, 0.085f, 0.055f),
    MuscleHitZone(TrackedMuscle.FRONT_DELTS, 0.71f, 0.215f, 0.085f, 0.055f),
    MuscleHitZone(TrackedMuscle.SIDE_DELTS, 0.22f, 0.225f, 0.065f, 0.055f),
    MuscleHitZone(TrackedMuscle.SIDE_DELTS, 0.78f, 0.225f, 0.065f, 0.055f),
    MuscleHitZone(TrackedMuscle.CHEST, 0.50f, 0.255f, 0.18f, 0.065f),
    MuscleHitZone(TrackedMuscle.BICEPS, 0.22f, 0.325f, 0.075f, 0.07f),
    MuscleHitZone(TrackedMuscle.BICEPS, 0.78f, 0.325f, 0.075f, 0.07f),
    MuscleHitZone(TrackedMuscle.FOREARMS, 0.17f, 0.445f, 0.07f, 0.085f),
    MuscleHitZone(TrackedMuscle.FOREARMS, 0.83f, 0.445f, 0.07f, 0.085f),
    MuscleHitZone(TrackedMuscle.ABS, 0.50f, 0.395f, 0.085f, 0.10f),
    MuscleHitZone(TrackedMuscle.OBLIQUES, 0.37f, 0.40f, 0.065f, 0.085f),
    MuscleHitZone(TrackedMuscle.OBLIQUES, 0.63f, 0.40f, 0.065f, 0.085f),
    MuscleHitZone(TrackedMuscle.QUADS, 0.40f, 0.615f, 0.095f, 0.135f),
    MuscleHitZone(TrackedMuscle.QUADS, 0.60f, 0.615f, 0.095f, 0.135f),
    MuscleHitZone(TrackedMuscle.CALVES, 0.40f, 0.825f, 0.075f, 0.105f),
    MuscleHitZone(TrackedMuscle.CALVES, 0.60f, 0.825f, 0.075f, 0.105f)
)

private val BACK_HIT_ZONES = listOf(
    MuscleHitZone(TrackedMuscle.TRAPS, 0.50f, 0.195f, 0.145f, 0.065f),
    MuscleHitZone(TrackedMuscle.REAR_DELTS, 0.28f, 0.22f, 0.075f, 0.05f),
    MuscleHitZone(TrackedMuscle.REAR_DELTS, 0.72f, 0.22f, 0.075f, 0.05f),
    MuscleHitZone(TrackedMuscle.SIDE_DELTS, 0.215f, 0.23f, 0.055f, 0.05f),
    MuscleHitZone(TrackedMuscle.SIDE_DELTS, 0.785f, 0.23f, 0.055f, 0.05f),
    MuscleHitZone(TrackedMuscle.UPPER_BACK, 0.50f, 0.275f, 0.13f, 0.065f),
    MuscleHitZone(TrackedMuscle.LATS, 0.35f, 0.335f, 0.095f, 0.085f),
    MuscleHitZone(TrackedMuscle.LATS, 0.65f, 0.335f, 0.095f, 0.085f),
    MuscleHitZone(TrackedMuscle.LOWER_BACK, 0.50f, 0.415f, 0.11f, 0.065f),
    MuscleHitZone(TrackedMuscle.TRICEPS, 0.22f, 0.325f, 0.075f, 0.07f),
    MuscleHitZone(TrackedMuscle.TRICEPS, 0.78f, 0.325f, 0.075f, 0.07f),
    MuscleHitZone(TrackedMuscle.FOREARMS, 0.17f, 0.445f, 0.07f, 0.085f),
    MuscleHitZone(TrackedMuscle.FOREARMS, 0.83f, 0.445f, 0.07f, 0.085f),
    MuscleHitZone(TrackedMuscle.GLUTES, 0.41f, 0.515f, 0.095f, 0.075f),
    MuscleHitZone(TrackedMuscle.GLUTES, 0.59f, 0.515f, 0.095f, 0.075f),
    MuscleHitZone(TrackedMuscle.HAMSTRINGS, 0.40f, 0.655f, 0.09f, 0.115f),
    MuscleHitZone(TrackedMuscle.HAMSTRINGS, 0.60f, 0.655f, 0.09f, 0.115f),
    MuscleHitZone(TrackedMuscle.CALVES, 0.40f, 0.825f, 0.075f, 0.105f),
    MuscleHitZone(TrackedMuscle.CALVES, 0.60f, 0.825f, 0.075f, 0.105f)
)

/**
 * Full interactive post-workout / historical / weekly Muscle Impact Panel:
 * - Front / Back / Both switcher
 * - Interactive sculpted vector human anatomy diagrams with glow heatmap
 * - Tap-to-inspect muscle detail card (impact score, sets, primary/secondary, exercises)
 * - Ranked Muscle Impact Breakdown list synced with diagram highlight
 */
@Composable
fun InteractiveMuscleImpactPanel(
    impacts: List<MuscleImpactEntry>,
    unit: String,
    modifier: Modifier = Modifier,
    title: String = "MUSCLE IMPACT MAP",
    defaultViewMode: BodyViewMode = BodyViewMode.BOTH,
    showRankedList: Boolean = true,
    diagramHeight: Dp = 270.dp
) {
    val impactByMuscle = remember(impacts) {
        impacts.mapNotNull { entry ->
            TrackedMuscle.fromId(entry.muscleId)?.let { it to entry }
        }.toMap()
    }

    var viewMode by remember { mutableStateOf(defaultViewMode) }
    var selectedMuscle by remember(impacts) {
        mutableStateOf(
            impacts.firstOrNull()?.let { TrackedMuscle.fromId(it.muscleId) }
        )
    }

    val selectedEntry = selectedMuscle?.let { impactByMuscle[it] }

    FitNodePanel(modifier = modifier.fillMaxWidth(), contentPadding = 16.dp) {
        // Header + View Mode Switcher
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                BodyViewMode.entries.forEach { mode ->
                    val active = viewMode == mode
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .clickable { viewMode = mode }
                            .testTag("body_view_${mode.name.lowercase()}")
                    ) {
                        Text(
                            text = if (mode == BodyViewMode.BOTH) "Both" else mode.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Anatomical Front / Back Diagram(s)
        when (viewMode) {
            BodyViewMode.FRONT -> {
                AnatomyFigureCanvas(
                    isFront = true,
                    impactByMuscle = impactByMuscle,
                    selectedMuscle = selectedMuscle,
                    onSelectMuscle = { selectedMuscle = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(diagramHeight)
                )
            }
            BodyViewMode.BACK -> {
                AnatomyFigureCanvas(
                    isFront = false,
                    impactByMuscle = impactByMuscle,
                    selectedMuscle = selectedMuscle,
                    onSelectMuscle = { selectedMuscle = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(diagramHeight)
                )
            }
            BodyViewMode.BOTH -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AnatomyFigureCanvas(
                            isFront = true,
                            impactByMuscle = impactByMuscle,
                            selectedMuscle = selectedMuscle,
                            onSelectMuscle = { selectedMuscle = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(diagramHeight)
                        )
                        Text(
                            "FRONT",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AnatomyFigureCanvas(
                            isFront = false,
                            impactByMuscle = impactByMuscle,
                            selectedMuscle = selectedMuscle,
                            onSelectMuscle = { selectedMuscle = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(diagramHeight)
                        )
                        Text(
                            "BACK",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Intensity Legend
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendDot(MaterialTheme.colorScheme.surfaceVariant, "Rested")
            Spacer(Modifier.width(12.dp))
            LegendDot(DropsetCyan, "Light")
            Spacer(Modifier.width(12.dp))
            LegendDot(WarmupAmber, "Moderate")
            Spacer(Modifier.width(12.dp))
            LegendDot(MaterialTheme.colorScheme.primary, "High")
        }

        // Interactive Selected Muscle Detail Inspector
        Spacer(Modifier.height(12.dp))
        selectedMuscle?.let { muscle ->
            SelectedMuscleDetailBox(
                muscle = muscle,
                entry = selectedEntry,
                unit = unit
            )
        } ?: Text(
            text = "Tap any muscle region on the diagram to inspect its engagement details.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Ranked Muscle Impact Breakdown List
        if (showRankedList && impacts.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Text(
                text = "MUSCLE IMPACT BREAKDOWN",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                impacts.forEach { entry ->
                    val tracked = TrackedMuscle.fromId(entry.muscleId)
                    val isSelected = tracked != null && tracked == selectedMuscle
                    val barTint = impactTierColor(entry.score.toInt(), MaterialTheme.colorScheme.primary)
                    val roleTag = when {
                        entry.primarySets > 0 && entry.secondarySets > 0 -> "Primary + Secondary"
                        entry.primarySets > 0 -> "Primary"
                        else -> "Secondary"
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            )
                            .border(
                                width = if (isSelected) 1.dp else 0.5.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                if (tracked != null) {
                                    selectedMuscle = tracked
                                    if (viewMode == BodyViewMode.FRONT && !tracked.visibleFront && tracked.visibleBack) {
                                        viewMode = BodyViewMode.BACK
                                    } else if (viewMode == BodyViewMode.BACK && !tracked.visibleBack && tracked.visibleFront) {
                                        viewMode = BodyViewMode.FRONT
                                    }
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("muscle_row_${entry.muscleId.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(barTint)
                                )
                                Text(
                                    text = entry.muscleName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.surface
                                ) {
                                    Text(
                                        text = roleTag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${entry.score}%",
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = barTint
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(MaterialTheme.colorScheme.surface)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth((entry.score / 100f).coerceIn(0.06f, 1f))
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(barTint)
                            )
                        }
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = "${entry.setsCount} sets (${entry.primarySets} primary, ${entry.secondarySets} secondary) • ${
                                entry.exercises.joinToString(", ")
                            }",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SelectedMuscleDetailBox(
    muscle: TrackedMuscle,
    entry: MuscleImpactEntry?,
    unit: String
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val accent = if (entry != null && entry.score > 0) impactTierColor(entry.score.toInt(), primaryColor)
    else MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = muscle.displayName,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (entry != null) "Impact ${entry.score}%" else "Not targeted (0%)",
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = accent
            )
        }

        if (entry != null && entry.score > 0) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "${entry.setsCount} sets (${entry.primarySets} primary • ${entry.secondarySets} secondary)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (entry.weightedVolumeKg > 0.0) {
                    Text(
                        text = AnalyticsEngine.formatVolume(entry.weightedVolumeKg, unit),
                        fontFamily = MonoFontFamily,
                        fontSize = 12.sp,
                        color = accent
                    )
                }
            }
            if (entry.exercises.isNotEmpty()) {
                Text(
                    text = "Exercises: ${entry.exercises.joinToString(" • ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        } else {
            Text(
                text = "No completed sets engaged ${muscle.displayName} in this view.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun impactTierColor(score: Int, primaryLime: Color): Color = when {
    score >= 70 -> primaryLime
    score >= 35 -> WarmupAmber
    score > 0 -> DropsetCyan
    else -> Color.Transparent
}

@Composable
private fun AnatomyFigureCanvas(
    isFront: Boolean,
    impactByMuscle: Map<TrackedMuscle, MuscleImpactEntry>,
    selectedMuscle: TrackedMuscle?,
    onSelectMuscle: (TrackedMuscle) -> Unit,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val bgIsDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val silhouetteFill = if (bgIsDark) Color(0xFF171D1A) else Color(0xFFE6EBE8)
    val silhouetteStroke = if (bgIsDark) Color(0xFF333F38) else Color(0xFFB5C2BA)
    val idleMuscleFill = if (bgIsDark) Color(0xFF222B26) else Color(0xFFD5DED8)
    val selectedOutline = if (bgIsDark) Color.White else Color(0xFF0A0C0B)
    val hitZones = if (isFront) FRONT_HIT_ZONES else BACK_HIT_ZONES

    Canvas(
        modifier = modifier
            .pointerInput(isFront, hitZones) {
                detectTapGestures { tap ->
                    val figH = size.height.toFloat()
                    val figW = min(size.width.toFloat(), figH * 0.56f)
                    val left = (size.width.toFloat() - figW) / 2f
                    val nx = ((tap.x - left) / figW).coerceIn(0f, 1f)
                    val ny = (tap.y / figH).coerceIn(0f, 1f)

                    val best = hitZones
                        .map { z ->
                            val dx = (nx - z.nx) / z.rx
                            val dy = (ny - z.ny) / z.ry
                            z to hypot(dx, dy)
                        }
                        .filter { it.second <= 1.35f }
                        .minByOrNull { it.second }
                        ?.first
                    if (best != null) {
                        onSelectMuscle(best.muscle)
                    }
                }
            }
            .testTag(if (isFront) "anatomy_canvas_front" else "anatomy_canvas_back")
    ) {
        val figH = size.height
        val figW = min(size.width, figH * 0.56f)
        val ox = (size.width - figW) / 2f
        val oy = 0f

        fun pt(nx: Float, ny: Float) = Offset(ox + figW * nx, oy + figH * ny)

        // Draw clean anatomical human silhouette (head, neck, torso, arms, legs)
        drawHumanSilhouette(
            ox = ox,
            oy = oy,
            w = figW,
            h = figH,
            fill = silhouetteFill,
            stroke = silhouetteStroke
        )

        fun drawMuscleRegion(
            muscle: TrackedMuscle,
            path: Path,
            glowCenter: Offset,
            glowRadius: Float
        ) {
            val score = impactByMuscle[muscle]?.score?.toInt() ?: 0
            val isSelected = selectedMuscle == muscle
            val tierColor = impactTierColor(score, primaryColor)

            if (score > 0) {
                // Soft glow halo proportional to impact score
                val glowAlpha = (0.14f + (score / 100f) * 0.30f).coerceIn(0.14f, 0.44f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(tierColor.copy(alpha = glowAlpha), Color.Transparent),
                        center = glowCenter,
                        radius = glowRadius
                    ),
                    radius = glowRadius,
                    center = glowCenter
                )
                val fillAlpha = (0.35f + (score / 100f) * 0.60f).coerceIn(0.35f, 0.95f)
                drawPath(path = path, color = tierColor.copy(alpha = fillAlpha))
            } else {
                drawPath(path = path, color = idleMuscleFill)
            }

            drawPath(
                path = path,
                color = when {
                    isSelected -> selectedOutline
                    score > 0 -> tierColor.copy(alpha = 0.95f)
                    else -> silhouetteStroke.copy(alpha = 0.7f)
                },
                style = Stroke(
                    width = if (isSelected) 2.2.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }

        fun mirroredPolygon(points: List<Pair<Float, Float>>, mirror: Boolean): Path {
            return Path().apply {
                points.forEachIndexed { idx, (x, y) ->
                    val actualX = if (mirror) 1f - x else x
                    val p = pt(actualX, y)
                    if (idx == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
                }
                close()
            }
        }

        fun drawSymmetric(
            muscle: TrackedMuscle,
            leftPoints: List<Pair<Float, Float>>,
            centerNormX: Float,
            centerNormY: Float,
            glowRadiusFrac: Float = 0.14f
        ) {
            drawMuscleRegion(
                muscle = muscle,
                path = mirroredPolygon(leftPoints, mirror = false),
                glowCenter = pt(centerNormX, centerNormY),
                glowRadius = figW * glowRadiusFrac
            )
            drawMuscleRegion(
                muscle = muscle,
                path = mirroredPolygon(leftPoints, mirror = true),
                glowCenter = pt(1f - centerNormX, centerNormY),
                glowRadius = figW * glowRadiusFrac
            )
        }

        if (isFront) {
            // TRAPS (Front upper collar)
            drawSymmetric(
                TrackedMuscle.TRAPS,
                listOf(0.43f to 0.145f, 0.49f to 0.155f, 0.49f to 0.195f, 0.34f to 0.195f),
                0.42f, 0.175f, 0.12f
            )
            // SIDE DELTOIDS (Outer shoulder cap)
            drawSymmetric(
                TrackedMuscle.SIDE_DELTS,
                listOf(0.25f to 0.195f, 0.28f to 0.205f, 0.255f to 0.275f, 0.19f to 0.26f, 0.195f to 0.21f),
                0.225f, 0.23f, 0.12f
            )
            // FRONT DELTOIDS (Anterior shoulder)
            drawSymmetric(
                TrackedMuscle.FRONT_DELTS,
                listOf(0.28f to 0.192f, 0.355f to 0.20f, 0.34f to 0.255f, 0.26f to 0.265f),
                0.305f, 0.225f, 0.13f
            )
            // CHEST (Pectorals)
            drawSymmetric(
                TrackedMuscle.CHEST,
                listOf(0.355f to 0.205f, 0.49f to 0.21f, 0.49f to 0.305f, 0.38f to 0.31f, 0.325f to 0.275f),
                0.415f, 0.258f, 0.18f
            )
            // BICEPS
            drawSymmetric(
                TrackedMuscle.BICEPS,
                listOf(0.20f to 0.275f, 0.275f to 0.28f, 0.265f to 0.385f, 0.185f to 0.375f),
                0.23f, 0.33f, 0.13f
            )
            // FOREARMS
            drawSymmetric(
                TrackedMuscle.FOREARMS,
                listOf(0.18f to 0.395f, 0.255f to 0.40f, 0.21f to 0.515f, 0.14f to 0.505f),
                0.19f, 0.45f, 0.13f
            )
            // ABS (3 paired rectus segments drawn as unified midline torso block)
            val absPath = Path().apply {
                val segs = listOf(
                    0.32f to 0.37f,
                    0.38f to 0.43f,
                    0.44f to 0.495f
                )
                segs.forEach { (y1, y2) ->
                    addRoundRect(
                        androidx.compose.ui.geometry.RoundRect(
                            rect = Rect(pt(0.435f, y1), pt(0.492f, y2)),
                            cornerRadius = CornerRadius(4.dp.toPx())
                        )
                    )
                    addRoundRect(
                        androidx.compose.ui.geometry.RoundRect(
                            rect = Rect(pt(0.508f, y1), pt(0.565f, y2)),
                            cornerRadius = CornerRadius(4.dp.toPx())
                        )
                    )
                }
            }
            drawMuscleRegion(TrackedMuscle.ABS, absPath, pt(0.50f, 0.405f), figW * 0.17f)

            // OBLIQUES
            drawSymmetric(
                TrackedMuscle.OBLIQUES,
                listOf(0.34f to 0.32f, 0.42f to 0.335f, 0.42f to 0.475f, 0.365f to 0.465f, 0.335f to 0.395f),
                0.38f, 0.40f, 0.13f
            )
            // QUADRICEPS
            drawSymmetric(
                TrackedMuscle.QUADS,
                listOf(0.355f to 0.505f, 0.485f to 0.525f, 0.47f to 0.71f, 0.37f to 0.715f, 0.335f to 0.60f),
                0.415f, 0.615f, 0.20f
            )
            // CALVES (Front lower leg view)
            drawSymmetric(
                TrackedMuscle.CALVES,
                listOf(0.375f to 0.755f, 0.455f to 0.76f, 0.445f to 0.91f, 0.385f to 0.91f, 0.36f to 0.82f),
                0.41f, 0.83f, 0.14f
            )
        } else {
            // BACK VIEW
            // TRAPS (Upper diamond trapezius)
            val trapsPath = Path().apply {
                val p1 = pt(0.44f, 0.145f)
                val p2 = pt(0.56f, 0.145f)
                val p3 = pt(0.66f, 0.205f)
                val p4 = pt(0.50f, 0.255f)
                val p5 = pt(0.34f, 0.205f)
                moveTo(p1.x, p1.y); lineTo(p2.x, p2.y); lineTo(p3.x, p3.y); lineTo(p4.x, p4.y); lineTo(p5.x, p5.y); close()
            }
            drawMuscleRegion(TrackedMuscle.TRAPS, trapsPath, pt(0.50f, 0.195f), figW * 0.18f)

            // SIDE DELTOIDS (Outer shoulder edge)
            drawSymmetric(
                TrackedMuscle.SIDE_DELTS,
                listOf(0.245f to 0.195f, 0.275f to 0.205f, 0.25f to 0.27f, 0.19f to 0.255f, 0.195f to 0.21f),
                0.22f, 0.23f, 0.11f
            )
            // REAR DELTOIDS
            drawSymmetric(
                TrackedMuscle.REAR_DELTS,
                listOf(0.275f to 0.195f, 0.345f to 0.205f, 0.335f to 0.26f, 0.255f to 0.265f),
                0.305f, 0.225f, 0.13f
            )
            // UPPER BACK (Rhomboids / Mid-Traps)
            val upperBackPath = Path().apply {
                val p1 = pt(0.365f, 0.23f)
                val p2 = pt(0.50f, 0.262f)
                val p3 = pt(0.635f, 0.23f)
                val p4 = pt(0.605f, 0.325f)
                val p5 = pt(0.395f, 0.325f)
                moveTo(p1.x, p1.y); lineTo(p2.x, p2.y); lineTo(p3.x, p3.y); lineTo(p4.x, p4.y); lineTo(p5.x, p5.y); close()
            }
            drawMuscleRegion(TrackedMuscle.UPPER_BACK, upperBackPath, pt(0.50f, 0.28f), figW * 0.18f)

            // LATS (Latissimus Dorsi wings)
            drawSymmetric(
                TrackedMuscle.LATS,
                listOf(0.315f to 0.275f, 0.39f to 0.33f, 0.425f to 0.42f, 0.355f to 0.415f, 0.315f to 0.345f),
                0.36f, 0.35f, 0.17f
            )
            // LOWER BACK (Erector Spinae)
            val lowerBackPath = Path().apply {
                val p1 = pt(0.415f, 0.345f)
                val p2 = pt(0.585f, 0.345f)
                val p3 = pt(0.565f, 0.455f)
                val p4 = pt(0.435f, 0.455f)
                moveTo(p1.x, p1.y); lineTo(p2.x, p2.y); lineTo(p3.x, p3.y); lineTo(p4.x, p4.y); close()
            }
            drawMuscleRegion(TrackedMuscle.LOWER_BACK, lowerBackPath, pt(0.50f, 0.405f), figW * 0.16f)

            // TRICEPS
            drawSymmetric(
                TrackedMuscle.TRICEPS,
                listOf(0.20f to 0.275f, 0.275f to 0.28f, 0.265f to 0.385f, 0.185f to 0.375f),
                0.23f, 0.33f, 0.13f
            )
            // FOREARMS
            drawSymmetric(
                TrackedMuscle.FOREARMS,
                listOf(0.18f to 0.395f, 0.255f to 0.40f, 0.21f to 0.515f, 0.14f to 0.505f),
                0.19f, 0.45f, 0.13f
            )
            // GLUTES
            drawSymmetric(
                TrackedMuscle.GLUTES,
                listOf(0.365f to 0.465f, 0.492f to 0.47f, 0.492f to 0.565f, 0.39f to 0.575f, 0.345f to 0.525f),
                0.42f, 0.52f, 0.17f
            )
            // HAMSTRINGS
            drawSymmetric(
                TrackedMuscle.HAMSTRINGS,
                listOf(0.36f to 0.585f, 0.485f to 0.58f, 0.47f to 0.73f, 0.375f to 0.73f, 0.345f to 0.655f),
                0.415f, 0.655f, 0.18f
            )
            // CALVES (Gastrocnemius)
            drawSymmetric(
                TrackedMuscle.CALVES,
                listOf(0.37f to 0.755f, 0.46f to 0.755f, 0.45f to 0.91f, 0.385f to 0.91f, 0.355f to 0.82f),
                0.41f, 0.83f, 0.15f
            )
        }
    }
}

private fun DrawScope.drawHumanSilhouette(
    ox: Float,
    oy: Float,
    w: Float,
    h: Float,
    fill: Color,
    stroke: Color
) {
    fun p(nx: Float, ny: Float) = Offset(ox + w * nx, oy + h * ny)

    // Head
    val headW = w * 0.175f
    val headH = h * 0.095f
    drawOval(
        color = fill,
        topLeft = Offset(ox + w * 0.5f - headW / 2f, oy + h * 0.025f),
        size = Size(headW, headH)
    )
    drawOval(
        color = stroke,
        topLeft = Offset(ox + w * 0.5f - headW / 2f, oy + h * 0.025f),
        size = Size(headW, headH),
        style = Stroke(width = 1.2.dp.toPx())
    )

    // Torso, Neck, Arms, Legs unified athletic silhouette path
    val body = Path().apply {
        // Neck & left shoulder
        moveTo(p(0.45f, 0.12f).x, p(0.45f, 0.12f).y)
        lineTo(p(0.43f, 0.155f).x, p(0.43f, 0.155f).y)
        lineTo(p(0.25f, 0.19f).x, p(0.25f, 0.19f).y)
        // Left arm
        lineTo(p(0.18f, 0.25f).x, p(0.18f, 0.25f).y)
        lineTo(p(0.165f, 0.39f).x, p(0.165f, 0.39f).y)
        lineTo(p(0.115f, 0.525f).x, p(0.115f, 0.525f).y)
        lineTo(p(0.145f, 0.57f).x, p(0.145f, 0.57f).y)
        lineTo(p(0.21f, 0.54f).x, p(0.21f, 0.54f).y)
        lineTo(p(0.265f, 0.405f).x, p(0.265f, 0.405f).y)
        lineTo(p(0.30f, 0.30f).x, p(0.30f, 0.30f).y)
        // Left waist & leg
        lineTo(p(0.34f, 0.46f).x, p(0.46f, 0.46f).y.let { p(0.34f, 0.46f).y })
        lineTo(p(0.33f, 0.58f).x, p(0.33f, 0.58f).y)
        lineTo(p(0.36f, 0.74f).x, p(0.36f, 0.74f).y)
        lineTo(p(0.35f, 0.84f).x, p(0.35f, 0.84f).y)
        lineTo(p(0.38f, 0.945f).x, p(0.38f, 0.945f).y)
        lineTo(p(0.355f, 0.975f).x, p(0.355f, 0.975f).y)
        lineTo(p(0.445f, 0.975f).x, p(0.445f, 0.975f).y)
        lineTo(p(0.455f, 0.935f).x, p(0.455f, 0.935f).y)
        lineTo(p(0.47f, 0.74f).x, p(0.47f, 0.74f).y)
        lineTo(p(0.495f, 0.55f).x, p(0.495f, 0.55f).y)
        // Center groin -> Right leg
        lineTo(p(0.505f, 0.55f).x, p(0.505f, 0.55f).y)
        lineTo(p(0.53f, 0.74f).x, p(0.53f, 0.74f).y)
        lineTo(p(0.545f, 0.935f).x, p(0.545f, 0.935f).y)
        lineTo(p(0.555f, 0.975f).x, p(0.555f, 0.975f).y)
        lineTo(p(0.645f, 0.975f).x, p(0.645f, 0.975f).y)
        lineTo(p(0.62f, 0.945f).x, p(0.62f, 0.945f).y)
        lineTo(p(0.65f, 0.84f).x, p(0.65f, 0.84f).y)
        lineTo(p(0.64f, 0.74f).x, p(0.64f, 0.74f).y)
        lineTo(p(0.67f, 0.58f).x, p(0.67f, 0.58f).y)
        lineTo(p(0.66f, 0.46f).x, p(0.66f, 0.46f).y)
        // Right arm
        lineTo(p(0.70f, 0.30f).x, p(0.70f, 0.30f).y)
        lineTo(p(0.735f, 0.405f).x, p(0.735f, 0.405f).y)
        lineTo(p(0.79f, 0.54f).x, p(0.79f, 0.54f).y)
        lineTo(p(0.855f, 0.57f).x, p(0.855f, 0.57f).y)
        lineTo(p(0.885f, 0.525f).x, p(0.885f, 0.525f).y)
        lineTo(p(0.835f, 0.39f).x, p(0.835f, 0.39f).y)
        lineTo(p(0.82f, 0.25f).x, p(0.82f, 0.25f).y)
        lineTo(p(0.75f, 0.19f).x, p(0.75f, 0.19f).y)
        lineTo(p(0.57f, 0.155f).x, p(0.57f, 0.155f).y)
        lineTo(p(0.55f, 0.12f).x, p(0.55f, 0.12f).y)
        close()
    }
    drawPath(path = body, color = fill)
    drawPath(
        path = body,
        color = stroke,
        style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}
