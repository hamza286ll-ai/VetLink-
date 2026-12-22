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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.example.ui.data.ServiceRequestRecord
import com.example.ui.data.VetAvailabilityLogic
import com.example.ui.data.VetProfileRecord
import com.example.ui.data.VetServiceTier
import com.example.ui.theme.VetCanvas
import com.example.ui.theme.VetCardBorder
import com.example.ui.theme.VetDivider
import com.example.ui.theme.VetError
import com.example.ui.theme.VetErrorBg
import com.example.ui.theme.VetMintBorder
import com.example.ui.theme.VetMintSoft
import com.example.ui.theme.VetNavy
import com.example.ui.theme.VetOliveAccent
import com.example.ui.theme.VetOliveTint
import com.example.ui.theme.VetSurface
import com.example.ui.theme.VetTeal
import com.example.ui.theme.VetTealDeep
import com.example.ui.theme.VetTextMuted
import com.example.ui.theme.VetTextSecondary
import com.example.ui.util.LocalAppLanguage
import com.example.ui.util.VetLinkTextLocalizer
import com.example.ui.util.displayTitle

/**
 * Displays incoming client requests assigned to the signed-in veterinarian.
 * The veterinarian sets the final service price (within fair raised caps),
 * confirms they are on the way, and sends the price so the client can pay.
 */
@Composable
fun VetIncomingRequestsCard(
    requests: List<ServiceRequestRecord>,
    vet: VetProfileRecord?,
    isMutating: Boolean,
    onConfirmAndSendPrice: (
        requestId: String,
        serviceTier: VetServiceTier,
        finalPriceSdg: Int,
        vetPriceNote: String,
    ) -> Unit,
    onCompleteRequest: (requestId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isEnglish = LocalAppLanguage.current.isEnglish
    val activeRequests = remember(requests) {
        requests.filter { it.status != "cancelled" && it.status != "completed" }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("vet_incoming_requests_card"),
        shape = RoundedCornerShape(22.dp),
        color = VetSurface,
        border = BorderStroke(1.dp, if (activeRequests.isNotEmpty()) VetTeal.copy(alpha = 0.55f) else VetCardBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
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
                        imageVector = Icons.Outlined.NotificationsActive,
                        contentDescription = null,
                        tint = VetTealDeep,
                        modifier = Modifier.size(21.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.vet_incoming_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = VetNavy,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = stringResource(R.string.vet_incoming_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = VetTextSecondary,
                    )
                }
                if (activeRequests.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = VetTeal,
                    ) {
                        Text(
                            text = activeRequests.size.toString(),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            if (activeRequests.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = VetCanvas,
                    border = BorderStroke(1.dp, VetDivider),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocalHospital,
                            contentDescription = null,
                            tint = VetTextMuted,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = stringResource(R.string.vet_incoming_empty),
                            style = MaterialTheme.typography.bodySmall,
                            color = VetTextSecondary,
                        )
                    }
                }
            } else {
                activeRequests.forEachIndexed { index, req ->
                    if (index > 0) {
                        HorizontalDivider(color = VetDivider)
                    }
                    VetIncomingRequestItem(
                        request = req,
                        vet = vet,
                        isEnglish = isEnglish,
                        isMutating = isMutating,
                        onConfirmAndSendPrice = onConfirmAndSendPrice,
                        onCompleteRequest = onCompleteRequest,
                    )
                }
            }
        }
    }
}

@Composable
private fun VetIncomingRequestItem(
    request: ServiceRequestRecord,
    vet: VetProfileRecord?,
    isEnglish: Boolean,
    isMutating: Boolean,
    onConfirmAndSendPrice: (
        requestId: String,
        serviceTier: VetServiceTier,
        finalPriceSdg: Int,
        vetPriceNote: String,
    ) -> Unit,
    onCompleteRequest: (requestId: String) -> Unit,
) {
    val tier = VetServiceTier.fromWire(request.serviceTier)
    val initialPrice = if (request.quotedPriceSdg > 0L) {
        request.quotedPriceSdg.toInt()
    } else {
        vet?.priceForTier(tier) ?: tier.defaultPriceSdg
    }
    var priceText by remember(request.id, request.quotedPriceSdg) {
        mutableStateOf(initialPrice.toString())
    }
    var noteText by remember(request.id, request.vetPriceNote) {
        mutableStateOf(request.vetPriceNote)
    }

    val validation = VetAvailabilityLogic.validateServicePrice(tier, priceText)
    val isPriceValid = validation is PriceValidationResult.Valid
    val priceError = (validation as? PriceValidationResult.Invalid)?.let {
        VetLinkTextLocalizer.priceValidationError(tier, it, isEnglish)
    }
    val alreadyConfirmed = request.vetConfirmedEnRoute || request.status == "accepted"

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("vet_request_item_${request.id}"),
        shape = RoundedCornerShape(16.dp),
        color = if (alreadyConfirmed) VetOliveTint else VetCanvas,
        border = BorderStroke(
            width = 1.dp,
            color = if (alreadyConfirmed) VetOliveAccent.copy(alpha = 0.5f) else VetMintBorder,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (tier.isEmergency) VetErrorBg else VetMintSoft,
                ) {
                    Text(
                        text = tier.displayTitle(isEnglish),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (tier.isEmergency) VetError else VetTealDeep,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    text = request.region,
                    style = MaterialTheme.typography.labelSmall,
                    color = VetTextSecondary,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            Text(
                text = request.description,
                style = MaterialTheme.typography.bodyMedium,
                color = VetNavy,
                fontWeight = FontWeight.SemiBold,
            )

            if (alreadyConfirmed) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = VetSurface,
                    border = BorderStroke(1.dp, VetOliveAccent.copy(alpha = 0.45f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = VetOliveAccent,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(
                                    R.string.vet_incoming_sent_badge,
                                    VetLinkTextLocalizer.sdg(request.quotedPriceSdg.toInt(), isEnglish),
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = VetNavy,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        if (request.vetPriceNote.isNotBlank()) {
                            Text(
                                text = request.vetPriceNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = VetTextSecondary,
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = { onCompleteRequest(request.id) },
                    enabled = !isMutating,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("vet_complete_request_${request.id}"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, VetTeal),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = VetTealDeep,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.vet_incoming_complete_button),
                        color = VetTealDeep,
                        fontWeight = FontWeight.Bold,
                    )
                }
            } else {
                Text(
                    text = stringResource(
                        R.string.tier_price_range_label,
                        VetLinkTextLocalizer.sdg(tier.minPriceSdg, isEnglish),
                        VetLinkTextLocalizer.sdg(tier.maxPriceSdg, isEnglish),
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = VetTealDeep,
                    fontWeight = FontWeight.SemiBold,
                )

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { raw -> priceText = raw.filter { it.isDigit() }.take(7) },
                        label = { Text(stringResource(R.string.vet_incoming_price_label)) },
                        singleLine = true,
                        isError = !isPriceValid,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("vet_request_price_input_${request.id}"),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = VetTeal,
                            unfocusedBorderColor = VetCardBorder,
                            focusedContainerColor = VetSurface,
                            unfocusedContainerColor = VetSurface,
                        ),
                    )
                }

                if (priceError != null) {
                    Text(
                        text = priceError,
                        style = MaterialTheme.typography.labelSmall,
                        color = VetError,
                    )
                }

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it.take(200) },
                    label = { Text(stringResource(R.string.vet_incoming_note_label)) },
                    placeholder = { Text(stringResource(R.string.vet_incoming_note_placeholder)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vet_request_note_input_${request.id}"),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = VetTeal,
                        unfocusedBorderColor = VetCardBorder,
                        focusedContainerColor = VetSurface,
                        unfocusedContainerColor = VetSurface,
                    ),
                )

                Button(
                    onClick = {
                        val validPrice = (validation as? PriceValidationResult.Valid)?.amountSdg ?: return@Button
                        onConfirmAndSendPrice(request.id, tier, validPrice, noteText)
                    },
                    enabled = !isMutating && isPriceValid,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("vet_confirm_send_price_${request.id}"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VetTeal,
                        contentColor = Color.White,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Send,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.vet_incoming_confirm_send_button),
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}
