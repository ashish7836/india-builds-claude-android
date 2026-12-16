package com.indiabuilds.atlas.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.indiabuilds.atlas.data.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

private class MapCluster(var x: Float, var y: Float, val items: MutableList<Project>)

@Composable
private fun GlassButton(label: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.size(48.dp).bounceClick(onClick), shape = CircleShape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        shadowElevation = 6.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}

@Composable
fun MapScreen(vm: AtlasViewModel, onOpen: (Project) -> Unit) {
    val land = vm.land
    if (land == null) { Box(Modifier.fillMaxSize()); return }

    val list = vm.filtered
    val atlas = vm.atlas
    val routes = remember(list) {
        list.filter { it.path != null }.map { it to buildRoutePath(it.path!!) }
    }
    val colorOf = remember(atlas) { atlas.sectors.associate { it.key to it.color } }
    var picked by remember { mutableStateOf<List<Project>>(emptyList()) }
    var showRoutes by remember { mutableStateOf(true) }
    var showLabels by remember { mutableStateOf(true) }
    var clusterOn by remember { mutableStateOf(true) }
    var showDensity by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()
    val camJob = remember { arrayOfNulls<Job>(1) }

    val pulseT = rememberInfiniteTransition(label = "pulse")
    val pulse by pulseT.animateFloat(
        0f, 1f, infiniteRepeatable(tween(1500, easing = LinearEasing)), label = "p"
    )

    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val seaColor = if (dark) Color(0xFF080D14) else Color(0xFFD6E8F3)
    val landColor = if (dark) Color(0xFF18202C) else Color(0xFFFCFBF7)
    val borderColor = if (dark) Color(0xFF3A475A) else Color(0xFFB9BFB5)
    val gridColor = if (dark) Color(0x12FFFFFF) else Color(0x22000000)
    val labelColor = if (dark) Color(0xFFC3CDDB) else Color(0xFF39424F)
    val haloColor = if (dark) Color(0xFF080D14) else Color(0xFFFFFFFF)
    val density = LocalDensity.current
    val statePaint = remember { Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER } }
    val cityPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.DEFAULT_BOLD } }
    val countPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER } }

    BoxWithConstraints(Modifier.fillMaxSize().background(seaColor)) {
        val wPx = with(density) { maxWidth.toPx() }
        val hPx = with(density) { maxHeight.toPx() }
        val base = min(wPx / WORLD_W, hPx / WORLD_H) * 0.97f

        fun centerPan(z: Float) = Offset((wPx - WORLD_W * base * z) / 2f, (hPx - WORLD_H * base * z) / 2f)

        var zoom by remember { mutableFloatStateOf(0.8f) }
        var pan by remember(wPx, hPx) { mutableStateOf(centerPan(0.8f)) }

        fun sx(lon: Double): Float = worldX(lon) * base * zoom + pan.x
        fun sy(lat: Double): Float = worldY(lat) * base * zoom + pan.y

        /** Smooth camera move: geometric zoom, linear pan. */
        fun flyTo(tz: Float, tpan: Offset) {
            camJob[0]?.cancel()
            val z0 = zoom
            val p0 = pan
            camJob[0] = scope.launch {
                val a = Animatable(0f)
                a.animateTo(1f, tween(560, easing = FastOutSlowInEasing)) {
                    val t = value
                    zoom = z0 * (tz / z0).toDouble().pow(t.toDouble()).toFloat()
                    pan = Offset(p0.x + (tpan.x - p0.x) * t, p0.y + (tpan.y - p0.y) * t)
                }
            }
        }

        fun zoomBy(factor: Float, c: Offset) {
            val nz = (zoom * factor).coerceIn(1f, 40f)
            val f = nz / zoom
            flyTo(nz, c - (c - pan) * f)
        }

        fun resetView() = flyTo(1f, centerPan(1f))

        fun fitResults() {
            val pts = list.filter { it.lat != null && it.lon != null }
            if (pts.isEmpty()) { resetView(); return }
            val minLon = pts.minOf { it.lon!! }; val maxLon = pts.maxOf { it.lon!! }
            val minLat = pts.minOf { it.lat!! }; val maxLat = pts.maxOf { it.lat!! }
            val bw = max((maxLon - minLon) * LON_K, 1.2).toFloat()
            val bh = max(maxLat - minLat, 1.2).toFloat()
            val z = min((wPx * 0.78f) / (bw * base), (hPx * 0.62f) / (bh * base)).coerceIn(1f, 40f)
            val cx = worldX((minLon + maxLon) / 2)
            val cy = worldY((minLat + maxLat) / 2)
            flyTo(z, Offset(wPx / 2f - cx * base * z, hPx * 0.42f - cy * base * z))
        }

        // intro: ease in from slightly zoomed-out
        LaunchedEffect(wPx, hPx) { flyTo(1f, centerPan(1f)) }

        fun buildClusters(cell: Float): List<MapCluster> {
            val out = ArrayList<MapCluster>()
            val map = HashMap<Long, MapCluster>()
            for (p in list) {
                val la = p.lat ?: continue
                val lo = p.lon ?: continue
                val x = sx(lo); val y = sy(la)
                if (x < -40f || y < -40f || x > wPx + 40f || y > hPx + 40f) continue
                if (cell <= 0f) { out.add(MapCluster(x, y, mutableListOf(p))); continue }
                val key = (Math.floor((x / cell).toDouble()).toLong() + 1000L) * 100000L +
                    (Math.floor((y / cell).toDouble()).toLong() + 1000L)
                val c = map[key]
                if (c == null) {
                    val nc = MapCluster(x, y, mutableListOf(p)); map[key] = nc; out.add(nc)
                } else {
                    val n = c.items.size
                    c.x = (c.x * n + x) / (n + 1); c.y = (c.y * n + y) / (n + 1)
                    c.items.add(p)
                }
            }
            return out
        }

        Canvas(
            Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTransformGestures { centroid, panChange, zoomChange, _ ->
                        camJob[0]?.cancel()
                        val nz = (zoom * zoomChange).coerceIn(0.8f, 40f)
                        val f = nz / zoom
                        pan = centroid - (centroid - pan) * f + panChange
                        zoom = nz
                    }
                }
                .pointerInput(list, base, clusterOn) {
                    detectTapGestures(
                        onDoubleTap = { zoomBy(2.2f, it) },
                        onTap = { tap ->
                            val cell = if (clusterOn && zoom < 6f) 42.dp.toPx() else 0f
                            val limit = 30.dp.toPx()
                            var best: MapCluster? = null
                            var bestD = limit * limit
                            for (c in buildClusters(cell)) {
                                val dx = c.x - tap.x; val dy = c.y - tap.y
                                val d = dx * dx + dy * dy
                                if (d < bestD) { bestD = d; best = c }
                            }
                            val b = best
                            if (b == null) {
                                picked = emptyList()
                            } else if (b.items.size > 1 && cell > 0f) {
                                zoomBy(2.6f, Offset(b.x, b.y))
                                picked = emptyList()
                            } else {
                                val r2 = (22.dp.toPx()) * (22.dp.toPx())
                                val near = list.filter { p ->
                                    val la = p.lat; val lo = p.lon
                                    la != null && lo != null &&
                                        (sx(lo) - b.x) * (sx(lo) - b.x) + (sy(la) - b.y) * (sy(la) - b.y) <= r2
                                }
                                picked = if (near.isEmpty()) b.items else near
                            }
                        }
                    )
                }
        ) {
            // vignette over the sea
            drawRect(
                Brush.radialGradient(
                    listOf(Color.Transparent, Color.Black.copy(alpha = if (dark) 0.45f else 0.08f)),
                    center = Offset(size.width / 2f, size.height / 2f), radius = max(size.width, size.height) * 0.75f
                )
            )
            val k = base * zoom
            withTransform({
                translate(pan.x, pan.y)
                scale(k, k, Offset.Zero)
            }) {
                var lon = 70
                while (lon <= 95) {
                    val x = worldX(lon.toDouble())
                    drawLine(gridColor, Offset(x, 0f), Offset(x, WORLD_H), strokeWidth = 0.8.dp.toPx() / k)
                    lon += 5
                }
                var lat = 10
                while (lat <= 35) {
                    val y = worldY(lat.toDouble())
                    drawLine(gridColor, Offset(0f, y), Offset(WORLD_W, y), strokeWidth = 0.8.dp.toPx() / k)
                    lat += 5
                }
                val sp = vm.statePaths
                val dn = vm.density
                if (sp.size == dn.size && sp.isNotEmpty()) {
                    for (i in sp.indices) {
                        drawPath(sp[i], landColor)
                        if (showDensity) drawPath(sp[i], Saffron.copy(alpha = 0.05f + 0.34f * dn[i]))
                    }
                } else drawPath(land, landColor)
                drawPath(land, borderColor, style = Stroke(width = 1.dp.toPx() / k))

                if (showRoutes) {
                    val pickedIds = picked.map { it.id }.toSet()
                    for ((p, path) in routes) {
                        val c = colorOf[p.sector] ?: p.status.color
                        val w = 2.6.dp.toPx() / k
                        val effect = when (p.status) {
                            Status.UC -> PathEffect.dashPathEffect(floatArrayOf(14f / k, 8f / k))
                            Status.PROP -> PathEffect.dashPathEffect(floatArrayOf(3f / k, 7f / k))
                            else -> null
                        }
                        if (p.id in pickedIds) {
                            drawPath(path, Color.White, style = Stroke(width = w * 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                        }
                        drawPath(path, haloColor.copy(alpha = 0.85f), style = Stroke(width = w * 1.9f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                        drawPath(path, c, style = Stroke(width = w, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = effect))
                    }
                }
            }

            // labels
            if (showLabels) {
                statePaint.textSize = 10.5.dp.toPx()
                statePaint.color = labelColor.copy(alpha = 0.55f).toArgb()
                val minW = 46.dp.toPx()
                if (zoom < 7f) {
                    for (g in vm.geo) {
                        if (sqrt(g.area) * k * LON_K.toFloat() < minW) continue
                        drawContext.canvas.nativeCanvas.drawText(
                            g.name.uppercase(), sx(g.cx.toDouble()), sy(g.cy.toDouble()), statePaint
                        )
                    }
                }
                if (zoom >= 2.2f) {
                    cityPaint.textSize = 11.dp.toPx()
                    val taken = HashSet<Long>()
                    val cw = 38.dp.toPx(); val ch = 14.dp.toPx()
                    for (pl in vm.places) {
                        if (pl.kind == "state") continue
                        if (pl.kind == "district" && zoom < 9f) continue
                        if (pl.prio > 0 && zoom < 5f) continue
                        val x = sx(pl.lon); val y = sy(pl.lat)
                        if (x < 0f || y < 0f || x > size.width || y > size.height) continue
                        val row = Math.floor((y / ch).toDouble()).toLong()
                        val kA = Math.floor((x / cw).toDouble()).toLong() * 100000L + row
                        val kB = Math.floor(((x + cw) / cw).toDouble()).toLong() * 100000L + row
                        val kC = Math.floor(((x + 2 * cw) / cw).toDouble()).toLong() * 100000L + row
                        if (kA in taken || kB in taken || kC in taken) continue
                        taken.add(kA); taken.add(kB); taken.add(kC)
                        drawCircle(labelColor, 2.dp.toPx(), Offset(x, y))
                        val tx = x + 6.dp.toPx(); val ty = y + 4.dp.toPx()
                        val c = drawContext.canvas.nativeCanvas
                        cityPaint.style = Paint.Style.STROKE; cityPaint.strokeWidth = 3.dp.toPx()
                        cityPaint.color = haloColor.toArgb(); c.drawText(pl.name, tx, ty, cityPaint)
                        cityPaint.style = Paint.Style.FILL; cityPaint.color = labelColor.toArgb()
                        c.drawText(pl.name, tx, ty, cityPaint)
                    }
                }
            }

            // markers
            val cell = if (clusterOn && zoom < 6f) 42.dp.toPx() else 0f
            val r = (3.6f + min(zoom, 8f) * 0.32f).dp.toPx()
            val ring = 2.dp.toPx()
            countPaint.textSize = 12.dp.toPx()
            countPaint.color = Color(0xFF1A1004).toArgb()
            val pickedIds = picked.map { it.id }.toSet()
            for (c in buildClusters(cell)) {
                if (c.items.size == 1) {
                    val p = c.items[0]
                    val col = colorOf[p.sector] ?: p.status.color
                    if (p.id in pickedIds) {
                        val pr = r * (1.8f + 1.8f * pulse)
                        drawCircle(Color.White, pr, Offset(c.x, c.y), alpha = (1f - pulse) * 0.45f)
                        drawCircle(Color.White, r * 2.2f, Offset(c.x, c.y), style = Stroke(width = 1.6.dp.toPx()))
                    }
                    drawCircle(p.status.color, r + ring, Offset(c.x, c.y))
                    drawCircle(col, r, Offset(c.x, c.y))
                } else {
                    val n = c.items.size
                    val cr = 11.dp.toPx() + min(8f, ln(n.toFloat()) * 3f).dp.toPx()
                    drawCircle(Saffron.copy(alpha = 0.26f), cr + 6.dp.toPx(), Offset(c.x, c.y))
                    drawCircle(Saffron, cr, Offset(c.x, c.y))
                    drawContext.canvas.nativeCanvas.drawText("$n", c.x, c.y + 4.dp.toPx(), countPaint)
                }
            }
        }

        // top: layer toggles and status filters
        LazyRow(
            Modifier.align(Alignment.TopStart).fillMaxWidth().padding(top = 10.dp),
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                ) {
                    Text(
                        "${fmt(list.size)} shown", style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
            item { FilterPill("Density", showDensity) { showDensity = !showDensity } }
            item { FilterPill("Routes", showRoutes) { showRoutes = !showRoutes } }
            item { FilterPill("Labels", showLabels) { showLabels = !showLabels } }
            item { FilterPill("Clusters", clusterOn) { clusterOn = !clusterOn } }
            items(Status.values().toList()) { s ->
                FilterPill(s.label, s in vm.statuses, s.color) { vm.toggleStatus(s) }
            }
        }

        // right controls
        Column(
            Modifier.align(Alignment.CenterEnd).padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GlassButton("+") { zoomBy(1.8f, Offset(wPx / 2f, hPx / 2f)) }
            GlassButton("−") { zoomBy(1f / 1.8f, Offset(wPx / 2f, hPx / 2f)) }
            GlassButton("Fit") { fitResults() }
            GlassButton("1×") { resetView() }
        }

        // bottom: picked carousel or legend
        if (picked.isNotEmpty()) {
            LazyRow(
                Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(bottom = 12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(picked, key = { it.id }) { p ->
                    val sector = atlas.sectorMap[p.sector]
                    GlassCard(Modifier.width(300.dp).entrance(0), radius = 24.dp, onClick = { onOpen(p) }) {
                        Column(Modifier.padding(16.dp)) {
                            Text(
                                (sector?.label ?: "").uppercase(), style = MaterialTheme.typography.labelSmall,
                                color = sector?.color ?: MaterialTheme.colorScheme.primary, maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                p.name, style = MaterialTheme.typography.titleMedium, maxLines = 2,
                                overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp)
                            )
                            Text(
                                p.facts.firstOrNull() ?: p.description, maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                            Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                StatusPill(p.status)
                                Text(
                                    "   ${p.state}", style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                modifier = Modifier.align(Alignment.BottomStart).padding(12.dp)
            ) {
                Text(
                    "Fill = sector · Ring = status · Warm states = more projects",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
        }
    }
}
