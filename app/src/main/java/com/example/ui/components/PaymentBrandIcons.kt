package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R

private data class BrandIconPalette(
    val start: Color,
    val end: Color,
    val border: Color,
)

private fun brandDrawableFor(methodId: String): Int? = when (methodId) {
    "cashi_lite" -> R.drawable.ic_pay_cashi_lite
    "sib" -> R.drawable.ic_pay_sib
    "bnm" -> R.drawable.ic_pay_bnm
    "bravo" -> R.drawable.ic_pay_bravo
    "oocash" -> R.drawable.ic_pay_oocash
    else -> null
}

fun paymentMethodIdFromProvider(providerName: String): String {
    val norm = providerName.lowercase()
    return when {
        "كاشي" in norm || "cashi" in norm -> "cashi_lite"
        "المشرق" in norm || "النيل الأزرق" in norm || "mashreg" in norm || "mashreq" in norm || "bnm" in norm -> "bnm"
        "برافو" in norm || "bravo" in norm -> "bravo"
        "الاسلامي" in norm || "الإسلامي" in norm || "islamic" in norm || "amin" in norm || "sib" in norm -> "sib"
        "اوو" in norm || "أوو" in norm || "oocash" in norm || "o-cash" in norm -> "oocash"
        "بنكك" in norm || "bankak" in norm -> "bankak"
        "فوري" in norm || "fawry" in norm -> "fawry"
        else -> "other"
    }
}

private fun brandPaletteFor(methodId: String): BrandIconPalette = when (methodId) {
    "cashi_lite" -> BrandIconPalette(
        start = Color(0xFF452974),
        end = Color(0xFF452974),
        border = Color(0xFF6D4CA8),
    )
    "sib" -> BrandIconPalette(
        start = Color(0xFFFFFFFF),
        end = Color(0xFFFFFFFF),
        border = Color(0xFFD5E2E3),
    )
    "bnm" -> BrandIconPalette(
        start = Color(0xFFFFFFFF),
        end = Color(0xFFFFFFFF),
        border = Color(0xFFD5E2E3),
    )
    "bravo" -> BrandIconPalette(
        start = Color(0xFF4B437F),
        end = Color(0xFF4B437F),
        border = Color(0xFF6F67A6),
    )
    "oocash" -> BrandIconPalette(
        start = Color(0xFFFFFFFF),
        end = Color(0xFFFFFFFF),
        border = Color(0xFFD5E2E3),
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
 * Crisp squircle app-icon emblem for each Sudanese bank or mobile wallet.
 * Uses the exact bundled app icons for the 5 active transfer apps and clean vector marks for coming-soon options.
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
    val drawableRes = brandDrawableFor(methodId)

    Surface(
        modifier = modifier
            .size(size)
            .alpha(if (dimmed) 0.72f else 1f)
            .semantics { contentDescription = contentDescriptionText },
        shape = RoundedCornerShape(cornerRadius),
        shadowElevation = if (dimmed) 0.dp else 2.dp,
        border = BorderStroke(1.dp, palette.border.copy(alpha = if (drawableRes != null) 0.65f else 0.45f)),
        color = if (drawableRes != null) palette.start else Color.Transparent,
    ) {
        if (drawableRes != null) {
            Image(
                painter = painterResource(id = drawableRes),
                contentDescription = contentDescriptionText,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(cornerRadius)),
            )
        } else {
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
                        "bankak" -> drawBankakMark()
                        "fawry" -> drawFawryMark()
                        else -> drawFallbackBankMark()
                    }
                }
            }
        }
    }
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
