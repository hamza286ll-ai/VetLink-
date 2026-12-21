package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.LocalPharmacy
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.VetLinkFooter
import com.example.ui.components.VetResponsiveContainer
import com.example.ui.data.AiCheckUiState
import com.example.ui.data.CertificateAiCheckResult
import com.example.ui.data.VetLinkAiVerifier
import com.example.ui.data.VetLinkImageHelper
import com.example.ui.data.VetLinkReviewRepository
import com.example.ui.model.khartoumStateLocalities
import com.example.ui.theme.VetCanvas
import com.example.ui.theme.VetCardBorder
import com.example.ui.theme.VetError
import com.example.ui.theme.VetErrorBg
import com.example.ui.theme.VetMintBorder
import com.example.ui.theme.VetMintSoft
import com.example.ui.theme.VetNavy
import com.example.ui.theme.VetPeachAccent
import com.example.ui.theme.VetPeachTint
import com.example.ui.theme.VetSurface
import com.example.ui.theme.VetTeal
import com.example.ui.theme.VetTealDeep
import com.example.ui.theme.VetTextMuted
import com.example.ui.theme.VetTextSecondary
import com.example.ui.util.AttachedDocument
import com.example.ui.util.DocumentSelectionResult
import com.example.ui.util.DocumentSlotSpec
import com.example.ui.util.LocalAppLanguage
import com.example.ui.util.ProviderVerificationType
import com.example.ui.util.VetLinkLocationHelper
import com.example.ui.util.VetLinkTextLocalizer
import com.example.ui.util.VetLinkVerificationHelper
import com.example.ui.util.displayLabel
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.launch

@Composable
fun VetLinkProviderVerificationScreen(
    initialRegion: String,
    onSubmittedForReview: (providerTypeLabel: String, attachedCount: Int) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    currentUser: FirebaseUser? = null,
    onOpenReceiptsInbox: () -> Unit = {},
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val isEnglish = LocalAppLanguage.current.isEnglish
    val scope = rememberCoroutineScope()
    val aiVerifier = remember { VetLinkAiVerifier() }

    var providerType by remember { mutableStateOf(ProviderVerificationType.VETERINARIAN) }
    var name by remember { mutableStateOf("") }
    var licenseNumber by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var region by remember {
        mutableStateOf(if (VetLinkLocationHelper.isAllRegions(initialRegion)) "الخرطوم" else initialRegion)
    }
    var notes by remember { mutableStateOf("") }
    var acknowledgedManualReview by remember { mutableStateOf(false) }
    var regionMenuOpen by remember { mutableStateOf(false) }

    val attachments = remember { mutableStateMapOf<String, AttachedDocument>() }
    val slotErrors = remember { mutableStateMapOf<String, Int>() }
    var activePickerSlotId by remember { mutableStateOf<String?>(null) }

    var aiCertState by remember { mutableStateOf<AiCheckUiState<CertificateAiCheckResult>>(AiCheckUiState.Idle) }
    var isSavingVerification by remember { mutableStateOf(false) }
    var submittedRefCode by remember { mutableStateOf<String?>(null) }
    var savedToCloud by remember { mutableStateOf(false) }

    val handlePickedUri: (android.net.Uri?) -> Unit = { uri ->
        val slotId = activePickerSlotId
        if (uri != null && slotId != null) {
            when (val result = VetLinkVerificationHelper.resolveDocumentMetadata(context, slotId, uri)) {
                is DocumentSelectionResult.Valid -> {
                    attachments[slotId] = result.document
                    slotErrors.remove(slotId)
                }
                DocumentSelectionResult.UnsupportedType -> {
                    slotErrors[slotId] = R.string.verify_error_type
                }
                DocumentSelectionResult.FileTooLarge -> {
                    slotErrors[slotId] = R.string.verify_error_size
                }
                DocumentSelectionResult.Unreadable -> {
                    slotErrors[slotId] = R.string.verify_error_read
                }
            }
        }
        activePickerSlotId = null
    }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = handlePickedUri,
    )

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = handlePickedUri,
    )

    val slots = remember(providerType) { VetLinkVerificationHelper.requiredSlotsFor(providerType) }
    val (attachedRequiredCount, totalRequiredCount) =
        VetLinkVerificationHelper.countAttachedRequired(providerType, attachments)
    val validation = VetLinkVerificationHelper.validateSubmission(
        type = providerType,
        name = name,
        licenseNumber = licenseNumber,
        phone = phone,
        attachments = attachments,
        acknowledgedManualReview = acknowledgedManualReview,
    )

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
                    text = stringResource(R.string.verify_breadcrumb),
                    style = MaterialTheme.typography.labelMedium,
                    color = VetTextMuted,
                )
                Text(
                    text = stringResource(R.string.verify_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = VetNavy,
                    fontWeight = FontWeight.ExtraBold,
                )
                Text(
                    text = stringResource(R.string.verify_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = VetTextSecondary,
                )

                val currentRef = submittedRefCode
                if (currentRef != null) {
                    VerificationSubmittedCard(
                        refCode = currentRef,
                        providerType = providerType,
                        name = name.trim(),
                        region = region,
                        attachedDocs = slots.mapNotNull { attachments[it.id] },
                        savedToCloud = savedToCloud,
                        onOpenInbox = onOpenReceiptsInbox,
                        onEdit = { submittedRefCode = null },
                        onGoHome = onBack,
                    )
                } else {
                    // Manual review banner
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
                                imageVector = Icons.Outlined.VerifiedUser,
                                contentDescription = null,
                                tint = VetTealDeep,
                                modifier = Modifier.size(20.dp),
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = stringResource(R.string.verify_manual_banner_title),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = VetNavy,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = stringResource(R.string.verify_manual_banner_body),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = VetTextSecondary,
                                )
                            }
                        }
                    }

                    // Provider type switcher
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        VerificationTypeCard(
                            label = stringResource(R.string.verify_type_vet),
                            icon = Icons.Outlined.MedicalServices,
                            selected = providerType == ProviderVerificationType.VETERINARIAN,
                            tag = "verify_type_vet_card",
                            onClick = { providerType = ProviderVerificationType.VETERINARIAN },
                            modifier = Modifier.weight(1f),
                        )
                        VerificationTypeCard(
                            label = stringResource(R.string.verify_type_pharmacy),
                            icon = Icons.Outlined.LocalPharmacy,
                            selected = providerType == ProviderVerificationType.PHARMACY,
                            tag = "verify_type_pharmacy_card",
                            onClick = { providerType = ProviderVerificationType.PHARMACY },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    // Basic details card
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = VetSurface,
                        border = BorderStroke(1.dp, VetCardBorder),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.verify_details_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = VetNavy,
                                fontWeight = FontWeight.Bold,
                            )

                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("verification_name_input"),
                                label = {
                                    Text(
                                        stringResource(
                                            if (providerType == ProviderVerificationType.VETERINARIAN) {
                                                R.string.verify_name_vet_label
                                            } else {
                                                R.string.verify_name_pharmacy_label
                                            },
                                        ),
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = verificationFieldColors(),
                            )

                            OutlinedTextField(
                                value = licenseNumber,
                                onValueChange = { licenseNumber = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("verification_license_input"),
                                label = {
                                    Text(
                                        stringResource(
                                            if (providerType == ProviderVerificationType.VETERINARIAN) {
                                                R.string.verify_license_vet_label
                                            } else {
                                                R.string.verify_license_pharmacy_label
                                            },
                                        ),
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = verificationFieldColors(),
                            )

                            OutlinedTextField(
                                value = phone,
                                onValueChange = { phone = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("verification_phone_input"),
                                label = { Text(stringResource(R.string.verify_phone_label)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                shape = RoundedCornerShape(12.dp),
                                colors = verificationFieldColors(),
                            )

                            // Region dropdown
                            Box {
                                Surface(
                                    onClick = { regionMenuOpen = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .testTag("verification_region_button"),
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
                                                text = stringResource(R.string.search_region_label),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = VetTextMuted,
                                            )
                                            Text(
                                                text = VetLinkTextLocalizer.region(region, isEnglish),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = VetNavy,
                                            )
                                        }
                                    }
                                }
                                DropdownMenu(
                                    expanded = regionMenuOpen,
                                    onDismissRequest = { regionMenuOpen = false },
                                    containerColor = VetSurface,
                                ) {
                                    khartoumStateLocalities.forEach { item ->
                                        DropdownMenuItem(
                                            text = { Text(VetLinkTextLocalizer.region(item, isEnglish)) },
                                            onClick = {
                                                region = item
                                                regionMenuOpen = false
                                            },
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = notes,
                                onValueChange = { notes = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 84.dp),
                                label = { Text(stringResource(R.string.verify_address_label)) },
                                shape = RoundedCornerShape(12.dp),
                                colors = verificationFieldColors(),
                            )
                        }
                    }

                    // Required documents card
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = VetSurface,
                        border = BorderStroke(1.dp, VetCardBorder),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = stringResource(R.string.verify_docs_title),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = VetNavy,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = stringResource(
                                        R.string.verify_docs_progress,
                                        attachedRequiredCount,
                                        totalRequiredCount,
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (attachedRequiredCount == totalRequiredCount) VetTealDeep else VetTextSecondary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                LinearProgressIndicator(
                                    progress = {
                                        if (totalRequiredCount == 0) 1f
                                        else attachedRequiredCount.toFloat() / totalRequiredCount.toFloat()
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50)),
                                    color = VetTeal,
                                    trackColor = VetMintSoft,
                                )
                            }

                            slots.forEach { slot ->
                                DocumentSlotCard(
                                    slot = slot,
                                    attached = attachments[slot.id],
                                    errorResId = slotErrors[slot.id],
                                    onPickFile = {
                                        activePickerSlotId = slot.id
                                        openDocumentLauncher.launch(VetLinkVerificationHelper.openDocumentMimeFilter)
                                    },
                                    onPickPhoto = {
                                        activePickerSlotId = slot.id
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                        )
                                    },
                                    onRemove = {
                                        attachments.remove(slot.id)
                                        slotErrors.remove(slot.id)
                                    },
                                )
                            }
                        }
                    }

                    // AI Preliminary Certificate Verification Card
                    val firstImageDoc = slots.mapNotNull { attachments[it.id] }
                        .firstOrNull { it.mimeType.startsWith("image/") }
                    if (firstImageDoc != null) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = VetSurface,
                            border = BorderStroke(1.dp, VetTeal.copy(alpha = 0.45f)),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.verify_ai_card_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = VetNavy,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Text(
                                    text = stringResource(R.string.verify_ai_card_body),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = VetTextSecondary,
                                )
                                OutlinedButton(
                                    onClick = {
                                        aiCertState = AiCheckUiState.Loading
                                        scope.launch {
                                            val bmp = VetLinkImageHelper.decodeScaledBitmap(
                                                context,
                                                android.net.Uri.parse(firstImageDoc.uriString),
                                                1280,
                                            )
                                            if (bmp == null) {
                                                aiCertState = AiCheckUiState.Error(context.getString(R.string.verify_error_read))
                                            } else {
                                                aiCertState = runCatching {
                                                    aiVerifier.verifyVetCertificate(
                                                        bitmap = bmp,
                                                        providerTypeLabel = providerType.displayLabel(isEnglish),
                                                        expectedName = name.trim(),
                                                        expectedLicenseNumber = licenseNumber.trim(),
                                                    )
                                                }.fold(
                                                    onSuccess = { AiCheckUiState.Success(it) },
                                                    onFailure = { err ->
                                                        AiCheckUiState.Error(
                                                            err.localizedMessage ?: context.getString(R.string.ai_check_failed_generic),
                                                        )
                                                    },
                                                )
                                            }
                                        }
                                    },
                                    enabled = aiCertState !is AiCheckUiState.Loading,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("verify_ai_check_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, VetTeal),
                                ) {
                                    if (aiCertState is AiCheckUiState.Loading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = VetTealDeep,
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Outlined.AutoAwesome,
                                            contentDescription = null,
                                            tint = VetTealDeep,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.verify_ai_check_cta),
                                        color = VetTealDeep,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }

                                when (val state = aiCertState) {
                                    is AiCheckUiState.Success -> {
                                        val res = state.result
                                        AiVerdictSummaryBox(
                                            verdict = res.verdict,
                                            confidence = res.confidence,
                                            summary = if (isEnglish) res.summaryEnglish.ifBlank { res.summaryArabic }
                                            else res.summaryArabic.ifBlank { res.summaryEnglish },
                                            extraLine = listOfNotNull(
                                                res.detectedName.takeIf { it.isNotBlank() },
                                                res.detectedLicenseNumber.takeIf { it.isNotBlank() },
                                            ).joinToString(" · "),
                                            issues = res.issues.joinToString(" • "),
                                        )
                                    }
                                    is AiCheckUiState.Error -> {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = VetErrorBg,
                                            border = BorderStroke(1.dp, VetError.copy(alpha = 0.45f)),
                                        ) {
                                            Text(
                                                text = stringResource(R.string.ai_check_error_prefix, state.message),
                                                modifier = Modifier.padding(12.dp),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = VetError,
                                            )
                                        }
                                    }
                                    else -> Unit
                                }
                            }
                        }
                    }

                    // Manual review pledge
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = VetSurface,
                        border = BorderStroke(1.dp, if (acknowledgedManualReview) VetTeal else VetCardBorder),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { acknowledgedManualReview = !acknowledgedManualReview }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Checkbox(
                                checked = acknowledgedManualReview,
                                onCheckedChange = { acknowledgedManualReview = it },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("verification_pledge_checkbox"),
                                colors = CheckboxDefaults.colors(
                                    checkedColor = VetTeal,
                                    uncheckedColor = VetTextMuted,
                                ),
                            )
                            Text(
                                text = stringResource(R.string.verify_pledge_text),
                                style = MaterialTheme.typography.bodyMedium,
                                color = VetNavy,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    if (!validation.isValid) {
                        Text(
                            text = stringResource(R.string.verify_missing_summary),
                            style = MaterialTheme.typography.bodySmall,
                            color = VetError,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    Button(
                        onClick = {
                            val code = "VL-REV-${(System.currentTimeMillis() % 9000L) + 1000L}"
                            val docs = slots.mapNotNull { attachments[it.id] }
                            val attachedCount = docs.size
                            if (currentUser == null) {
                                savedToCloud = false
                                submittedRefCode = code
                                onSubmittedForReview(providerType.displayLabel(isEnglish), attachedCount)
                            } else {
                                isSavingVerification = true
                                scope.launch {
                                    val firstImg = docs.firstOrNull { it.mimeType.startsWith("image/") }
                                    val thumbBase64 = firstImg?.let {
                                        VetLinkImageHelper.decodeScaledBitmap(
                                            context,
                                            android.net.Uri.parse(it.uriString),
                                            720,
                                        )
                                            ?.let { bmp -> VetLinkImageHelper.encodeThumbnailBase64(bmp) }
                                    }.orEmpty()
                                    val aiResult = (aiCertState as? AiCheckUiState.Success)?.result
                                    val repo = VetLinkReviewRepository(context)
                                    val res = repo.submitVetVerification(
                                        providerType = providerType.name.lowercase(),
                                        applicantName = name.trim(),
                                        licenseNumber = licenseNumber.trim(),
                                        phone = phone.trim(),
                                        region = region,
                                        notes = notes.trim(),
                                        documentCount = attachedCount,
                                        documentNames = docs.map { it.displayName },
                                        certificatePreviewBase64 = thumbBase64,
                                        aiResult = aiResult,
                                    )
                                    isSavingVerification = false
                                    savedToCloud = res.isSuccess
                                    if (res.isFailure) {
                                        Toast.makeText(
                                            context,
                                            res.exceptionOrNull()?.localizedMessage ?: context.getString(R.string.inbox_load_error),
                                            Toast.LENGTH_LONG,
                                        ).show()
                                    }
                                    submittedRefCode = res.getOrNull()?.take(8)?.uppercase() ?: code
                                    onSubmittedForReview(providerType.displayLabel(isEnglish), attachedCount)
                                }
                            }
                        },
                        enabled = validation.isValid && !isSavingVerification,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("verification_submit_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VetTeal,
                            contentColor = Color.White,
                        ),
                    ) {
                        if (isSavingVerification) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = Color.White,
                            )
                        } else {
                            Text(
                                text = stringResource(R.string.verify_submit_button),
                                style = MaterialTheme.typography.labelLarge,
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

                    Text(
                        text = stringResource(R.string.verify_privacy_note),
                        style = MaterialTheme.typography.labelSmall,
                        color = VetTextMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                }
            }
        }
        item { VetLinkFooter(onBrandClick = onBack) }
    }
}

@Composable
private fun DocumentSlotCard(
    slot: DocumentSlotSpec,
    attached: AttachedDocument?,
    errorResId: Int?,
    onPickFile: () -> Unit,
    onPickPhoto: () -> Unit,
    onRemove: () -> Unit,
) {
    val isEnglish = LocalAppLanguage.current.isEnglish
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = when {
            errorResId != null -> VetErrorBg
            attached != null -> VetMintSoft.copy(alpha = 0.55f)
            else -> VetCanvas
        },
        border = BorderStroke(
            width = 1.dp,
            color = when {
                errorResId != null -> VetError.copy(alpha = 0.5f)
                attached != null -> VetTeal.copy(alpha = 0.45f)
                else -> VetCardBorder
            },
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
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = when {
                        attached != null -> Icons.Outlined.CheckCircle
                        slot.id.contains("id") -> Icons.Outlined.Badge
                        else -> Icons.Outlined.Description
                    },
                    contentDescription = stringResource(R.string.cd_document_icon),
                    tint = if (attached != null) VetTealDeep else VetTeal,
                    modifier = Modifier.size(22.dp),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = VetLinkTextLocalizer.documentSlotTitle(slot, isEnglish),
                        style = MaterialTheme.typography.titleSmall,
                        color = VetNavy,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = VetLinkTextLocalizer.documentSlotDescription(slot, isEnglish),
                        style = MaterialTheme.typography.bodySmall,
                        color = VetTextSecondary,
                    )
                }

                // Required / Optional / Attached pill
                Surface(
                    shape = RoundedCornerShape(50),
                    color = when {
                        attached != null -> VetMintSoft
                        slot.required -> VetPeachTint
                        else -> VetSurface
                    },
                ) {
                    Text(
                        text = stringResource(
                            when {
                                attached != null -> R.string.verify_badge_attached
                                slot.required -> R.string.verify_badge_required
                                else -> R.string.verify_badge_optional
                            },
                        ),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = when {
                            attached != null -> VetTealDeep
                            slot.required -> VetPeachAccent
                            else -> VetTextMuted
                        },
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            if (attached != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = attached.displayName,
                            style = MaterialTheme.typography.labelLarge,
                            color = VetNavy,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = VetLinkTextLocalizer.fileSize(attached.sizeBytes, isEnglish),
                            style = MaterialTheme.typography.labelSmall,
                            color = VetTextSecondary,
                        )
                    }
                    OutlinedButton(
                        onClick = onPickFile,
                        modifier = Modifier.heightIn(min = 48.dp),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, VetCardBorder),
                    ) {
                        Text(stringResource(R.string.verify_replace), color = VetNavy)
                    }
                    IconButton(
                        onClick = onRemove,
                        modifier = Modifier.testTag("remove_doc_${slot.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = stringResource(R.string.cd_remove_document),
                            tint = VetError,
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onPickFile,
                        modifier = Modifier
                            .weight(1.3f)
                            .heightIn(min = 48.dp)
                            .testTag("pick_file_${slot.id}"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, VetMintBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = VetSurface,
                            contentColor = VetTealDeep,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.UploadFile,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.verify_pick_file),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    OutlinedButton(
                        onClick = onPickPhoto,
                        modifier = Modifier
                            .weight(0.9f)
                            .heightIn(min = 48.dp)
                            .testTag("pick_photo_${slot.id}"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, VetCardBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = VetSurface,
                            contentColor = VetNavy,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PhotoLibrary,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.verify_pick_photo),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                        )
                    }
                }
            }

            if (errorResId != null) {
                Text(
                    text = stringResource(errorResId),
                    style = MaterialTheme.typography.bodySmall,
                    color = VetError,
                )
            }
        }
    }
}

@Composable
private fun VerificationSubmittedCard(
    refCode: String,
    providerType: ProviderVerificationType,
    name: String,
    region: String,
    attachedDocs: List<AttachedDocument>,
    savedToCloud: Boolean,
    onOpenInbox: () -> Unit,
    onEdit: () -> Unit,
    onGoHome: () -> Unit,
) {
    val isEnglish = LocalAppLanguage.current.isEnglish
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = VetSurface,
        border = BorderStroke(1.dp, VetMintBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(VetPeachTint),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.HourglassTop,
                    contentDescription = null,
                    tint = VetPeachAccent,
                    modifier = Modifier.size(28.dp),
                )
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = VetPeachTint,
            ) {
                Text(
                    text = stringResource(R.string.verify_submitted_badge),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = VetPeachAccent,
                    fontWeight = FontWeight.Bold,
                )
            }

            Text(
                text = stringResource(R.string.verify_submitted_title),
                style = MaterialTheme.typography.headlineSmall,
                color = VetNavy,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )

            Text(
                text = stringResource(R.string.verify_submitted_body, refCode),
                style = MaterialTheme.typography.bodyMedium,
                color = VetTextSecondary,
                textAlign = TextAlign.Center,
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = VetCanvas,
                border = BorderStroke(1.dp, VetCardBorder),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "${providerType.displayLabel(isEnglish)}: $name · ${VetLinkTextLocalizer.region(region, isEnglish)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = VetNavy,
                        fontWeight = FontWeight.Bold,
                    )
                    attachedDocs.forEach { doc ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = VetTealDeep,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "${doc.displayName} (${VetLinkTextLocalizer.fileSize(doc.sizeBytes, isEnglish)})",
                                style = MaterialTheme.typography.bodySmall,
                                color = VetTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            if (savedToCloud) {
                Button(
                    onClick = onOpenInbox,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("verify_open_inbox_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VetNavy,
                        contentColor = Color.White,
                    ),
                ) {
                    Icon(Icons.Outlined.Inbox, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.receipt_view_inbox_cta))
                }
            } else {
                Text(
                    text = stringResource(R.string.verify_sign_in_cloud_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = VetTextMuted,
                    textAlign = TextAlign.Center,
                )
            }

            if (savedToCloud) {
                Button(
                    onClick = onOpenInbox,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("verify_open_inbox_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VetNavy,
                        contentColor = Color.White,
                    ),
                ) {
                    Icon(Icons.Outlined.Inbox, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.receipt_view_inbox_cta))
                }
            } else {
                Text(
                    text = stringResource(R.string.verify_sign_in_cloud_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = VetTextMuted,
                    textAlign = TextAlign.Center,
                )
            }

            Button(
                onClick = onGoHome,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = VetTeal,
                    contentColor = Color.White,
                ),
            ) {
                Text(stringResource(R.string.verify_home_button))
            }
            OutlinedButton(
                onClick = onEdit,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, VetCardBorder),
            ) {
                Text(stringResource(R.string.verify_edit_button), color = VetNavy)
            }
        }
    }
}

@Composable
private fun VerificationTypeCard(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(tag),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) VetMintSoft else VetSurface,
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
                tint = if (selected) VetTealDeep else VetTextSecondary,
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

@Composable
private fun verificationFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = VetTeal,
    unfocusedBorderColor = VetCardBorder,
    focusedContainerColor = VetCanvas,
    unfocusedContainerColor = VetCanvas,
)
