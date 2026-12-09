package com.rigatoni534.pastaloader.legacy

import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.circle
import androidx.graphics.shapes.star

/** Material-style blobs (cookies, clovers, bursts…) for Views, which don't have Compose's MaterialShapes. */
object Shapes {
    val circle: RoundedPolygon = RoundedPolygon.circle(numVertices = 9).normalized()
    val cookie9: RoundedPolygon = RoundedPolygon.star(9, innerRadius = 0.8f, rounding = CornerRounding(0.5f)).normalized()

    /** The twelve shapes the jelly background uses. */
    val jelly: List<RoundedPolygon> = listOf(
        cookie9,
        RoundedPolygon.star(4, innerRadius = 0.35f, rounding = CornerRounding(0.4f)).normalized(),     // clover
        RoundedPolygon.star(8, innerRadius = 0.7f, rounding = CornerRounding(0.2f)).normalized(),       // sunny
        RoundedPolygon.star(10, innerRadius = 0.75f, rounding = CornerRounding(0.3f)).normalized(),     // soft burst
        RoundedPolygon.star(5, innerRadius = 0.45f, rounding = CornerRounding(0.35f)).normalized(),     // flower
        RoundedPolygon.star(6, innerRadius = 0.8f, rounding = CornerRounding(0.5f)).normalized(),       // cookie 6
        RoundedPolygon(5, rounding = CornerRounding(0.2f)).normalized(),                          // pentagon
        RoundedPolygon.star(7, innerRadius = 0.6f, rounding = CornerRounding(0.4f)).normalized(),       // puffy
        RoundedPolygon.star(4, innerRadius = 0.85f, rounding = CornerRounding(0.4f)).normalized(),      // cookie 4
        RoundedPolygon(6, rounding = CornerRounding(0.12f)).normalized(),                         // gem
        RoundedPolygon.star(8, innerRadius = 0.5f, rounding = CornerRounding(0.35f)).normalized(),      // clover 8
        RoundedPolygon.star(12, innerRadius = 0.75f, rounding = CornerRounding(0.1f)).normalized(),     // burst
    )

    /** The shapes the big header shape cycles through when tapped. */
    val hero: List<RoundedPolygon> = listOf(cookie9, jelly[1], jelly[3], jelly[4], jelly[2])
}
