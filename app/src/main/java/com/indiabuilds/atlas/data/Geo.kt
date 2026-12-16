package com.indiabuilds.atlas.data

import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

const val LON0 = 67.5
const val LAT1 = 37.5
const val LON_K = 0.93
val WORLD_W = ((98.0 - LON0) * LON_K).toFloat()
val WORLD_H = (LAT1 - 6.0).toFloat()

fun worldX(lon: Double): Float = ((lon - LON0) * LON_K).toFloat()
fun worldY(lat: Double): Float = (LAT1 - lat).toFloat()

fun buildLandPath(states: List<GeoState>): Path {
    val path = Path()
    path.fillType = PathFillType.EvenOdd
    for (s in states) for (r in s.rings) {
        var i = 0
        while (i + 1 < r.size) {
            val x = worldX(r[i].toDouble())
            val y = worldY(r[i + 1].toDouble())
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            i += 2
        }
        path.close()
    }
    return path
}

fun buildRoutePath(pts: List<Pair<Double, Double>>): Path {
    val path = Path()
    pts.forEachIndexed { i, (lat, lon) ->
        val x = worldX(lon)
        val y = worldY(lat)
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    return path
}

fun distKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6371.0
    val p1 = Math.toRadians(lat1)
    val p2 = Math.toRadians(lat2)
    val dp = Math.toRadians(lat2 - lat1)
    val dl = Math.toRadians(lon2 - lon1)
    val a = sin(dp / 2) * sin(dp / 2) + cos(p1) * cos(p2) * sin(dl / 2) * sin(dl / 2)
    return 2 * r * atan2(sqrt(a), sqrt(1 - a))
}

fun buildStatePath(s: GeoState): Path {
    val path = Path()
    path.fillType = PathFillType.EvenOdd
    for (r in s.rings) {
        var i = 0
        while (i + 1 < r.size) {
            val x = worldX(r[i].toDouble())
            val y = worldY(r[i + 1].toDouble())
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            i += 2
        }
        path.close()
    }
    return path
}

/** Even-odd ray casting across all rings of a state. */
fun pointInState(s: GeoState, lon: Double, lat: Double): Boolean {
    val b = s.bbox
    if (lon < b[0] || lon > b[2] || lat < b[1] || lat > b[3]) return false
    var inside = false
    for (r in s.rings) {
        var j = r.size - 2
        var i = 0
        while (i + 1 < r.size) {
            val xi = r[i].toDouble(); val yi = r[i + 1].toDouble()
            val xj = r[j].toDouble(); val yj = r[j + 1].toDouble()
            if ((yi > lat) != (yj > lat) && lon < (xj - xi) * (lat - yi) / (yj - yi) + xi) inside = !inside
            j = i
            i += 2
        }
    }
    return inside
}
