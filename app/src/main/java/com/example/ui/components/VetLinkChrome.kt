package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.ListAlt
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.model.VetLinkScreen
import com.example.ui.theme.VetAquaGlow
import com.example.ui.theme.VetCanvas
import com.example.ui.theme.VetCanvasDeep
import com.example.ui.theme.VetCardBorder
import com.example.ui.theme.VetDivider
import com.example.ui.theme.VetMintBorder
import com.example.ui.theme.VetMintSoft
import com.example.ui.theme.VetNavy
import com.example.ui.theme.VetNavySoft
import com.example.ui.theme.VetShadowTint
import com.example.ui.theme.VetSurface
import com.example.ui.theme.VetSurfaceFrosted
import com.example.ui.theme.VetTeal
import com.example.ui.theme.VetTealBright
import com.example.ui.theme.VetTealDeep
import com.example.ui.theme.VetTealIconBg
import com.example.ui.theme.VetTextMuted
import com.example.ui.theme.VetTextSecondary
import com.example.ui.util.AppLanguage
import com.example.ui.util.LocalAppLanguage
import com.example.ui.util.LocalOpenPrivacyPolicy
import com.google.firebase.auth.FirebaseUser

/**
 * Draws a subtle decorative veterinary paw print watermark for oceanic aqua banners and waves.
 */
fun DrawScope.drawVetPawWatermark(
    center: Offset,
    radius: Float,
    rotationDeg: Float,
    color: Color,
    outlined: Boolean = false,
) {
    val strokeStyle = if (outlined) Stroke(width = radius * 0.14f, cap = StrokeCap.Round, join = StrokeJoin.Round) else null
    rotate(degrees = rotationDeg, pivot = center) {
        // Main pad
        val padSize = Size(radius * 1.18f, radius * 0.96f)
        val padTopLeft = Offset(center.x - padSize.width / 2f, center.y - padSize.height * 0.10f)
        if (strokeStyle != null) {
            drawOval(color = color, topLeft = padTopLeft, size = padSize, style = strokeStyle)
        } else {
            drawOval(color = color, topLeft = padTopLeft, size = padSize)
        }

        // Four toes
        val toes = listOf(
            Triple(-0.66f, -0.44f, 0.25f),
            Triple(-0.24f, -0.78f, 0.28f),
            Triple(0.24f, -0.78f, 0.28f),
            Triple(0.66f, -0.44f, 0.25f),
        )
        toes.forEach { (dx, dy, rFactor) ->
            val toeCenter = Offset(center.x + radius * dx, center.y + radius * dy)
            val toeW = radius * rFactor * 1.72f
            val toeH = radius * rFactor * 2.18f
            val toeTopLeft = Offset(toeCenter.x - toeW / 2f, toeCenter.y - toeH / 2f)
            if (strokeStyle != null) {
                drawOval(color = color, topLeft = toeTopLeft, size = Size(toeW, toeH), style = strokeStyle)
            } else {
                drawOval(color = color, topLeft = toeTopLeft, size = Size(toeW, toeH))
            }
        }
    }
}

/**
 * Centers content comfortably with max readable width on tablets/foldables and
 * adapts horizontal padding smoothly for compact (< 360dp) vs standard phones.
 */
@Composable
fun VetResponsiveContainer(
    modifier: Modifier = Modifier,
    content: @Composable (isCompact: Boolean) -> Unit,
) {
    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter,
    ) {
        val isCompact = maxWidth < 360.dp
        val horizontalPadding = when {
            maxWidth < 360.dp -> 14.dp
            maxWidth < 600.dp -> 18.dp
            else -> 28.dp
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .padding(horizontal = horizontalPadding),
        ) {
            content(isCompact)
        }
    }
}

private data class BottomNavItemSpec(
    val screen: VetLinkScreen,
    val labelRes: Int,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
    val tag: String,
)

@Composable
fun VetLinkBottomNavBar(
    currentScreen: VetLinkScreen,
    onNavigate: (VetLinkScreen) -> Unit,
) {
    val items = remember {
        listOf(
            BottomNavItemSpec(
                screen = VetLinkScreen.HOME,
                labelRes = R.string.bottom_nav_home,
                icon = Icons.Outlined.Home,
                selectedIcon = Icons.Filled.Home,
                tag = "bottom_nav_home",
            ),
            BottomNavItemSpec(
                screen = VetLinkScreen.DIRECTORY,
                labelRes = R.string.bottom_nav_directory,
                icon = Icons.Outlined.Search,
                selectedIcon = Icons.Filled.Search,
                tag = "bottom_nav_directory",
            ),
            BottomNavItemSpec(
                screen = VetLinkScreen.VET_AVAILABILITY,
                labelRes = R.string.bottom_nav_availability,
                icon = Icons.Outlined.PowerSettingsNew,
                selectedIcon = Icons.Filled.PowerSettingsNew,
                tag = "bottom_nav_availability",
            ),
            BottomNavItemSpec(
                screen = VetLinkScreen.ROUTE_TRACKING,
                labelRes = R.string.bottom_nav_tracking,
                icon = Icons.Outlined.Map,
                selectedIcon = Icons.Filled.Map,
                tag = "bottom_nav_tracking",
            ),
        )
    }

    val pillShape = RoundedCornerShape(30.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(VetCanvas, VetCanvasDeep.copy(alpha = 0.88f)),
                ),
            )
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .shadow(
                    elevation = 14.dp,
                    shape = pillShape,
                    ambientColor = VetShadowTint.copy(alpha = 0.30f),
                    spotColor = VetShadowTint.copy(alpha = 0.24f),
                ),
            shape = pillShape,
            color = VetSurface.copy(alpha = 0.98f),
            border = BorderStroke(1.dp, Color.White),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEachIndexed { index, item ->
                    val isSelected = currentScreen == item.screen
                    val label = stringResource(item.labelRes)
                    val pillColor by animateColorAsState(
                        targetValue = if (isSelected) VetAquaGlow else Color.Transparent,
                        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                        label = "nav_pill_color",
                    )
                    val iconColor by animateColorAsState(
                        targetValue = if (isSelected) VetTeal else VetNavy.copy(alpha = 0.78f),
                        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
                        label = "nav_icon_color",
                    )
                    val labelColor by animateColorAsState(
                        targetValue = if (isSelected) VetTealDeep else VetNavy.copy(alpha = 0.82f),
                        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
                        label = "nav_label_color",
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.08f else 1.0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                        label = "nav_icon_scale",
                    )
                    val pillWidth by animateDpAsState(
                        targetValue = if (isSelected) 62.dp else 44.dp,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMedium,
                        ),
                        label = "nav_pill_width",
                    )

                    val interactionSource = remember { MutableInteractionSource() }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 56.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .clickable(
                                interactionSource = interactionSource,
                                indication = ripple(bounded = true, color = VetTeal.copy(alpha = 0.22f)),
                                role = Role.Tab,
                                onClick = { onNavigate(item.screen) },
                            )
                            .semantics {
                                selected = isSelected
                                contentDescription = label
                            }
                            .testTag(item.tag)
                            .padding(vertical = 4.dp, horizontal = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(pillWidth)
                                .height(32.dp)
                                .clip(RoundedCornerShape(50))
                                .background(pillColor),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isSelected) item.selectedIcon else item.icon,
                                contentDescription = null,
                                tint = iconColor,
                                modifier = Modifier
                                    .size(21.dp)
                                    .scale(iconScale),
                            )
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = labelColor,
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontSize = 11.sp,
                        )
                    }

                    if (index < items.lastIndex) {
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(34.dp)
                                .background(VetDivider),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Custom Baitari (بيطري) rounded-squircle B emblem with crisp white heartbeat pulse line.
 */
@Composable
fun VetLinkVLogoMark(
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(R.string.cd_brand_logo)
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.28f))
            .background(VetTealIconBg)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.baitari_b_icon),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(size),
        )
    }
}

@Composable
fun VetLinkBrandLockup(
    logoSize: Dp = 44.dp,
    compactText: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val latinSize = when {
        compactText -> 17.sp
        logoSize >= 44.dp -> 21.sp
        else -> 19.sp
    }
    val arabicSize = when {
        compactText -> 11.5.sp
        logoSize >= 44.dp -> 13.5.sp
        else -> 12.5.sp
    }
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Row(
        modifier = if (onClick != null) {
            Modifier
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onClick)
                .padding(vertical = 3.dp, horizontal = 3.dp)
        } else {
            Modifier
        },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compactText) 7.dp else 9.dp),
    ) {
        // In RTL (Arabic), the stacked Baitari/بيطري wordmark sits closest to the outer edge
        // while the [B] squircle sits beside the center language pill (exact match to reference UI).
        if (isRtl) {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.Center,
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = VetNavy, fontWeight = FontWeight.ExtraBold)) {
                                append("Bai")
                            }
                            withStyle(SpanStyle(color = VetTeal, fontWeight = FontWeight.ExtraBold)) {
                                append("tari")
                            }
                        },
                        fontSize = latinSize,
                        lineHeight = latinSize,
                        letterSpacing = (-0.4).sp,
                        maxLines = 1,
                    )
                }
                Text(
                    text = stringResource(R.string.app_name),
                    color = VetTeal,
                    fontSize = arabicSize,
                    lineHeight = arabicSize,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                )
            }
            VetLinkVLogoMark(size = logoSize)
        } else {
            VetLinkVLogoMark(size = logoSize)
            Column(
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = VetNavy, fontWeight = FontWeight.ExtraBold)) {
                            append("Bai")
                        }
                        withStyle(SpanStyle(color = VetTeal, fontWeight = FontWeight.ExtraBold)) {
                            append("tari")
                        }
                    },
                    fontSize = latinSize,
                    lineHeight = latinSize,
                    letterSpacing = (-0.4).sp,
                    maxLines = 1,
                )
                Text(
                    text = "بيطري",
                    color = VetTeal,
                    fontSize = arabicSize,
                    lineHeight = arabicSize,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun VetLinkTopChrome(
    showBack: Boolean = false,
    onBackClick: () -> Unit = {},
    onBrandClick: () -> Unit = {},
    onMenuClick: () -> Unit = {},
    currentLanguage: AppLanguage = LocalAppLanguage.current,
    onToggleLanguage: () -> Unit = {},
    currentUser: FirebaseUser? = null,
    onAccountClick: () -> Unit = {},
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(VetCanvas),
    ) {
        // Oceanic deep navy-teal rounded top strip with subtle paw watermarks
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp))
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(VetNavy, VetNavySoft, VetNavy),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val pawColor = Color(0xFF147685).copy(alpha = 0.28f)
                drawVetPawWatermark(
                    center = Offset(size.width * 0.06f, size.height * 0.72f),
                    radius = 18.dp.toPx(),
                    rotationDeg = -22f,
                    color = pawColor,
                )
                drawVetPawWatermark(
                    center = Offset(size.width * 0.94f, size.height * 0.68f),
                    radius = 20.dp.toPx(),
                    rotationDeg = 20f,
                    color = pawColor,
                )
            }
            Row(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(VetTealBright),
                )
                Text(
                    text = stringResource(R.string.topline_banner),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.96f),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Floating rounded-pill white app bar over oceanic aqua canvas
        val barShape = RoundedCornerShape(30.dp)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            val isCompact = maxWidth < 360.dp
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = 10.dp,
                        shape = barShape,
                        ambientColor = VetShadowTint.copy(alpha = 0.26f),
                        spotColor = VetShadowTint.copy(alpha = 0.20f),
                    ),
                shape = barShape,
                color = VetSurface.copy(alpha = 0.98f),
                border = BorderStroke(1.dp, Color.White),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (isCompact) 6.dp else 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (isCompact) 2.dp else 6.dp),
                    ) {
                        if (showBack) {
                            IconButton(
                                onClick = onBackClick,
                                modifier = Modifier.testTag("header_back_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                    contentDescription = stringResource(R.string.cd_back),
                                    tint = VetNavy,
                                )
                            }
                        }
                        VetLinkBrandLockup(
                            logoSize = if (isCompact || showBack) 36.dp else 40.dp,
                            compactText = isCompact || showBack,
                            onClick = onBrandClick,
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (isCompact) 0.dp else 2.dp),
                    ) {
                        // Interactive AR / EN language toggle pill
                        Surface(
                            onClick = onToggleLanguage,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("language_toggle_button"),
                            shape = RoundedCornerShape(50),
                            color = VetMintSoft,
                            border = BorderStroke(1.dp, VetMintBorder),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = if (isCompact) 9.dp else 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Language,
                                    contentDescription = stringResource(R.string.cd_switch_language),
                                    tint = VetTeal,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = stringResource(
                                        if (currentLanguage.isEnglish) R.string.lang_switch_to_ar
                                        else R.string.lang_switch_to_en,
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = VetNavy,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }
                        }

                        IconButton(
                            onClick = onAccountClick,
                            modifier = Modifier.testTag("header_account_button"),
                        ) {
                            Box(contentAlignment = Alignment.TopEnd) {
                                Icon(
                                    imageVector = if (currentUser != null) Icons.Filled.AccountCircle else Icons.Outlined.AccountCircle,
                                    contentDescription = stringResource(R.string.cd_account_button),
                                    tint = if (currentUser != null) VetTeal else VetNavy,
                                    modifier = Modifier.size(25.dp),
                                )
                                if (currentUser != null) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(VetTealBright),
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = onMenuClick,
                            modifier = Modifier.testTag("header_menu_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Menu,
                                contentDescription = stringResource(R.string.cd_open_menu),
                                tint = VetNavy,
                                modifier = Modifier.size(25.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VetLinkNavigationSheet(
    currentScreen: VetLinkScreen,
    isVetEnRouteConfirmed: Boolean,
    onNavigate: (VetLinkScreen) -> Unit,
    onDismiss: () -> Unit,
    currentUser: FirebaseUser? = null,
    isAuthLoading: Boolean = false,
    authError: String? = null,
    onGoogleSignIn: () -> Unit = {},
    onGoogleSignOut: () -> Unit = {},
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = VetSurfaceFrosted,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                VetLinkBrandLockup(logoSize = 38.dp)
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.cd_close_menu),
                        tint = VetTextSecondary,
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(color = VetDivider)
            Spacer(modifier = Modifier.height(6.dp))

            VetLinkGoogleAccountBanner(
                currentUser = currentUser,
                isLoading = isAuthLoading,
                errorMessage = authError,
                onSignInClick = {
                    onGoogleSignIn()
                },
                onSignOutClick = onGoogleSignOut,
                onManageAccount = {
                    onNavigate(VetLinkScreen.ACCESS)
                    onDismiss()
                },
                signInButtonTag = "nav_google_sign_in_button",
                signOutButtonTag = "nav_google_sign_out_button",
            )
            Spacer(modifier = Modifier.height(4.dp))

            NavSheetItem(
                label = stringResource(R.string.menu_home),
                icon = Icons.Outlined.Home,
                selected = currentScreen == VetLinkScreen.HOME,
                tag = "nav_home",
                onClick = {
                    onNavigate(VetLinkScreen.HOME)
                    onDismiss()
                },
            )
            NavSheetItem(
                label = stringResource(R.string.menu_directory),
                icon = Icons.Outlined.Search,
                selected = currentScreen == VetLinkScreen.DIRECTORY,
                tag = "nav_directory",
                onClick = {
                    onNavigate(VetLinkScreen.DIRECTORY)
                    onDismiss()
                },
            )
            NavSheetItem(
                label = stringResource(R.string.menu_request),
                icon = Icons.Outlined.ListAlt,
                selected = currentScreen == VetLinkScreen.REQUEST,
                tag = "nav_request",
                onClick = {
                    onNavigate(VetLinkScreen.REQUEST)
                    onDismiss()
                },
            )
            NavSheetItem(
                label = stringResource(R.string.menu_account),
                icon = Icons.Outlined.PersonOutline,
                selected = currentScreen == VetLinkScreen.ACCESS,
                tag = "nav_access",
                onClick = {
                    onNavigate(VetLinkScreen.ACCESS)
                    onDismiss()
                },
            )
            NavSheetItem(
                label = stringResource(R.string.menu_my_animals),
                icon = Icons.Outlined.Pets,
                selected = currentScreen == VetLinkScreen.MY_ANIMALS,
                tag = "nav_my_animals",
                onClick = {
                    onNavigate(VetLinkScreen.MY_ANIMALS)
                    onDismiss()
                },
            )
            NavSheetItem(
                label = stringResource(R.string.menu_provider_verification),
                icon = Icons.Outlined.VerifiedUser,
                selected = currentScreen == VetLinkScreen.PROVIDER_VERIFICATION,
                tag = "nav_provider_verification",
                onClick = {
                    onNavigate(VetLinkScreen.PROVIDER_VERIFICATION)
                    onDismiss()
                },
            )
            NavSheetItem(
                label = stringResource(R.string.menu_vet_availability),
                icon = Icons.Outlined.PowerSettingsNew,
                selected = currentScreen == VetLinkScreen.VET_AVAILABILITY,
                tag = "nav_vet_availability",
                onClick = {
                    onNavigate(VetLinkScreen.VET_AVAILABILITY)
                    onDismiss()
                },
            )
            NavSheetItem(
                label = stringResource(R.string.menu_receipts_inbox),
                icon = Icons.Outlined.Inbox,
                selected = currentScreen == VetLinkScreen.RECEIPTS_INBOX,
                tag = "nav_receipts_inbox",
                onClick = {
                    onNavigate(VetLinkScreen.RECEIPTS_INBOX)
                    onDismiss()
                },
            )
            NavSheetItem(
                label = stringResource(R.string.menu_route_tracking),
                icon = Icons.Outlined.Map,
                selected = currentScreen == VetLinkScreen.ROUTE_TRACKING,
                tag = "nav_route_tracking",
                onClick = {
                    onNavigate(VetLinkScreen.ROUTE_TRACKING)
                    onDismiss()
                },
            )
            if (isVetEnRouteConfirmed) {
                NavSheetItem(
                    label = stringResource(R.string.menu_payments),
                    icon = Icons.Outlined.AccountBalanceWallet,
                    selected = currentScreen == VetLinkScreen.PAYMENTS,
                    tag = "nav_payments",
                    onClick = {
                        onNavigate(VetLinkScreen.PAYMENTS)
                        onDismiss()
                    },
                )
            }
            HorizontalDivider(color = VetDivider, modifier = Modifier.padding(vertical = 4.dp))
            NavSheetItem(
                label = stringResource(R.string.menu_privacy_policy),
                icon = Icons.Outlined.PrivacyTip,
                selected = currentScreen == VetLinkScreen.PRIVACY_POLICY,
                tag = "nav_privacy_policy",
                onClick = {
                    onNavigate(VetLinkScreen.PRIVACY_POLICY)
                    onDismiss()
                },
            )
        }
    }
}

@Composable
private fun NavSheetItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) VetAquaGlow else Color.Transparent,
        animationSpec = tween(220),
        label = "sheet_item_bg",
    )
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .testTag(tag),
        shape = RoundedCornerShape(50),
        color = bgColor,
        border = if (selected) BorderStroke(1.dp, VetMintBorder) else null,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(if (selected) Color.White.copy(alpha = 0.72f) else VetMintSoft.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) VetTeal else VetTextSecondary,
                    modifier = Modifier.size(19.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = if (selected) VetNavy else VetTextSecondary,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            )
        }
    }
}

@Composable
fun VetLinkFooter(
    onBrandClick: () -> Unit = {},
    onPrivacyClick: (() -> Unit)? = null,
) {
    val openPrivacy = onPrivacyClick ?: LocalOpenPrivacyPolicy.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(VetSurfaceFrosted, VetCanvas),
                ),
            ),
    ) {
        VetResponsiveContainer(
            modifier = Modifier.padding(vertical = 28.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                VetLinkBrandLockup(logoSize = 44.dp, onClick = onBrandClick)
                Text(
                    text = stringResource(R.string.footer_tagline),
                    style = MaterialTheme.typography.bodyMedium,
                    color = VetTextSecondary,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.footer_locations),
                    style = MaterialTheme.typography.titleSmall,
                    color = VetNavy,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(R.string.footer_status),
                    style = MaterialTheme.typography.bodyMedium,
                    color = VetTextSecondary,
                )
                Spacer(modifier = Modifier.height(6.dp))
                HorizontalDivider(color = VetDivider, thickness = 1.dp)
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.footer_copyright),
                        style = MaterialTheme.typography.labelMedium,
                        color = VetTextMuted,
                    )
                    Text(
                        text = stringResource(R.string.footer_closing),
                        style = MaterialTheme.typography.labelMedium,
                        color = VetTextMuted,
                        textAlign = TextAlign.End,
                    )
                }
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = openPrivacy)
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .testTag("footer_privacy_policy_link"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PrivacyTip,
                            contentDescription = null,
                            tint = VetTeal,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = stringResource(R.string.footer_privacy_link),
                            style = MaterialTheme.typography.labelSmall,
                            color = VetTeal,
                            fontWeight = FontWeight.SemiBold,
                            textDecoration = TextDecoration.Underline,
                        )
                    }
                }
            }
        }
    }
}
