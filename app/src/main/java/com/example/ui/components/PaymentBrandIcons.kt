package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private data class BrandIconPalette(
    val start: Color,
    val end: Color,
    val border: Color,
)

private fun brandPaletteFor(methodId: String): BrandIconPalette = when (methodId) {
    "cashi_lite" -> BrandIconPalette(
        start = Color(0xFF047857),
        end = Color(0xFF10B981),
        border = Color(0xFF34D399),
    )
    "sib" -> BrandIconPalette(
        start = Color(0xFF0A4D33),
        end = Color(0xFF167A51),
        border = Color(0xFFD9B25F),
    )
    "bnm" -> BrandIconPalette(
        start = Color(0xFF0B467C),
        end = Color(0xFF1E88C7),
        border = Color(0xFF60C0F0),
    )
    "bravo" -> BrandIconPalette(
        start = Color(0xFFC2410C),
        end = Color(0xFFF59E0B),
        border = Color(0xFFFCD34D),
    )
    "oocash" -> BrandIconPalette(
        start = Color(0xFF4C1D95),
        end = Color(0xFF7C3AED),
        border = Color(0xFFA78BFA),
    )
    "bankak" -> BrandIconPalette(
        start = Color(0xFF881337),
        end = Color(0xFFDC2626),
        border = Color(0xFFFCA5A5),
    )
    "fawry" -> BrandIconPalette(
        start = Color(0xFFF59E0B),
        end = Color(0xFFFDE047),
        border = Color(0xFF102D3B),
    )
    else -> BrandIconPalette(
        start = Color(0xFF102D3B),
        end = Color(0xFF159E9A),
        border = Color(0xFF47C5BE),
    )
}

/**
 * Crisp, scalable squircle app-icon emblem for each Sudanese bank or mobile wallet.
 * Rendered natively via Canvas so icons stay sharp at every DPI with zero network dependency.
 */
@Composable
fun PaymentBrandIcon(
    methodId: String,
    contentDescriptionText: String,
    size: Dp = 48.dp,
    dimmed: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val palette = brandPaletteFor(methodId)
    val cornerRadius = size * 0.28f

    Surface(
        modifier = modifier
            .size(size)
            .alpha(if (dimmed) 0.72f else 1f)
            .semantics { contentDescription = contentDescriptionText },
        shape = RoundedCornerShape(cornerRadius),
        shadowElevation = if (dimmed) 0.dp else 2.dp,
        border = BorderStroke(1.dp, palette.border.copy(alpha = 0.45f)),
        color = Color.Transparent,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(cornerRadius))
                .background(
                    Brush.linearGradient(
                        colors = listOf(palette.start, palette.end),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Subtle top specular highlight for an authentic app-icon finish
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.24f),
                            Color.Transparent,
                        ),
                        startY = 0f,
                        endY = this.size.height * 0.52f,
                    ),
                    cornerRadius = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx()),
                    size = this.size,
                )

                when (methodId) {
                    "cashi_lite" -> drawCashiLiteMark()
                    "sib" -> drawSudaneseIslamicBankMark()
                    "bnm" -> drawBlueNileMashregMark()
                    "bravo" -> drawBravoMark()
                    "oocash" -> drawOoCashMark()
                    "bankak" -> drawBankakMark()
                    "fawry" -> drawFawryMark()
                    else -> drawFallbackBankMark()
                }
            }
        }
    }
}

private fun DrawScope.drawCashiLiteMark() {
    val w = size.width
    val h = size.height
    // Rounded wallet body
    drawRoundRect(
        color = Color.White,
        topLeft = Offset(w * 0.20f, h * 0.28f),
        size = Size(w * 0.60f, h * 0.46f),
        cornerRadius = CornerRadius(w * 0.11f, w * 0.11f),
        style = Stroke(width = w * 0.065f),
    )
    // Top flap strap
    drawLine(
        color = Color.White.copy(alpha = 0.85f),
        start = Offset(w * 0.28f, h * 0.28f),
        end = Offset(w * 0.66f, h * 0.20f),
        strokeWidth = w * 0.06f,
        cap = StrokeCap.Round,
    )
    // Lightning "lite" spark inside wallet
    val bolt = Path().apply {
        moveTo(w * 0.54f, h * 0.37f)
        lineTo(w * 0.44f, h * 0.52f)
        lineTo(w * 0.52f, h * 0.52f)
        lineTo(w * 0.47f, h * 0.66f)
        lineTo(w * 0.59f, h * 0.49f)
        lineTo(w * 0.51f, h * 0.49f)
        close()
    }
    drawPath(path = bolt, color = Color(0xFFD1FAE5))
}

private fun DrawScope.drawSudaneseIslamicBankMark() {
    val w = size.width
    val h = size.height
    val gold = Color(0xFFF3D27A)
    // Geometric Islamic arch / bank dome
    val arch = Path().apply {
        moveTo(w * 0.26f, h * 0.72f)
        lineTo(w * 0.26f, h * 0.44f)
        quadraticTo(w * 0.26f, h * 0.26f, w * 0.50f, h * 0.19f)
        quadraticTo(w * 0.74f, h * 0.26f, w * 0.74f, h * 0.44f)
        lineTo(w * 0.74f, h * 0.72f)
        close()
    }
    drawPath(
        path = arch,
        color = gold,
        style = Stroke(width = w * 0.065f, join = StrokeJoin.Round),
    )
    // Base pillar line
    drawLine(
        color = Color.White,
        start = Offset(w * 0.20f, h * 0.74f),
        end = Offset(w * 0.80f, h * 0.74f),
        strokeWidth = w * 0.065f,
        cap = StrokeCap.Round,
    )
    // Inner star/diamond accent
    val star = Path().apply {
        moveTo(w * 0.50f, h * 0.36f)
        lineTo(w * 0.60f, h * 0.50f)
        lineTo(w * 0.50f, h * 0.63f)
        lineTo(w * 0.40f, h * 0.50f)
        close()
    }
    drawPath(path = star, color = Color.White)
}

private fun DrawScope.drawBlueNileMashregMark() {
    val w = size.width
    val h = size.height
    // Golden sunrise arc ("Al-Mashreg" / East)
    drawCircle(
        color = Color(0xFFFDE68A),
        radius = w * 0.13f,
        center = Offset(w * 0.50f, h * 0.34f),
    )
    // Twin flowing Blue Nile wave curves
    val wave1 = Path().apply {
        moveTo(w * 0.17f, h * 0.56f)
        cubicTo(w * 0.34f, h * 0.42f, w * 0.52f, h * 0.69f, w * 0.83f, h * 0.50f)
    }
    val wave2 = Path().apply {
        moveTo(w * 0.17f, h * 0.71f)
        cubicTo(w * 0.36f, h * 0.58f, w * 0.56f, h * 0.82f, w * 0.83f, h * 0.65f)
    }
    drawPath(
        path = wave1,
        color = Color.White,
        style = Stroke(width = w * 0.08f, cap = StrokeCap.Round),
    )
    drawPath(
        path = wave2,
        color = Color(0xFFBAE6FD),
        style = Stroke(width = w * 0.075f, cap = StrokeCap.Round),
    )
}

private fun DrawScope.drawBravoMark() {
    val w = size.width
    val h = size.height
    // Bold upward celebration/check mark representing "Bravo"
    val check = Path().apply {
        moveTo(w * 0.24f, h * 0.54f)
        lineTo(w * 0.43f, h * 0.72f)
        lineTo(w * 0.77f, h * 0.31f)
    }
    drawPath(
        path = check,
        color = Color.White,
        style = Stroke(
            width = w * 0.125f,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        ),
    )
    // Accent dot at top-left
    drawCircle(
        color = Color(0xFFFEF08A),
        radius = w * 0.075f,
        center = Offset(w * 0.30f, h * 0.29f),
    )
}

private fun DrawScope.drawOoCashMark() {
    val w = size.width
    val h = size.height
    // Interlocking dual rings representing "oo" in ooCash
    drawCircle(
        color = Color.White,
        radius = w * 0.175f,
        center = Offset(w * 0.37f, h * 0.50f),
        style = Stroke(width = w * 0.085f),
    )
    drawCircle(
        color = Color(0xFFDDD6FE),
        radius = w * 0.175f,
        center = Offset(w * 0.63f, h * 0.50f),
        style = Stroke(width = w * 0.085f),
    )
    // Center coin gleam
    drawCircle(
        color = Color(0xFFFDE68A),
        radius = w * 0.055f,
        center = Offset(w * 0.50f, h * 0.24f),
    )
}

private fun DrawScope.drawBankakMark() {
    val w = size.width
    val h = size.height
    // Clean geometric "B" bank mark
    val stemX = w * 0.32f
    drawLine(
        color = Color.White,
        start = Offset(stemX, h * 0.24f),
        end = Offset(stemX, h * 0.76f),
        strokeWidth = w * 0.095f,
        cap = StrokeCap.Round,
    )
    val topLoop = Path().apply {
        moveTo(stemX, h * 0.24f)
        lineTo(w * 0.53f, h * 0.24f)
        cubicTo(w * 0.70f, h * 0.24f, w * 0.70f, h * 0.49f, w * 0.53f, h * 0.49f)
        lineTo(stemX, h * 0.49f)
    }
    val bottomLoop = Path().apply {
        moveTo(stemX, h * 0.49f)
        lineTo(w * 0.56f, h * 0.49f)
        cubicTo(w * 0.75f, h * 0.49f, w * 0.75f, h * 0.76f, w * 0.56f, h * 0.76f)
        lineTo(stemX, h * 0.76f)
    }
    drawPath(topLoop, color = Color.White, style = Stroke(width = w * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(bottomLoop, color = Color(0xFFFDE68A), style = Stroke(width = w * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.drawFawryMark() {
    val w = size.width
    val h = size.height
    val navy = Color(0xFF102D3B)
    // Dynamic instant-payment lightning bolt ("Fawry" = instant)
    val bolt = Path().apply {
        moveTo(w * 0.56f, h * 0.16f)
        lineTo(w * 0.28f, h * 0.54f)
        lineTo(w * 0.49f, h * 0.54f)
        lineTo(w * 0.42f, h * 0.84f)
        lineTo(w * 0.72f, h * 0.45f)
        lineTo(w * 0.51f, h * 0.45f)
        close()
    }
    drawPath(path = bolt, color = navy)
}

private fun DrawScope.drawFallbackBankMark() {
    val w = size.width
    val h = size.height
    drawLine(
        color = Color.White,
        start = Offset(w * 0.22f, h * 0.70f),
        end = Offset(w * 0.78f, h * 0.70f),
        strokeWidth = w * 0.08f,
        cap = StrokeCap.Round,
    )
    val roof = Path().apply {
        moveTo(w * 0.20f, h * 0.42f)
        lineTo(w * 0.50f, h * 0.22f)
        lineTo(w * 0.80f, h * 0.42f)
        close()
    }
    drawPath(roof, color = Color.White, style = Stroke(width = w * 0.065f, join = StrokeJoin.Round))
}
