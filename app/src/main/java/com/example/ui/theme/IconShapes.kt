package com.example.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.example.data.model.IconShapeType
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

val SquircleShape: Shape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h / 2f
    val rx = w / 2f
    val ry = h / 2f
    val n = 4.2
    val steps = 64
    for (i in 0..steps) {
        val t = (2.0 * Math.PI * i) / steps
        val cosT = cos(t)
        val sinT = sin(t)
        val x = cx + (rx * sign(cosT) * abs(cosT).pow(2.0 / n)).toFloat()
        val y = cy + (ry * sign(sinT) * abs(sinT).pow(2.0 / n)).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

val TeardropShape: Shape = RoundedCornerShape(
    topStartPercent = 50,
    topEndPercent = 50,
    bottomStartPercent = 50,
    bottomEndPercent = 14
)

val HexagonShape: Shape = GenericShape { size, _ ->
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r = minOf(cx, cy)
    for (i in 0 until 6) {
        val angle = Math.toRadians((60.0 * i) - 30.0)
        val x = cx + (r * cos(angle)).toFloat()
        val y = cy + (r * sin(angle)).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

fun iconShapeFor(type: IconShapeType): Shape = when (type) {
    IconShapeType.CIRCLE -> CircleShape
    IconShapeType.SQUIRCLE -> SquircleShape
    IconShapeType.ROUNDED_SQUARE -> RoundedCornerShape(22.dp)
    IconShapeType.TEARDROP -> TeardropShape
    IconShapeType.SQUARE -> RoundedCornerShape(4.dp)
    IconShapeType.HEXAGON -> HexagonShape
}
