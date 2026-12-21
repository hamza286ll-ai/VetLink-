package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.VetLinkEmptyDirectoryEmblem
import com.example.ui.components.VetLinkFooter
import com.example.ui.components.VetLinkGoogleAccountBanner
import com.example.ui.components.VetLinkHeroIllustration
import com.example.ui.components.VetLinkNearbyAlertsCard
import com.example.ui.components.VetResponsiveContainer
import com.google.firebase.auth.FirebaseUser
import com.example.ui.model.AnimalScopeFilter
import com.example.ui.model.VetServiceCategory
import com.example.ui.model.khartoumStateLocalities
import com.example.ui.model.vetRegions
import com.example.ui.model.vetServiceCategories
import com.example.ui.util.LocalAppLanguage
import com.example.ui.util.LocationUiState
import com.example.ui.util.NotificationUiStatus
import com.example.ui.util.VetLinkTextLocalizer
import com.example.ui.theme.VetCanvas
import com.example.ui.theme.VetCardBorder
import com.example.ui.theme.VetDarkBadge
import com.example.ui.theme.VetDivider
import com.example.ui.theme.VetMintBorder
import com.example.ui.theme.VetMintSoft
import com.example.ui.theme.VetNavy
import com.example.ui.theme.VetSurface
import com.example.ui.theme.VetTeal
import com.example.ui.theme.VetTealBright
import com.example.ui.theme.VetTealDeep
import com.example.ui.theme.VetTextMuted
import com.example.ui.theme.VetTextSecondary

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
            .background(VetCanvas),
    ) {
        // 1. Hero section (Screenshot 1)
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

        // 2. Ambient layered illustration
        item(key = "hero_art") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(VetCanvas, VetMintSoft.copy(alpha = 0.35f), VetSurface),
                        ),
                    )
                    .padding(vertical = 12.dp),
            ) {
                VetResponsiveContainer {
                    VetLinkHeroIllustration()
                }
            }
        }

        // 2a. Google Sign-In / Signed-in Account Banner
        item(key = "home_google_auth") {
            VetResponsiveContainer(
                modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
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

        // 2b. Khartoum State 7-Localities quick picker
        item(key = "khartoum_localities") {
            KhartoumLocalitiesStrip(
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

        // 3. Trust Strip
        item(key = "trust_strip") {
            TrustStripSection()
        }

        // 4. Categories Grid (adaptive 2 cols on phones, 3 cols on tablets)
        item(key = "categories") {
            CategoriesSection(
                onCategoryClick = { cat -> onOpenDirectory(cat.id) },
                onViewAll = { onOpenDirectory(null) },
            )
        }

        // 4b. Foreground Location & Local Notifications Card
        item(key = "nearby_alerts") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(VetCanvas)
                    .padding(top = 24.dp, bottom = 4.dp),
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

        // 5. Honest Directory Section
        item(key = "directory") {
            DirectoryEmptySection(
                onBrowseClick = { onOpenDirectory(selectedCategoryId) },
            )
        }

        // 6. Dark Navy CTA Band
        item(key = "cta_band") {
            NextStepCtaBand(onOpenRequest = onOpenRequest)
        }

        // 7. Clean White Footer (Screenshot 3)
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
                    colors = listOf(VetSurface, VetCanvas),
                ),
            )
            .padding(top = 20.dp, bottom = 12.dp),
    ) {
        VetResponsiveContainer { isCompact ->
            Column(modifier = Modifier.fillMaxWidth()) {
                // Eyebrow badge
                Row(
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
                            imageVector = Icons.Outlined.MonitorHeart,
                            contentDescription = null,
                            tint = VetTeal,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Text(
                        text = stringResource(R.string.hero_eyebrow),
                        style = MaterialTheme.typography.titleMedium,
                        color = VetTealDeep,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Responsive Hero Display Heading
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
                    style = MaterialTheme.typography.displayLarge,
                    fontSize = if (isCompact) 30.sp else 36.sp,
                    lineHeight = if (isCompact) 40.sp else 46.sp,
                )

                Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = stringResource(R.string.hero_description),
            style = MaterialTheme.typography.bodyLarge,
            color = VetTextSecondary,
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Pets & Livestock filter chips (matching Screenshot 1)
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ScopeFilterChip(
                label = stringResource(R.string.tag_pets),
                icon = Icons.Outlined.Pets,
                selected = animalScope == AnimalScopeFilter.PETS,
                tag = "scope_pets_chip",
                onClick = {
                    onSelectScope(
                        if (animalScope == AnimalScopeFilter.PETS) AnimalScopeFilter.ALL
                        else AnimalScopeFilter.PETS,
                    )
                },
            )
            ScopeFilterChip(
                label = stringResource(R.string.tag_livestock),
                icon = Icons.Outlined.Agriculture,
                selected = animalScope == AnimalScopeFilter.LIVESTOCK,
                tag = "scope_livestock_chip",
                onClick = {
                    onSelectScope(
                        if (animalScope == AnimalScopeFilter.LIVESTOCK) AnimalScopeFilter.ALL
                        else AnimalScopeFilter.LIVESTOCK,
                    )
                },
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Elevated White Search Panel (matching Screenshot 1)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = VetSurface,
            border = BorderStroke(1.dp, VetCardBorder),
            shadowElevation = 4.dp,
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val stackVertically = maxWidth < 330.dp
                    val serviceSelector: @Composable (Modifier) -> Unit = { selModifier ->
                        Box(modifier = selModifier) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { categoryMenuOpen = true }
                                    .padding(vertical = 8.dp, horizontal = 4.dp)
                                    .testTag("hero_service_picker"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(VetMintSoft),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Search,
                                        contentDescription = null,
                                        tint = VetTeal,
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
                                containerColor = VetSurface,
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
                                    .clip(RoundedCornerShape(12.dp))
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
                                    modifier = Modifier.size(21.dp),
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
                                containerColor = VetSurface,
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
                    shape = RoundedCornerShape(12.dp),
                    color = VetMintSoft.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, VetMintBorder),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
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

                // Full-width teal CTA button ("ابحث الآن")
                Button(
                    onClick = onSearchNow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("hero_search_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VetTeal,
                        contentColor = Color.White,
                    ),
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

        Spacer(modifier = Modifier.height(14.dp))

        // Verification caption (matching Screenshot 1)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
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

@Composable
private fun KhartoumLocalitiesStrip(
    selectedRegion: String,
    onSelectLocality: (String) -> Unit,
    onExploreLocality: (String) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = VetSurface,
    ) {
        VetResponsiveContainer(
            modifier = Modifier.padding(top = 16.dp, bottom = 6.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.localities_strip_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = VetNavy,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(R.string.localities_strip_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = VetTextSecondary,
                    )
                }
                val isEnglish = LocalAppLanguage.current.isEnglish
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(khartoumStateLocalities, key = { it }) { locality ->
                        val selected = selectedRegion == locality
                        Surface(
                            onClick = {
                                onSelectLocality(locality)
                                onExploreLocality(locality)
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("locality_chip_$locality"),
                            shape = RoundedCornerShape(50),
                            color = if (selected) VetTeal else VetCanvas,
                            border = BorderStroke(1.dp, if (selected) VetTeal else VetCardBorder),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.LocationOn,
                                    contentDescription = null,
                                    tint = if (selected) Color.White else VetTeal,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = VetLinkTextLocalizer.region(locality, isEnglish),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) Color.White else VetNavy,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScopeFilterChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.testTag(tag),
        shape = RoundedCornerShape(50),
        color = if (selected) VetMintSoft else VetSurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) VetTeal else VetCardBorder,
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = VetTeal,
                modifier = Modifier.size(17.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = VetNavy,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun TrustStripSection() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = VetSurface,
    ) {
        VetResponsiveContainer(
            modifier = Modifier.padding(vertical = 20.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                TrustItemRow(
                    icon = Icons.Outlined.VerifiedUser,
                    title = stringResource(R.string.trust_clarity_title),
                    subtitle = stringResource(R.string.trust_clarity_sub),
                )
                TrustItemRow(
                    icon = Icons.Outlined.Pets,
                    title = stringResource(R.string.trust_every_animal_title),
                    subtitle = stringResource(R.string.trust_every_animal_sub),
                )
                TrustItemRow(
                    icon = Icons.Outlined.LocationOn,
                    title = stringResource(R.string.trust_near_title),
                    subtitle = stringResource(R.string.trust_near_sub),
                )
                Spacer(modifier = Modifier.height(6.dp))
                HorizontalDivider(color = VetDivider, thickness = 1.dp)
            }
        }
    }
}

@Composable
private fun TrustItemRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(VetMintSoft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = VetTeal,
                modifier = Modifier.size(22.dp),
            )
        }
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = VetNavy,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = VetTextSecondary,
            )
        }
    }
}

@Composable
private fun CategoriesSection(
    onCategoryClick: (VetServiceCategory) -> Unit,
    onViewAll: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = VetSurface,
    ) {
        VetResponsiveContainer(
            modifier = Modifier.padding(top = 12.dp, bottom = 32.dp),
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

                    Row(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onViewAll)
                            .padding(horizontal = 8.dp, vertical = 12.dp)
                            .testTag("categories_all_link"),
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

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.categories_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = VetTextSecondary,
                )
                Spacer(modifier = Modifier.height(20.dp))

                // Adaptive grid: 3 columns on wide screens/tablets, 2 columns on phones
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
    Surface(
        onClick = onClick,
        modifier = modifier.testTag("category_card_${category.id}"),
        shape = RoundedCornerShape(20.dp),
        color = VetSurface,
        border = BorderStroke(1.dp, VetCardBorder),
        shadowElevation = 0.dp,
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
                        .clip(RoundedCornerShape(14.dp))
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
                    tint = VetTextMuted,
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
                color = VetTextMuted,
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
            .padding(vertical = 32.dp),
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
                modifier = Modifier.testTag("directory_browse_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, VetCardBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = VetSurface,
                    contentColor = VetNavy,
                ),
            ) {
                Text(
                    text = stringResource(R.string.directory_browse),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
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

        Spacer(modifier = Modifier.height(22.dp))

        // Honest empty state card (Screenshot 2)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = VetSurface,
            border = BorderStroke(1.dp, VetCardBorder),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 32.dp),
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
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onBrowseClick)
                        .padding(horizontal = 12.dp, vertical = 12.dp)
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
            .background(VetNavy)
            .padding(vertical = 32.dp),
    ) {
        VetResponsiveContainer {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(16.dp))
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
                        color = Color.White.copy(alpha = 0.78f),
                    )
                }
            }

            Button(
                onClick = onOpenRequest,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("cta_request_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = VetSurface,
                    contentColor = VetNavy,
                ),
            ) {
                Text(
                    text = stringResource(R.string.cta_button),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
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
