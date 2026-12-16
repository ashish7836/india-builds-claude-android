package com.indiabuilds.atlas.data

import androidx.compose.ui.graphics.Color

class CTab(val label: String, val test: (Project) -> Boolean)

class CollectionSpec(
    val id: String,
    val title: String,
    val blurb: String,
    val c1: Color,
    val c2: Color,
    val tabs: List<CTab>
)

private val ALL = CTab("All") { true }

val COLLECTIONS: List<CollectionSpec> = listOf(
    CollectionSpec(
        "defence", "Defence & deals",
        "Army, Navy and Air Force programmes, industry corridors and government-to-government deals.",
        Color(0xFF7F1D1D), Color(0xFFEF4444),
        listOf(
            ALL,
            CTab("Army") { "army" in it.tags },
            CTab("Navy") { "navy" in it.tags },
            CTab("Air Force") { "iaf" in it.tags },
            CTab("Industry") { "def_ind" in it.col },
            CTab("Deals") { "deal" in it.tags }
        )
    ),
    CollectionSpec(
        "startups", "Startups",
        "Early-stage companies building in space, drones, AI, chips and more.",
        Color(0xFF78350F), Color(0xFFF59E0B), listOf(ALL)
    ),
    CollectionSpec(
        "labs", "Government labs",
        "National laboratories, research agencies and institutes.",
        Color(0xFF134E4A), Color(0xFF14B8A6), listOf(ALL)
    ),
    CollectionSpec(
        "deep", "Deep-tech radar",
        "Semiconductors, AI, quantum, space and other frontier technology, by stage.",
        Color(0xFF312E81), Color(0xFF6366F1),
        listOf(
            ALL,
            CTab("Present") { it.status == Status.OP },
            CTab("Being built") { it.status == Status.UC || it.status == Status.PART },
            CTab("Planned") { it.status == Status.PROP }
        )
    ),
    CollectionSpec(
        "ev", "Electric vehicles",
        "EV plants, gigafactories, charging networks and e-bus fleets.",
        Color(0xFF365314), Color(0xFF84CC16), listOf(ALL)
    ),
    CollectionSpec(
        "pipeline", "Infrastructure pipeline",
        "Airports, ports, rail, metros, expressways, bridges and new cities.",
        Color(0xFF1E3A8A), Color(0xFF3B82F6),
        listOf(
            ALL,
            CTab("Airports") { it.fam == "airports" },
            CTab("Ports") { it.fam == "ports" },
            CTab("Rail") { it.fam == "rail" || it.fam == "hsrail" || it.fam == "rrts" },
            CTab("Metro") { it.fam == "metro" },
            CTab("Cities") { it.fam == "cities" || it.fam == "industry" || it.fam == "smart" || "redev" in it.tags },
            CTab("Roads") { it.fam == "roads" || it.fam == "bridges" }
        )
    )
)

class Tile(val route: String, val title: String, val blurb: String, val c1: Color, val c2: Color, val count: Int)

fun exploreTiles(atlas: Atlas): List<Tile> {
    val out = ArrayList<Tile>()
    for (c in COLLECTIONS) {
        val n = atlas.items.count { c.id in it.col }
        if (n > 0) out.add(Tile("col:${c.id}", c.title, c.blurb, c.c1, c.c2, n))
    }
    if (atlas.partners.isNotEmpty()) out.add(
        Tile("partners", "Global deals", "Offers and partnerships from other countries, by country.",
            Color(0xFF831843), Color(0xFFEC4899), atlas.partners.size)
    )
    if (atlas.programmes.isNotEmpty()) out.add(
        Tile("programmes", "National programmes", "Flagship missions and schemes behind the projects.",
            Color(0xFF0F172A), Color(0xFF64748B), atlas.programmes.size)
    )
    return out
}
