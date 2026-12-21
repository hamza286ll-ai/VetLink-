package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.data.PriceValidationResult
import com.example.ui.data.VetAvailabilityLogic
import com.example.ui.data.VetProfileRecord
import com.example.ui.data.VetServiceTier
import com.example.ui.data.vetPayoutProviderSuggestions
import com.example.ui.theme.VetCanvas
import com.example.ui.theme.VetCardBorder
import com.example.ui.theme.VetDivider
import com.example.ui.theme.VetError
import com.example.ui.theme.VetErrorBg
import com.example.ui.theme.VetMintBorder
import com.example.ui.theme.VetMintSoft
import com.example.ui.theme.VetNavy
import com.example.ui.theme.VetOliveAccent
import com.example.ui.theme.VetSurface
import com.example.ui.theme.VetTeal
import com.example.ui.theme.VetTealDeep
import com.example.ui.theme.VetTextMuted
import com.example.ui.theme.VetTextSecondary
import com.example.ui.util.LocalAppLanguage
import com.example.ui.util.VetLinkTextLocalizer
import com.example.ui.util.displayTitle

/**
 * Vet dashboard card for configuring direct payout account details and
 * offered exam tiers with fair capped pricing (enforced client-side and in Firestore rules).
 */
@Composable
fun VetPayoutPricingCard(
    vet: VetProfileRecord?,
    isSaving: Boolean,
    onSave: (
        payoutAccountNumber: String,
        payoutBankOrWallet: String,
        payoutAccountHolder: String,
        offersConsultation: Boolean,
        offersRoutine: Boolean,
        offersEmergency: Boolean,
        consultationPriceSdg: Int,
        routinePriceSdg: Int,
        emergencyPriceSdg: Int,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isEnglish = LocalAppLanguage.current.isEnglish
    var initializedForVetId by remember { mutableStateOf<String?>(null) }

    var accountNumber by remember { mutableStateOf("") }
    var bankOrWallet by remember { mutableStateOf("") }
    var accountHolder by remember { mutableStateOf("") }

    var offersConsultation by remember { mutableStateOf(true) }
    var offersRoutine by remember { mutableStateOf(true) }
    var offersEmergency by remember { mutableStateOf(true) }

    var consultationPriceText by remember {
        mutableStateOf(VetServiceTier.CONSULTATION.defaultPriceSdg.toString())
    }
    var routinePriceText by remember {
        mutableStateOf(VetServiceTier.ROUTINE.defaultPriceSdg.toString())
    }
    var emergencyPriceText by remember {
        mutableStateOf(VetServiceTier.EMERGENCY.defaultPriceSdg.toString())
    }

    LaunchedEffect(vet?.id, vet?.ownerUid) {
        val key = vet?.id?.ifBlank { vet.ownerUid } ?: return@LaunchedEffect
        if (initializedForVetId != key) {
            initializedForVetId = key
            accountNumber = vet.payoutAccountNumber
            bankOrWallet = vet.payoutBankOrWallet
            accountHolder = vet.payoutAccountHolder.ifBlank { vet.displayName }
            offersConsultation = vet.offersConsultation
            offersRoutine = vet.offersRoutine
            offersEmergency = vet.offersEmergency
            consultationPriceText = vet.priceForTier(VetServiceTier.CONSULTATION).toString()
            routinePriceText = vet.priceForTier(VetServiceTier.ROUTINE).toString()
            emergencyPriceText = vet.priceForTier(VetServiceTier.EMERGENCY).toString()
        }
    }

    val accountError = if (accountNumber.isNotBlank()) {
        VetLinkTextLocalizer.payoutAccountError(accountNumber, isEnglish)
    } else {
        null
    }
    val bankError = if (accountNumber.isNotBlank() && bankOrWallet.isBlank()) {
        stringResource(R.string.vet_payout_provider_required)
    } else {
        null
    }

    val consultationValidation = VetAvailabilityLogic.validateServicePrice(
        VetServiceTier.CONSULTATION,
        consultationPriceText,
    )
    val routineValidation = VetAvailabilityLogic.validateServicePrice(
        VetServiceTier.ROUTINE,
        routinePriceText,
    )
    val emergencyValidation = VetAvailabilityLogic.validateServicePrice(
        VetServiceTier.EMERGENCY,
        emergencyPriceText,
    )

    val hasAtLeastOneTier = offersConsultation || offersRoutine || offersEmergency
    val payoutReady = accountNumber.isBlank() ||
        (VetAvailabilityLogic.validatePayoutAccountNumber(accountNumber) == null && bankOrWallet.isNotBlank())
    val pricesValid =
        (!offersConsultation || consultationValidation is PriceValidationResult.Valid) &&
            (!offersRoutine || routineValidation is PriceValidationResult.Valid) &&
            (!offersEmergency || emergencyValidation is PriceValidationResult.Valid)
    val canSave = !isSaving && hasAtLeastOneTier && payoutReady && pricesValid

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("vet_payout_pricing_card"),
        shape = RoundedCornerShape(24.dp),
        color = VetSurface,
        border = BorderStroke(1.dp, VetCardBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(VetMintSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AccountBalance,
                        contentDescription = null,
                        tint = VetTealDeep,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.vet_payout_section_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = VetNavy,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = stringResource(R.string.vet_payout_section_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = VetTextSecondary,
                    )
                }
            }

            // Account Number (digits only)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                OutlinedTextField(
                    value = accountNumber,
                    onValueChange = { raw ->
                        accountNumber = raw.filter { it.isDigit() }.take(24)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vet_payout_account_input"),
                    label = { Text(stringResource(R.string.vet_payout_account_label)) },
                    placeholder = { Text("07030004638998") },
                    isError = accountError != null,
                    supportingText = accountError?.let { msg ->
                        { Text(msg, color = VetError) }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = VetTeal,
                        unfocusedBorderColor = VetCardBorder,
                        focusedContainerColor = VetCanvas,
                        unfocusedContainerColor = VetCanvas,
                    ),
                )
            }

            // Quick Bank / Wallet chips
            Text(
                text = stringResource(R.string.vet_payout_quick_pick_label),
                style = MaterialTheme.typography.labelMedium,
                color = VetTextSecondary,
                fontWeight = FontWeight.SemiBold,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(vetPayoutProviderSuggestions) { provider ->
                    val selected = bankOrWallet.trim() == provider
                    Surface(
                        onClick = { bankOrWallet = provider },
                        modifier = Modifier.heightIn(min = 48.dp),
                        shape = RoundedCornerShape(50),
                        color = if (selected) VetMintSoft else VetCanvas,
                        border = BorderStroke(1.dp, if (selected) VetTeal else VetCardBorder),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = VetLinkTextLocalizer.provider(provider, isEnglish),
                                style = MaterialTheme.typography.labelMedium,
                                color = VetNavy,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = bankOrWallet,
                onValueChange = { bankOrWallet = it.take(60) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("vet_payout_provider_input"),
                label = { Text(stringResource(R.string.vet_payout_provider_label)) },
                placeholder = {
                    Text(
                        if (isEnglish) "e.g. Cashi Lite / Sudanese Islamic Bank"
                        else "مثال: كاشي لايت / البنك الاسلامي السوداني",
                    )
                },
                isError = bankError != null,
                supportingText = bankError?.let { msg ->
                    { Text(msg, color = VetError) }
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

            OutlinedTextField(
                value = accountHolder,
                onValueChange = { accountHolder = it.take(80) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("vet_payout_holder_input"),
                label = { Text(stringResource(R.string.vet_payout_holder_label)) },
                placeholder = { Text(stringResource(R.string.vet_payout_holder_placeholder)) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = VetTeal,
                    unfocusedBorderColor = VetCardBorder,
                    focusedContainerColor = VetCanvas,
                    unfocusedContainerColor = VetCanvas,
                ),
            )

            HorizontalDivider(color = VetDivider)

            // Pricing Section Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Payments,
                    contentDescription = null,
                    tint = VetTealDeep,
                    modifier = Modifier.size(20.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = stringResource(R.string.vet_pricing_section_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = VetNavy,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = stringResource(R.string.vet_pricing_cap_note),
                        style = MaterialTheme.typography.labelSmall,
                        color = VetTextSecondary,
                    )
                }
            }

            // Cap notice banner
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = VetMintSoft,
                border = BorderStroke(1.dp, VetMintBorder),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = VetTealDeep,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.vet_pricing_server_rule_note),
                        style = MaterialTheme.typography.labelSmall,
                        color = VetNavy,
                    )
                }
            }

            TierPriceEditorRow(
                tier = VetServiceTier.CONSULTATION,
                enabled = offersConsultation,
                priceText = consultationPriceText,
                validation = consultationValidation,
                onToggle = { offersConsultation = it },
                onPriceChange = { consultationPriceText = it.filter(Char::isDigit).take(6) },
                onUseBound = { value -> consultationPriceText = value.toString() },
            )
            TierPriceEditorRow(
                tier = VetServiceTier.ROUTINE,
                enabled = offersRoutine,
                priceText = routinePriceText,
                validation = routineValidation,
                onToggle = { offersRoutine = it },
                onPriceChange = { routinePriceText = it.filter(Char::isDigit).take(6) },
                onUseBound = { value -> routinePriceText = value.toString() },
            )
            TierPriceEditorRow(
                tier = VetServiceTier.EMERGENCY,
                enabled = offersEmergency,
                priceText = emergencyPriceText,
                validation = emergencyValidation,
                onToggle = { offersEmergency = it },
                onPriceChange = { emergencyPriceText = it.filter(Char::isDigit).take(6) },
                onUseBound = { value -> emergencyPriceText = value.toString() },
            )

            if (!hasAtLeastOneTier) {
                Text(
                    text = stringResource(R.string.vet_pricing_min_one_tier_error),
                    style = MaterialTheme.typography.labelSmall,
                    color = VetError,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            Button(
                onClick = {
                    val cPrice = (consultationValidation as? PriceValidationResult.Valid)?.amountSdg
                        ?: vet?.priceForTier(VetServiceTier.CONSULTATION)
                        ?: VetServiceTier.CONSULTATION.defaultPriceSdg
                    val rPrice = (routineValidation as? PriceValidationResult.Valid)?.amountSdg
                        ?: vet?.priceForTier(VetServiceTier.ROUTINE)
                        ?: VetServiceTier.ROUTINE.defaultPriceSdg
                    val ePrice = (emergencyValidation as? PriceValidationResult.Valid)?.amountSdg
                        ?: vet?.priceForTier(VetServiceTier.EMERGENCY)
                        ?: VetServiceTier.EMERGENCY.defaultPriceSdg
                    onSave(
                        accountNumber.trim(),
                        bankOrWallet.trim(),
                        accountHolder.trim(),
                        offersConsultation,
                        offersRoutine,
                        offersEmergency,
                        cPrice,
                        rPrice,
                        ePrice,
                    )
                },
                enabled = canSave,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("vet_save_payout_pricing_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = VetTeal,
                    contentColor = Color.White,
                ),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = Color.White,
                        strokeWidth = 2.dp,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Save,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.vet_save_payout_pricing_cta),
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun TierPriceEditorRow(
    tier: VetServiceTier,
    enabled: Boolean,
    priceText: String,
    validation: PriceValidationResult,
    onToggle: (Boolean) -> Unit,
    onPriceChange: (String) -> Unit,
    onUseBound: (Int) -> Unit,
) {
    val isEnglish = LocalAppLanguage.current.isEnglish
    val parsed = priceText.toIntOrNull()
    val borderColor = when {
        enabled && validation is PriceValidationResult.Invalid -> VetError.copy(alpha = 0.65f)
        enabled && tier.isEmergency -> VetError.copy(alpha = 0.35f)
        enabled -> VetMintBorder
        else -> VetCardBorder
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = if (enabled) VetCanvas else VetSurface,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = tier.displayTitle(isEnglish),
                        style = MaterialTheme.typography.titleSmall,
                        color = VetNavy,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(
                            R.string.tier_price_range_label,
                            VetLinkTextLocalizer.sdg(tier.minPriceSdg, isEnglish),
                            VetLinkTextLocalizer.sdg(tier.maxPriceSdg, isEnglish),
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (tier.isEmergency) VetError else VetTealDeep,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = onToggle,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("vet_tier_toggle_${tier.wireValue}"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = if (tier.isEmergency) VetError else VetOliveAccent,
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = VetTextMuted.copy(alpha = 0.55f),
                    ),
                )
            }

            if (enabled) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = onPriceChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("vet_tier_price_${tier.wireValue}"),
                        label = { Text(stringResource(R.string.vet_tier_price_label)) },
                        suffix = { Text(if (isEnglish) "SDG" else "ج.س", color = VetTextSecondary) },
                        isError = validation is PriceValidationResult.Invalid,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = if (tier.isEmergency) VetError else VetTeal,
                            unfocusedBorderColor = VetCardBorder,
                            focusedContainerColor = VetSurface,
                            unfocusedContainerColor = VetSurface,
                        ),
                    )
                }

                if (validation is PriceValidationResult.Invalid) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = VetErrorBg,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = VetLinkTextLocalizer.priceValidationError(tier, validation, isEnglish),
                                style = MaterialTheme.typography.labelSmall,
                                color = VetError,
                                fontWeight = FontWeight.SemiBold,
                            )
                            if (parsed != null && parsed > tier.maxPriceSdg) {
                                TextButton(
                                    onClick = { onUseBound(tier.maxPriceSdg) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("vet_tier_use_max_${tier.wireValue}"),
                                ) {
                                    Text(
                                        text = stringResource(
                                            R.string.vet_tier_use_max_button,
                                            VetLinkTextLocalizer.sdg(tier.maxPriceSdg, isEnglish),
                                        ),
                                        color = VetError,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            } else if (parsed != null && parsed < tier.minPriceSdg) {
                                TextButton(
                                    onClick = { onUseBound(tier.minPriceSdg) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("vet_tier_use_min_${tier.wireValue}"),
                                ) {
                                    Text(
                                        text = stringResource(
                                            R.string.vet_tier_use_min_button,
                                            VetLinkTextLocalizer.sdg(tier.minPriceSdg, isEnglish),
                                        ),
                                        color = VetTealDeep,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
