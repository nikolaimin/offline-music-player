package com.offlineplayer.music.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/*
 * Единый набор значков Planix в тонком контурном стиле. Рисуются в сетке 50×50,
 * одинаковой толщиной линии, и красятся в цвета приложения через параметр color.
 */

private const val Grid = 50f

/** Холст значка: масштаб сетки 50×50 и общая тонкая линия. */
@Composable
private fun LineIcon(
    modifier: Modifier,
    size: Dp,
    draw: DrawScope.(k: Float, stroke: Stroke) -> Unit
) {
    Canvas(modifier = modifier.size(size)) {
        val k = this.size.width / Grid
        // Тонко, как в образце, но не тоньше 1.3 dp — иначе на маленьких размерах линия пропадает.
        val width = maxOf(2.2f * k, 1.3.dp.toPx())
        draw(k, Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

private fun DrawScope.path(color: Color, stroke: Stroke, block: Path.() -> Unit) {
    drawPath(Path().apply(block), color, style = stroke)
}

private fun DrawScope.line(color: Color, stroke: Stroke, k: Float, x1: Float, y1: Float, x2: Float, y2: Float) {
    drawLine(color, Offset(x1 * k, y1 * k), Offset(x2 * k, y2 * k), stroke.width, StrokeCap.Round)
}

/** Корзина: крышка с ручкой, сужающийся корпус и три полоски. */
@Composable
fun LineTrashIcon(modifier: Modifier = Modifier, color: Color = LocalContentColor.current, size: Dp = 24.dp) =
    LineIcon(modifier, size) { k, s ->
        line(color, s, k, 7f, 11f, 43f, 11f)
        path(color, s) {
            moveTo(19f * k, 11f * k); lineTo(19f * k, 6f * k); lineTo(31f * k, 6f * k); lineTo(31f * k, 11f * k)
        }
        path(color, s) {
            moveTo(11f * k, 11f * k); lineTo(13.5f * k, 45f * k); lineTo(36.5f * k, 45f * k); lineTo(39f * k, 11f * k)
        }
        line(color, s, k, 19f, 18f, 19.5f, 38f)
        line(color, s, k, 25f, 18f, 25f, 38f)
        line(color, s, k, 31f, 18f, 30.5f, 38f)
    }

/** Поделиться: три кружка, соединённые линиями. */
@Composable
fun LineShareIcon(modifier: Modifier = Modifier, color: Color = LocalContentColor.current, size: Dp = 24.dp) =
    LineIcon(modifier, size) { k, s ->
        val r = 5.5f
        listOf(38f to 11f, 12f to 25f, 38f to 39f).forEach { (x, y) ->
            drawCircle(color, r * k, Offset(x * k, y * k), style = s)
        }
        line(color, s, k, 17f, 22.4f, 33f, 13.6f)
        line(color, s, k, 17f, 27.6f, 33f, 36.4f)
    }

/** Редактирование: квадрат и карандаш, выходящий за его угол. */
@Composable
fun LineEditIcon(modifier: Modifier = Modifier, color: Color = LocalContentColor.current, size: Dp = 24.dp) =
    LineIcon(modifier, size) { k, s ->
        path(color, s) {
            moveTo(29f * k, 9f * k); lineTo(5f * k, 9f * k); lineTo(5f * k, 45f * k)
            lineTo(41f * k, 45f * k); lineTo(41f * k, 21f * k)
        }
        // Карандаш по диагонали: корпус, грифель и разделительная полоска.
        path(color, s) {
            moveTo(17f * k, 33f * k)
            lineTo(19.5f * k, 25.5f * k)
            lineTo(38.5f * k, 6.5f * k)
            lineTo(43.5f * k, 11.5f * k)
            lineTo(24.5f * k, 30.5f * k)
            close()
        }
        line(color, s, k, 19.5f, 25.5f, 24.5f, 30.5f)
    }

/** Лупа. */
@Composable
fun LineSearchIcon(modifier: Modifier = Modifier, color: Color = LocalContentColor.current, size: Dp = 24.dp) =
    LineIcon(modifier, size) { k, s ->
        drawCircle(color, 15f * k, Offset(21f * k, 21f * k), style = s)
        line(color, s, k, 31.6f, 31.6f, 45f, 45f)
    }

/** Настройки: шестерёнка с восемью зубцами и отверстием. */
@Composable
fun LineGearIcon(modifier: Modifier = Modifier, color: Color = LocalContentColor.current, size: Dp = 24.dp) =
    LineIcon(modifier, size) { k, s ->
        val c = 25f
        val outer = 21f
        val inner = 16f
        fun pt(r: Float, deg: Double) = Offset(
            (c + r * cos(Math.toRadians(deg)).toFloat()) * k,
            (c + r * sin(Math.toRadians(deg)).toFloat()) * k
        )
        val gear = Path()
        for (i in 0 until 8) {
            val a = i * 45.0
            val p1 = pt(inner, a - 15)
            if (i == 0) gear.moveTo(p1.x, p1.y) else gear.lineTo(p1.x, p1.y)
            pt(outer, a - 9).let { gear.lineTo(it.x, it.y) }
            pt(outer, a + 9).let { gear.lineTo(it.x, it.y) }
            pt(inner, a + 15).let { gear.lineTo(it.x, it.y) }
        }
        gear.close()
        drawPath(gear, color, style = s)
        drawCircle(color, 6.5f * k, Offset(c * k, c * k), style = s)
    }

/** Режим сна: часы. */
@Composable
fun LineClockIcon(modifier: Modifier = Modifier, color: Color = LocalContentColor.current, size: Dp = 24.dp) =
    LineIcon(modifier, size) { k, s ->
        drawCircle(color, 21f * k, Offset(25f * k, 25f * k), style = s)
        path(color, s) {
            moveTo(25f * k, 11f * k); lineTo(25f * k, 25f * k); lineTo(34f * k, 31f * k)
        }
    }

/** Перемешать: две перекрещённые линии со стрелками вправо. */
@Composable
fun LineShuffleIcon(modifier: Modifier = Modifier, color: Color = LocalContentColor.current, size: Dp = 24.dp) =
    LineIcon(modifier, size) { k, s ->
        path(color, s) {
            moveTo(4f * k, 15f * k); lineTo(12f * k, 15f * k)
            cubicTo(22f * k, 15f * k, 22f * k, 35f * k, 32f * k, 35f * k)
            lineTo(45f * k, 35f * k)
        }
        path(color, s) {
            moveTo(4f * k, 35f * k); lineTo(12f * k, 35f * k)
            cubicTo(22f * k, 35f * k, 22f * k, 15f * k, 32f * k, 15f * k)
            lineTo(45f * k, 15f * k)
        }
        path(color, s) { moveTo(40f * k, 10f * k); lineTo(45f * k, 15f * k); lineTo(40f * k, 20f * k) }
        path(color, s) { moveTo(40f * k, 30f * k); lineTo(45f * k, 35f * k); lineTo(40f * k, 40f * k) }
    }

/** Повтор: замкнутая рамка со стрелками; [one] — с цифрой «1» внутри (повтор одного трека). */
@Composable
fun LineRepeatIcon(
    modifier: Modifier = Modifier,
    color: Color = LocalContentColor.current,
    size: Dp = 24.dp,
    one: Boolean = false
) = LineIcon(modifier, size) { k, s ->
    path(color, s) {
        moveTo(7f * k, 31f * k); lineTo(7f * k, 18f * k)
        quadraticTo(7f * k, 13f * k, 12f * k, 13f * k)
        lineTo(42f * k, 13f * k)
    }
    path(color, s) { moveTo(37f * k, 8f * k); lineTo(42f * k, 13f * k); lineTo(37f * k, 18f * k) }
    path(color, s) {
        moveTo(43f * k, 19f * k); lineTo(43f * k, 32f * k)
        quadraticTo(43f * k, 37f * k, 38f * k, 37f * k)
        lineTo(8f * k, 37f * k)
    }
    path(color, s) { moveTo(13f * k, 32f * k); lineTo(8f * k, 37f * k); lineTo(13f * k, 42f * k) }
    if (one) {
        path(color, s) { moveTo(22f * k, 22f * k); lineTo(26f * k, 19.5f * k); lineTo(26f * k, 31f * k) }
    }
}

/** Играть следующим: треугольник «играть» и две черты. */
@Composable
fun LinePlayNextIcon(modifier: Modifier = Modifier, color: Color = LocalContentColor.current, size: Dp = 24.dp) =
    LineIcon(modifier, size) { k, s ->
        path(color, s) { moveTo(8f * k, 12f * k); lineTo(26f * k, 25f * k); lineTo(8f * k, 38f * k); close() }
        line(color, s, k, 33f, 12f, 33f, 38f)
        line(color, s, k, 42f, 12f, 42f, 38f)
    }

/** Добавить в очередь: список и плюс. */
@Composable
fun LineQueueAddIcon(modifier: Modifier = Modifier, color: Color = LocalContentColor.current, size: Dp = 24.dp) =
    LineIcon(modifier, size) { k, s ->
        line(color, s, k, 6f, 13f, 32f, 13f)
        line(color, s, k, 6f, 25f, 32f, 25f)
        line(color, s, k, 6f, 37f, 24f, 37f)
        line(color, s, k, 38f, 30f, 38f, 44f)
        line(color, s, k, 31f, 37f, 45f, 37f)
    }

/** Нота с плюсом (добавить в плейлист) или с минусом ([remove] — убрать из плейлиста). */
@Composable
fun LinePlaylistIcon(
    modifier: Modifier = Modifier,
    color: Color = LocalContentColor.current,
    size: Dp = 24.dp,
    remove: Boolean = false
) = LineIcon(modifier, size) { k, s ->
    path(color, s) {
        moveTo(20f * k, 36f * k); lineTo(20f * k, 9f * k); lineTo(34f * k, 6f * k)
        lineTo(34f * k, 12f * k); lineTo(20f * k, 15f * k)
    }
    drawCircle(color, 6f * k, Offset(14f * k, 36f * k), style = s)
    line(color, s, k, 30f, 36f, 46f, 36f)
    if (!remove) line(color, s, k, 38f, 28f, 38f, 44f)
}

/** Выбрать несколько: квадрат с галочкой. */
@Composable
fun LineSelectIcon(modifier: Modifier = Modifier, color: Color = LocalContentColor.current, size: Dp = 24.dp) =
    LineIcon(modifier, size) { k, s ->
        path(color, s) {
            moveTo(29f * k, 8f * k); lineTo(5f * k, 8f * k); lineTo(5f * k, 44f * k)
            lineTo(41f * k, 44f * k); lineTo(41f * k, 24f * k)
        }
        path(color, s) { moveTo(14f * k, 24f * k); lineTo(22f * k, 32f * k); lineTo(44f * k, 8f * k) }
    }

/** Свернуть плеер: галочка вниз. */
@Composable
fun LineChevronDownIcon(modifier: Modifier = Modifier, color: Color = LocalContentColor.current, size: Dp = 24.dp) =
    LineIcon(modifier, size) { k, s ->
        path(color, s) { moveTo(10f * k, 18f * k); lineTo(25f * k, 33f * k); lineTo(40f * k, 18f * k) }
    }

/** Очередь воспроизведения: список и треугольник «играть». */
@Composable
fun LineQueueIcon(modifier: Modifier = Modifier, color: Color = LocalContentColor.current, size: Dp = 24.dp) =
    LineIcon(modifier, size) { k, s ->
        line(color, s, k, 6f, 12f, 38f, 12f)
        line(color, s, k, 6f, 22f, 38f, 22f)
        line(color, s, k, 6f, 32f, 24f, 32f)
        path(color, s) { moveTo(31f * k, 30f * k); lineTo(44f * k, 37f * k); lineTo(31f * k, 44f * k); close() }
    }

/** Сердце: контур, а для трека в избранном ([filled]) — залитое. */
@Composable
fun LineHeartIcon(
    modifier: Modifier = Modifier,
    color: Color = LocalContentColor.current,
    size: Dp = 24.dp,
    filled: Boolean = false
) = LineIcon(modifier, size) { k, s ->
    val heart = Path().apply {
        moveTo(25f * k, 42f * k)
        cubicTo(10f * k, 31f * k, 5f * k, 24f * k, 5f * k, 17f * k)
        cubicTo(5f * k, 11f * k, 10f * k, 7f * k, 15.5f * k, 7f * k)
        cubicTo(19.5f * k, 7f * k, 23f * k, 9.5f * k, 25f * k, 13f * k)
        cubicTo(27f * k, 9.5f * k, 30.5f * k, 7f * k, 34.5f * k, 7f * k)
        cubicTo(40f * k, 7f * k, 45f * k, 11f * k, 45f * k, 17f * k)
        cubicTo(45f * k, 24f * k, 40f * k, 31f * k, 25f * k, 42f * k)
        close()
    }
    if (filled) drawPath(heart, color)
    drawPath(heart, color, style = s)
}

/** Плюс в круге (добавить в избранное); [minus] — минус в круге (убрать). */
@Composable
fun LineCirclePlusIcon(
    modifier: Modifier = Modifier,
    color: Color = LocalContentColor.current,
    size: Dp = 24.dp,
    minus: Boolean = false
) = LineIcon(modifier, size) { k, s ->
    drawCircle(color, 21f * k, Offset(25f * k, 25f * k), style = s)
    line(color, s, k, 15f, 25f, 35f, 25f)
    if (!minus) line(color, s, k, 25f, 15f, 25f, 35f)
}

/** Рекомендации: точка с расходящимися волнами — музыка «из эфира». */
@Composable
fun LineDiscoverIcon(modifier: Modifier = Modifier, color: Color = LocalContentColor.current, size: Dp = 24.dp) =
    LineIcon(modifier, size) { k, s ->
        drawCircle(color, 3.5f * k, Offset(25f * k, 25f * k), style = s)
        listOf(11f, 19f).forEach { r ->
            drawArc(color, -50f, 100f, false, Offset((25f - r) * k, (25f - r) * k), androidx.compose.ui.geometry.Size(2 * r * k, 2 * r * k), style = s)
            drawArc(color, 130f, 100f, false, Offset((25f - r) * k, (25f - r) * k), androidx.compose.ui.geometry.Size(2 * r * k, 2 * r * k), style = s)
        }
    }
