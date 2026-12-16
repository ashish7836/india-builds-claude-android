package com.indiabuilds.atlas.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.indiabuilds.atlas.data.AtlasViewModel
import com.indiabuilds.atlas.data.Project
import com.indiabuilds.atlas.data.Status
import com.indiabuilds.atlas.data.exploreTiles

@Composable
private fun StatTile(value: Int, label: String, color: Color, onClick: (() -> Unit)? = null) {
    val n = rememberCountUp(value)
    GlassCard(Modifier.width(138.dp), onClick = onClick) {
        Box(
            Modifier.drawBehind {
                drawCircle(color.copy(alpha = 0.16f), radius = size.width * 0.55f, center = Offset(size.width, 0f))
            }
        ) {
            Column(Modifier.padding(16.dp)) {
                Box(Modifier.size(width = 22.dp, height = 4.dp).background(color, RoundedCornerShape(50)))
                Text(
                    fmt(n), style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.padding(top = 14.dp)
                )
                Text(
                    label, style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun HomeScreen(
    vm: AtlasViewModel,
    onSector: (String) -> Unit,
    onStatus: (Status) -> Unit,
    onTile: (String) -> Unit,
    onSearch: () -> Unit,
    onOpen: (Project) -> Unit
) {
    val atlas = vm.atlas
    val counts = remember(atlas) { atlas.items.groupingBy { it.sector }.eachCount() }
    val statusCounts = remember(atlas) { atlas.items.groupingBy { it.status }.eachCount() }
    val topStates = remember(atlas) {
        atlas.items.filter { it.state.isNotBlank() }
            .groupingBy { it.state }.eachCount().entries
            .sortedByDescending { it.value }.take(10)
    }
    val groups = remember(atlas) { atlas.sectors.groupBy { it.group } }
    val tiles = remember(atlas) { exploreTiles(atlas) }
    val building = remember(atlas) { atlas.items.filter { it.status == Status.UC }.take(14) }
    val total = rememberCountUp(atlas.items.size, 1500)
    val maxSector = remember(counts) { (counts.values.maxOrNull() ?: 1).toFloat() }

    // slow drifting hero gradient
    val inf = rememberInfiniteTransition(label = "hero")
    val drift by inf.animateFloat(
        0f, 1f, infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Reverse), label = "drift"
    )

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // ---------- hero ----------
        item {
            Box(
                Modifier.fillMaxWidth().entrance(0).clip(RoundedCornerShape(32.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF0F1A3D), Color(0xFF3A1E6B), Color(0xFF8A3045), Color(0xFFB4591F)),
                            start = Offset(0f, 0f),
                            end = Offset(500f + 700f * drift, 900f - 300f * drift)
                        )
                    )
                    .drawBehind {
                        drawCircle(Color.White.copy(alpha = 0.07f), size.width * 0.45f, Offset(size.width * 0.95f, size.height * 0.05f))
                        drawCircle(Color.White.copy(alpha = 0.05f), size.width * 0.3f, Offset(size.width * 0.1f, size.height * 1.05f))
                    }
                    .padding(24.dp)
            ) {
                Column {
                    Text(
                        "INDIA BUILDS ATLAS", style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f), letterSpacing = 2.5.sp
                    )
                    Text(
                        fmt(total),
                        style = MaterialTheme.typography.displayLarge.copy(
                            brush = Brush.linearGradient(listOf(Color.White, Color(0xFFFFD9A8)))
                        ),
                        modifier = Modifier.padding(top = 6.dp)
                    )
                    Text(
                        "projects, corridors and deals tracked across India",
                        style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.8f)
                    )
                    Spacer(Modifier.height(20.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        listOf(Status.OP, Status.UC, Status.PROP).forEach { s ->
                            val n = rememberCountUp(statusCounts[s] ?: 0)
                            Column(Modifier.bounceClick { onStatus(s) }) {
                                Text(fmt(n), color = Color.White, style = MaterialTheme.typography.headlineSmall)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Dot(s.color, 7)
                                    Text(
                                        "  " + s.label.substringBefore(" /"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.78f)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    Row(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(50))) {
                        Box(Modifier.weight(1f).fillMaxHeight().background(Color(0xFFFF9933)))
                        Box(Modifier.weight(1f).fillMaxHeight().background(Color.White))
                        Box(Modifier.weight(1f).fillMaxHeight().background(Color(0xFF138808)))
                    }
                }
            }
        }

        // ---------- search ----------
        item {
            GlassCard(Modifier.fillMaxWidth().entrance(1), radius = 50.dp, onClick = onSearch) {
                Row(Modifier.padding(horizontal = 22.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("⌕", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                    Text(
                        "  Search ${fmt(atlas.items.size)} projects, cities, sectors…",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1
                    )
                }
            }
        }

        // ---------- highlight stats ----------
        item {
            LazyRow(
                Modifier.entrance(2),
                contentPadding = PaddingValues(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { StatTile(atlas.items.count { it.path != null }, "Route corridors", Color(0xFF3B82F6)) }
                item { StatTile(atlas.items.count { "startups" in it.col }, "Startups", Color(0xFFF59E0B)) { onTile("col:startups") } }
                item { StatTile(atlas.items.count { "defence" in it.col }, "Defence entries", Color(0xFFEF4444)) { onTile("col:defence") } }
                item { StatTile(atlas.items.count { "labs" in it.col }, "Government labs", Color(0xFF14B8A6)) { onTile("col:labs") } }
                item { StatTile(atlas.partners.size, "Global deals", Color(0xFFEC4899)) { onTile("partners") } }
                item { StatTile(atlas.programmes.size, "Programmes", Color(0xFF94A3B8)) { onTile("programmes") } }
                item { StatTile(vm.places.size, "Places in search", Color(0xFF84CC16)) }
            }
        }

        // ---------- status donut ----------
        item {
            GlassCard(Modifier.fillMaxWidth().entrance(3)) {
                Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Donut(
                        parts = Status.values().map { (statusCounts[it] ?: 0).toFloat() to it.color },
                        modifier = Modifier.size(136.dp), stroke = 15.dp
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(fmt(total), style = MaterialTheme.typography.titleLarge)
                            Text(
                                "total", style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Column(Modifier.padding(start = 18.dp).weight(1f)) {
                        Status.values().forEach { s ->
                            Row(
                                Modifier.fillMaxWidth().bounceClick { onStatus(s) }.padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Dot(s.color, 10)
                                Text(
                                    s.label, Modifier.padding(start = 10.dp).weight(1f),
                                    style = MaterialTheme.typography.bodySmall, maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(fmt(statusCounts[s] ?: 0), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // ---------- collections ----------
        item { SectionHeader("Explore collections", "Curated views across the whole atlas", Modifier.padding(horizontal = 4.dp)) }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(tiles, key = { it.route }) { t ->
                    Box(
                        Modifier.width(224.dp).height(142.dp).bounceClick { onTile(t.route) }
                            .clip(RoundedCornerShape(26.dp))
                            .background(Brush.linearGradient(listOf(t.c1, t.c2)))
                            .drawBehind {
                                drawCircle(Color.White.copy(alpha = 0.10f), size.height * 0.75f, Offset(size.width, 0f))
                            }
                            .padding(18.dp)
                    ) {
                        Column(Modifier.align(Alignment.BottomStart)) {
                            Text(fmt(t.count), style = MaterialTheme.typography.headlineMedium, color = Color.White)
                            Text(
                                t.title, style = MaterialTheme.typography.titleSmall,
                                color = Color.White.copy(alpha = 0.92f), maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // ---------- under construction ----------
        if (building.isNotEmpty()) {
            item { SectionHeader("Under construction now", "Being built right now", Modifier.padding(horizontal = 4.dp)) }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(building, key = { it.id }) { p ->
                        ProjectCard(vm, p, onOpen, Modifier.width(300.dp))
                    }
                }
            }
        }

        // ---------- sectors ----------
        item { SectionHeader("Sectors", "${atlas.sectors.size} sectors, grouped", Modifier.padding(horizontal = 4.dp)) }
        groups.forEach { (group, secs) ->
            item {
                Column {
                    Text(
                        group.uppercase(), style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp, bottom = 10.dp), letterSpacing = 1.5.sp
                    )
                    LazyRow(contentPadding = PaddingValues(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(secs, key = { it.key }) { s ->
                            val n = counts[s.key] ?: 0
                            val frac = rememberGrow(n / maxSector, 150, 900)
                            GlassCard(Modifier.width(172.dp), radius = 24.dp, onClick = { onSector(s.key) }) {
                                Box(
                                    Modifier.drawBehind {
                                        drawCircle(s.color.copy(alpha = 0.14f), size.width * 0.5f, Offset(size.width, 0f))
                                    }
                                ) {
                                    Column(Modifier.padding(15.dp)) {
                                        Dot(s.color, 12)
                                        Text(
                                            s.label, style = MaterialTheme.typography.titleSmall,
                                            maxLines = 2, overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(top = 10.dp).height(40.dp)
                                        )
                                        Text(
                                            "$n projects", style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Box(
                                            Modifier.padding(top = 8.dp).fillMaxWidth().height(4.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                        ) {
                                            Box(
                                                Modifier.fillMaxWidth(frac.coerceIn(0.04f, 1f)).height(4.dp)
                                                    .clip(RoundedCornerShape(50)).background(s.color)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // ---------- states ----------
        item { SectionHeader("Top states and regions", "Where projects are concentrated", Modifier.padding(horizontal = 4.dp)) }
        item {
            val max = (topStates.firstOrNull()?.value ?: 1).toFloat()
            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    topStates.forEachIndexed { i, (name, n) ->
                        val frac = rememberGrow(n / max, 80 * i, 1000)
                        Column {
                            Row {
                                Text(
                                    "${i + 1}", style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(24.dp)
                                )
                                Text(name, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                Text("$n", fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.height(7.dp))
                            Box(
                                Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Box(
                                    Modifier.fillMaxWidth(frac.coerceIn(0.02f, 1f)).height(7.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(MaterialTheme.colorScheme.primary, Color(0xFFEC4899))
                                            )
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
