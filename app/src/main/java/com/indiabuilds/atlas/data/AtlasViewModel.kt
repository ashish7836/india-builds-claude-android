package com.indiabuilds.atlas.data

import android.app.Application
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Path
import androidx.lifecycle.AndroidViewModel
import kotlin.concurrent.thread
import kotlin.math.sqrt

class AtlasViewModel(app: Application) : AndroidViewModel(app) {

    var ready by mutableStateOf(false)
        private set
    private var atlasState by mutableStateOf<Atlas?>(null)
    val atlas: Atlas get() = atlasState!!

    var places by mutableStateOf<List<Place>>(emptyList())
        private set
    var geo by mutableStateOf<List<GeoState>>(emptyList())
        private set
    var land by mutableStateOf<Path?>(null)
        private set
    var statePaths by mutableStateOf<List<Path>>(emptyList())
        private set
    /** 0..1 per state: how many projects fall inside it (sqrt scaled). */
    var density by mutableStateOf<FloatArray>(FloatArray(0))
        private set

    init {
        thread {
            val a = AtlasLoader.loadAtlas(app, "atlas_all.json")
            val g = AtlasLoader.loadGeo(app)
            val counts = IntArray(g.size)
            for (p in a.items) {
                val la = p.lat ?: continue
                val lo = p.lon ?: continue
                var hit = -1
                for (i in g.indices) if (pointInState(g[i], lo, la)) { hit = i; break }
                if (hit < 0) {
                    // coastal points can fall just outside the simplified outline: use the nearest centre
                    var bd = 9.0
                    for (i in g.indices) {
                        val dx = g[i].cx - lo; val dy = g[i].cy - la
                        val d = (dx * dx + dy * dy).toDouble()
                        if (d < bd) { bd = d; hit = i }
                    }
                }
                if (hit >= 0) counts[hit]++
            }
            val mx = (counts.maxOrNull() ?: 1).coerceAtLeast(1).toFloat()
            val dens = FloatArray(g.size) { sqrt(counts[it] / mx) }
            places = AtlasLoader.loadPlaces(app)
            geo = g
            land = buildLandPath(g)
            statePaths = g.map { buildStatePath(it) }
            density = dens
            atlasState = a
            ready = true
        }
    }

    var query by mutableStateOf("")
    var sectors by mutableStateOf(setOf<String>())
    var statuses by mutableStateOf(setOf<Status>())
    var states by mutableStateOf(setOf<String>())
    var kinds by mutableStateOf(setOf<String>())
    var area by mutableStateOf<Place?>(null)
    var radiusKm by mutableIntStateOf(75)
    /** null = dark (default look); true/false once the user picks */
    var darkOverride by mutableStateOf<Boolean?>(null)

    val filtered: List<Project> by derivedStateOf {
        val a = atlasState
        if (a == null) emptyList() else {
            val q = query.trim().lowercase()
            val ar = area
            a.items.filter { p ->
                (sectors.isEmpty() || p.sector in sectors) &&
                    (statuses.isEmpty() || p.status in statuses) &&
                    (states.isEmpty() || p.state in states) &&
                    (kinds.isEmpty() || p.tags.any { it in kinds }) &&
                    (q.isEmpty() || p.haystack.contains(q)) &&
                    (ar == null || (p.lat != null && p.lon != null &&
                        distKm(p.lat, p.lon, ar.lat, ar.lon) <= radiusKm))
            }.sortedBy { it.name }
        }
    }

    val activeFilterCount: Int
        get() = (if (sectors.isNotEmpty()) 1 else 0) + (if (statuses.isNotEmpty()) 1 else 0) +
            (if (states.isNotEmpty()) 1 else 0) + (if (kinds.isNotEmpty()) 1 else 0) +
            (if (area != null) 1 else 0)

    fun clearFilters() {
        sectors = emptySet(); statuses = emptySet(); states = emptySet()
        kinds = emptySet(); area = null; query = ""
    }

    fun toggleSector(k: String) { sectors = if (k in sectors) sectors - k else sectors + k }
    fun toggleStatus(s: Status) { statuses = if (s in statuses) statuses - s else statuses + s }
    fun toggleState(s: String) { states = if (s in states) states - s else states + s }
    fun toggleKind(k: String) { kinds = if (k in kinds) kinds - k else kinds + k }

    fun nearby(p: Project, km: Double = 150.0, limit: Int = 10): List<Project> {
        val la = p.lat ?: return emptyList()
        val lo = p.lon ?: return emptyList()
        return atlas.items.asSequence()
            .filter { it.id != p.id && it.lat != null && it.lon != null }
            .map { it to distKm(la, lo, it.lat!!, it.lon!!) }
            .filter { it.second <= km }
            .sortedBy { it.second }
            .take(limit).map { it.first }.toList()
    }
}
