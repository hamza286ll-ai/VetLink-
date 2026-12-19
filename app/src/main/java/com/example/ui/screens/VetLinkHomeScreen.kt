package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Agriculture
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MonitorHeart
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
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.VetLinkEmptyDirectoryEmblem
import com.example.ui.components.VetLinkFooter
import com.example.ui.components.VetLinkHeroIllustration
import com.example.ui.model.AnimalScopeFilter
import com.example.ui.model.VetServiceCategory
import com.example.ui.model.vetRegions
import com.example.ui.model.vetServiceCategories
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
    onSelectCategory: (String?) -> Unit,
    onSelectRegion: (String) -> Unit,
    onSelectScope: (AnimalScopeFilter) -> Unit,
    onSearchNow: () -> Unit,
    onOpenDirectory: (categoryId: String?) -> Unit,
    onOpenRequest: () -> Unit,
    onBrandClick: () -> Unit,
    modifier: Modifier = Modifier,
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
                onSelectCategory = onSelectCategory,
                onSelectRegion = onSelectRegion,
                onSelectScope = onSelectScope,
                onSearchNow = onSearchNow,
            )
        }

        // 2. Ambient layered illustration (Screenshot 4)
        item(key = "hero_art") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(VetCanvas, VetMintSoft.copy(alpha = 0.35f), VetSurface),
                        ),
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                VetLinkHeroIllustration()
            }
        }

        // 3. Trust Strip (Screenshot 4)
        item(key = "trust_strip") {
            TrustStripSection()
        }

        // 4. Categories 2x3 Grid (Screenshot 5)
        item(key = "categories") {
            CategoriesSection(
                onCategoryClick = { cat -> onOpenDirectory(cat.id) },
                onViewAll = { onOpenDirectory(null) },
            )
        }

        // 5. Honest Directory Section (Screenshot 2)
        item(key = "directory") {
            DirectoryEmptySection(
                onBrowseClick = { onOpenDirectory(selectedCategoryId) },
            )
        }

        // 6. Dark Navy CTA Band (Screenshot 3)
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
    onSelectCategory: (String?) -> Unit,
    onSelectRegion: (String) -> Unit,
    onSelectScope: (AnimalScopeFilter) -> Unit,
    onSearchNow: () -> Unit,
) {
    var categoryMenuOpen by remember { mutableStateOf(false) }
    var regionMenuOpen by remember { mutableStateOf(false) }
    val allLabel = stringResource(R.string.search_all_services)
    val activeCategoryLabel = vetServiceCategories
        .firstOrNull { it.id == selectedCategoryId }
        ?.title ?: allLabel

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(VetSurface, VetCanvas),
                ),
            )
            .padding(horizontal = 20.dp)
            .padding(top = 24.dp, bottom = 12.dp),
    ) {
        // Eyebrow badge (matching Screenshot 1)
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

        Spacer(modifier = Modifier.height(18.dp))

        // Main Hero Display Heading (matching Screenshot 1)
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
            fontSize = 37.sp,
            lineHeight = 48.sp,
        )

        Spacer(modifier = Modifier.height(16.dp))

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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Service selector
                    Box(modifier = Modifier.weight(1.25f)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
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
                                )
                                Text(
                                    text = activeCategoryLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = VetNavy,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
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
                                    text = { Text(cat.title) },
                                    onClick = {
                                        onSelectCategory(cat.id)
                                        categoryMenuOpen = false
                                    },
                                )
                            }
                        }
                    }

                    // Thin vertical divider
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 8.dp)
                            .width(1.dp)
                            .height(38.dp)
                            .background(VetDivider),
                    )

                    // Region selector
                    Box(modifier = Modifier.weight(0.95f)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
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
                                    text = stringResource(R.string.search_region_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VetTextMuted,
                                    maxLines = 1,
                                )
                                Text(
                                    text = selectedRegion,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = VetNavy,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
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
                                    text = { Text(region) },
                                    onClick = {
                                        onSelectRegion(region)
                                        regionMenuOpen = false
                                    },
                                )
                            }
                        }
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 12.dp, bottom = 36.dp),
        ) {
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
            Spacer(modifier = Modifier.height(22.dp))

            // Exact 2x3 grid matching Screenshot 5
            val rows = vetServiceCategories.chunked(2)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                rows.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        pair.forEach { category ->
                            CategoryCard(
                                category = category,
                                onClick = { onCategoryClick(category) },
                                modifier = Modifier.weight(1f),
                            )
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

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = category.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = VetNavy,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp,
                )
                Text(
                    text = category.subtitle,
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
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(VetCanvas)
            .padding(horizontal = 20.dp, vertical = 34.dp),
    ) {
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

@Composable
private fun NextStepCtaBand(onOpenRequest: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(VetNavy)
            .padding(horizontal = 24.dp, vertical = 34.dp),
    ) {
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
