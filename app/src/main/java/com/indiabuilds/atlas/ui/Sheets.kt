package com.indiabuilds.atlas.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.*
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.indiabuilds.atlas.data.*
import kotlin.math.min

@Composable
private fun MiniMap(vm: AtlasViewModel, p: Project, accent: Color) {
    val land = vm.land ?: return
    val la = p.lat ?: return
    val lo = p.lon ?: return
    val route = remember(p.id) { p.path?.let { buildRoutePath(it) } }
    val dark = MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue < 1.5f }
    val sea = if (dark) Color(0xFF0A1018) else Color(0xFFD6E8F3)
    val landC = if (dark) Color(0xFF1F2836) else Color(0xFFFCFBF7)
    val edge = if (dark) Color(0xFF3A475A) else Color(0xFFB9BFB5)
    val pt = androidx.compose.animation.core.rememberInfiniteTransition(label = "mm")
    val pulse by pt.animateFloat(
        0f, 1f,
        androidx.compose.animation.core.infiniteRepeatable(
            androidx.compose.animation.core.tween(1600, easing = androidx.compose.animation.core.LinearEasing)
        ),
        label = "mmp"
    )
    Canvas(
        Modifier.fillMaxWidth().height(190.dp).clip(RoundedCornerShape(20.dp)).background(sea)
    ) {
        val s = min(size.width / WORLD_W, size.height / WORLD_H) * 0.96f
        val ox = (size.width - WORLD_W * s) / 2f
        val oy = (size.height - WORLD_H * s) / 2f
        withTransform({
            translate(ox, oy)
            scale(s, s, Offset.Zero)
        }) {
            drawPath(land, landC)
            drawPath(land, edge, style = Stroke(width = 0.9.dp.toPx() / s))
            if (route != null) {
                drawPath(route, accent, style = Stroke(width = 2.4.dp.toPx() / s, cap = StrokeCap.Round))
            }
        }
        val x = ox + worldX(lo) * s
        val y = oy + worldY(la) * s
        drawCircle(accent.copy(alpha = (1f - pulse) * 0.45f), (8f + 26f * pulse).dp.toPx(), Offset(x, y))
        drawCircle(accent.copy(alpha = 0.35f), 11.dp.toPx(), Offset(x, y))
        drawCircle(Color.White, 5.5.dp.toPx(), Offset(x, y))
        drawCircle(accent, 3.8.dp.toPx(), Offset(x, y))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailSheet(vm: AtlasViewModel, p: Project, onOpen: (Project) -> Unit, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val sector = vm.atlas.sectorMap[p.sector]
    val accent = sector?.color ?: p.status.color
    val nearby = remember(p.id) { vm.nearby(p) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding()) {
            // gradient header
            Box(
                Modifier.fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(accent.copy(alpha = 0.34f), Color.Transparent)))
                    .padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 10.dp)
            ) {
                Column {
                    Text(
                        (sector?.label ?: "").uppercase(), style = MaterialTheme.typography.labelSmall,
                        color = accent, letterSpacing = 1.4.sp
                    )
                    Text(p.name, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(top = 6.dp))
                    if (p.state.isNotBlank()) Text(
                        p.state, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Row(
                        Modifier.padding(top = 12.dp).horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatusPill(p.status)
                        p.tags.mapNotNull { KIND_LABELS[it] }.forEach { Pill(it, MaterialTheme.colorScheme.primary) }
                    }
                }
            }

            Column(Modifier.padding(horizontal = 20.dp)) {
                Box(Modifier.entrance(0)) { MiniMap(vm, p, accent) }

                Text(p.description, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 18.dp))

                if (p.facts.isNotEmpty()) {
                    Text("Key facts", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 22.dp, bottom = 8.dp))
                    p.facts.forEachIndexed { fi, f ->
                        GlassCard(Modifier.fillMaxWidth().padding(bottom = 8.dp).entrance(fi + 1), radius = 22.dp) {
                            Row(Modifier.padding(14.dp)) {
                                Box(Modifier.padding(top = 7.dp).size(7.dp).background(accent, RoundedCornerShape(50)))
                                Text(f, Modifier.padding(start = 12.dp), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }

                Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val la = p.lat
                    val lo = p.lon
                    if (la != null && lo != null) {
                        Button(
                            onClick = {
                                val uri = Uri.parse("geo:$la,$lo?q=$la,$lo(${Uri.encode(p.name)})")
                                runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) { Text("Open in Maps") }
                    }
                    OutlinedButton(onClick = {
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "${p.name} (${p.status.label})\n${p.state}\n\n${p.description}"
                            )
                        }
                        ctx.startActivity(Intent.createChooser(send, "Share project"))
                    }) { Text("Share") }
                }
            }

            if (nearby.isNotEmpty()) {
                Text(
                    "Nearby projects", style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = 20.dp, top = 26.dp, bottom = 10.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(nearby, key = { it.id }) { n -> ProjectCard(vm, n, onOpen, Modifier.width(280.dp)) }
                }
            }
            Spacer(Modifier.height(36.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FilterSheet(vm: AtlasViewModel, onDismiss: () -> Unit) {
    val atlas = vm.atlas
    var placeQuery by remember { mutableStateOf("") }
    val suggestions = remember(placeQuery, vm.places) {
        if (placeQuery.length < 2) emptyList()
        else vm.places.filter { it.name.contains(placeQuery, ignoreCase = true) }.take(6)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(Modifier.navigationBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${fmt(vm.filtered.size)} results", style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { vm.clearFilters() }) { Text("Clear all") }
                Button(onClick = onDismiss) { Text("Done") }
            }
            Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
                FilterTitle("Status")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Status.values().forEach { s ->
                        FilterPill(s.label, s in vm.statuses, s.color) { vm.toggleStatus(s) }
                    }
                }

                if (atlas.kinds.isNotEmpty()) {
                    FilterTitle("Type")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        atlas.kinds.forEach { k ->
                            FilterPill(KIND_LABELS[k] ?: k, k in vm.kinds) { vm.toggleKind(k) }
                        }
                    }
                }

                FilterTitle("Near a place")
                val area = vm.area
                if (area != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Pill("${area.name}, ${area.state}", MaterialTheme.colorScheme.primary)
                        TextButton(onClick = { vm.area = null }) { Text("Remove") }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(25, 50, 75, 150, 300).forEach { r ->
                            FilterPill("$r km", vm.radiusKm == r) { vm.radiusKm = r }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = placeQuery, onValueChange = { placeQuery = it },
                        singleLine = true, placeholder = { Text("Search a city or district") },
                        shape = RoundedCornerShape(50), modifier = Modifier.fillMaxWidth()
                    )
                    suggestions.forEach { pl ->
                        Text(
                            "${pl.name}  ·  ${pl.state}",
                            modifier = Modifier.fillMaxWidth()
                                .clickable { vm.area = pl; placeQuery = "" }
                                .padding(vertical = 12.dp, horizontal = 8.dp)
                        )
                    }
                }

                FilterTitle("State or region")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    atlas.states.forEach { st ->
                        FilterPill(st, st in vm.states) { vm.toggleState(st) }
                    }
                }

                atlas.sectors.groupBy { it.group }.forEach { (group, secs) ->
                    FilterTitle(group)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        secs.forEach { s ->
                            FilterPill(s.label, s.key in vm.sectors, s.color) { vm.toggleSector(s.key) }
                        }
                    }
                }
                Spacer(Modifier.height(40.dp))
            }
        }
    }
}

@Composable
private fun FilterTitle(text: String) {
    Text(
        text.uppercase(), style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 20.dp, bottom = 8.dp)
    )
}
