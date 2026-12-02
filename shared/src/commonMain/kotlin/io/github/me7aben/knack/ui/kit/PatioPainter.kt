@file:Suppress("MagicNumber") // The patio is laid out in design units; the numbers are the drawing.

package io.github.me7aben.knack.ui.kit

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.painter.Painter
import io.github.me7aben.knack.ui.interaction.TapZone

// Design units: a home patio seen from the front, upright for a phone.
private val Design = Size(440f, 560f)
private const val FLOOR_TOP = 285f
private const val INK = 4f
private const val THIN = 2.5f
private const val TILE = 55f

private val Wall = Color(0xFFE9D3A6)
private val WallShade = Color(0xFFD9BE8A)
private val Floor = Color(0xFFC9714A)
private val FloorLine = Color(0xFFA9583A)
private val Roof = Color(0xFF8D9AA3)
private val Tire = Color(0xFF2A2D30)
private val TireInner = Color(0xFF55595D)
private val Barrel = Color(0xFF2F6FB0)
private val BarrelLid = Color(0xFF235688)
private val Bucket = Color(0xFFE0A93A)
private val BucketShade = Color(0xFFC08A22)
private val Pot = Color(0xFFB4532A)
private val Leaf = Color(0xFF3E8E4A)
private val LeafDark = Color(0xFF2C6B37)
private val Saucer = Color(0xFF9C4524)
private val Water = Color(0xFF6FB8DF)
private val WaterDeep = Color(0xFF4A93BF)
private val Larva = Color(0xFF3A3326)
private val Shadow = Color(0x33000000)
private val SaucerRim = Color(0xFF7A3418)
private val WaterShine = Color(0xCCFFFFFF)
private val Rope = Color(0xFF6B5B45)
private val ShirtColor = Color(0xFFEF6F6C)
private val TowelColor = Color(0xFF6CB4A8)
private val BroomStick = Color(0xFF9B6B3D)
private val BroomHead = Color(0xFFD9B44A)

// Where each thing is, in design units; the tap zones follow these boxes.
private val ShelterBox = Rect(18f, 120f, 150f, 330f)
private val TiresBox = Rect(30f, 200f, 138f, 326f)
private val BarrelBox = Rect(300f, 175f, 405f, 335f)
private val BucketsBox = Rect(160f, 222f, 285f, 292f)
private val ClothesBox = Rect(150f, 40f, 400f, 140f)
private val PlantBox = Rect(180f, 300f, 290f, 418f)
private val SaucerBox = Rect(128f, 400f, 342f, 470f)
private val BroomBox = Rect(355f, 350f, 432f, 535f)

private const val BUCKET_WIDTH = 52f
private const val BUCKET_GAP = 70f
private const val TIRES = 3
private const val TIRE_HEIGHT = 40f
private const val SHIRT = 0
private const val LEAVES = 7
private const val LEAF_SPREAD = 46f
private const val LEAF_RISE = 70f
private const val LEAF_LONG = 30f
private const val LEAF_WIDE = 14f
private const val ZONE_MARGIN = 6f

private fun Rect.toZone(id: String) =
    TapZone(
        id,
        (left - ZONE_MARGIN) / Design.width,
        (top - ZONE_MARGIN) / Design.height,
        (right + ZONE_MARGIN) / Design.width,
        (bottom + ZONE_MARGIN) / Design.height,
    )

/**
 * The zones of [PatioPainter], ids as in the dengue kit: `tires`, `barrel`, `buckets`, `clothes`,
 * `plant`, `saucer` (the plate under the pot, with water: the breeding site to find) and `broom`.
 */
val PatioZones: List<TapZone> =
    listOf(
        TiresBox.toZone("tires"),
        BarrelBox.toZone("barrel"),
        BucketsBox.toZone("buckets"),
        ClothesBox.toZone("clothes"),
        PlantBox.toZone("plant"),
        SaucerBox.toZone("saucer"),
        BroomBox.toZone("broom"),
    )

/**
 * A home patio where almost everything is done right against the dengue mosquito: the tires are
 * under a roof, the water barrel is covered and the buckets are upside down. One breeding site is
 * left, easy to miss: the plate under the potted plant, holding water.
 */
class PatioPainter : Painter() {
    override val intrinsicSize: Size = Design

    override fun DrawScope.onDraw() {
        scale(size.width / Design.width, size.height / Design.height, pivot = Offset.Zero) {
            drawBackdrop()
            drawShelterAndTires()
            drawBarrel()
            drawBuckets()
            drawClothes()
            drawBroom()
            drawPlant()
        }
    }

    private fun DrawScope.drawBackdrop() {
        drawRect(
            Brush.verticalGradient(listOf(Wall, WallShade), endY = FLOOR_TOP),
            Offset.Zero,
            Size(Design.width, FLOOR_TOP),
        )
        drawRect(Floor, Offset(0f, FLOOR_TOP), Size(Design.width, Design.height - FLOOR_TOP))
        var x = 0f
        while (x < Design.width) {
            drawLine(FloorLine, Offset(x, FLOOR_TOP), Offset(x - TILE, Design.height), THIN)
            x += TILE
        }
        var y = FLOOR_TOP + TILE / 2
        while (y < Design.height) {
            drawLine(FloorLine, Offset(0f, y), Offset(Design.width, y), THIN)
            y += TILE
        }
        drawLine(SceneInk.Ink, Offset(0f, FLOOR_TOP), Offset(Design.width, FLOOR_TOP), INK)
    }

    /** Old tires stacked dry under a small roof. */
    private fun DrawScope.drawShelterAndTires() {
        val roof =
            Path().apply {
                moveTo(ShelterBox.left - 8f, ShelterBox.top + 30f)
                lineTo(ShelterBox.right + 10f, ShelterBox.top)
                lineTo(ShelterBox.right + 10f, ShelterBox.top + 16f)
                lineTo(ShelterBox.left - 8f, ShelterBox.top + 46f)
                close()
            }
        drawLine(
            SceneInk.Ink,
            Offset(ShelterBox.left + 6f, ShelterBox.top + 40f),
            Offset(ShelterBox.left + 6f, ShelterBox.bottom),
            INK,
        )
        drawLine(
            SceneInk.Ink,
            Offset(ShelterBox.right, ShelterBox.top + 12f),
            Offset(ShelterBox.right, ShelterBox.bottom),
            INK,
        )
        drawPath(roof, Roof)
        drawPath(roof, SceneInk.Ink, style = Stroke(INK))
        for (i in 0 until TIRES) {
            val top = TiresBox.bottom - TIRE_HEIGHT * (i + 1) - 2f
            val box = Rect(TiresBox.left, top, TiresBox.right, top + TIRE_HEIGHT)
            drawRoundRect(Tire, box.topLeft, box.size, CornerRadius(TIRE_HEIGHT / 2))
            drawRoundRect(TireInner, box.topLeft + Offset(22f, 12f), Size(box.width - 44f, 14f), CornerRadius(7f))
            drawRoundRect(SceneInk.Ink, box.topLeft, box.size, CornerRadius(TIRE_HEIGHT / 2), style = Stroke(THIN))
        }
    }

    /** The water barrel, with its lid on. */
    private fun DrawScope.drawBarrel() {
        val body = Rect(BarrelBox.left, BarrelBox.top + 18f, BarrelBox.right, BarrelBox.bottom)
        drawRoundRect(
            Brush.horizontalGradient(listOf(BarrelLid, Barrel, BarrelLid), startX = body.left, endX = body.right),
            body.topLeft,
            body.size,
            CornerRadius(10f),
        )
        for (ring in listOf(0.33f, 0.66f)) {
            val y = body.top + body.height * ring
            drawLine(BarrelLid, Offset(body.left, y), Offset(body.right, y), INK)
        }
        drawRoundRect(SceneInk.Ink, body.topLeft, body.size, CornerRadius(10f), style = Stroke(INK))
        val lid = Rect(BarrelBox.left - 6f, BarrelBox.top, BarrelBox.right + 6f, BarrelBox.top + 24f)
        drawRoundRect(BarrelLid, lid.topLeft, lid.size, CornerRadius(8f))
        drawRoundRect(SceneInk.Ink, lid.topLeft, lid.size, CornerRadius(8f), style = Stroke(INK))
    }

    /** Two buckets turned upside down: the closed bottom up, the wide rim on the floor, the handle fallen aside. */
    private fun DrawScope.drawBuckets() {
        for (i in 0..1) {
            val left = BucketsBox.left + i * BUCKET_GAP
            val top = BucketsBox.top + 8f
            drawOval(Shadow, Offset(left - 6f, BucketsBox.bottom - 8f), Size(BUCKET_WIDTH + 12f, 14f))
            val bucket =
                Path().apply {
                    moveTo(left + 9f, top)
                    lineTo(left + BUCKET_WIDTH - 9f, top)
                    lineTo(left + BUCKET_WIDTH, BucketsBox.bottom - 12f)
                    lineTo(left, BucketsBox.bottom - 12f)
                    close()
                }
            drawPath(bucket, Bucket)
            drawPath(bucket, SceneInk.Ink, style = Stroke(INK))
            // The closed bottom, now on top.
            val base = Rect(left + 9f, top - 6f, left + BUCKET_WIDTH - 9f, top + 6f)
            drawOval(BucketShade, base.topLeft, base.size)
            drawOval(SceneInk.Ink, base.topLeft, base.size, style = Stroke(THIN))
            // The wide rim, resting on the floor.
            val rim = Rect(left - 4f, BucketsBox.bottom - 14f, left + BUCKET_WIDTH + 4f, BucketsBox.bottom)
            drawRoundRect(BucketShade, rim.topLeft, rim.size, CornerRadius(4f))
            drawRoundRect(SceneInk.Ink, rim.topLeft, rim.size, CornerRadius(4f), style = Stroke(THIN))
            // The handle, fallen to one side.
            val handle =
                Path().apply {
                    moveTo(left + 2f, BucketsBox.bottom - 22f)
                    quadraticTo(left - 16f, BucketsBox.bottom - 4f, left + 4f, BucketsBox.bottom - 2f)
                }
            drawPath(handle, SceneInk.Ink, style = Stroke(THIN))
        }
    }

    /** A shirt and a towel drying on a line. */
    private fun DrawScope.drawClothes() {
        val y = ClothesBox.top + 8f
        drawLine(Rope, Offset(ClothesBox.left - 10f, y), Offset(ClothesBox.right + 20f, y), THIN)
        val shirt =
            Path().apply {
                val x = ClothesBox.left + 20f
                moveTo(x, y)
                lineTo(x + 70f, y)
                lineTo(x + 90f, y + 26f)
                lineTo(x + 74f, y + 36f)
                lineTo(x + 66f, y + 26f)
                lineTo(x + 66f, y + 92f)
                lineTo(x + 4f, y + 92f)
                lineTo(x + 4f, y + 26f)
                lineTo(x - 4f, y + 36f)
                lineTo(x - 20f, y + 26f)
                close()
            }
        drawPath(shirt, ShirtColor)
        drawPath(shirt, SceneInk.Ink, style = Stroke(THIN))
        val towel = Rect(ClothesBox.right - 110f, y, ClothesBox.right - 20f, y + 100f + SHIRT)
        drawRect(TowelColor, towel.topLeft, towel.size)
        drawRect(SceneInk.Ink, towel.topLeft, towel.size, style = Stroke(THIN))
    }

    /** A broom leaning on the wall. */
    private fun DrawScope.drawBroom() {
        drawLine(
            SceneInk.Ink,
            Offset(BroomBox.right - 6f, BroomBox.top),
            Offset(
                BroomBox.left + 26f,
                BroomBox.bottom - 40f,
            ),
            INK + 6f,
        )
        drawLine(
            BroomStick,
            Offset(BroomBox.right - 6f, BroomBox.top),
            Offset(
                BroomBox.left + 26f,
                BroomBox.bottom - 40f,
            ),
            INK + 2f,
        )
        val head =
            Path().apply {
                moveTo(BroomBox.left + 14f, BroomBox.bottom - 46f)
                lineTo(BroomBox.left + 42f, BroomBox.bottom - 40f)
                lineTo(BroomBox.left + 40f, BroomBox.bottom)
                lineTo(BroomBox.left, BroomBox.bottom - 8f)
                close()
            }
        drawPath(head, BroomHead)
        drawPath(head, SceneInk.Ink, style = Stroke(THIN))
    }

    /** A potted plant standing in a wide plate of still water: the breeding site. */
    private fun DrawScope.drawPlant() {
        drawSaucer()
        val pot =
            Path().apply {
                moveTo(PlantBox.left + 8f, PlantBox.top + LEAF_RISE)
                lineTo(PlantBox.right - 8f, PlantBox.top + LEAF_RISE)
                lineTo(PlantBox.right - 22f, PlantBox.bottom)
                lineTo(PlantBox.left + 22f, PlantBox.bottom)
                close()
            }
        drawPath(pot, Pot)
        drawLine(
            SaucerRim,
            Offset(PlantBox.left + 10f, PlantBox.top + LEAF_RISE + 10f),
            Offset(
                PlantBox.right - 10f,
                PlantBox.top + LEAF_RISE + 10f,
            ),
            INK,
        )
        drawPath(pot, SceneInk.Ink, style = Stroke(INK))
        val cx = PlantBox.center.x
        for (i in 0 until LEAVES) {
            val t = i / (LEAVES - 1f) - 0.5f
            val tip = Offset(cx + t * LEAF_SPREAD * 2, PlantBox.top + LEAF_RISE * kotlin.math.abs(t) * 0.6f - 8f)
            val base = Offset(cx, PlantBox.top + LEAF_RISE)
            val leaf =
                Path().apply {
                    moveTo(base.x, base.y)
                    quadraticTo(base.x + LEAF_WIDE + t * LEAF_LONG, (base.y + tip.y) / 2, tip.x, tip.y)
                    quadraticTo(base.x - LEAF_WIDE + t * LEAF_LONG, (base.y + tip.y) / 2, base.x, base.y)
                }
            drawPath(leaf, if (i % 2 == 0) Leaf else LeafDark)
            drawPath(leaf, SceneInk.Ink, style = Stroke(THIN))
        }
    }

    /**
     * The plate seen from above the front, much wider than the pot, full of still water with a glint,
     * ripples and a few wrigglers: where Aedes lays its eggs.
     */
    private fun DrawScope.drawSaucer() {
        val box = SaucerBox
        drawOval(Shadow, box.topLeft + Offset(6f, 12f), box.size)
        drawOval(SaucerRim, box.topLeft + Offset(0f, 8f), box.size)
        drawOval(SceneInk.Ink, box.topLeft + Offset(0f, 8f), box.size, style = Stroke(INK))
        drawOval(Saucer, box.topLeft, box.size)
        val water = Rect(box.left + 12f, box.top + 8f, box.right - 12f, box.bottom - 8f)
        drawOval(
            Brush.verticalGradient(listOf(WaterDeep, Water), startY = water.top, endY = water.bottom),
            water.topLeft,
            water.size,
        )
        for ((dx, w) in listOf(-50f to 34f, 46f to 28f)) {
            val c = Offset(box.center.x + dx, box.center.y + 14f)
            drawOval(WaterShine.copy(alpha = 0.5f), c - Offset(w / 2, 4f), Size(w, 8f), style = Stroke(THIN))
        }
        drawLine(WaterShine, Offset(water.left + 18f, water.top + 14f), Offset(water.left + 52f, water.top + 9f), INK)
        for (dx in listOf(-70f, -30f, 60f, 82f)) {
            val start = Offset(box.center.x + dx, box.center.y + 4f + (dx % 20f))
            val larva =
                Path().apply {
                    moveTo(start.x, start.y)
                    quadraticTo(start.x + 4f, start.y + 4f, start.x, start.y + 8f)
                    quadraticTo(start.x - 4f, start.y + 12f, start.x, start.y + 16f)
                }
            drawPath(larva, Larva, style = Stroke(THIN))
            drawCircle(Larva, 2.5f, start)
        }
        drawOval(SceneInk.Ink, box.topLeft, box.size, style = Stroke(INK))
    }
}
