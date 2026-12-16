package com.indiabuilds.atlas.data

import android.content.Context
import androidx.compose.ui.graphics.Color
import org.json.JSONArray
import org.json.JSONObject

enum class Status(val key: String, val label: String, val color: Color) {
    OP("op", "Operational", Color(0xFF34D399)),
    PART("part", "Partly operational", Color(0xFF2DD4BF)),
    UC("uc", "Under construction", Color(0xFFFBBF24)),
    PROP("prop", "Proposed / approved", Color(0xFF818CF8));

    companion object {
        fun of(key: String): Status = values().firstOrNull { it.key == key } ?: PROP
    }
}

val KIND_ORDER = listOf("startup", "deal", "lab", "army", "navy", "iaf", "redev")
val KIND_LABELS = mapOf(
    "startup" to "Startup", "deal" to "Deal", "lab" to "Gov lab",
    "army" to "Army", "navy" to "Navy", "iaf" to "Air Force", "redev" to "Redevelopment"
)

data class Sector(val key: String, val label: String, val group: String, val color: Color)

data class Project(
    val id: String,
    val name: String,
    val sector: String,
    val fam: String,
    val status: Status,
    val state: String,
    val lat: Double?,
    val lon: Double?,
    val description: String,
    val facts: List<String>,
    val tags: List<String>,
    val col: Set<String>,
    val path: List<Pair<Double, Double>>?,
    val haystack: String
)

data class Programme(val name: String, val category: String, val description: String, val facts: List<String>)

data class Partner(
    val country: String,
    val org: String,
    val area: String,
    val status: Status,
    val sector: String,
    val description: String,
    val facts: List<String>
)

data class Place(val name: String, val state: String, val lat: Double, val lon: Double, val kind: String, val prio: Int)

class GeoState(val name: String, val rings: List<FloatArray>, val cx: Float, val cy: Float, val area: Float) {
    val bbox: FloatArray = run {
        var x0 = Float.MAX_VALUE; var y0 = Float.MAX_VALUE; var x1 = -Float.MAX_VALUE; var y1 = -Float.MAX_VALUE
        for (r in rings) {
            var i = 0
            while (i + 1 < r.size) {
                if (r[i] < x0) x0 = r[i]; if (r[i] > x1) x1 = r[i]
                if (r[i + 1] < y0) y0 = r[i + 1]; if (r[i + 1] > y1) y1 = r[i + 1]
                i += 2
            }
        }
        floatArrayOf(x0, y0, x1, y1)
    }
}

data class Atlas(
    val name: String,
    val asOf: String,
    val sectors: List<Sector>,
    val items: List<Project>,
    val programmes: List<Programme>,
    val partners: List<Partner>
) {
    val sectorMap: Map<String, Sector> = sectors.associateBy { it.key }
    val states: List<String> = items.map { it.state }.filter { it.isNotBlank() }.distinct().sorted()
    val kinds: List<String> = KIND_ORDER.filter { k -> items.any { k in it.tags } }
}

private fun JSONArray?.strings(): List<String> =
    if (this == null) emptyList() else List(length()) { getString(it) }

private fun JSONObject.doubleOrNull(key: String): Double? =
    if (has(key) && !isNull(key)) getDouble(key) else null

private fun readAsset(ctx: Context, name: String): String =
    ctx.assets.open(name).bufferedReader().use { it.readText() }

object AtlasLoader {

    fun loadAtlas(ctx: Context, file: String): Atlas {
        val root = JSONObject(readAsset(ctx, file))
        val secArr = root.getJSONArray("sectors")
        val sectors = List(secArr.length()) {
            val o = secArr.getJSONObject(it)
            Sector(
                o.getString("key"), o.getString("label"), o.getString("group"),
                Color(android.graphics.Color.parseColor(o.getString("color")))
            )
        }
        val labelOf = sectors.associate { it.key to it.label }

        val itemArr = root.getJSONArray("items")
        val items = List(itemArr.length()) {
            val o = itemArr.getJSONObject(it)
            val pathArr = o.optJSONArray("path")
            val path = if (pathArr == null) null else List(pathArr.length()) { i ->
                val pt = pathArr.getJSONArray(i)
                Pair(pt.getDouble(0), pt.getDouble(1))
            }
            val name = o.getString("n")
            val sector = o.getString("s")
            val state = o.optString("stt", "")
            val desc = o.optString("d", "")
            val facts = o.optJSONArray("f").strings()
            val tags = o.optJSONArray("t").strings()
            Project(
                id = o.getString("id"),
                name = name,
                sector = sector,
                fam = o.optString("fam", sector),
                status = Status.of(o.getString("st")),
                state = state,
                lat = o.doubleOrNull("lat"),
                lon = o.doubleOrNull("lon"),
                description = desc,
                facts = facts,
                tags = tags,
                col = o.optJSONArray("col").strings().toSet(),
                path = path,
                haystack = (name + " " + state + " " + desc + " " + (labelOf[sector] ?: "") + " " +
                    tags.joinToString(" ") + " " + facts.joinToString(" ")).lowercase()
            )
        }

        val progArr = root.optJSONArray("programmes")
        val programmes = if (progArr == null) emptyList() else List(progArr.length()) {
            val o = progArr.getJSONObject(it)
            Programme(o.getString("n"), o.optString("c"), o.optString("d"), o.optJSONArray("f").strings())
        }
        val partArr = root.optJSONArray("partners")
        val partners = if (partArr == null) emptyList() else List(partArr.length()) {
            val o = partArr.getJSONObject(it)
            Partner(
                o.optString("co"), o.optString("org"), o.optString("area"),
                Status.of(o.optString("st")), o.optString("s"), o.optString("d"),
                o.optJSONArray("f").strings()
            )
        }
        return Atlas(root.getString("name"), root.getString("asOf"), sectors, items, programmes, partners)
    }

    fun loadPlaces(ctx: Context): List<Place> {
        val a = JSONArray(readAsset(ctx, "places.json"))
        return List(a.length()) {
            val o = a.getJSONObject(it)
            Place(o.getString("n"), o.optString("st"), o.getDouble("lat"), o.getDouble("lon"), o.optString("k"), o.optInt("p", 1))
        }
    }

    fun loadGeo(ctx: Context): List<GeoState> {
        val states = JSONObject(readAsset(ctx, "india_geo.json")).getJSONArray("states")
        return List(states.length()) { i ->
            val s = states.getJSONObject(i)
            val rs = s.getJSONArray("r")
            val rings = List(rs.length()) { j ->
                val a = rs.getJSONArray(j)
                FloatArray(a.length()) { k -> a.getDouble(k).toFloat() }
            }
            val c = s.getJSONArray("c")
            GeoState(s.getString("n"), rings, c.getDouble(0).toFloat(), c.getDouble(1).toFloat(), s.getDouble("a").toFloat())
        }
    }
}
