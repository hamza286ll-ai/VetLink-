package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.minimumInteractiveComponentSize
import com.google.firebase.auth.FirebaseUser
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.model.VetLinkScreen
import com.example.ui.theme.VetCardBorder
import com.example.ui.theme.VetDivider
import com.example.ui.theme.VetMintSoft
import com.example.ui.theme.VetNavy
import com.example.ui.theme.VetSurface
import com.example.ui.theme.VetTeal
import com.example.ui.theme.VetTealBright
import com.example.ui.theme.VetTealIconBg
import com.example.ui.theme.VetTextMuted
import com.example.ui.theme.VetTextSecondary
import com.example.ui.util.AppLanguage
import com.example.ui.util.LocalAppLanguage
import com.example.ui.util.LocalOpenPrivacyPolicy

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
            maxWidth < 600.dp -> 20.dp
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
    val items = listOf(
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

    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(color = VetDivider, thickness = 1.dp)
        NavigationBar(
            containerColor = VetSurface,
            tonalElevation = 0.dp,
            windowInsets = WindowInsets.navigationBars,
        ) {
            items.forEach { item ->
                val selected = currentScreen == item.screen
                NavigationBarItem(
                    selected = selected,
                    onClick = { onNavigate(item.screen) },
                    modifier = Modifier.testTag(item.tag),
                    icon = {
                        Icon(
                            imageVector = if (selected) item.selectedIcon else item.icon,
                            contentDescription = stringResource(item.labelRes),
                            modifier = Modifier.size(22.dp),
                        )
                    },
                    label = {
                        Text(
                            text = stringResource(item.labelRes),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = VetTeal,
                        selectedTextColor = VetNavy,
                        indicatorColor = VetMintSoft,
                        unselectedIconColor = VetTextSecondary,
                        unselectedTextColor = VetTextSecondary,
                    ),
                )
            }
        }
    }
}

/**
 * Custom V-shaped VetLink brand emblem with a crisp veterinary heartbeat pulse line.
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
            .clip(RoundedCornerShape(size * 0.30f))
            .background(VetTealIconBg)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(size * 0.68f)) {
            val w = this.size.width
            val h = this.size.height

            // Bold stylized letter V
            val vPath = Path().apply {
                moveTo(w * 0.14f, h * 0.18f)
                lineTo(w * 0.50f, h * 0.84f)
                lineTo(w * 0.86f, h * 0.18f)
            }
            drawPath(
                path = vPath,
                color = Color.White,
                style = Stroke(
                    width = w * 0.14f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )

            // Subtle veterinary heartbeat pulse accent cutting across the right arm
            val pulsePath = Path().apply {
                moveTo(w * 0.34f, h * 0.58f)
                lineTo(w * 0.45f, h * 0.58f)
                lineTo(w * 0.51f, h * 0.44f)
                lineTo(w * 0.59f, h * 0.68f)
                lineTo(w * 0.66f, h * 0.52f)
                lineTo(w * 0.72f, h * 0.58f)
                lineTo(w * 0.88f, h * 0.58f)
            }
            drawPath(
                path = pulsePath,
                color = VetTealIconBg,
                style = Stroke(
                    width = w * 0.115f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )
            drawPath(
                path = pulsePath,
                color = Color.White,
                style = Stroke(
                    width = w * 0.065f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )
        }
    }
}

@Composable
fun VetLinkBrandLockup(
    logoSize: Dp = 44.dp,
    onClick: (() -> Unit)? = null,
) {
    // Keep Latin wordmark "VetLink" LTR beside the V emblem, matching the original header & footer
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = if (onClick != null) {
                Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onClick)
                    .padding(vertical = 4.dp, horizontal = 2.dp)
            } else {
                Modifier
            },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            VetLinkVLogoMark(size = logoSize)
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = VetNavy, fontWeight = FontWeight.ExtraBold)) {
                        append("Vet")
                    }
                    withStyle(SpanStyle(color = VetTeal, fontWeight = FontWeight.ExtraBold)) {
                        append("Link")
                    }
                },
                fontSize = if (logoSize >= 44.dp) 22.sp else 20.sp,
                letterSpacing = (-0.5).sp,
            )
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
    Column(modifier = Modifier.fillMaxWidth()) {
        // Dark navy Khartoum & Omdurman top strip (matching Screenshot 1)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(VetNavy)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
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
                    color = Color.White.copy(alpha = 0.94f),
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // White sticky app bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = VetSurface,
            shadowElevation = 0.dp,
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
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
                        VetLinkBrandLockup(logoSize = 42.dp, onClick = onBrandClick)
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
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
                            border = BorderStroke(1.dp, VetTeal.copy(alpha = 0.45f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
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
                HorizontalDivider(color = VetDivider, thickness = 1.dp)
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
        containerColor = VetSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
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
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) VetMintSoft else Color.Transparent,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) VetTeal else VetTextSecondary,
                modifier = Modifier.size(22.dp),
            )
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
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = VetSurface,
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
                            .clip(RoundedCornerShape(10.dp))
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
