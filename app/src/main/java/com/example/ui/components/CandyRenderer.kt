package com.example.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import com.example.game.CandyColor
import com.example.game.CandyPiece
import com.example.game.SpecialType
import com.example.ui.theme.CandyPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun DrawScope.drawGlossyCandy(
    piece: CandyPiece,
    pulsePhase: Float,
    scale: Float = 1f
) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r = (minOf(size.width, size.height) * 0.41f) * scale

    if (piece.special == SpecialType.COLOR_BOMB) {
        drawColorBomb(cx, cy, r, pulsePhase)
        return
    }

    // Subtle soft drop shadow
    drawCircle(
        color = Color(0x38000000),
        radius = r * 0.96f,
        center = Offset(cx, cy + r * 0.14f)
    )

    // Wrapped candy outer glowing sugar wrapper aura
    if (piece.special == SpecialType.WRAPPED) {
        val auraScale = 1.08f + 0.08f * sin(pulsePhase * 2f * PI.toFloat())
        drawRoundRect(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.85f), piece.color.lightColor.copy(alpha = 0.35f), Color.Transparent),
                center = Offset(cx, cy),
                radius = r * 1.45f * auraScale
            ),
            topLeft = Offset(cx - r * 1.18f, cy - r * 1.18f),
            size = Size(r * 2.36f, r * 2.36f),
            cornerRadius = CornerRadius(r * 0.45f, r * 0.45f)
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.72f),
            topLeft = Offset(cx - r * 1.06f, cy - r * 1.06f),
            size = Size(r * 2.12f, r * 2.12f),
            cornerRadius = CornerRadius(r * 0.38f, r * 0.38f),
            style = Stroke(width = r * 0.14f)
        )
    }

    val shapePath = buildCandyPath(piece.color, cx, cy, r)
    val candyBrush = Brush.radialGradient(
        colors = listOf(piece.color.lightColor, piece.color.mainColor, piece.color.darkColor),
        center = Offset(cx - r * 0.28f, cy - r * 0.32f),
        radius = r * 1.45f
    )

    drawPath(path = shapePath, brush = candyBrush)

    // Inner stripes for Striped Special Candies (clipped neatly inside candy silhouette)
    if (piece.special == SpecialType.STRIPED_H || piece.special == SpecialType.STRIPED_V) {
        clipPath(shapePath) {
            val stripeShift = (pulsePhase * r * 0.55f)
            val stripeWidth = r * 0.22f
            val stripeColor = Color.White.copy(alpha = 0.84f)
            if (piece.special == SpecialType.STRIPED_H) {
                for (i in -2..2) {
                    val yPos = cy + i * r * 0.44f + (stripeShift % (r * 0.44f)) - r * 0.22f
                    drawLine(
                        color = stripeColor,
                        start = Offset(cx - r * 1.2f, yPos),
                        end = Offset(cx + r * 1.2f, yPos),
                        strokeWidth = stripeWidth,
                        cap = StrokeCap.Round
                    )
                }
            } else {
                for (i in -2..2) {
                    val xPos = cx + i * r * 0.44f + (stripeShift % (r * 0.44f)) - r * 0.22f
                    drawLine(
                        color = stripeColor,
                        start = Offset(xPos, cy - r * 1.2f),
                        end = Offset(xPos, cy + r * 1.2f),
                        strokeWidth = stripeWidth,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }

    // Crisp rim highlight
    drawPath(
        path = shapePath,
        color = Color.White.copy(alpha = 0.35f),
        style = Stroke(width = r * 0.08f)
    )

    // Glossy candy specular bean highlight top-left
    drawOval(
        color = Color.White.copy(alpha = 0.65f),
        topLeft = Offset(cx - r * 0.52f, cy - r * 0.62f),
        size = Size(r * 0.58f, r * 0.30f)
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.85f),
        radius = r * 0.11f,
        center = Offset(cx + r * 0.26f, cy - r * 0.44f)
    )

    // Direction arrows badge for Striped or star core for Wrapped
    if (piece.special == SpecialType.WRAPPED) {
        val corePath = buildStarPath(cx, cy, r * 0.42f, r * 0.20f, 4)
        drawPath(corePath, color = Color.White.copy(alpha = 0.92f))
    }
}

private fun DrawScope.drawColorBomb(cx: Float, cy: Float, r: Float, pulsePhase: Float) {
    // Rainbow outer halo
    val glowRadius = r * (1.28f + 0.10f * sin(pulsePhase * 2f * PI.toFloat()))
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xBBFFD600), Color(0x66FF4081), Color.Transparent),
            center = Offset(cx, cy),
            radius = glowRadius
        ),
        radius = glowRadius,
        center = Offset(cx, cy)
    )

    // Dark chocolate truffle core
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(CandyPalette.ChocoHighlight, CandyPalette.ChocoCore, Color(0xFF1A0904)),
            center = Offset(cx - r * 0.25f, cy - r * 0.25f),
            radius = r * 1.25f
        ),
        radius = r * 1.02f,
        center = Offset(cx, cy)
    )

    // Rainbow sugar sprinkles studded around the chocolate sphere
    val sprinkleColors = listOf(
        CandyPalette.RedMain, CandyPalette.YellowMain, CandyPalette.BlueMain,
        CandyPalette.GreenMain, CandyPalette.OrangeMain, CandyPalette.PurpleLight, Color.White
    )
    val baseAngle = pulsePhase * 2f * PI.toFloat() * 0.35f
    for (i in 0 until 10) {
        val angle = baseAngle + (i * (2f * PI.toFloat() / 10f))
        val dist = if (i % 2 == 0) r * 0.62f else r * 0.34f
        val sx = cx + cos(angle) * dist
        val sy = cy + sin(angle) * dist
        drawCircle(
            color = sprinkleColors[i % sprinkleColors.size],
            radius = r * 0.16f,
            center = Offset(sx, sy)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.7f),
            radius = r * 0.05f,
            center = Offset(sx - r * 0.04f, sy - r * 0.04f)
        )
    }

    // Center sparkle star
    drawPath(
        path = buildStarPath(cx, cy, r * 0.28f, r * 0.12f, 4),
        color = Color.White
    )
}

private fun buildCandyPath(color: CandyColor, cx: Float, cy: Float, r: Float): Path {
    return when (color) {
        // Red: Plump Ruby Heart/Berry Gem
        CandyColor.RED -> Path().apply {
            moveTo(cx, cy + r * 0.96f)
            cubicTo(cx - r * 1.15f, cy + r * 0.35f, cx - r * 1.08f, cy - r * 0.85f, cx - r * 0.42f, cy - r * 0.88f)
            cubicTo(cx - r * 0.12f, cy - r * 0.90f, cx, cy - r * 0.56f, cx, cy - r * 0.56f)
            cubicTo(cx, cy - r * 0.56f, cx + r * 0.12f, cy - r * 0.90f, cx + r * 0.42f, cy - r * 0.88f)
            cubicTo(cx + r * 1.08f, cy - r * 0.85f, cx + r * 1.15f, cy + r * 0.35f, cx, cy + r * 0.96f)
            close()
        }
        // Blue: Faceted Sapphire Drop / Diamond Pill
        CandyColor.BLUE -> Path().apply {
            moveTo(cx, cy - r * 1.02f)
            quadraticTo(cx + r * 0.92f, cy - r * 0.28f, cx + r * 0.82f, cy + r * 0.32f)
            quadraticTo(cx + r * 0.62f, cy + r * 0.98f, cx, cy + r * 0.98f)
            quadraticTo(cx - r * 0.62f, cy + r * 0.98f, cx - r * 0.82f, cy + r * 0.32f)
            quadraticTo(cx - r * 0.92f, cy - r * 0.28f, cx, cy - r * 1.02f)
            close()
        }
        // Green: Emerald Cushion Square
        CandyColor.GREEN -> Path().apply {
            val k = r * 0.88f
            val c = r * 1.05f
            moveTo(cx - k * 0.45f, cy - k)
            quadraticTo(cx, cy - c, cx + k * 0.45f, cy - k)
            quadraticTo(cx + k, cy - k, cx + k, cy - k * 0.45f)
            quadraticTo(cx + c, cy, cx + k, cy + k * 0.45f)
            quadraticTo(cx + k, cy + k, cx + k * 0.45f, cy + k)
            quadraticTo(cx, cy + c, cx - k * 0.45f, cy + k)
            quadraticTo(cx - k, cy + k, cx - k, cy + k * 0.45f)
            quadraticTo(cx - c, cy, cx - k, cy - k * 0.45f)
            quadraticTo(cx - k, cy - k, cx - k * 0.45f, cy - k)
            close()
        }
        // Yellow: Soft Lemon Starburst
        CandyColor.YELLOW -> buildStarPath(cx, cy, r * 1.05f, r * 0.62f, 5)
        // Purple: Royal Hexagonal Grape Jewel
        CandyColor.PURPLE -> Path().apply {
            for (i in 0 until 6) {
                val angle = (i * 60.0 - 30.0) * PI / 180.0
                val px = cx + (cos(angle) * r * 0.98f).toFloat()
                val py = cy + (sin(angle) * r * 0.98f).toFloat()
                if (i == 0) moveTo(px, py) else lineTo(px, py)
            }
            close()
        }
        // Orange: Glossy Tangerine Orb
        CandyColor.ORANGE -> Path().apply {
            addOval(
                androidx.compose.ui.geometry.Rect(
                    left = cx - r * 0.95f,
                    top = cy - r * 0.95f,
                    right = cx + r * 0.95f,
                    bottom = cy + r * 0.95f
                )
            )
        }
    }
}

private fun buildStarPath(cx: Float, cy: Float, outerR: Float, innerR: Float, points: Int): Path {
    return Path().apply {
        val step = PI / points
        for (i in 0 until points * 2) {
            val radius = if (i % 2 == 0) outerR else innerR
            val angle = i * step - PI / 2.0
            val px = cx + (cos(angle) * radius).toFloat()
            val py = cy + (sin(angle) * radius).toFloat()
            if (i == 0) moveTo(px, py) else lineTo(px, py)
        }
        close()
    }
}

fun DrawScope.drawWaferTile(strength: Int) {
    val pad = size.minDimension * 0.08f
    val w = size.width - pad * 2f
    val h = size.height - pad * 2f
    val corner = CornerRadius(size.minDimension * 0.2f, size.minDimension * 0.2f)

    drawRoundRect(
        brush = Brush.linearGradient(
            colors = if (strength >= 2) {
                listOf(Color(0xFF9C5E2D), Color(0xFF5D2F0E))
            } else {
                listOf(CandyPalette.WaferLight, CandyPalette.WaferDark)
            }
        ),
        topLeft = Offset(pad, pad),
        size = Size(w, h),
        cornerRadius = corner
    )
    // Crisscross waffle texture
    val gridColor = Color(0x44FFFFFF)
    for (i in 1..2) {
        val x = pad + w * (i / 3f)
        val y = pad + h * (i / 3f)
        drawLine(gridColor, Offset(x, pad + 4f), Offset(x, pad + h - 4f), strokeWidth = 2.5f)
        drawLine(gridColor, Offset(pad + 4f, y), Offset(pad + w - 4f, y), strokeWidth = 2.5f)
    }
    // Crack line when strength == 1
    if (strength == 1) {
        drawLine(
            color = Color(0xAA2B1204),
            start = Offset(pad + w * 0.2f, pad + h * 0.25f),
            end = Offset(pad + w * 0.78f, pad + h * 0.78f),
            strokeWidth = 3.5f,
            cap = StrokeCap.Round
        )
    } else {
        // Thick chocolate band for 2-hit wafer
        drawRoundRect(
            color = Color(0xCC3E1E0A),
            topLeft = Offset(pad + w * 0.14f, pad + h * 0.36f),
            size = Size(w * 0.72f, h * 0.28f),
            cornerRadius = CornerRadius(6f, 6f)
        )
    }
}
