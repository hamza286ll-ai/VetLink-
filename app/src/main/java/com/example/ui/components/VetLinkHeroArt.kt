package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Agriculture
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.VetCardBorder
import com.example.ui.theme.VetLavenderAccent
import com.example.ui.theme.VetLavenderTint
import com.example.ui.theme.VetMintSoft
import com.example.ui.theme.VetNavy
import com.example.ui.theme.VetOliveAccent
import com.example.ui.theme.VetPeachAccent
import com.example.ui.theme.VetPeachBadge
import com.example.ui.theme.VetPeachTint
import com.example.ui.theme.VetSageCircle
import com.example.ui.theme.VetSurface
import com.example.ui.theme.VetTeal
import com.example.ui.theme.VetTextSecondary

/**
 * Ambient layered hero graphic faithfully matching Screenshot 4:
 * soft mint orbits, large teal circle with crisp white paw outline, overlapping sage
 * livestock circle, warm peach & lavender floating heart badges, and two crisp floating cards.
 */
@Composable
fun VetLinkHeroIllustration(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(276.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Soft radial halo & concentric orbits
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(276.dp),
        ) {
            val center = this.center
            drawCircle(
                color = VetMintSoft.copy(alpha = 0.72f),
                radius = 128.dp.toPx(),
                center = center,
            )
            drawCircle(
                color = VetTeal.copy(alpha = 0.14f),
                radius = 104.dp.toPx(),
                center = center,
                style = Stroke(width = 1.2.dp.toPx()),
            )
            drawCircle(
                color = VetTeal.copy(alpha = 0.10f),
                radius = 136.dp.toPx(),
                center = center,
                style = Stroke(width = 1.dp.toPx()),
            )
        }

        // Main bold teal circle with crisp white paw icon
        Box(
            modifier = Modifier
                .size(168.dp)
                .offset(x = 8.dp, y = (-6).dp)
                .clip(CircleShape)
                .background(VetTeal),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Pets,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(84.dp),
            )
        }

        // Overlapping soft sage circle with tractor icon (bottom-left in RTL -> positive X? In RTL offset(x = -...) shifts right!)
        // Use Alignment to stay layout-direction accurate.
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = (-10).dp, y = (-6).dp)
                .size(106.dp)
                .clip(CircleShape)
                .background(VetSageCircle),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Agriculture,
                contentDescription = null,
                tint = VetOliveAccent,
                modifier = Modifier.size(50.dp),
            )
        }

        // Floating warm peach heart-pulse badge (top-right in Screenshot 4)
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-22).dp, y = 34.dp)
                .rotate(-8f)
                .size(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(VetPeachBadge),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.MonitorHeart,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(24.dp),
            )
        }

        // Floating lavender heart-pulse pill (bottom-left in Screenshot 4)
        Surface(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = 58.dp, y = (-26).dp)
                .size(42.dp),
            shape = RoundedCornerShape(14.dp),
            color = VetLavenderTint,
            shadowElevation = 2.dp,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.MonitorHeart,
                    contentDescription = null,
                    tint = VetLavenderAccent,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        // Floating white card 1: "رعاية متخصصة"
        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = 18.dp, y = 20.dp),
            shape = RoundedCornerShape(16.dp),
            color = VetSurface,
            border = BorderStroke(1.dp, VetCardBorder.copy(alpha = 0.7f)),
            shadowElevation = 6.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(VetMintSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MedicalServices,
                        contentDescription = null,
                        tint = VetTeal,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Column {
                    Text(
                        text = stringResource(R.string.hero_card_specialized_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = VetNavy,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                    )
                    Text(
                        text = stringResource(R.string.hero_card_specialized_sub),
                        style = MaterialTheme.typography.labelSmall,
                        color = VetTextSecondary,
                        fontSize = 10.sp,
                    )
                }
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    tint = VetTeal,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        // Floating white card 2: "قريب منك — الخرطوم وأم درمان"
        Surface(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = 26.dp),
            shape = RoundedCornerShape(16.dp),
            color = VetSurface,
            border = BorderStroke(1.dp, VetCardBorder.copy(alpha = 0.7f)),
            shadowElevation = 6.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(VetPeachTint),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocationOn,
                        contentDescription = null,
                        tint = VetPeachAccent,
                        modifier = Modifier.size(17.dp),
                    )
                }
                Column {
                    Text(
                        text = stringResource(R.string.hero_card_near_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = VetNavy,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                    )
                    Text(
                        text = stringResource(R.string.hero_card_near_sub),
                        style = MaterialTheme.typography.labelSmall,
                        color = VetTextSecondary,
                        fontSize = 10.sp,
                    )
                }
            }
        }
    }
}

/**
 * Soft mint concentric clipboard empty-state emblem matching Screenshot 2.
 */
@Composable
fun VetLinkEmptyDirectoryEmblem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.size(132.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(124.dp)
                .clip(CircleShape)
                .background(VetMintSoft),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier.size(76.dp),
                shape = RoundedCornerShape(24.dp),
                color = VetSurface,
                shadowElevation = 4.dp,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = VetTeal,
                        modifier = Modifier.size(36.dp),
                    )
                }
            }
        }
        // Peach sparkle (top-start)
        SparkleStar(
            color = VetPeachAccent,
            size = 20.dp,
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = 18.dp, y = 18.dp),
        )
        // Teal sparkle (bottom-end)
        SparkleStar(
            color = VetTeal,
            size = 15.dp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = (-22).dp, y = (-20).dp),
        )
    }
}

@Composable
private fun SparkleStar(
    color: Color,
    size: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(w / 2f, 0f)
            quadraticTo(w / 2f, h / 2f, w, h / 2f)
            quadraticTo(w / 2f, h / 2f, w / 2f, h)
            quadraticTo(w / 2f, h / 2f, 0f, h / 2f)
            quadraticTo(w / 2f, h / 2f, w / 2f, 0f)
            close()
        }
        drawPath(path, color = color)
    }
}
