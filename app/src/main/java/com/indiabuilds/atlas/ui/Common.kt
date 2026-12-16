package com.indiabuilds.atlas.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.indiabuilds.atlas.data.AtlasViewModel
import com.indiabuilds.atlas.data.KIND_LABELS
import com.indiabuilds.atlas.data.Project
import com.indiabuilds.atlas.data.Status
import kotlinx.coroutines.delay

fun fmt(n: Int): String = "%,d".format(n)

/** Fade + rise on first composition, staggered by index. */
@Composable
fun Modifier.entrance(index: Int = 0): Modifier {
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        if (index in 1..9) delay(index * 55L)
        a.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
    }
    return this.graphicsLayer {
        alpha = a.value
        translationY = (1f - a.value) * 34.dp.toPx()
    }
}

/** Springy press feedback with a light haptic tick. */
@Composable
fun Modifier.bounceClick(onClick: () -> Unit): Modifier {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.96f else 1f,
        spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium), label = "press"
    )
    val haptic = LocalHapticFeedback.current
    return this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(interactionSource = src, indication = null) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        }
}

/** Counts up to [target] once, then follows changes. */
@Composable
fun rememberCountUp(target: Int, millis: Int = 1300): Int {
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }
    val v by androidx.compose.animation.core.animateIntAsState(
        if (started) target else 0, tween(millis, easing = FastOutSlowInEasing), label = "count"
    )
    return v
}

@Composable
fun Dot(color: Color, size: Int = 10) {
    Box(Modifier.size(size.dp).background(color, CircleShape))
}

@Composable
fun Pill(text: String, color: Color) {
    Row(
        Modifier
            .background(color.copy(alpha = 0.16f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Dot(color, 7)
        Text(
            text, color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.labelSmall, maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 6.dp)
        )
    }
}

@Composable
fun StatusPill(s: Status) = Pill(s.label, s.color)

/** Soft rounded card: hairline border in dark, gentle shadow in light. Never boxy. */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    radius: Dp = 26.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val dark = isDarkTheme()
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = if (onClick != null) modifier.bounceClick(onClick) else modifier,
        shape = RoundedCornerShape(radius),
        color = if (dark) cs.surface.copy(alpha = 0.94f) else cs.surface,
        contentColor = cs.onSurface,
        border = BorderStroke(1.dp, if (dark) cs.outline.copy(alpha = 0.55f) else Color(0x0F1B2433)),
        shadowElevation = if (dark) 0.dp else 3.dp,
        content = content
    )
}

/** Selectable pill used for filters and tabs; colours animate on selection. */
@Composable
fun FilterPill(label: String, selected: Boolean, color: Color? = null, onClick: () -> Unit) {
    val accent = color ?: MaterialTheme.colorScheme.primary
    val bg by animateColorAsState(
        if (selected) accent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        tween(220), label = "pillBg"
    )
    val line by animateColorAsState(
        if (selected) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
        tween(220), label = "pillLine"
    )
    Surface(
        modifier = Modifier.bounceClick(onClick),
        shape = RoundedCornerShape(50),
        color = bg,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, line)
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (color != null) {
                Dot(color, 8)
                Box(Modifier.width(7.dp))
            }
            Text(
                label, style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
fun SectionHeader(title: String, subtitle: String? = null, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(width = 4.dp, height = 30.dp)
                .background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        listOf(MaterialTheme.colorScheme.primary, Color(0xFFEC4899))
                    ),
                    RoundedCornerShape(50)
                )
        )
        Column(Modifier.padding(start = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            if (subtitle != null) Text(
                subtitle, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun Donut(
    parts: List<Pair<Float, Color>>,
    modifier: Modifier = Modifier,
    stroke: Dp = 16.dp,
    center: @Composable () -> Unit = {}
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(parts) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(1300, easing = FastOutSlowInEasing))
    }
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val total = parts.sumOf { it.first.toDouble() }.toFloat().coerceAtLeast(1f)
            val sw = stroke.toPx()
            var start = -90f
            for ((v, c) in parts) {
                val sweep = 360f * v / total
                val drawn = (sweep - 3f).coerceAtLeast(0.5f) * progress.value
                if (sweep > 0f) {
                    drawArc(
                        color = c, startAngle = start, sweepAngle = drawn, useCenter = false,
                        topLeft = Offset(sw / 2, sw / 2),
                        size = Size(size.width - sw, size.height - sw),
                        style = Stroke(width = sw, cap = StrokeCap.Round)
                    )
                }
                start += sweep
            }
        }
        center()
    }
}

@Composable
fun ProjectCard(
    vm: AtlasViewModel, p: Project, onOpen: (Project) -> Unit,
    modifier: Modifier = Modifier, index: Int = 0
) {
    val sector = vm.atlas.sectorMap[p.sector]
    val accent = sector?.color ?: p.status.color
    GlassCard(modifier = modifier.fillMaxWidth().entrance(index), onClick = { onOpen(p) }) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
            // soft tinted badge with the sector initial
            Box(
                Modifier.size(46.dp).background(accent.copy(alpha = 0.16f), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    (sector?.label ?: p.name).take(1).uppercase(),
                    style = MaterialTheme.typography.titleLarge, color = accent
                )
                Box(
                    Modifier.align(Alignment.BottomEnd).padding(4.dp).size(10.dp)
                        .background(p.status.color, CircleShape)
                )
            }
            Column(Modifier.padding(start = 14.dp).weight(1f)) {
                Text(
                    listOfNotNull(sector?.label, p.state.ifBlank { null }).joinToString("  ·  ").uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(
                    p.name, style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 3.dp), maxLines = 2, overflow = TextOverflow.Ellipsis
                )
                Text(
                    p.description, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Row(
                    Modifier.padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(p.status)
                    p.tags.mapNotNull { KIND_LABELS[it] }.take(2).forEach {
                        Text(
                            it, style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(50))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyNote(text: String) {
    Text(
        text, color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.fillMaxWidth().padding(24.dp)
    )
}

/** Animates 0 -> target on first show (bars, progress). */
@Composable
fun rememberGrow(target: Float, delayMs: Int = 0, millis: Int = 1000): Float {
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }
    val v by animateFloatAsState(
        if (started) target else 0f,
        tween(millis, delayMillis = delayMs, easing = FastOutSlowInEasing), label = "grow"
    )
    return v
}
