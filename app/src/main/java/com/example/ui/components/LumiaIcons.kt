package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.HubRoute
import kotlin.math.cos
import kotlin.math.sin

/**
 * Authentic Windows Phone 8 / Nokia Lumia 920 flat white geometric tile icons
 * drawn via Canvas for razor-sharp crispness at every tile size and DPI.
 */
@Composable
fun LumiaHubIcon(
    route: HubRoute,
    tint: Color = Color.White,
    cutoutColor: Color = Color(0xFFE51400),
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        when (route) {
            HubRoute.PHONE -> drawLumiaPhone(tint)
            HubRoute.SMS -> drawLumiaMessaging(tint, cutoutColor)
            HubRoute.BROWSER -> drawLumiaExplorer(tint)
            HubRoute.FACEBOOK -> drawLumiaFacebook(tint)
            HubRoute.YOUTUBE -> drawLumiaYouTube(tint)
            HubRoute.CALENDAR -> drawLumiaCalendar(tint)
            HubRoute.FILES -> drawLumiaFiles(tint, cutoutColor)
            HubRoute.CALCULATOR -> drawLumiaCalculator(tint)
            HubRoute.SETTINGS -> drawLumiaSettings(tint)
            HubRoute.CORTANA -> drawRingAssistantIcon(tint)
            HubRoute.VIDEO -> drawVideoFrameIcon(tint)
            HubRoute.MUSIC -> drawMusicNoteIcon(tint)
            HubRoute.WHATSAPP -> drawChatCallBubbleIcon(tint, cutoutColor)
            HubRoute.CONTACTS -> drawLumiaPeopleIcon(tint, cutoutColor)
            HubRoute.NOTIFICATIONS -> drawLumiaBellIcon(tint)
            HubRoute.PHOTOS -> drawLumiaPhotosIcon(tint, cutoutColor)
            HubRoute.WEATHER -> drawLumiaWeatherIcon(tint)
            HubRoute.TV -> drawLumiaTvIcon(tint)
            HubRoute.STORE -> drawLumiaStoreIcon(tint, cutoutColor)
            HubRoute.RADIO -> drawLumiaRadioIcon(tint, cutoutColor)
            HubRoute.HOME -> drawLumiaWindowsFlag(tint)
        }
    }
}

private fun DrawScope.drawLumiaPhone(tint: Color) {
    val w = size.width
    val h = size.height
    // Classic tilted Nokia Lumia 920 handset silhouette
    rotate(degrees = -16f, pivot = Offset(w * 0.5f, h * 0.5f)) {
        val path = Path().apply {
            moveTo(w * 0.36f, h * 0.14f)
            lineTo(w * 0.53f, h * 0.14f)
            cubicTo(w * 0.57f, h * 0.14f, w * 0.58f, h * 0.18f, w * 0.57f, h * 0.25f)
            lineTo(w * 0.55f, h * 0.34f)
            cubicTo(w * 0.54f, h * 0.38f, w * 0.50f, h * 0.39f, w * 0.45f, h * 0.39f)
            lineTo(w * 0.42f, h * 0.39f)
            cubicTo(w * 0.39f, h * 0.45f, w * 0.39f, h * 0.56f, w * 0.42f, h * 0.62f)
            lineTo(w * 0.46f, h * 0.62f)
            cubicTo(w * 0.52f, h * 0.62f, w * 0.55f, h * 0.64f, w * 0.56f, h * 0.68f)
            lineTo(w * 0.58f, h * 0.77f)
            cubicTo(w * 0.59f, h * 0.83f, w * 0.56f, h * 0.86f, w * 0.51f, h * 0.86f)
            lineTo(w * 0.36f, h * 0.86f)
            cubicTo(w * 0.26f, h * 0.86f, w * 0.20f, h * 0.70f, w * 0.20f, h * 0.50f)
            cubicTo(w * 0.20f, h * 0.30f, w * 0.26f, h * 0.14f, w * 0.36f, h * 0.14f)
            close()
        }
        drawPath(path, color = tint)
    }
}

private fun DrawScope.drawLumiaMessaging(tint: Color, cutoutColor: Color) {
    val w = size.width
    val h = size.height
    // Iconic WP8 tilted speech bubble with minimalist smiley face :)
    rotate(degrees = -5f, pivot = Offset(w * 0.5f, h * 0.45f)) {
        val bubble = Path().apply {
            moveTo(w * 0.12f, h * 0.20f)
            lineTo(w * 0.88f, h * 0.20f)
            lineTo(w * 0.88f, h * 0.66f)
            lineTo(w * 0.46f, h * 0.66f)
            lineTo(w * 0.28f, h * 0.84f)
            lineTo(w * 0.30f, h * 0.66f)
            lineTo(w * 0.12f, h * 0.66f)
            close()
        }
        drawPath(bubble, color = tint)

        // Exact cutout smiley face matching Nokia Lumia 920 photo
        drawCircle(color = cutoutColor, radius = w * 0.052f, center = Offset(w * 0.38f, h * 0.39f))
        drawCircle(color = cutoutColor, radius = w * 0.052f, center = Offset(w * 0.62f, h * 0.39f))
        val smile = Path().apply {
            moveTo(w * 0.33f, h * 0.49f)
            quadraticTo(w * 0.50f, h * 0.62f, w * 0.67f, h * 0.49f)
        }
        drawPath(
            path = smile,
            color = cutoutColor,
            style = Stroke(width = w * 0.06f, cap = StrokeCap.Round),
        )
    }
}

private fun DrawScope.drawLumiaExplorer(tint: Color) {
    val w = size.width
    val h = size.height
    // Iconic WP8 Internet Explorer lowercase 'e' with sweeping diagonal orbit halo
    val strokeW = w * 0.15f
    // Main 'e' bowl
    drawArc(
        color = tint,
        startAngle = 35f,
        sweepAngle = 315f,
        useCenter = false,
        topLeft = Offset(w * 0.21f, h * 0.22f),
        size = Size(w * 0.58f, h * 0.58f),
        style = Stroke(width = strokeW, cap = StrokeCap.Butt),
    )
    // Horizontal crossbar of 'e'
    drawLine(
        color = tint,
        start = Offset(w * 0.23f, h * 0.49f),
        end = Offset(w * 0.80f, h * 0.49f),
        strokeWidth = w * 0.12f,
        cap = StrokeCap.Butt,
    )
    // Iconic tilted orbital swoosh ring wrapping around 'e'
    rotate(degrees = -28f, pivot = Offset(w * 0.50f, h * 0.51f)) {
        drawArc(
            color = tint,
            startAngle = 15f,
            sweepAngle = 215f,
            useCenter = false,
            topLeft = Offset(w * 0.06f, h * 0.35f),
            size = Size(w * 0.88f, h * 0.32f),
            style = Stroke(width = w * 0.065f, cap = StrokeCap.Round),
        )
        drawArc(
            color = tint,
            startAngle = 250f,
            sweepAngle = 80f,
            useCenter = false,
            topLeft = Offset(w * 0.06f, h * 0.35f),
            size = Size(w * 0.88f, h * 0.32f),
            style = Stroke(width = w * 0.055f, cap = StrokeCap.Round),
        )
    }
}

private fun DrawScope.drawLumiaFacebook(tint: Color) {
    val w = size.width
    val h = size.height
    // Bold crisp Metro 'f' lettermark
    val fPath = Path().apply {
        moveTo(w * 0.56f, h * 0.88f)
        lineTo(w * 0.42f, h * 0.88f)
        lineTo(w * 0.42f, h * 0.48f)
        lineTo(w * 0.30f, h * 0.48f)
        lineTo(w * 0.30f, h * 0.36f)
        lineTo(w * 0.42f, h * 0.36f)
        lineTo(w * 0.42f, h * 0.27f)
        cubicTo(w * 0.42f, h * 0.16f, w * 0.49f, h * 0.11f, w * 0.61f, h * 0.11f)
        lineTo(w * 0.72f, h * 0.11f)
        lineTo(w * 0.72f, h * 0.23f)
        lineTo(w * 0.63f, h * 0.23f)
        cubicTo(w * 0.58f, h * 0.23f, w * 0.56f, h * 0.26f, w * 0.56f, h * 0.31f)
        lineTo(w * 0.56f, h * 0.36f)
        lineTo(w * 0.72f, h * 0.36f)
        lineTo(w * 0.69f, h * 0.48f)
        lineTo(w * 0.56f, h * 0.48f)
        close()
    }
    drawPath(fPath, color = tint)
}

private fun DrawScope.drawLumiaYouTube(tint: Color) {
    val w = size.width
    val h = size.height
    // Clean flat WP8 video frame + bold play triangle
    drawRoundRect(
        color = tint,
        topLeft = Offset(w * 0.08f, h * 0.21f),
        size = Size(w * 0.84f, h * 0.58f),
        cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
        style = Stroke(width = w * 0.075f),
    )
    val play = Path().apply {
        moveTo(w * 0.41f, h * 0.34f)
        lineTo(w * 0.68f, h * 0.50f)
        lineTo(w * 0.41f, h * 0.66f)
        close()
    }
    drawPath(play, color = tint)
}

private fun DrawScope.drawLumiaCalendar(tint: Color) {
    val w = size.width
    val h = size.height
    drawRect(
        color = tint,
        topLeft = Offset(w * 0.14f, h * 0.22f),
        size = Size(w * 0.72f, h * 0.64f),
        style = Stroke(width = w * 0.07f),
    )
    drawRect(
        color = tint,
        topLeft = Offset(w * 0.14f, h * 0.22f),
        size = Size(w * 0.72f, h * 0.17f),
    )
    // Two top rings
    drawRect(color = tint, topLeft = Offset(w * 0.29f, h * 0.11f), size = Size(w * 0.08f, h * 0.15f))
    drawRect(color = tint, topLeft = Offset(w * 0.63f, h * 0.11f), size = Size(w * 0.08f, h * 0.15f))
    // Crisp 3x2 day squares
    val cell = w * 0.12f
    for (r in 0..1) {
        for (c in 0..2) {
            drawRect(
                color = tint,
                topLeft = Offset(w * (0.24f + c * 0.20f), h * (0.48f + r * 0.18f)),
                size = Size(cell, cell * 0.85f),
            )
        }
    }
}

private fun DrawScope.drawLumiaFiles(tint: Color, cutoutColor: Color) {
    val w = size.width
    val h = size.height
    // Classic flat WP8 sharp-cornered folder with tab
    val folder = Path().apply {
        moveTo(w * 0.10f, h * 0.20f)
        lineTo(w * 0.41f, h * 0.20f)
        lineTo(w * 0.50f, h * 0.31f)
        lineTo(w * 0.90f, h * 0.31f)
        lineTo(w * 0.90f, h * 0.80f)
        lineTo(w * 0.10f, h * 0.80f)
        close()
    }
    drawPath(folder, color = tint)
    // Crisp cutout horizontal document seam
    drawLine(
        color = cutoutColor,
        start = Offset(w * 0.10f, h * 0.41f),
        end = Offset(w * 0.90f, h * 0.41f),
        strokeWidth = w * 0.045f,
    )
}

private fun DrawScope.drawLumiaCalculator(tint: Color) {
    val w = size.width
    val h = size.height
    val stroke = w * 0.085f
    // Outer sharp frame
    drawRect(
        color = tint,
        topLeft = Offset(w * 0.15f, h * 0.12f),
        size = Size(w * 0.70f, h * 0.76f),
        style = Stroke(width = w * 0.065f),
    )
    // Cross dividers
    drawLine(tint, Offset(w * 0.50f, h * 0.12f), Offset(w * 0.50f, h * 0.88f), strokeWidth = w * 0.045f)
    drawLine(tint, Offset(w * 0.15f, h * 0.50f), Offset(w * 0.85f, h * 0.50f), strokeWidth = w * 0.045f)
    // '+' top left
    drawLine(tint, Offset(w * 0.24f, h * 0.31f), Offset(w * 0.41f, h * 0.31f), strokeWidth = stroke * 0.65f)
    drawLine(tint, Offset(w * 0.325f, h * 0.225f), Offset(w * 0.325f, h * 0.395f), strokeWidth = stroke * 0.65f)
    // '-' top right
    drawLine(tint, Offset(w * 0.59f, h * 0.31f), Offset(w * 0.76f, h * 0.31f), strokeWidth = stroke * 0.65f)
    // '×' bottom left
    drawLine(tint, Offset(w * 0.25f, h * 0.61f), Offset(w * 0.40f, h * 0.76f), strokeWidth = stroke * 0.6f)
    drawLine(tint, Offset(w * 0.40f, h * 0.61f), Offset(w * 0.25f, h * 0.76f), strokeWidth = stroke * 0.6f)
    // '=' bottom right
    drawLine(tint, Offset(w * 0.59f, h * 0.65f), Offset(w * 0.76f, h * 0.65f), strokeWidth = stroke * 0.6f)
    drawLine(tint, Offset(w * 0.59f, h * 0.73f), Offset(w * 0.76f, h * 0.73f), strokeWidth = stroke * 0.6f)
}

private fun DrawScope.drawLumiaSettings(tint: Color) {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f
    val cy = h * 0.5f
    val teeth = 8
    val outerR = w * 0.40f
    val innerR = w * 0.29f
    val path = Path()
    for (i in 0 until teeth) {
        val baseAngle = (i * 360f / teeth) - 90f
        val a1 = Math.toRadians((baseAngle - 11f).toDouble())
        val a2 = Math.toRadians((baseAngle - 8f).toDouble())
        val a3 = Math.toRadians((baseAngle + 8f).toDouble())
        val a4 = Math.toRadians((baseAngle + 11f).toDouble())
        val a5 = Math.toRadians((baseAngle + 22.5f).toDouble())

        val p1 = Offset(cx + (innerR * cos(a1)).toFloat(), cy + (innerR * sin(a1)).toFloat())
        val p2 = Offset(cx + (outerR * cos(a2)).toFloat(), cy + (outerR * sin(a2)).toFloat())
        val p3 = Offset(cx + (outerR * cos(a3)).toFloat(), cy + (outerR * sin(a3)).toFloat())
        val p4 = Offset(cx + (innerR * cos(a4)).toFloat(), cy + (innerR * sin(a4)).toFloat())
        val p5 = Offset(cx + (innerR * cos(a5)).toFloat(), cy + (innerR * sin(a5)).toFloat())
        if (i == 0) path.moveTo(p1.x, p1.y) else path.lineTo(p1.x, p1.y)
        path.lineTo(p2.x, p2.y)
        path.lineTo(p3.x, p3.y)
        path.lineTo(p4.x, p4.y)
        path.lineTo(p5.x, p5.y)
    }
    path.close()
    // Draw thick ring minus inner hole using even-odd fill
    path.fillType = androidx.compose.ui.graphics.PathFillType.EvenOdd
    path.addOval(
        androidx.compose.ui.geometry.Rect(
            cx - w * 0.145f,
            cy - w * 0.145f,
            cx + w * 0.145f,
            cy + w * 0.145f,
        ),
    )
    drawPath(path, color = tint)
}

private fun DrawScope.drawLumiaWindowsFlag(tint: Color) {
    val w = size.width
    val h = size.height
    // Perspective WP8 Start logo
    val leftTop = Path().apply {
        moveTo(w * 0.14f, h * 0.24f)
        lineTo(w * 0.46f, h * 0.19f)
        lineTo(w * 0.46f, h * 0.47f)
        lineTo(w * 0.14f, h * 0.47f)
        close()
    }
    val rightTop = Path().apply {
        moveTo(w * 0.52f, h * 0.18f)
        lineTo(w * 0.86f, h * 0.12f)
        lineTo(w * 0.86f, h * 0.47f)
        lineTo(w * 0.52f, h * 0.47f)
        close()
    }
    val leftBot = Path().apply {
        moveTo(w * 0.14f, h * 0.53f)
        lineTo(w * 0.46f, h * 0.53f)
        lineTo(w * 0.46f, h * 0.81f)
        lineTo(w * 0.14f, h * 0.76f)
        close()
    }
    val rightBot = Path().apply {
        moveTo(w * 0.52f, h * 0.53f)
        lineTo(w * 0.86f, h * 0.53f)
        lineTo(w * 0.86f, h * 0.88f)
        lineTo(w * 0.52f, h * 0.82f)
        close()
    }
    drawPath(leftTop, tint)
    drawPath(rightTop, tint)
    drawPath(leftBot, tint)
    drawPath(rightBot, tint)
}

private fun DrawScope.drawRingAssistantIcon(tint: Color) {
    val w = size.width
    val h = size.height
    val center = Offset(w * 0.5f, h * 0.5f)
    drawCircle(
        color = tint.copy(alpha = 0.42f),
        radius = w * 0.38f,
        center = center,
        style = Stroke(width = w * 0.085f),
    )
    drawCircle(
        color = tint,
        radius = w * 0.25f,
        center = center,
        style = Stroke(width = w * 0.115f),
    )
}

private fun DrawScope.drawVideoFrameIcon(tint: Color) {
    val w = size.width
    val h = size.height
    drawRect(
        color = tint,
        topLeft = Offset(w * 0.10f, h * 0.18f),
        size = Size(w * 0.80f, h * 0.64f),
        style = Stroke(width = w * 0.07f),
    )
    for (i in 0..2) {
        val y = h * (0.26f + i * 0.19f)
        drawRect(tint, topLeft = Offset(w * 0.16f, y), size = Size(w * 0.08f, h * 0.10f))
        drawRect(tint, topLeft = Offset(w * 0.76f, y), size = Size(w * 0.08f, h * 0.10f))
    }
    val play = Path().apply {
        moveTo(w * 0.41f, h * 0.35f)
        lineTo(w * 0.66f, h * 0.50f)
        lineTo(w * 0.41f, h * 0.65f)
        close()
    }
    drawPath(play, color = tint)
}

private fun DrawScope.drawMusicNoteIcon(tint: Color) {
    val w = size.width
    val h = size.height
    val strokeW = w * 0.085f
    drawLine(tint, Offset(w * 0.36f, h * 0.24f), Offset(w * 0.36f, h * 0.72f), strokeWidth = strokeW, cap = StrokeCap.Butt)
    drawLine(tint, Offset(w * 0.74f, h * 0.16f), Offset(w * 0.74f, h * 0.64f), strokeWidth = strokeW, cap = StrokeCap.Butt)
    val beam = Path().apply {
        moveTo(w * 0.32f, h * 0.24f)
        lineTo(w * 0.78f, h * 0.15f)
        lineTo(w * 0.78f, h * 0.27f)
        lineTo(w * 0.32f, h * 0.36f)
        close()
    }
    drawPath(beam, color = tint)
    drawCircle(color = tint, radius = w * 0.135f, center = Offset(w * 0.26f, h * 0.74f))
    drawCircle(color = tint, radius = w * 0.135f, center = Offset(w * 0.64f, h * 0.66f))
}

private fun DrawScope.drawChatCallBubbleIcon(tint: Color, cutoutColor: Color) {
    val w = size.width
    val h = size.height
    val center = Offset(w * 0.50f, h * 0.48f)
    val tail = Path().apply {
        moveTo(w * 0.22f, h * 0.68f)
        lineTo(w * 0.13f, h * 0.87f)
        lineTo(w * 0.36f, h * 0.78f)
        close()
    }
    drawPath(tail, color = tint)
    drawCircle(color = tint, radius = w * 0.34f, center = center)
    drawCircle(color = cutoutColor, radius = w * 0.26f, center = center)
    rotate(degrees = -18f, pivot = center) {
        val handset = Path().apply {
            moveTo(w * 0.42f, h * 0.33f)
            lineTo(w * 0.51f, h * 0.33f)
            lineTo(w * 0.52f, h * 0.43f)
            lineTo(w * 0.47f, h * 0.44f)
            lineTo(w * 0.47f, h * 0.53f)
            lineTo(w * 0.53f, h * 0.54f)
            lineTo(w * 0.54f, h * 0.63f)
            lineTo(w * 0.42f, h * 0.63f)
            cubicTo(w * 0.36f, h * 0.58f, w * 0.36f, h * 0.39f, w * 0.42f, h * 0.33f)
            close()
        }
        drawPath(handset, color = tint)
    }
}

private fun DrawScope.drawLumiaPeopleIcon(tint: Color, cutoutColor: Color) {
    val w = size.width
    val h = size.height
    drawCircle(color = tint, radius = w * 0.14f, center = Offset(w * 0.34f, h * 0.34f))
    drawCircle(color = tint, radius = w * 0.11f, center = Offset(w * 0.67f, h * 0.39f))
    val leftBody = Path().apply {
        moveTo(w * 0.10f, h * 0.80f)
        cubicTo(w * 0.10f, h * 0.56f, w * 0.58f, h * 0.56f, w * 0.58f, h * 0.80f)
        close()
    }
    val rightBody = Path().apply {
        moveTo(w * 0.48f, h * 0.80f)
        cubicTo(w * 0.48f, h * 0.60f, w * 0.88f, h * 0.60f, w * 0.88f, h * 0.80f)
        close()
    }
    drawPath(rightBody, color = tint.copy(alpha = 0.78f))
    drawPath(leftBody, color = tint)
    drawLine(cutoutColor, Offset(w * 0.56f, h * 0.55f), Offset(w * 0.56f, h * 0.82f), strokeWidth = w * 0.02f)
}

private fun DrawScope.drawLumiaBellIcon(tint: Color) {
    val w = size.width
    val h = size.height
    val bell = Path().apply {
        moveTo(w * 0.22f, h * 0.68f)
        lineTo(w * 0.28f, h * 0.36f)
        cubicTo(w * 0.30f, h * 0.18f, w * 0.70f, h * 0.18f, w * 0.72f, h * 0.36f)
        lineTo(w * 0.78f, h * 0.68f)
        lineTo(w * 0.86f, h * 0.73f)
        lineTo(w * 0.14f, h * 0.73f)
        close()
    }
    drawPath(bell, color = tint)
    drawCircle(color = tint, radius = w * 0.08f, center = Offset(w * 0.50f, h * 0.82f))
}

private fun DrawScope.drawLumiaPhotosIcon(tint: Color, cutoutColor: Color) {
    val w = size.width
    val h = size.height
    drawRect(
        color = tint,
        topLeft = Offset(w * 0.12f, h * 0.18f),
        size = Size(w * 0.76f, h * 0.64f),
        style = Stroke(width = w * 0.07f),
    )
    drawCircle(color = tint, radius = w * 0.08f, center = Offset(w * 0.34f, h * 0.36f))
    val mountain = Path().apply {
        moveTo(w * 0.18f, h * 0.76f)
        lineTo(w * 0.42f, h * 0.48f)
        lineTo(w * 0.58f, h * 0.64f)
        lineTo(w * 0.69f, h * 0.52f)
        lineTo(w * 0.83f, h * 0.76f)
        close()
    }
    drawPath(mountain, color = tint)
    drawLine(cutoutColor, Offset(w * 0.52f, h * 0.56f), Offset(w * 0.60f, h * 0.64f), strokeWidth = w * 0.025f)
}

private fun DrawScope.drawLumiaWeatherIcon(tint: Color) {
    val w = size.width
    val h = size.height
    // Sun disc + crisp cloud silhouette
    drawCircle(color = tint.copy(alpha = 0.88f), radius = w * 0.15f, center = Offset(w * 0.63f, h * 0.32f))
    val cloud = Path().apply {
        moveTo(w * 0.24f, h * 0.74f)
        lineTo(w * 0.74f, h * 0.74f)
        cubicTo(w * 0.88f, h * 0.74f, w * 0.88f, h * 0.50f, w * 0.72f, h * 0.48f)
        cubicTo(w * 0.68f, h * 0.30f, w * 0.40f, h * 0.30f, w * 0.36f, h * 0.49f)
        cubicTo(w * 0.16f, h * 0.50f, w * 0.14f, h * 0.74f, w * 0.24f, h * 0.74f)
        close()
    }
    drawPath(cloud, color = tint)
}

private fun DrawScope.drawLumiaTvIcon(tint: Color) {
    val w = size.width
    val h = size.height
    // Broadcast antenna ears
    drawLine(tint, Offset(w * 0.50f, h * 0.28f), Offset(w * 0.30f, h * 0.12f), strokeWidth = w * 0.06f, cap = StrokeCap.Round)
    drawLine(tint, Offset(w * 0.50f, h * 0.28f), Offset(w * 0.70f, h * 0.12f), strokeWidth = w * 0.06f, cap = StrokeCap.Round)
    // Sharp WP8 TV frame
    drawRect(
        color = tint,
        topLeft = Offset(w * 0.12f, h * 0.28f),
        size = Size(w * 0.76f, h * 0.54f),
        style = Stroke(width = w * 0.07f),
    )
    drawRect(color = tint, topLeft = Offset(w * 0.30f, h * 0.84f), size = Size(w * 0.40f, h * 0.06f))
    val play = Path().apply {
        moveTo(w * 0.42f, h * 0.42f)
        lineTo(w * 0.64f, h * 0.55f)
        lineTo(w * 0.42f, h * 0.68f)
        close()
    }
    drawPath(play, color = tint)
}

private fun DrawScope.drawLumiaStoreIcon(tint: Color, cutoutColor: Color) {
    val w = size.width
    val h = size.height
    // Iconic WP8 shopping bag with 4-pane window cutout
    drawArc(
        color = tint,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(w * 0.32f, h * 0.12f),
        size = Size(w * 0.36f, h * 0.36f),
        style = Stroke(width = w * 0.075f, cap = StrokeCap.Butt),
    )
    drawRect(color = tint, topLeft = Offset(w * 0.16f, h * 0.30f), size = Size(w * 0.68f, h * 0.56f))
    // 4-pane tile mark cut out
    val pW = w * 0.14f
    val pH = h * 0.11f
    drawRect(color = cutoutColor, topLeft = Offset(w * 0.33f, h * 0.44f), size = Size(pW, pH))
    drawRect(color = cutoutColor, topLeft = Offset(w * 0.52f, h * 0.44f), size = Size(pW, pH))
    drawRect(color = cutoutColor, topLeft = Offset(w * 0.33f, h * 0.60f), size = Size(pW, pH))
    drawRect(color = cutoutColor, topLeft = Offset(w * 0.52f, h * 0.60f), size = Size(pW, pH))
}

private fun DrawScope.drawLumiaRadioIcon(tint: Color, cutoutColor: Color) {
    val w = size.width
    val h = size.height
    drawLine(tint, Offset(w * 0.22f, h * 0.30f), Offset(w * 0.74f, h * 0.12f), strokeWidth = w * 0.06f, cap = StrokeCap.Round)
    drawRect(color = tint, topLeft = Offset(w * 0.12f, h * 0.30f), size = Size(w * 0.76f, h * 0.54f))
    drawCircle(color = cutoutColor, radius = w * 0.13f, center = Offset(w * 0.34f, h * 0.58f))
    drawRect(color = cutoutColor, topLeft = Offset(w * 0.56f, h * 0.45f), size = Size(w * 0.22f, h * 0.06f))
    drawRect(color = cutoutColor, topLeft = Offset(w * 0.56f, h * 0.56f), size = Size(w * 0.22f, h * 0.06f))
    drawRect(color = cutoutColor, topLeft = Offset(w * 0.56f, h * 0.67f), size = Size(w * 0.22f, h * 0.06f))
}
