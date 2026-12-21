package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.VetLinkFooter
import com.example.ui.components.VetResponsiveContainer
import com.example.ui.data.ADMIN_EMAIL
import com.example.ui.data.PaymentReceiptRecord
import com.example.ui.data.VetLinkImageHelper
import com.example.ui.data.VetLinkReviewRepository
import com.example.ui.data.VetServiceTier
import com.example.ui.data.VetVerificationSubmissionRecord
import com.example.ui.data.isAdminUser
import com.example.ui.theme.VetCanvas
import com.example.ui.theme.VetCardBorder
import com.example.ui.theme.VetDarkBadge
import com.example.ui.theme.VetError
import com.example.ui.theme.VetErrorBg
import com.example.ui.theme.VetMintBorder
import com.example.ui.theme.VetMintSoft
import com.example.ui.theme.VetNavy
import com.example.ui.theme.VetNavySoft
import com.example.ui.theme.VetOliveAccent
import com.example.ui.theme.VetOliveTint
import com.example.ui.theme.VetPeachAccent
import com.example.ui.theme.VetPeachTint
import com.example.ui.theme.VetSurface
import com.example.ui.theme.VetTeal
import com.example.ui.theme.VetTealBright
import com.example.ui.theme.VetTealDeep
import com.example.ui.theme.VetTextMuted
import com.example.ui.theme.VetTextSecondary
import com.example.ui.util.LocalAppLanguage
import com.example.ui.util.VetLinkTextLocalizer
import com.example.ui.util.displayTitle
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

@Composable
fun VetLinkReceiptsInboxScreen(
    currentUser: FirebaseUser?,
    onGoogleSignIn: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val isEnglish = LocalAppLanguage.current.isEnglish
    val scope = rememberCoroutineScope()
    val isAdmin = isAdminUser(currentUser)

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Receipts, 1 = Certificates
    var receipts by remember { mutableStateOf<List<PaymentReceiptRecord>>(emptyList()) }
    var verifications by remember { mutableStateOf<List<VetVerificationSubmissionRecord>>(emptyList()) }
    var isLoadingReceipts by remember { mutableStateOf(false) }
    var isLoadingVerifications by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(currentUser?.uid, isAdmin) {
        if (currentUser == null) {
            receipts = emptyList()
            verifications = emptyList()
            errorMessage = null
            return@LaunchedEffect
        }
        val repo = runCatching { VetLinkReviewRepository(context) }.getOrNull() ?: return@LaunchedEffect
        isLoadingReceipts = true
        isLoadingVerifications = true
        errorMessage = null

        launch {
            val flow = if (isAdmin) repo.observeAllPaymentReceiptsForAdmin() else repo.observeOwnPaymentReceipts()
            flow.catch { err ->
                isLoadingReceipts = false
                errorMessage = err.localizedMessage ?: context.getString(R.string.inbox_load_error)
            }.collect { list ->
                isLoadingReceipts = false
                receipts = list
            }
        }
        launch {
            val flow = if (isAdmin) repo.observeAllVetVerificationsForAdmin() else repo.observeOwnVetVerifications()
            flow.catch { err ->
                isLoadingVerifications = false
                errorMessage = err.localizedMessage ?: context.getString(R.string.inbox_load_error)
            }.collect { list ->
                isLoadingVerifications = false
                verifications = list
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(VetCanvas)
            .testTag("receipts_inbox_screen"),
    ) {
        item(key = "inbox_hero") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(VetNavy, VetNavySoft)))
                    .padding(vertical = 22.dp),
            ) {
                VetResponsiveContainer {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(VetDarkBadge),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Inbox,
                                    contentDescription = null,
                                    tint = VetTealBright,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.inbox_title),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Text(
                                    text = if (isAdmin) {
                                        stringResource(R.string.inbox_admin_badge, ADMIN_EMAIL)
                                    } else {
                                        stringResource(R.string.inbox_user_subtitle)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.85f),
                                )
                            }
                        }
                    }
                }
            }
        }

        if (currentUser == null) {
            item(key = "inbox_sign_in") {
                VetResponsiveContainer(modifier = Modifier.padding(vertical = 24.dp)) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = VetSurface,
                        border = BorderStroke(1.dp, VetCardBorder),
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Inbox,
                                contentDescription = null,
                                tint = VetTeal,
                                modifier = Modifier.size(40.dp),
                            )
                            Text(
                                text = stringResource(R.string.inbox_sign_in_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = VetNavy,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = stringResource(R.string.inbox_sign_in_body, ADMIN_EMAIL),
                                style = MaterialTheme.typography.bodyMedium,
                                color = VetTextSecondary,
                                textAlign = TextAlign.Center,
                            )
                            Button(
                                onClick = onGoogleSignIn,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("inbox_google_sign_in_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = VetTeal),
                            ) {
                                Text(
                                    text = stringResource(R.string.google_sign_in_cta),
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
            item(key = "inbox_footer_signed_out") { VetLinkFooter(onBrandClick = onBack) }
            return@LazyColumn
        }

        item(key = "inbox_tabs") {
            Surface(color = VetSurface, modifier = Modifier.fillMaxWidth()) {
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = VetSurface,
                    contentColor = VetTealDeep,
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        modifier = Modifier.testTag("inbox_tab_receipts"),
                        text = {
                            Text(
                                text = stringResource(R.string.inbox_tab_receipts, receipts.size),
                                fontWeight = FontWeight.Bold,
                            )
                        },
                        icon = { Icon(Icons.Outlined.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        modifier = Modifier.testTag("inbox_tab_certificates"),
                        text = {
                            Text(
                                text = stringResource(R.string.inbox_tab_certificates, verifications.size),
                                fontWeight = FontWeight.Bold,
                            )
                        },
                        icon = { Icon(Icons.Outlined.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    )
                }
            }
        }

        if (errorMessage != null) {
            item(key = "inbox_error") {
                VetResponsiveContainer(modifier = Modifier.padding(top = 12.dp)) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = VetErrorBg,
                        border = BorderStroke(1.dp, VetError.copy(alpha = 0.4f)),
                    ) {
                        Text(
                            text = errorMessage.orEmpty(),
                            modifier = Modifier.padding(14.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = VetError,
                        )
                    }
                }
            }
        }

        if (selectedTab == 0) {
            if (isLoadingReceipts) {
                item(key = "receipts_loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = VetTeal)
                    }
                }
            } else if (receipts.isEmpty()) {
                item(key = "receipts_empty") {
                    EmptyInboxCard(message = stringResource(R.string.inbox_receipts_empty))
                }
            } else {
                items(receipts, key = { "r_${it.id}" }) { record ->
                    VetResponsiveContainer(modifier = Modifier.padding(vertical = 7.dp)) {
                        ReceiptInboxCard(
                            record = record,
                            isAdmin = isAdmin,
                            isEnglish = isEnglish,
                            onDecision = { status ->
                                scope.launch {
                                    val repo = VetLinkReviewRepository(context)
                                    val res = repo.updatePaymentReceiptDecision(record.id, status, "")
                                    Toast.makeText(
                                        context,
                                        if (res.isSuccess) context.getString(R.string.inbox_decision_saved)
                                        else (res.exceptionOrNull()?.localizedMessage ?: context.getString(R.string.inbox_load_error)),
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                            },
                        )
                    }
                }
            }
        } else {
            if (isLoadingVerifications) {
                item(key = "certs_loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = VetTeal)
                    }
                }
            } else if (verifications.isEmpty()) {
                item(key = "certs_empty") {
                    EmptyInboxCard(message = stringResource(R.string.inbox_certs_empty))
                }
            } else {
                items(verifications, key = { "v_${it.id}" }) { record ->
                    VetResponsiveContainer(modifier = Modifier.padding(vertical = 7.dp)) {
                        VerificationInboxCard(
                            record = record,
                            isAdmin = isAdmin,
                            isEnglish = isEnglish,
                            onDecision = { status ->
                                scope.launch {
                                    val repo = VetLinkReviewRepository(context)
                                    val res = repo.updateVetVerificationDecision(record.id, status, "")
                                    Toast.makeText(
                                        context,
                                        if (res.isSuccess) context.getString(R.string.inbox_decision_saved)
                                        else (res.exceptionOrNull()?.localizedMessage ?: context.getString(R.string.inbox_load_error)),
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                            },
                        )
                    }
                }
            }
        }

        item(key = "inbox_footer") {
            Spacer(modifier = Modifier.height(12.dp))
            VetLinkFooter(onBrandClick = onBack)
        }
    }
}

@Composable
private fun EmptyInboxCard(message: String) {
    VetResponsiveContainer(modifier = Modifier.padding(vertical = 22.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = VetSurface,
            border = BorderStroke(1.dp, VetCardBorder),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Inbox,
                    contentDescription = null,
                    tint = VetTextMuted,
                    modifier = Modifier.size(34.dp),
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = VetTextSecondary,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun ReceiptInboxCard(
    record: PaymentReceiptRecord,
    isAdmin: Boolean,
    isEnglish: Boolean,
    onDecision: (String) -> Unit,
) {
    val thumb = remember(record.receiptPreviewBase64) {
        VetLinkImageHelper.decodeBase64Bitmap(record.receiptPreviewBase64)
    }
    val tier = VetServiceTier.fromWire(record.serviceTier)
    val aiSummary = if (isEnglish) record.aiSummaryEn.ifBlank { record.aiSummaryAr } else record.aiSummaryAr.ifBlank { record.aiSummaryEn }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("inbox_receipt_card_${record.id}"),
        shape = RoundedCornerShape(18.dp),
        color = VetSurface,
        border = BorderStroke(1.dp, VetCardBorder),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${tier.displayTitle(isEnglish)} · ${VetLinkTextLocalizer.sdg(record.expectedAmountSdg.toInt(), isEnglish)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = VetNavy,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f),
                )
                ReviewStatusBadge(status = record.status)
            }

            Text(
                text = buildString {
                    append(record.ownerName.ifBlank { record.ownerEmail })
                    if (record.vetName.isNotBlank()) append(" → ${record.vetName}")
                },
                style = MaterialTheme.typography.bodySmall,
                color = VetTextSecondary,
            )
            if (record.providerName.isNotBlank() || record.transferReference.isNotBlank()) {
                Text(
                    text = listOf(
                        record.providerName.takeIf { it.isNotBlank() }?.let { VetLinkTextLocalizer.provider(it, isEnglish) },
                        record.transferReference.takeIf { it.isNotBlank() }?.let { "#$it" },
                    ).filterNotNull().joinToString(" · "),
                    style = MaterialTheme.typography.labelMedium,
                    color = VetNavy,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            if (thumb != null) {
                Image(
                    bitmap = thumb.asImageBitmap(),
                    contentDescription = stringResource(R.string.cd_attached_image_preview),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop,
                )
            }

            AiVerdictSummaryBox(
                verdict = record.aiVerdict,
                confidence = record.aiConfidence.toInt(),
                summary = aiSummary,
                extraLine = buildList {
                    record.aiDetectedAmountSdg?.let {
                        add(stringResource(R.string.ai_detected_amount, VetLinkTextLocalizer.sdg(it.toInt(), isEnglish)))
                    }
                    if (record.aiDetectedReference.isNotBlank()) {
                        add(stringResource(R.string.ai_detected_ref, record.aiDetectedReference))
                    }
                }.joinToString(" · "),
                issues = record.aiIssues,
            )

            if (isAdmin && record.status == "pending") {
                AdminDecisionRow(
                    id = record.id,
                    onApprove = { onDecision("approved") },
                    onReject = { onDecision("rejected") },
                )
            }
        }
    }
}

@Composable
private fun VerificationInboxCard(
    record: VetVerificationSubmissionRecord,
    isAdmin: Boolean,
    isEnglish: Boolean,
    onDecision: (String) -> Unit,
) {
    val thumb = remember(record.certificatePreviewBase64) {
        VetLinkImageHelper.decodeBase64Bitmap(record.certificatePreviewBase64)
    }
    val aiSummary = if (isEnglish) record.aiSummaryEn.ifBlank { record.aiSummaryAr } else record.aiSummaryAr.ifBlank { record.aiSummaryEn }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("inbox_cert_card_${record.id}"),
        shape = RoundedCornerShape(18.dp),
        color = VetSurface,
        border = BorderStroke(1.dp, VetCardBorder),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = record.applicantName,
                    style = MaterialTheme.typography.titleSmall,
                    color = VetNavy,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f),
                )
                ReviewStatusBadge(status = record.status)
            }

            Text(
                text = "${VetLinkTextLocalizer.region(record.region, isEnglish)} · ${record.licenseNumber} · ${record.phone}",
                style = MaterialTheme.typography.bodySmall,
                color = VetTextSecondary,
            )

            if (thumb != null) {
                Image(
                    bitmap = thumb.asImageBitmap(),
                    contentDescription = stringResource(R.string.cd_attached_image_preview),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop,
                )
            }

            AiVerdictSummaryBox(
                verdict = record.aiVerdict,
                confidence = record.aiConfidence.toInt(),
                summary = aiSummary,
                extraLine = listOfNotNull(
                    record.aiDetectedName.takeIf { it.isNotBlank() },
                    record.aiDetectedLicense.takeIf { it.isNotBlank() },
                ).joinToString(" · "),
                issues = record.aiIssues,
            )

            if (isAdmin && record.status == "pending") {
                AdminDecisionRow(
                    id = record.id,
                    onApprove = { onDecision("approved") },
                    onReject = { onDecision("rejected") },
                )
            }
        }
    }
}

@Composable
private fun ReviewStatusBadge(status: String) {
    val (bg, fg, labelRes) = when (status) {
        "approved" -> Triple(VetOliveTint, VetOliveAccent, R.string.status_approved)
        "rejected" -> Triple(VetErrorBg, VetError, R.string.status_rejected)
        else -> Triple(VetPeachTint, VetPeachAccent, R.string.status_pending)
    }
    Surface(shape = RoundedCornerShape(50), color = bg) {
        Text(
            text = stringResource(labelRes),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
fun AiVerdictSummaryBox(
    verdict: String,
    confidence: Int,
    summary: String,
    extraLine: String = "",
    issues: String = "",
) {
    val (bg, border, fg, labelRes, icon) = when (verdict) {
        "likely_valid" -> Quint(VetOliveTint, VetOliveAccent.copy(alpha = 0.45f), VetOliveAccent, R.string.ai_verdict_likely_valid, Icons.Outlined.CheckCircle)
        "suspicious" -> Quint(VetErrorBg, VetError.copy(alpha = 0.45f), VetError, R.string.ai_verdict_suspicious, Icons.Outlined.Cancel)
        "needs_review" -> Quint(VetPeachTint, VetPeachAccent.copy(alpha = 0.45f), VetPeachAccent, R.string.ai_verdict_needs_review, Icons.Outlined.WarningAmber)
        else -> Quint(VetMintSoft, VetMintBorder, VetTealDeep, R.string.ai_verdict_not_checked, Icons.Outlined.AutoAwesome)
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(1.dp, border),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
                Text(
                    text = if (verdict == "not_checked") {
                        stringResource(labelRes)
                    } else {
                        "${stringResource(labelRes)} (${confidence}%)"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = fg,
                    fontWeight = FontWeight.Bold,
                )
            }
            if (summary.isNotBlank()) {
                Text(text = summary, style = MaterialTheme.typography.bodySmall, color = VetNavy)
            }
            if (extraLine.isNotBlank()) {
                Text(text = extraLine, style = MaterialTheme.typography.labelSmall, color = VetTextSecondary)
            }
            if (issues.isNotBlank()) {
                Text(
                    text = stringResource(R.string.ai_issues_prefix, issues),
                    style = MaterialTheme.typography.labelSmall,
                    color = VetError,
                )
            }
        }
    }
}

@Composable
private fun AdminDecisionRow(
    id: String,
    onApprove: () -> Unit,
    onReject: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Button(
            onClick = onApprove,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("inbox_approve_$id"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = VetOliveAccent, contentColor = Color.White),
        ) {
            Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.inbox_approve), fontWeight = FontWeight.Bold)
        }
        OutlinedButton(
            onClick = onReject,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("inbox_reject_$id"),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, VetError),
            contentPadding = PaddingValues(horizontal = 10.dp),
        ) {
            Icon(Icons.Outlined.Cancel, contentDescription = null, tint = VetError, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.inbox_reject), color = VetError, fontWeight = FontWeight.Bold)
        }
    }
}

private data class Quint<A, B, C, D, E>(val first: A, val second: B, val third: C, val fourth: D, val fifth: E)
