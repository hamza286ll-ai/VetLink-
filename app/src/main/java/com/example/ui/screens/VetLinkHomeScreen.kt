package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Agriculture
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.NorthWest
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.VetLinkEmptyDirectoryEmblem
import com.example.ui.components.VetLinkFooter
import com.example.ui.components.VetLinkGoogleAccountBanner
import com.example.ui.components.VetLinkNearbyAlertsCard
import com.example.ui.components.VetResponsiveContainer
import com.example.ui.components.drawVetPawWatermark
import com.example.ui.model.AnimalScopeFilter
import com.example.ui.model.VetServiceCategory
import com.example.ui.model.khartoumStateLocalities
import com.example.ui.model.vetRegions
import com.example.ui.model.vetServiceCategories
import com.example.ui.theme.VetAquaGlow
import com.example.ui.theme.VetCanvas
import com.example.ui.theme.VetCanvasDeep
import com.example.ui.theme.VetCardBorder
import com.example.ui.theme.VetDarkBadge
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
import com.example.ui.theme.VetTextMuted
import com.example.ui.theme.VetTextSecondary
import com.example.ui.util.LocalAppLanguage
import com.example.ui.util.LocationUiState
import com.example.ui.util.NotificationUiStatus
import com.example.ui.util.VetLinkTextLocalizer
import com.google.firebase.auth.FirebaseUser

@Composable
fun VetLinkHomeScreen(
    selectedCategoryId: String?,
    selectedRegion: String,
    animalScope: AnimalScopeFilter,
    locationState: LocationUiState,
    nearbyAlertsEnabled: Boolean,
    notificationStatus: NotificationUiStatus,
    onSelectCategory: (String?) -> Unit,
    onSelectRegion: (String) -> Unit,
    onSelectScope: (AnimalScopeFilter) -> Unit,
    onRequestLocation: () -> Unit,
    onToggleAlerts: (Boolean) -> Unit,
    onSendTestNotification: () -> Unit,
    onOpenRouteTracking: () -> Unit,
    onSearchNow: () -> Unit,
    onOpenDirectory: (categoryId: String?) -> Unit,
    onOpenRequest: () -> Unit,
    onBrandClick: () -> Unit,
    modifier: Modifier = Modifier,
    currentUser: FirebaseUser? = null,
    isAuthLoading: Boolean = false,
    authError: String? = null,
    onGoogleSignIn: () -> Unit = {},
    onGoogleSignOut: () -> Unit = {},
    onOpenMyAnimals: () -> Unit = {},
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(VetCanvas, VetCanvasDeep, VetCanvas, VetSurfaceFrosted),
                ),
            ),
    ) {
        // 1. Oceanic Hero with integrated veterinary animal collage & gradient pill CTAs
        item(key = "hero") {
            HeroSection(
                selectedCategoryId = selectedCategoryId,
                selectedRegion = selectedRegion,
                animalScope = animalScope,
                locationState = locationState,
                onSelectCategory = onSelectCategory,
                onSelectRegion = onSelectRegion,
                onSelectScope = onSelectScope,
                onRequestLocation = onRequestLocation,
                onSearchNow = onSearchNow,
            )
        }

        // 2. Google Sign-In / Signed-in Account Banner
        item(key = "home_google_auth") {
            VetResponsiveContainer(
                modifier = Modifier.padding(top = 12.dp, bottom = 6.dp),
            ) {
                VetLinkGoogleAccountBanner(
                    currentUser = currentUser,
                    isLoading = isAuthLoading,
                    errorMessage = authError,
                    onSignInClick = onGoogleSignIn,
                    onSignOutClick = onGoogleSignOut,
                    onOpenMyAnimals = if (currentUser != null) onOpenMyAnimals else null,
                    signInButtonTag = "home_google_sign_in_button",
                    signOutButtonTag = "home_google_sign_out_button",
                )
            }
        }

        // 3. Khartoum State 7-Localities quick picker + Value Pillars + Nile Skyline Wave Banner
        item(key = "khartoum_localities_and_trust") {
            KhartoumLocalitiesAndPillarsSection(
                selectedRegion = selectedRegion,
                onSelectLocality = { locality ->
                    onSelectRegion(locality)
                },
                onExploreLocality = { locality ->
                    onSelectRegion(locality)
                    onOpenDirectory(selectedCategoryId)
                },
            )
        }

        // 4. Categories Grid (adaptive 2 cols on phones, 3 cols on tablets)
        item(key = "categories") {
            CategoriesSection(
                onCategoryClick = { cat -> onOpenDirectory(cat.id) },
                onViewAll = { onOpenDirectory(null) },
            )
        }

        // 5. Foreground Location & Local Notifications Card
        item(key = "nearby_alerts") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(VetCanvas)
                    .padding(top = 20.dp, bottom = 8.dp),
            ) {
                VetResponsiveContainer {
                    VetLinkNearbyAlertsCard(
                        locationState = locationState,
                        nearbyAlertsEnabled = nearbyAlertsEnabled,
                        notificationStatus = notificationStatus,
                        onRequestLocation = onRequestLocation,
                        onToggleAlerts = onToggleAlerts,
                        onSendTestNotification = onSendTestNotification,
                        onOpenRouteTracking = onOpenRouteTracking,
                    )
                }
            }
        }

        // 6. Honest Directory Section
        item(key = "directory") {
            DirectoryEmptySection(
                onBrowseClick = { onOpenDirectory(selectedCategoryId) },
            )
        }

        // 7. Oceanic Navy-Teal CTA Band
        item(key = "cta_band") {
            NextStepCtaBand(onOpenRequest = onOpenRequest)
        }

        // 8. Clean Aqua-Frosted Footer
        item(key = "footer") {
            VetLinkFooter(onBrandClick = onBrandClick)
        }
    }
}

@Composable
private fun HeroSection(
    selectedCategoryId: String?,
    selectedRegion: String,
    animalScope: AnimalScopeFilter,
    locationState: LocationUiState,
    onSelectCategory: (String?) -> Unit,
    onSelectRegion: (String) -> Unit,
    onSelectScope: (AnimalScopeFilter) -> Unit,
    onRequestLocation: () -> Unit,
    onSearchNow: () -> Unit,
) {
    val isEnglish = LocalAppLanguage.current.isEnglish
    var categoryMenuOpen by remember { mutableStateOf(false) }
    var regionMenuOpen by remember { mutableStateOf(false) }
    val allLabel = stringResource(R.string.search_all_services)
    val activeCategoryLabel = vetServiceCategories
        .firstOrNull { it.id == selectedCategoryId }
        ?.let { VetLinkTextLocalizer.categoryTitle(it, isEnglish) } ?: allLabel

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(VetCanvas, VetCanvasDeep.copy(alpha = 0.72f), VetCanvas),
                ),
            ),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top visual banner pairing Arabic/English headline with photorealistic animal collage
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(296.dp),
            ) {
                val isCompact = maxWidth < 360.dp
                // Soft wave backdrop + paw watermark
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(VetAquaGlow.copy(alpha = 0.65f), Color.Transparent),
                            center = Offset(w * 0.24f, h * 0.36f),
                            radius = w * 0.56f,
                        ),
                        center = Offset(w * 0.24f, h * 0.36f),
                        radius = w * 0.56f,
                    )
                    drawVetPawWatermark(
                        center = Offset(w * (if (isEnglish) 0.80f else 0.18f), h * 0.16f),
                        radius = 22.dp.toPx(),
                        rotationDeg = if (isEnglish) 18f else -18f,
                        color = VetTeal.copy(alpha = 0.08f),
                    )
                }

                // Animal collage anchored cleanly on the opposite side of the text
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_animals),
                            contentDescription = stringResource(R.string.cd_hero_animals),
                            contentScale = ContentScale.Crop,
                            alignment = Alignment.CenterStart,
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(0.96f)
                                .align(Alignment.BottomStart)
                                .graphicsLayer {
                                    if (isEnglish) scaleX = -1f
                                },
                        )

                        // Smooth fade behind the text column so Arabic/English copy always stays ultra-readable
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colorStops = if (isEnglish) {
                                            arrayOf(
                                                0.0f to VetCanvas.copy(alpha = 0.96f),
                                                0.44f to VetCanvas.copy(alpha = 0.82f),
                                                0.62f to Color.Transparent,
                                            )
                                        } else {
                                            arrayOf(
                                                0.38f to Color.Transparent,
                                                0.56f to VetCanvas.copy(alpha = 0.80f),
                                                1.0f to VetCanvas.copy(alpha = 0.96f),
                                            )
                                        },
                                    ),
                                ),
                        )
                    }
                }

                // Flowing bottom aqua wave separating hero art from pills
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .align(Alignment.BottomCenter),
                ) {
                    val w = size.width
                    val h = size.height
                    val waveBack = Path().apply {
                        moveTo(0f, h * 0.25f)
                        cubicTo(w * 0.26f, h * 0.90f, w * 0.62f, h * 0.05f, w, h * 0.58f)
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    drawPath(waveBack, color = VetTeal.copy(alpha = 0.20f))

                    val waveFront = Path().apply {
                        moveTo(0f, h * 0.68f)
                        cubicTo(w * 0.28f, h * 0.16f, w * 0.72f, h * 1.02f, w, h * 0.62f)
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    drawPath(waveFront, color = VetCanvas)
                }

                // Foreground Headline & Eyebrow Pill
                VetResponsiveContainer(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(top = 18.dp, bottom = 38.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth(if (isCompact) 0.64f else 0.58f)
                            .align(Alignment.TopStart),
                        horizontalAlignment = Alignment.Start,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        // Soft aqua eyebrow pill
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = VetAquaGlow.copy(alpha = 0.94f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.75f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.FavoriteBorder,
                                    contentDescription = null,
                                    tint = VetTealDeep,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = stringResource(R.string.hero_eyebrow),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VetTealDeep,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = VetNavy, fontWeight = FontWeight.ExtraBold)) {
                                    append(stringResource(R.string.hero_title_line1))
                                    append("\n")
                                }
                                withStyle(SpanStyle(color = VetTeal, fontWeight = FontWeight.ExtraBold)) {
                                    append(stringResource(R.string.hero_title_line2))
                                }
                            },
                            style = MaterialTheme.typography.headlineLarge,
                            fontSize = if (isCompact) 22.sp else 27.sp,
                            lineHeight = if (isCompact) 30.sp else 36.sp,
                            textAlign = TextAlign.Start,
                        )

                        Text(
                            text = stringResource(R.string.hero_description),
                            style = MaterialTheme.typography.bodySmall,
                            color = VetTextSecondary,
                            fontSize = if (isCompact) 11.5.sp else 12.5.sp,
                            lineHeight = if (isCompact) 17.sp else 19.sp,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Primary Pill CTAs & Search Panel
            VetResponsiveContainer(
                modifier = Modifier.padding(top = 6.dp, bottom = 14.dp),
            ) { isCompact ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    // Two prominent pill buttons matching Mockup 1
                    // Initial ALL state highlights Pets with the signature teal gradient for visual contrast
                    val petsActive = animalScope == AnimalScopeFilter.PETS || animalScope == AnimalScopeFilter.ALL
                    val livestockActive = animalScope == AnimalScopeFilter.LIVESTOCK
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        HeroScopePillButton(
                            label = stringResource(R.string.tag_pets),
                            icon = Icons.Outlined.Pets,
                            activeGradient = petsActive,
                            tag = "scope_pets_chip",
                            modifier = Modifier.weight(1f),
                            onClick = {
                                onSelectScope(
                                    if (animalScope == AnimalScopeFilter.PETS) AnimalScopeFilter.ALL
                                    else AnimalScopeFilter.PETS,
                                )
                            },
                        )
                        HeroScopePillButton(
                            label = stringResource(R.string.tag_livestock),
                            icon = Icons.Outlined.Agriculture,
                            activeGradient = livestockActive,
                            tag = "scope_livestock_chip",
                            modifier = Modifier.weight(1f),
                            onClick = {
                                onSelectScope(
                                    if (animalScope == AnimalScopeFilter.LIVESTOCK) AnimalScopeFilter.ALL
                                    else AnimalScopeFilter.LIVESTOCK,
                                )
                            },
                        )
                    }

                    // Frosted Elevated Search Panel
                    val panelShape = RoundedCornerShape(26.dp)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(
                                elevation = 10.dp,
                                shape = panelShape,
                                ambientColor = VetShadowTint.copy(alpha = 0.22f),
                                spotColor = VetShadowTint.copy(alpha = 0.16f),
                            ),
                        shape = panelShape,
                        color = VetSurface.copy(alpha = 0.97f),
                        border = BorderStroke(1.dp, Color.White),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                val stackVertically = maxWidth < 330.dp
                                val serviceSelector: @Composable (Modifier) -> Unit = { selModifier ->
                                    Box(modifier = selModifier) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                                .clickable { categoryMenuOpen = true }
                                                .padding(vertical = 8.dp, horizontal = 4.dp)
                                                .testTag("hero_service_picker"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .clip(CircleShape)
                                                    .background(VetAquaGlow),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Search,
                                                    contentDescription = null,
                                                    tint = VetTealDeep,
                                                    modifier = Modifier.size(19.dp),
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = stringResource(R.string.search_service_label),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = VetTextMuted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = activeCategoryLabel,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = VetNavy,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 14.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }

                                        DropdownMenu(
                                            expanded = categoryMenuOpen,
                                            onDismissRequest = { categoryMenuOpen = false },
                                            containerColor = VetSurfaceFrosted,
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text(allLabel) },
                                                onClick = {
                                                    onSelectCategory(null)
                                                    categoryMenuOpen = false
                                                },
                                            )
                                            vetServiceCategories.forEach { cat ->
                                                DropdownMenuItem(
                                                    text = { Text(VetLinkTextLocalizer.categoryTitle(cat, isEnglish)) },
                                                    onClick = {
                                                        onSelectCategory(cat.id)
                                                        categoryMenuOpen = false
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }

                                val regionSelector: @Composable (Modifier) -> Unit = { regModifier ->
                                    Box(modifier = regModifier) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                                .clickable { regionMenuOpen = true }
                                                .padding(vertical = 8.dp, horizontal = 4.dp)
                                                .testTag("hero_region_picker"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.LocationOn,
                                                contentDescription = null,
                                                tint = VetTeal,
                                                modifier = Modifier.size(22.dp),
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = stringResource(R.string.search_locality_label),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = VetTextMuted,
                                                    maxLines = 1,
                                                )
                                                Text(
                                                    text = VetLinkTextLocalizer.region(selectedRegion, isEnglish),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = VetNavy,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 14.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }

                                        DropdownMenu(
                                            expanded = regionMenuOpen,
                                            onDismissRequest = { regionMenuOpen = false },
                                            containerColor = VetSurfaceFrosted,
                                        ) {
                                            vetRegions.forEach { region ->
                                                DropdownMenuItem(
                                                    text = { Text(VetLinkTextLocalizer.region(region, isEnglish)) },
                                                    onClick = {
                                                        onSelectRegion(region)
                                                        regionMenuOpen = false
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }

                                if (stackVertically) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        serviceSelector(Modifier.fillMaxWidth())
                                        HorizontalDivider(color = VetDivider, thickness = 1.dp)
                                        regionSelector(Modifier.fillMaxWidth())
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        serviceSelector(Modifier.weight(1.25f))
                                        Box(
                                            modifier = Modifier
                                                .padding(horizontal = 8.dp)
                                                .width(1.dp)
                                                .height(38.dp)
                                                .background(VetDivider),
                                        )
                                        regionSelector(Modifier.weight(0.95f))
                                    }
                                }
                            }

                            // Quick foreground location trigger
                            Surface(
                                onClick = {
                                    if (locationState !is LocationUiState.Locating) onRequestLocation()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("hero_use_location_button"),
                                shape = RoundedCornerShape(50),
                                color = VetMintSoft.copy(alpha = 0.72f),
                                border = BorderStroke(1.dp, VetMintBorder),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.MyLocation,
                                        contentDescription = stringResource(R.string.cd_location_icon),
                                        tint = VetTealDeep,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = when (locationState) {
                                            LocationUiState.Locating -> stringResource(R.string.location_detecting)
                                            is LocationUiState.Detected -> if (locationState.result.isWithinCoverageArea) {
                                                val locLabel = VetLinkTextLocalizer.region(locationState.result.nearestRegion, isEnglish)
                                                if (isEnglish) "Location set: $locLabel" else "تم تحديد موقعك: $locLabel"
                                            } else {
                                                val cityLabel = VetLinkTextLocalizer.region(locationState.result.closestCityName, isEnglish)
                                                if (isEnglish) "Nearest city: $cityLabel" else "أقرب مدينة: $cityLabel"
                                            }
                                            else -> stringResource(R.string.location_quick_chip)
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = VetTealDeep,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }

                            // Gradient teal pill Search CTA ("ابحث الآن")
                            Button(
                                onClick = onSearchNow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .shadow(
                                        elevation = 8.dp,
                                        shape = RoundedCornerShape(50),
                                        ambientColor = VetShadowTint.copy(alpha = 0.35f),
                                        spotColor = VetShadowTint.copy(alpha = 0.25f),
                                    )
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(VetTealDeep, VetTeal),
                                        ),
                                    )
                                    .testTag("hero_search_button"),
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.Transparent,
                                    contentColor = Color.White,
                                ),
                                contentPadding = PaddingValues(horizontal = 20.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Search,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.search_cta),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                )
                            }
                        }
                    }

                    // Verification caption
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.VerifiedUser,
                            contentDescription = null,
                            tint = VetTeal,
                            modifier = Modifier.size(17.dp),
                        )
                        Text(
                            text = stringResource(R.string.search_caption),
                            style = MaterialTheme.typography.bodyMedium,
                            color = VetTextSecondary,
                            fontSize = 12.5.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroScopePillButton(
    label: String,
    icon: ImageVector,
    activeGradient: Boolean,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(50)
    val contentColor by animateColorAsState(
        targetValue = if (activeGradient) Color.White else VetNavy,
        animationSpec = tween(260, easing = FastOutSlowInEasing),
        label = "scope_pill_fg",
    )
    val iconColor by animateColorAsState(
        targetValue = if (activeGradient) Color.White else VetTeal,
        animationSpec = tween(260, easing = FastOutSlowInEasing),
        label = "scope_pill_icon",
    )
    val scale by animateFloatAsState(
        targetValue = if (activeGradient) 1.015f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "scope_pill_scale",
    )

    val gradientBg = if (activeGradient) {
        Brush.horizontalGradient(colors = listOf(VetTeal, VetTealDeep))
    } else {
        Brush.horizontalGradient(colors = listOf(VetSurface, VetSurfaceFrosted))
    }

    Surface(
        onClick = onClick,
        modifier = modifier
            .scale(scale)
            .heightIn(min = 58.dp)
            .shadow(
                elevation = if (activeGradient) 10.dp else 6.dp,
                shape = shape,
                ambientColor = VetShadowTint.copy(alpha = if (activeGradient) 0.36f else 0.18f),
                spotColor = VetShadowTint.copy(alpha = if (activeGradient) 0.28f else 0.14f),
            )
            .testTag(tag),
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            color = if (activeGradient) VetTealBright.copy(alpha = 0.25f) else Color.White,
        ),
    ) {
        Row(
            modifier = Modifier
                .background(gradientBg)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                textAlign = TextAlign.Center,
                lineHeight = 16.sp,
            )
        }
    }
}

@Composable
private fun KhartoumLocalitiesAndPillarsSection(
    selectedRegion: String,
    onSelectLocality: (String) -> Unit,
    onExploreLocality: (String) -> Unit,
) {
    val isEnglish = LocalAppLanguage.current.isEnglish
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(VetCanvas, VetCanvasDeep.copy(alpha = 0.85f), VetCanvas),
                ),
            ),
    ) {
        // Subtle outlined paw watermark behind header area (like Mockup 2)
        Canvas(modifier = Modifier.matchParentSize()) {
            drawVetPawWatermark(
                center = Offset(size.width * (if (isEnglish) 0.90f else 0.10f), 46.dp.toPx()),
                radius = 22.dp.toPx(),
                rotationDeg = if (isEnglish) 20f else -20f,
                color = VetTeal.copy(alpha = 0.18f),
                outlined = true,
            )
            drawVetPawWatermark(
                center = Offset(size.width * (if (isEnglish) 0.08f else 0.92f), size.height * 0.62f),
                radius = 24.dp.toPx(),
                rotationDeg = 16f,
                color = VetAquaGlow.copy(alpha = 0.65f),
            )
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            VetResponsiveContainer(
                modifier = Modifier.padding(top = 18.dp, bottom = 14.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Header with circular aqua location badge
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(VetAquaGlow)
                                .shadow(
                                    elevation = 4.dp,
                                    shape = CircleShape,
                                    ambientColor = VetShadowTint.copy(alpha = 0.18f),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = null,
                                tint = VetTealDeep,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.localities_strip_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = VetNavy,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp,
                            )
                            Text(
                                text = stringResource(R.string.localities_strip_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = VetTextSecondary,
                            )
                        }
                    }

                    // Pill locality chips
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(vertical = 4.dp),
                    ) {
                        items(khartoumStateLocalities, key = { it }) { locality ->
                            val selected = selectedRegion == locality
                            val pillShape = RoundedCornerShape(50)
                            val fgColor by animateColorAsState(
                                targetValue = if (selected) Color.White else VetNavy,
                                animationSpec = tween(220),
                                label = "loc_chip_fg",
                            )
                            val iconTint by animateColorAsState(
                                targetValue = if (selected) Color.White else VetTeal,
                                animationSpec = tween(220),
                                label = "loc_chip_icon",
                            )
                            Surface(
                                onClick = {
                                    onSelectLocality(locality)
                                    onExploreLocality(locality)
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .shadow(
                                        elevation = if (selected) 8.dp else 4.dp,
                                        shape = pillShape,
                                        ambientColor = VetShadowTint.copy(alpha = if (selected) 0.34f else 0.16f),
                                        spotColor = VetShadowTint.copy(alpha = if (selected) 0.24f else 0.12f),
                                    )
                                    .testTag("locality_chip_$locality"),
                                shape = pillShape,
                                color = Color.Transparent,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (selected) VetTealBright.copy(alpha = 0.28f) else Color.White,
                                ),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .background(
                                            if (selected) {
                                                Brush.horizontalGradient(listOf(VetTeal, VetTealDeep))
                                            } else {
                                                Brush.horizontalGradient(listOf(VetSurface, VetSurfaceFrosted))
                                            },
                                        )
                                        .padding(horizontal = 18.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.LocationOn,
                                        contentDescription = null,
                                        tint = iconTint,
                                        modifier = Modifier.size(17.dp),
                                    )
                                    Text(
                                        text = VetLinkTextLocalizer.region(locality, isEnglish),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = fgColor,
                                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    // Three pill-rounded frosted value pillar cards (matching Mockup 2)
                    TrustItemPillCard(
                        icon = Icons.Outlined.VerifiedUser,
                        title = stringResource(R.string.trust_clarity_title),
                        subtitle = stringResource(R.string.trust_clarity_sub),
                    )
                    TrustItemPillCard(
                        icon = Icons.Outlined.Pets,
                        title = stringResource(R.string.trust_every_animal_title),
                        subtitle = stringResource(R.string.trust_every_animal_sub),
                    )
                    TrustItemPillCard(
                        icon = Icons.Outlined.LocationOn,
                        title = stringResource(R.string.trust_near_title),
                        subtitle = stringResource(R.string.trust_near_sub),
                    )
                }
            }

            // Cohesive Khartoum Nile Bridge & Curved Tower Aqua Skyline Wave Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_khartoum_skyline),
                    contentDescription = stringResource(R.string.cd_khartoum_skyline),
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize(),
                )
                // Soft top blend into canvas
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(VetCanvas, Color.Transparent),
                            ),
                        ),
                )
                // Subtle paw watermark & flowing wave ribbon fading into CategoriesSection
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .align(Alignment.BottomCenter),
                ) {
                    val w = size.width
                    val h = size.height
                    val waveBack = Path().apply {
                        moveTo(0f, h * 0.45f)
                        cubicTo(w * 0.30f, 0f, w * 0.70f, h * 0.90f, w, h * 0.38f)
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    drawPath(waveBack, color = VetAquaGlow.copy(alpha = 0.48f))

                    val waveFront = Path().apply {
                        moveTo(0f, h * 0.70f)
                        cubicTo(w * 0.35f, h * 0.30f, w * 0.70f, h * 1.04f, w, h * 0.66f)
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    drawPath(waveFront, color = VetSurfaceFrosted)
                }
            }
        }
    }
}

@Composable
private fun TrustItemPillCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
) {
    val pillShape = RoundedCornerShape(32.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 8.dp,
                shape = pillShape,
                ambientColor = VetShadowTint.copy(alpha = 0.18f),
                spotColor = VetShadowTint.copy(alpha = 0.14f),
            ),
        shape = pillShape,
        color = VetSurface.copy(alpha = 0.97f),
        border = BorderStroke(1.dp, Color.White),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(VetAquaGlow),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = VetTealDeep,
                    modifier = Modifier.size(24.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = VetNavy,
                    fontWeight = FontWeight.ExtraBold,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = VetTextSecondary,
                )
            }
        }
    }
}

@Composable
private fun CategoriesSection(
    onCategoryClick: (VetServiceCategory) -> Unit,
    onViewAll: () -> Unit,
) {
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
            modifier = Modifier.padding(top = 20.dp, bottom = 28.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.categories_kicker),
                    style = MaterialTheme.typography.labelLarge,
                    color = VetTeal,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = VetNavy, fontWeight = FontWeight.ExtraBold)) {
                                    append(stringResource(R.string.categories_title_line1))
                                    append(" ")
                                }
                                withStyle(SpanStyle(color = VetTeal, fontWeight = FontWeight.ExtraBold)) {
                                    append(stringResource(R.string.categories_title_accent))
                                    append("\n")
                                    append(stringResource(R.string.categories_title_line2))
                                }
                            },
                            style = MaterialTheme.typography.headlineLarge,
                            lineHeight = 36.sp,
                        )
                    }

                    Surface(
                        onClick = onViewAll,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("categories_all_link"),
                        shape = RoundedCornerShape(50),
                        color = VetAquaGlow.copy(alpha = 0.75f),
                        border = BorderStroke(1.dp, Color.White),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.categories_all_link),
                                style = MaterialTheme.typography.labelLarge,
                                color = VetTealDeep,
                                fontWeight = FontWeight.Bold,
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = null,
                                tint = VetTealDeep,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.categories_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = VetTextSecondary,
                )
                Spacer(modifier = Modifier.height(20.dp))

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val columnCount = if (maxWidth >= 560.dp) 3 else 2
                    val rows = vetServiceCategories.chunked(columnCount)
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        rows.forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                rowItems.forEach { category ->
                                    CategoryCard(
                                        category = category,
                                        onClick = { onCategoryClick(category) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                repeat(columnCount - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryCard(
    category: VetServiceCategory,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardShape = RoundedCornerShape(24.dp)
    Surface(
        onClick = onClick,
        modifier = modifier
            .shadow(
                elevation = 6.dp,
                shape = cardShape,
                ambientColor = VetShadowTint.copy(alpha = 0.16f),
                spotColor = VetShadowTint.copy(alpha = 0.12f),
            )
            .testTag("category_card_${category.id}"),
        shape = cardShape,
        color = VetSurface.copy(alpha = 0.98f),
        border = BorderStroke(1.dp, Color.White),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(category.tintBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = category.icon,
                        contentDescription = null,
                        tint = category.tintIcon,
                        modifier = Modifier.size(23.dp),
                    )
                }
                Icon(
                    imageVector = Icons.Outlined.NorthWest,
                    contentDescription = null,
                    tint = VetTeal.copy(alpha = 0.65f),
                    modifier = Modifier.size(16.dp),
                )
            }

            val isEnglish = LocalAppLanguage.current.isEnglish
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = VetLinkTextLocalizer.categoryTitle(category, isEnglish),
                    style = MaterialTheme.typography.titleMedium,
                    color = VetNavy,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp,
                )
                Text(
                    text = VetLinkTextLocalizer.categorySubtitle(category, isEnglish),
                    style = MaterialTheme.typography.bodyMedium,
                    color = VetTextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                )
            }

            Text(
                text = category.number,
                style = MaterialTheme.typography.labelMedium,
                color = VetTeal.copy(alpha = 0.72f),
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun DirectoryEmptySection(onBrowseClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(VetCanvas)
            .padding(vertical = 28.dp),
    ) {
        VetResponsiveContainer {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.directory_kicker),
                    style = MaterialTheme.typography.labelLarge,
                    color = VetTeal,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = VetNavy, fontWeight = FontWeight.ExtraBold)) {
                                append(stringResource(R.string.directory_title_prefix))
                                append(" ")
                            }
                            withStyle(SpanStyle(color = VetTeal, fontWeight = FontWeight.ExtraBold)) {
                                append(stringResource(R.string.directory_title_accent))
                            }
                        },
                        style = MaterialTheme.typography.headlineLarge,
                        modifier = Modifier.weight(1f),
                    )

                    OutlinedButton(
                        onClick = onBrowseClick,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("directory_browse_button"),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, VetMintBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = VetSurface,
                            contentColor = VetNavy,
                        ),
                    ) {
                        Text(
                            text = stringResource(R.string.directory_browse),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.directory_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = VetTextSecondary,
                )

                Spacer(modifier = Modifier.height(20.dp))

                val emptyShape = RoundedCornerShape(28.dp)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = 8.dp,
                            shape = emptyShape,
                            ambientColor = VetShadowTint.copy(alpha = 0.16f),
                            spotColor = VetShadowTint.copy(alpha = 0.12f),
                        ),
                    shape = emptyShape,
                    color = VetSurface.copy(alpha = 0.98f),
                    border = BorderStroke(1.dp, Color.White),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 30.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        VetLinkEmptyDirectoryEmblem(icon = Icons.Outlined.Assignment)

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(VetTeal),
                            )
                            Text(
                                text = stringResource(R.string.empty_badge),
                                style = MaterialTheme.typography.labelLarge,
                                color = VetTextSecondary,
                                fontWeight = FontWeight.Medium,
                            )
                        }

                        Text(
                            text = stringResource(R.string.empty_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = VetNavy,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        )

                        Text(
                            text = stringResource(R.string.empty_description),
                            style = MaterialTheme.typography.bodyLarge,
                            color = VetTextSecondary,
                            textAlign = TextAlign.Center,
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Row(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onBrowseClick)
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .testTag("empty_learn_more_link"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.empty_link),
                                style = MaterialTheme.typography.labelLarge,
                                color = VetTealDeep,
                                fontWeight = FontWeight.Bold,
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = null,
                                tint = VetTealDeep,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NextStepCtaBand(onOpenRequest: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(30.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(VetNavySoft, VetNavy),
                ),
            ),
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawVetPawWatermark(
                center = Offset(size.width * 0.12f, size.height * 0.85f),
                radius = 30.dp.toPx(),
                rotationDeg = -22f,
                color = Color(0xFF147685).copy(alpha = 0.20f),
            )
            drawVetPawWatermark(
                center = Offset(size.width * 0.90f, size.height * 0.20f),
                radius = 24.dp.toPx(),
                rotationDeg = 20f,
                color = Color(0xFF147685).copy(alpha = 0.20f),
            )
        }
        VetResponsiveContainer(
            modifier = Modifier.padding(vertical = 28.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(VetDarkBadge),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MonitorHeart,
                            contentDescription = null,
                            tint = VetTealBright,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.cta_kicker),
                            style = MaterialTheme.typography.labelLarge,
                            color = VetTealBright,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = stringResource(R.string.cta_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = stringResource(R.string.cta_description),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.82f),
                        )
                    }
                }

                Button(
                    onClick = onOpenRequest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("cta_request_button"),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VetSurface,
                        contentColor = VetNavy,
                    ),
                ) {
                    Text(
                        text = stringResource(R.string.cta_button),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}
