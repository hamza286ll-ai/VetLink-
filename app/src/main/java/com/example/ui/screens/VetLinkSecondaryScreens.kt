package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.VetLinkEmptyDirectoryEmblem
import com.example.ui.components.VetLinkFooter
import com.example.ui.components.VetLinkGoogleAccountBanner
import com.example.ui.components.VetLinkNearbyAlertsCard
import com.example.ui.components.VetResponsiveContainer
import com.example.ui.components.VetServiceTierSelector
import com.google.firebase.auth.FirebaseUser
import com.example.ui.data.VetAvailabilityLogic
import com.example.ui.data.VetPresenceStatus
import com.example.ui.data.VetProfileRecord
import com.example.ui.data.VetServiceTier
import com.example.ui.model.AccountRoleType
import com.example.ui.model.khartoumStateLocalities
import com.example.ui.model.vetRegions
import com.example.ui.model.vetServiceCategories
import com.example.ui.util.LocalAppLanguage
import com.example.ui.util.LocationUiState
import com.example.ui.util.NotificationUiStatus
import com.example.ui.util.VetLinkLocationHelper
import com.example.ui.util.VetLinkTextLocalizer
import com.example.ui.util.displayLabel
import com.example.ui.util.displayTitle
import com.example.ui.theme.VetCanvas
import com.example.ui.theme.VetCardBorder
import com.example.ui.theme.VetMintBorder
import com.example.ui.theme.VetMintSoft
import com.example.ui.theme.VetNavy
import com.example.ui.theme.VetOliveAccent
import com.example.ui.theme.VetPeachAccent
import com.example.ui.theme.VetSurface
import com.example.ui.theme.VetTeal
import com.example.ui.theme.VetTealDeep
import com.example.ui.theme.VetTextMuted
import com.example.ui.theme.VetTextSecondary

@Composable
fun VetLinkDirectoryScreen(
    selectedCategoryId: String?,
    selectedRegion: String,
    searchQuery: String,
    locationState: LocationUiState,
    nearbyAlertsEnabled: Boolean,
    notificationStatus: NotificationUiStatus,
    verifiedVets: List<VetProfileRecord> = emptyList(),
    scheduleFeedback: String? = null,
    isScheduling: Boolean = false,
    onSelectCategory: (String?) -> Unit,
    onSelectRegion: (String) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onRequestLocation: () -> Unit,
    onToggleAlerts: (Boolean) -> Unit,
    onSendTestNotification: () -> Unit,
    onOpenRouteTracking: () -> Unit,
    onOpenRequest: () -> Unit,
    onOpenAccessProvider: () -> Unit,
    onOpenVetAvailability: () -> Unit = {},
    onSelectVet: (VetProfileRecord) -> Unit = {},
    onScheduleLater: () -> Unit = {},
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    selectedServiceTier: VetServiceTier = VetServiceTier.ROUTINE,
    emergencyFeedback: String? = null,
    onSelectServiceTier: (VetServiceTier) -> Unit = {},
    onEmergencyDispatch: () -> Unit = {},
) {
    BackHandler(onBack = onBack)
    val isEnglish = LocalAppLanguage.current.isEnglish
    var regionOpen by remember { mutableStateOf(false) }
    val activeCategoryTitle = vetServiceCategories.firstOrNull { it.id == selectedCategoryId }
        ?.let { VetLinkTextLocalizer.categoryTitle(it, isEnglish) }
    val detectedLocation = (locationState as? LocationUiState.Detected)?.result
    val refCenter = VetLinkLocationHelper.supportedRegionCenters.firstOrNull {
        it.name == selectedRegion
    } ?: VetLinkLocationHelper.supportedRegionCenters.first()
    val ownerLat = detectedLocation?.latitude ?: refCenter.latitude
    val ownerLon = detectedLocation?.longitude ?: refCenter.longitude

    val filteredVets = remember(verifiedVets, selectedRegion, searchQuery, selectedServiceTier) {
        val query = searchQuery.trim()
        verifiedVets.filter { vet ->
            val regionOk = VetLinkLocationHelper.isAllRegions(selectedRegion) || vet.region == selectedRegion
            val queryOk = query.isEmpty() ||
                vet.displayName.contains(query, ignoreCase = true) ||
                vet.specialty.contains(query, ignoreCase = true) ||
                vet.region.contains(query, ignoreCase = true)
            vet.isVerified && vet.offersTier(selectedServiceTier) && regionOk && queryOk
        }.sortedBy { vet ->
            VetLinkLocationHelper.haversineDistanceKm(ownerLat, ownerLon, vet.latitude, vet.longitude)
        }
    }
    val availableWithin15Km = remember(filteredVets, ownerLat, ownerLon) {
        VetAvailabilityLogic.matchAvailableVetsWithin15Km(ownerLat, ownerLon, filteredVets)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(VetCanvas),
    ) {
        item {
            VetResponsiveContainer(
                modifier = Modifier.padding(vertical = 22.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                Text(
                    text = if (isEnglish) "Home / Service Directory" else "الرئيسية / دليل الخدمات",
                    style = MaterialTheme.typography.labelMedium,
                    color = VetTextMuted,
                )
                Text(
                    text = if (isEnglish) "Explore veterinary services." else "استكشف الخدمات البيطرية.",
                    style = MaterialTheme.typography.headlineLarge,
                    color = VetNavy,
                    fontWeight = FontWeight.ExtraBold,
                )
                Text(
                    text = if (isEnglish) "Search results include only admin-verified provider profiles."
                    else "نتائج البحث تشمل ملفات مقدمي الخدمة التي اعتمدتها الإدارة فقط.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = VetTextSecondary,
                )

                // Search input card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = VetSurface,
                    border = BorderStroke(1.dp, VetCardBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("directory_search_input"),
                            placeholder = {
                                Text(
                                    if (isEnglish) "Search by name, locality, or service"
                                    else "ابحث عن اسم أو موقع أو خدمة",
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Search,
                                    contentDescription = null,
                                    tint = VetTeal,
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = VetTeal,
                                unfocusedBorderColor = VetCardBorder,
                                focusedContainerColor = VetCanvas,
                                unfocusedContainerColor = VetCanvas,
                            ),
                        )

                        Box {
                            Surface(
                                onClick = { regionOpen = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("directory_region_button"),
                                shape = RoundedCornerShape(12.dp),
                                color = VetCanvas,
                                border = BorderStroke(1.dp, VetCardBorder),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.LocationOn,
                                        contentDescription = null,
                                        tint = VetTeal,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = (if (isEnglish) "Area: " else "المنطقة: ") +
                                            VetLinkTextLocalizer.region(selectedRegion, isEnglish),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = VetNavy,
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = regionOpen,
                                onDismissRequest = { regionOpen = false },
                                containerColor = VetSurface,
                            ) {
                                vetRegions.forEach { region ->
                                    DropdownMenuItem(
                                        text = { Text(VetLinkTextLocalizer.region(region, isEnglish)) },
                                        onClick = {
                                            onSelectRegion(region)
                                            regionOpen = false
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                VetServiceTierSelector(
                    selectedTier = selectedServiceTier,
                    onSelectTier = onSelectServiceTier,
                    onEmergencyDispatch = onEmergencyDispatch,
                    emergencyFeedback = emergencyFeedback,
                )

                VetLinkNearbyAlertsCard(
                    locationState = locationState,
                    nearbyAlertsEnabled = nearbyAlertsEnabled,
                    notificationStatus = notificationStatus,
                    onRequestLocation = onRequestLocation,
                    onToggleAlerts = onToggleAlerts,
                    onSendTestNotification = onSendTestNotification,
                    onOpenRouteTracking = onOpenRouteTracking,
                )

                // Category filter chips
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        DirectoryChip(
                            label = if (isEnglish) "All Specialties" else "كل التخصصات",
                            selected = selectedCategoryId == null,
                            onClick = { onSelectCategory(null) },
                        )
                    }
                    items(vetServiceCategories, key = { it.id }) { cat ->
                        DirectoryChip(
                            label = VetLinkTextLocalizer.categoryTitle(cat, isEnglish),
                            selected = selectedCategoryId == cat.id,
                            onClick = { onSelectCategory(cat.id) },
                        )
                    }
                }

                // Selected summary pill
                val detectedSuffix = (locationState as? LocationUiState.Detected)?.result?.let { res ->
                    val city = VetLinkTextLocalizer.region(res.closestCityName, isEnglish)
                    val dist = VetLinkTextLocalizer.distanceKm(res.distanceToRegionKm, isEnglish)
                    if (isEnglish) " · Nearest: $city ($dist)" else " · الأقرب: $city ($dist)"
                }.orEmpty()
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
                        text = (activeCategoryTitle ?: if (isEnglish) "All Service Categories" else "كل فئات الخدمات") +
                            " · " + VetLinkTextLocalizer.region(selectedRegion, isEnglish) + detectedSuffix,
                        style = MaterialTheme.typography.labelLarge,
                        color = VetTextSecondary,
                    )
                }

                VetStatusLegendCard()

                // Live verified vets list when available from Firestore
                if (filteredVets.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        filteredVets.forEach { vet ->
                            val distanceKm = VetLinkLocationHelper.haversineDistanceKm(
                                ownerLat,
                                ownerLon,
                                vet.latitude,
                                vet.longitude,
                            )
                            DirectoryVetStatusCard(
                                vet = vet,
                                selectedTier = selectedServiceTier,
                                distanceKm = distanceKm,
                                withinRadius = distanceKm <= VetAvailabilityLogic.MAX_MATCH_RADIUS_KM,
                                onSelect = { onSelectVet(vet) },
                            )
                        }
                    }
                }

                // Show honest no-vets-available + Schedule for later card when no verified vet is available within 15km
                if (availableWithin15Km.isEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = VetSurface,
                        border = BorderStroke(1.dp, VetCardBorder),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            VetLinkEmptyDirectoryEmblem(icon = Icons.Outlined.Assignment)
                            Text(
                                text = stringResource(R.string.avail_no_vets_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = VetNavy,
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = stringResource(R.string.avail_no_vets_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = VetTextSecondary,
                                textAlign = TextAlign.Center,
                            )
                            if (scheduleFeedback != null) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = VetMintSoft,
                                    border = BorderStroke(1.dp, VetMintBorder),
                                ) {
                                    Text(
                                        text = scheduleFeedback,
                                        modifier = Modifier.padding(12.dp),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = VetNavy,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = onScheduleLater,
                                enabled = !isScheduling,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("directory_schedule_later_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = VetTeal,
                                    contentColor = Color.White,
                                ),
                            ) {
                                if (isScheduling) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.Schedule,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(stringResource(R.string.avail_schedule_button))
                                }
                            }
                            OutlinedButton(
                                onClick = onOpenAccessProvider,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("directory_join_provider_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, VetCardBorder),
                            ) {
                                Text(
                                    if (isEnglish) "Apply as a provider for review" else "تقدّم كمقدم خدمة للمراجعة",
                                    color = VetNavy,
                                )
                            }
                            OutlinedButton(
                                onClick = onOpenRequest,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, VetCardBorder),
                            ) {
                                Text(
                                    if (isEnglish) "Preview service request form" else "استعرض نموذج طلب الخدمة",
                                    color = VetNavy,
                                )
                            }
                            OutlinedButton(
                                onClick = onOpenVetAvailability,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("directory_open_availability_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, VetCardBorder),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PowerSettingsNew,
                                    contentDescription = null,
                                    tint = VetTeal,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.menu_vet_availability), color = VetNavy)
                            }
                        }
                    }
                }
                }
            }
        }
        item { VetLinkFooter(onBrandClick = onBack) }
    }
}

@Composable
private fun DirectoryVetStatusCard(
    vet: VetProfileRecord,
    selectedTier: VetServiceTier,
    distanceKm: Double,
    withinRadius: Boolean,
    onSelect: () -> Unit,
) {
    val isEnglish = LocalAppLanguage.current.isEnglish
    val status = vet.presenceStatus
    val dotColor = when (status) {
        VetPresenceStatus.AVAILABLE -> VetOliveAccent
        VetPresenceStatus.BUSY -> VetPeachAccent
        VetPresenceStatus.OFFLINE -> VetTextMuted
    }
    val canSelect = status == VetPresenceStatus.AVAILABLE
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = VetSurface,
        border = BorderStroke(1.dp, VetCardBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(dotColor),
                        )
                        Text(
                            text = vet.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = VetNavy,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        text = "${vet.specialty} · ${VetLinkTextLocalizer.region(vet.region, isEnglish)} · ${VetLinkTextLocalizer.distanceKm(distanceKm, isEnglish)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = VetTextSecondary,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (canSelect && withinRadius) VetMintSoft else VetCanvas,
                    border = BorderStroke(1.dp, VetCardBorder),
                ) {
                    Text(
                        text = status.displayLabel(isEnglish),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = VetNavy,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = VetMintSoft,
                    border = BorderStroke(1.dp, VetMintBorder),
                ) {
                    Text(
                        text = "${selectedTier.displayTitle(isEnglish)}: ${VetLinkTextLocalizer.sdg(vet.priceForTier(selectedTier), isEnglish)}",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = VetTealDeep,
                        fontWeight = FontWeight.Bold,
                    )
                }
                if (vet.hasPayoutInfo) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = VetCanvas,
                        border = BorderStroke(1.dp, VetCardBorder),
                    ) {
                        Text(
                            text = stringResource(
                                R.string.vet_directory_payout_badge,
                                VetLinkTextLocalizer.provider(vet.payoutBankOrWallet, isEnglish),
                            ),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = VetTextSecondary,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
            if (canSelect) {
                Button(
                    onClick = onSelect,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("select_vet_${vet.id.ifBlank { vet.ownerUid }}_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VetTeal,
                        contentColor = Color.White,
                    ),
                ) {
                    Text(
                        text = stringResource(R.string.select_vet_button),
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun DirectoryChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) VetMintSoft else VetSurface,
        border = BorderStroke(1.dp, if (selected) VetTeal else VetCardBorder),
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) VetNavy else VetTextSecondary,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        )
    }
}

@Composable
fun VetLinkRequestScreen(
    initialCategoryId: String?,
    initialRegion: String,
    scheduleFeedback: String? = null,
    isScheduling: Boolean = false,
    onScheduleLater: (categoryId: String, region: String, description: String) -> Unit = { _, _, _ -> },
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    selectedServiceTier: VetServiceTier = VetServiceTier.ROUTINE,
    emergencyFeedback: String? = null,
    onSelectServiceTier: (VetServiceTier) -> Unit = {},
    onEmergencyDispatch: () -> Unit = {},
) {
    BackHandler(onBack = onBack)
    val isEnglish = LocalAppLanguage.current.isEnglish
    var categoryId by remember { mutableStateOf(initialCategoryId ?: "doctors") }
    var region by remember { mutableStateOf(if (VetLinkLocationHelper.isAllRegions(initialRegion)) "الخرطوم" else initialRegion) }
    var description by remember { mutableStateOf("") }
    var previewSaved by remember { mutableStateOf(false) }
    var categoryOpen by remember { mutableStateOf(false) }
    var regionOpen by remember { mutableStateOf(false) }

    val selectedCategory = vetServiceCategories.firstOrNull { it.id == categoryId } ?: vetServiceCategories.first()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(VetCanvas),
    ) {
        item {
            VetResponsiveContainer(
                modifier = Modifier.padding(vertical = 22.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                Text(
                    text = if (isEnglish) "Home / Service Request" else "الرئيسية / طلب خدمة",
                    style = MaterialTheme.typography.labelMedium,
                    color = VetTextMuted,
                )
                Text(
                    text = if (isEnglish) "What care are you looking for?" else "ما الرعاية التي تبحث عنها؟",
                    style = MaterialTheme.typography.headlineLarge,
                    color = VetNavy,
                    fontWeight = FontWeight.ExtraBold,
                )
                Text(
                    text = if (isEnglish) "This screen previews the service request form. No live order or charge is sent."
                    else "هذه الواجهة استكشافية لمعاينة نموذج طلب الخدمة. لا تُرسل أي بيانات أو مدفوعات حاليًا.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = VetTextSecondary,
                )

                // Medical notice banner
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = VetMintSoft,
                    border = BorderStroke(1.dp, VetMintBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = VetTealDeep,
                            modifier = Modifier.size(20.dp),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (isEnglish) "Health Notice" else "تنبيه صحي",
                                style = MaterialTheme.typography.labelLarge,
                                color = VetNavy,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (isEnglish) "This form is not a medical diagnosis or emergency response. Urgent cases require direct contact with a qualified vet."
                                else "الطلب لا يمثل تشخيصًا طبيًا فوريًا. الحالات العاجلة تتطلب استخدام خدمة الطوارئ أو التواصل المباشر مع طبيب بيطري مؤهل.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = VetTextSecondary,
                            )
                        }
                    }
                }

                VetServiceTierSelector(
                    selectedTier = selectedServiceTier,
                    onSelectTier = onSelectServiceTier,
                    onEmergencyDispatch = onEmergencyDispatch,
                    emergencyFeedback = emergencyFeedback,
                )

                // Request preview form card
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = VetSurface,
                    border = BorderStroke(1.dp, VetCardBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Text(
                            text = if (isEnglish) "Request Details" else "تفاصيل طلب الخدمة",
                            style = MaterialTheme.typography.titleLarge,
                            color = VetNavy,
                        )

                        // Category dropdown
                        Box {
                            Surface(
                                onClick = { categoryOpen = true },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = VetCanvas,
                                border = BorderStroke(1.dp, VetCardBorder),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = selectedCategory.icon,
                                        contentDescription = null,
                                        tint = VetTeal,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Column {
                                        Text(
                                            if (isEnglish) "Service Type" else "نوع الخدمة",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = VetTextMuted,
                                        )
                                        Text(
                                            VetLinkTextLocalizer.categoryTitle(selectedCategory, isEnglish),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = VetNavy,
                                        )
                                    }
                                }
                            }
                            DropdownMenu(
                                expanded = categoryOpen,
                                onDismissRequest = { categoryOpen = false },
                                containerColor = VetSurface,
                            ) {
                                vetServiceCategories.forEach { cat ->
                                    DropdownMenuItem(
                                        text = { Text(VetLinkTextLocalizer.categoryTitle(cat, isEnglish)) },
                                        onClick = {
                                            categoryId = cat.id
                                            categoryOpen = false
                                        },
                                    )
                                }
                            }
                        }

                        // Region dropdown
                        Box {
                            Surface(
                                onClick = { regionOpen = true },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = VetCanvas,
                                border = BorderStroke(1.dp, VetCardBorder),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.LocationOn,
                                        contentDescription = null,
                                        tint = VetTeal,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Column {
                                        Text(
                                            if (isEnglish) "Area" else "المنطقة",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = VetTextMuted,
                                        )
                                        Text(
                                            VetLinkTextLocalizer.region(region, isEnglish),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = VetNavy,
                                        )
                                    }
                                }
                            }
                            DropdownMenu(
                                expanded = regionOpen,
                                onDismissRequest = { regionOpen = false },
                                containerColor = VetSurface,
                            ) {
                                khartoumStateLocalities.forEach { item ->
                                    DropdownMenuItem(
                                        text = { Text(VetLinkTextLocalizer.region(item, isEnglish)) },
                                        onClick = {
                                            region = item
                                            regionOpen = false
                                        },
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = description,
                            onValueChange = {
                                description = it
                                previewSaved = false
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp)
                                .testTag("request_description_input"),
                            label = { Text(if (isEnglish) "Describe the needed service" else "وصف الخدمة المطلوبة") },
                            placeholder = {
                                Text(
                                    if (isEnglish) "Example: routine checkup or vaccination for a pet..."
                                    else "مثال: فحص دوري أو تطعيم لحيوان أليف...",
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = VetTeal,
                                unfocusedBorderColor = VetCardBorder,
                                focusedContainerColor = VetCanvas,
                                unfocusedContainerColor = VetCanvas,
                            ),
                        )

                        if (previewSaved) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = VetMintSoft,
                                border = BorderStroke(1.dp, VetTeal.copy(alpha = 0.4f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CheckCircle,
                                        contentDescription = null,
                                        tint = VetTealDeep,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Text(
                                        text = if (isEnglish) {
                                            "Preview ready (${VetLinkTextLocalizer.categoryTitle(selectedCategory, true)} · ${VetLinkTextLocalizer.region(region, true)}). No live order was sent."
                                        } else {
                                            "تمت معاينة النموذج (${selectedCategory.title} · $region). لم يُرسل طلب فعلي لأن الخادم غير متصل بعد."
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = VetNavy,
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = { previewSaved = true },
                            enabled = description.trim().length >= 5,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("request_preview_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VetTeal,
                                contentColor = Color.White,
                            ),
                        ) {
                            Text(if (isEnglish) "Preview Request" else "معاينة الطلب")
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                val note = description.trim().ifBlank { "طلب موعد بيطري مجدول لغدٍ الساعة 9:00 صباحًا" }
                                onScheduleLater(categoryId, region, note)
                            },
                            enabled = !isScheduling,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("request_schedule_later_button"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, VetTeal.copy(alpha = 0.55f)),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = VetTealDeep,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.avail_schedule_button), color = VetNavy)
                        }

                        if (scheduleFeedback != null) {
                            Text(
                                text = scheduleFeedback,
                                style = MaterialTheme.typography.bodySmall,
                                color = VetTealDeep,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        Text(
                            text = if (isEnglish) "No fees or charges inside Baitari. Enter at least 5 characters to preview."
                            else "لا توجد رسوم أو مدفوعات داخل بيطري. أدخل 5 أحرف على الأقل لمعاينة النموذج.",
                            style = MaterialTheme.typography.labelSmall,
                            color = VetTextMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                }
            }
        }
        item { VetLinkFooter(onBrandClick = onBack) }
    }
}

@Composable
fun VetLinkAccessScreen(
    initialRole: AccountRoleType,
    onOpenProviderVerification: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenMyAnimals: () -> Unit = {},
    onOpenReceiptsInbox: () -> Unit = {},
    currentUser: FirebaseUser? = null,
    isAuthLoading: Boolean = false,
    authError: String? = null,
    onGoogleSignIn: () -> Unit = {},
    onGoogleSignOut: () -> Unit = {},
) {
    BackHandler(onBack = onBack)
    val isEnglish = LocalAppLanguage.current.isEnglish
    var role by remember { mutableStateOf(initialRole) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(VetCanvas),
    ) {
        item {
            VetResponsiveContainer(
                modifier = Modifier.padding(vertical = 22.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                Text(
                    text = if (isEnglish) "Home / Account" else "الرئيسية / الحساب",
                    style = MaterialTheme.typography.labelMedium,
                    color = VetTextMuted,
                )

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = VetSurface,
                    border = BorderStroke(1.dp, VetCardBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(VetMintSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.MonitorHeart,
                                contentDescription = null,
                                tint = VetTeal,
                                modifier = Modifier.size(26.dp),
                            )
                        }

                        Text(
                            text = if (isEnglish) "Baitari Account" else "حساب بيطري",
                            style = MaterialTheme.typography.labelLarge,
                            color = VetTeal,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = when {
                                role == AccountRoleType.OWNER && isEnglish -> "Organize your animal profiles and track your requests."
                                role == AccountRoleType.OWNER -> "نظّم معلومات حيواناتك وتابع طلباتك."
                                isEnglish -> "Create your provider profile and manage owner requests."
                                else -> "أنشئ ملف مقدم الخدمة وأدر طلبات العملاء."
                            },
                            style = MaterialTheme.typography.headlineMedium,
                            color = VetNavy,
                            fontWeight = FontWeight.Bold,
                        )

                        // Role switcher
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            AccountRoleCard(
                                label = VetLinkTextLocalizer.accountRoleLabel(AccountRoleType.OWNER, isEnglish),
                                icon = Icons.Outlined.Pets,
                                selected = role == AccountRoleType.OWNER,
                                onClick = { role = AccountRoleType.OWNER },
                                modifier = Modifier.weight(1f),
                            )
                            AccountRoleCard(
                                label = if (isEnglish) "Provider" else "مقدم خدمة",
                                icon = Icons.Outlined.MedicalServices,
                                selected = role == AccountRoleType.PROVIDER,
                                onClick = { role = AccountRoleType.PROVIDER },
                                modifier = Modifier.weight(1f),
                            )
                        }

                        VetLinkGoogleAccountBanner(
                            currentUser = currentUser,
                            isLoading = isAuthLoading,
                            errorMessage = authError,
                            onSignInClick = onGoogleSignIn,
                            onSignOutClick = onGoogleSignOut,
                            onOpenMyAnimals = if (role == AccountRoleType.OWNER && currentUser != null) onOpenMyAnimals else null,
                            signInButtonTag = "access_google_sign_in_button",
                            signOutButtonTag = "access_google_sign_out_button",
                        )

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = VetCanvas,
                            border = BorderStroke(1.dp, VetCardBorder),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.VerifiedUser,
                                    contentDescription = null,
                                    tint = VetTeal,
                                    modifier = Modifier.size(19.dp),
                                )
                                Text(
                                    text = stringResource(R.string.google_auth_active_note),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = VetTextSecondary,
                                )
                            }
                        }

                        if (role == AccountRoleType.OWNER) {
                            Button(
                                onClick = onOpenMyAnimals,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("access_my_animals_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = VetNavy,
                                    contentColor = Color.White,
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Pets,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.access_my_animals_cta), fontWeight = FontWeight.Bold)
                            }
                        }

                        Button(
                            onClick = onOpenProviderVerification,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("access_verify_provider_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VetTeal,
                                contentColor = Color.White,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.VerifiedUser,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.access_verify_cta))
                        }

                        OutlinedButton(
                            onClick = onOpenReceiptsInbox,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("access_receipts_inbox_button"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, VetTeal.copy(alpha = 0.55f)),
                        ) {
                            Text(
                                text = stringResource(R.string.receipt_view_inbox_cta),
                                color = VetNavy,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        OutlinedButton(
                            onClick = onBack,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, VetCardBorder),
                        ) {
                            Text(if (isEnglish) "Back to Home" else "العودة إلى الرئيسية", color = VetNavy)
                        }
                    }
                }
                }
            }
        }
        item { VetLinkFooter(onBrandClick = onBack) }
    }
}

@Composable
private fun AccountRoleCard(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) VetMintSoft else VetCanvas,
        border = BorderStroke(1.dp, if (selected) VetTeal else VetCardBorder),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) VetTeal else VetTextSecondary,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = VetNavy,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            )
        }
    }
}
