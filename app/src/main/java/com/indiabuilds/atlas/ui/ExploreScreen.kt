package com.indiabuilds.atlas.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.indiabuilds.atlas.data.AtlasViewModel
import com.indiabuilds.atlas.data.COLLECTIONS
import com.indiabuilds.atlas.data.Project
import com.indiabuilds.atlas.data.Status
import com.indiabuilds.atlas.data.exploreTiles

@Composable
fun ExploreScreen(vm: AtlasViewModel, route: String?, onRoute: (String?) -> Unit, onOpen: (Project) -> Unit) {
    val atlas = vm.atlas
    AnimatedContent(
        targetState = route,
        transitionSpec = {
            if (targetState != null && initialState == null)
                (fadeIn(tween(280)) + slideInHorizontally(tween(320)) { it / 6 }) togetherWith
                    (fadeOut(tween(140)) + slideOutHorizontally(tween(260)) { -it / 8 })
            else
                (fadeIn(tween(280)) + slideInHorizontally(tween(320)) { -it / 6 }) togetherWith
                    (fadeOut(tween(140)) + slideOutHorizontally(tween(260)) { it / 8 })
        },
        label = "explore"
    ) { r ->
        when {
            r == null -> {
                val tiles = remember(atlas) { exploreTiles(atlas) }
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    itemsIndexed(tiles, key = { _, t -> t.route }) { i, t ->
                        Box(
                            Modifier.fillMaxWidth().height(156.dp).entrance(i)
                                .bounceClick { onRoute(t.route) }
                                .clip(RoundedCornerShape(30.dp))
                                .background(Brush.linearGradient(listOf(t.c1, t.c2)))
                                .drawBehind {
                                    drawCircle(Color.White.copy(alpha = 0.10f), size.height * 0.9f, Offset(size.width, 0f))
                                    drawCircle(Color.White.copy(alpha = 0.06f), size.height * 0.6f, Offset(size.width * 0.78f, size.height))
                                }
                                .padding(22.dp)
                        ) {
                            Text(
                                fmt(t.count), style = MaterialTheme.typography.displayMedium,
                                color = Color.White.copy(alpha = 0.95f), modifier = Modifier.align(Alignment.TopEnd)
                            )
                            Column(Modifier.align(Alignment.BottomStart).fillMaxWidth(0.8f)) {
                                Text(t.title, style = MaterialTheme.typography.titleLarge, color = Color.White)
                                Text(
                                    t.blurb, style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.85f), maxLines = 2
                                )
                            }
                        }
                    }
                }
            }
            r == "partners" -> PartnersScreen(vm, onBack = { onRoute(null) })
            r == "programmes" -> ProgrammesScreen(vm, onBack = { onRoute(null) })
            r.orEmpty().startsWith("col:") -> {
                val spec = COLLECTIONS.firstOrNull { it.id == r.orEmpty().removePrefix("col:") }
                if (spec != null) CollectionScreen(vm, spec.id, onBack = { onRoute(null) }, onOpen = onOpen)
            }
            else -> {}
        }
    }
}

@Composable
private fun BackHeader(title: String, blurb: String, c1: Color, c2: Color, count: Int, onBack: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(listOf(c1, c2)))
            .drawBehind { drawCircle(Color.White.copy(alpha = 0.10f), size.height * 0.9f, Offset(size.width, 0f)) }
            .padding(22.dp)
    ) {
        Column {
            Text(
                "←  All collections", color = Color.White.copy(alpha = 0.9f),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.clip(RoundedCornerShape(50)).bounceClick { onBack() }
                    .background(Color.Black.copy(alpha = 0.22f)).padding(horizontal = 12.dp, vertical = 6.dp)
            )
            Text(title, style = MaterialTheme.typography.headlineMedium, color = Color.White, modifier = Modifier.padding(top = 14.dp))
            Text(blurb, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f), modifier = Modifier.padding(top = 4.dp))
            Text(
                "${fmt(count)} entries", style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.9f), modifier = Modifier.padding(top = 10.dp)
            )
        }
    }
}

@Composable
fun CollectionScreen(vm: AtlasViewModel, id: String, onBack: () -> Unit, onOpen: (Project) -> Unit) {
    val atlas = vm.atlas
    val spec = COLLECTIONS.first { it.id == id }
    var tab by rememberSaveable(id) { mutableIntStateOf(0) }
    var chip by rememberSaveable(id) { mutableStateOf<String?>(null) }
    var statuses by remember(id) { mutableStateOf(setOf<Status>()) }

    val base = remember(atlas, id) { atlas.items.filter { id in it.col } }
    val tabIdx = tab.coerceIn(0, spec.tabs.size - 1)
    val byTab = remember(base, tabIdx) { base.filter { spec.tabs[tabIdx].test(it) } }
    val sectorCounts = remember(byTab) { byTab.groupingBy { it.sector }.eachCount() }
    val activeChip = if (chip != null && sectorCounts.containsKey(chip)) chip else null
    val list = remember(byTab, activeChip, statuses) {
        byTab.filter { (activeChip == null || it.sector == activeChip) && (statuses.isEmpty() || it.status in statuses) }
            .sortedWith(compareBy({ it.status.ordinal }, { it.name }))
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { BackHeader(spec.title, spec.blurb, spec.c1, spec.c2, base.size, onBack) }
        if (spec.tabs.size > 1) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(spec.tabs.size) { i ->
                        val n = base.count { spec.tabs[i].test(it) }
                        FilterPill("${spec.tabs[i].label} · $n", tabIdx == i) { tab = i; chip = null }
                    }
                }
            }
        }
        if (sectorCounts.size > 1) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { FilterPill("All fields", activeChip == null) { chip = null } }
                    items(sectorCounts.entries.sortedByDescending { it.value }.map { it.key }) { k ->
                        val s = atlas.sectorMap[k]
                        FilterPill("${s?.label ?: k} · ${sectorCounts[k]}", activeChip == k, s?.color) {
                            chip = if (activeChip == k) null else k
                        }
                    }
                }
            }
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(Status.values().toList()) { s ->
                    FilterPill(s.label, s in statuses, s.color) {
                        statuses = if (s in statuses) statuses - s else statuses + s
                    }
                }
            }
        }
        item {
            Text(
                "${list.size} shown", style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
            )
        }
        if (list.isEmpty()) item { EmptyNote("Nothing here with these filters.") }
        itemsIndexed(list, key = { _, p -> p.id }) { i, p -> ProjectCard(vm, p, onOpen, index = i) }
    }
}

@Composable
fun PartnersScreen(vm: AtlasViewModel, onBack: () -> Unit) {
    val atlas = vm.atlas
    var country by rememberSaveable { mutableStateOf<String?>(null) }
    val countries = remember(atlas) {
        atlas.partners.groupingBy { it.country }.eachCount().entries.sortedByDescending { it.value }
    }
    val list = remember(atlas, country) {
        atlas.partners.filter { country == null || it.country == country }
    }
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            BackHeader(
                "Global deals", "Offers and partnerships from other countries.",
                Color(0xFF831843), Color(0xFFEC4899), atlas.partners.size, onBack
            )
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { FilterPill("All · ${atlas.partners.size}", country == null) { country = null } }
                items(countries) { e ->
                    FilterPill("${e.key} · ${e.value}", country == e.key) {
                        country = if (country == e.key) null else e.key
                    }
                }
            }
        }
        itemsIndexed(list) { i, p ->
            val sector = atlas.sectorMap[p.sector]
            GlassCard(Modifier.fillMaxWidth().entrance(i), radius = 26.dp) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        "${p.country}  ·  ${p.area}".uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = sector?.color ?: MaterialTheme.colorScheme.primary
                    )
                    Text(p.org, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 4.dp))
                    Text(
                        p.description, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                    p.facts.forEach {
                        Text("•  $it", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
                    }
                    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusPill(p.status)
                        if (sector != null) Pill(sector.label, sector.color)
                    }
                }
            }
        }
    }
}

@Composable
fun ProgrammesScreen(vm: AtlasViewModel, onBack: () -> Unit) {
    val atlas = vm.atlas
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            BackHeader(
                "National programmes", "Flagship missions and schemes behind the projects.",
                Color(0xFF0F172A), Color(0xFF64748B), atlas.programmes.size, onBack
            )
        }
        itemsIndexed(atlas.programmes) { i, p ->
            GlassCard(Modifier.fillMaxWidth().entrance(i), radius = 26.dp) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        p.category.uppercase(), style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(p.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 4.dp))
                    Text(
                        p.description, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                    p.facts.forEach {
                        Text("•  $it", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
        }
    }
}
