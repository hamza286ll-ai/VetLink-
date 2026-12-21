package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.PaymentBrandIcon
import com.example.ui.components.VetLinkFooter
import com.example.ui.components.VetResponsiveContainer
import com.example.ui.data.AiCheckUiState
import com.example.ui.data.ReceiptAiCheckResult
import com.example.ui.data.VetAvailabilityLogic
import com.example.ui.data.VetLinkAiVerifier
import com.example.ui.data.VetLinkImageHelper
import com.example.ui.data.VetLinkReviewRepository
import com.example.ui.data.VetProfileRecord
import com.example.ui.data.VetServiceTier
import com.example.ui.model.ComingSoonPaymentMethod
import com.example.ui.model.PaymentAccount
import com.example.ui.model.comingSoonPaymentMethods
import com.example.ui.model.vetPaymentAccounts
import com.example.ui.theme.VetCanvas
import com.example.ui.theme.VetCardBorder
import com.example.ui.theme.VetDarkBadge
import com.example.ui.theme.VetDivider
import com.example.ui.theme.VetError
import com.example.ui.theme.VetErrorBg
import com.example.ui.theme.VetMintBorder
import com.example.ui.theme.VetMintSoft
import com.example.ui.theme.VetNavy
import com.example.ui.theme.VetNavySoft
import com.example.ui.theme.VetOliveAccent
import com.example.ui.theme.VetOliveTint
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun VetLinkPaymentsScreen(
    isVetEnRouteConfirmed: Boolean,
    selectedVetName: String?,
    onOpenDirectory: () -> Unit,
    onOpenRouteTracking: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    selectedServiceTier: VetServiceTier = VetServiceTier.CONSULTATION,
    selectedVetRecord: VetProfileRecord? = null,
    currentUser: FirebaseUser? = null,
    onGoogleSignIn: () -> Unit = {},
    onOpenConsultationChat: () -> Unit = {},
    onOpenReceiptsInbox: () -> Unit = {},
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val isEnglish = LocalAppLanguage.current.isEnglish
    val scope = rememberCoroutineScope()
    val aiVerifier = remember { VetLinkAiVerifier() }
    val isOnlineConsultation = selectedServiceTier == VetServiceTier.CONSULTATION
    val isUnlocked = isVetEnRouteConfirmed || isOnlineConsultation
    var copiedAccountId by remember { mutableStateOf<String?>(null) }

    var receiptBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var transferReference by remember { mutableStateOf("") }
    var receiptNote by remember { mutableStateOf("") }
    var aiCheckState by remember { mutableStateOf<AiCheckUiState<ReceiptAiCheckResult>>(AiCheckUiState.Idle) }
    var isSubmittingReceipt by remember { mutableStateOf(false) }
    var submittedReceiptId by remember { mutableStateOf<String?>(null) }

    val expectedAmountSdg = selectedVetRecord?.priceForTier(selectedServiceTier)
        ?: selectedServiceTier.defaultPriceSdg
    val defaultAccount = vetPaymentAccounts.first()
    val expectedProvider = selectedVetRecord?.takeIf { it.hasPayoutInfo }?.payoutBankOrWallet
        ?: defaultAccount.providerName
    val expectedAccountNumber = selectedVetRecord?.takeIf { it.hasPayoutInfo }?.payoutAccountNumber
        ?: defaultAccount.accountNumber
    val expectedHolder = selectedVetRecord?.takeIf { it.hasPayoutInfo }?.payoutAccountHolder
        ?: defaultAccount.accountHolder

    val receiptPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val bmp = VetLinkImageHelper.decodeScaledBitmap(context, uri, 1280)
                if (bmp != null) {
                    receiptBitmap = bmp
                    aiCheckState = AiCheckUiState.Idle
                    submittedReceiptId = null
                } else {
                    Toast.makeText(context, context.getString(R.string.receipt_image_read_error), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    LaunchedEffect(copiedAccountId) {
        if (copiedAccountId != null) {
            delay(2500L)
            copiedAccountId = null
        }
    }

    val copyAccountNumber: (PaymentAccount) -> Unit = { account ->
        val providerLabel = VetLinkTextLocalizer.provider(account.providerName, isEnglish)
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(
            ClipData.newPlainText(providerLabel, account.accountNumber),
        )
        copiedAccountId = account.id
        Toast.makeText(
            context,
            if (isEnglish) "Copied $providerLabel account number"
            else "تم نسخ رقم حساب ${account.providerName}",
            Toast.LENGTH_SHORT,
        ).show()
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(VetCanvas)
            .testTag("payments_screen"),
    ) {
        item(key = "payments_hero") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(VetNavy, VetNavySoft),
                        ),
                    )
                    .padding(vertical = 24.dp),
            ) {
                VetResponsiveContainer {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.payments_breadcrumb),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.72f),
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(VetDarkBadge),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = VetTealBright,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.payments_title),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = VetTeal.copy(alpha = 0.28f),
                                ) {
                                    Text(
                                        text = stringResource(R.string.payments_summary_badge),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                        Text(
                            text = stringResource(R.string.payments_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.84f),
                        )
                    }
                }
            }
        }

        if (!isUnlocked) {
            item(key = "payments_locked") {
                VetResponsiveContainer(
                    modifier = Modifier.padding(top = 24.dp, bottom = 24.dp),
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("payments_locked_card"),
                        shape = RoundedCornerShape(22.dp),
                        color = VetSurface,
                        border = BorderStroke(1.dp, VetCardBorder),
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
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(VetMintSoft),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = null,
                                    tint = VetTealDeep,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                            Text(
                                text = stringResource(R.string.payments_locked_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = VetNavy,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                text = stringResource(R.string.payments_locked_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = VetTextSecondary,
                            )
                            Button(
                                onClick = onOpenRouteTracking,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("payments_locked_tracking_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = VetTeal,
                                    contentColor = Color.White,
                                ),
                            ) {
                                Text(
                                    text = stringResource(R.string.payments_locked_go_tracking),
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            OutlinedButton(
                                onClick = onOpenDirectory,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("payments_locked_directory_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, VetCardBorder),
                            ) {
                                Text(
                                    text = stringResource(R.string.payments_locked_go_directory),
                                    color = VetNavy,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
            item(key = "payments_footer") {
                VetLinkFooter(onBrandClick = onBack)
            }
            return@LazyColumn
        }

        item(key = "payments_confirmed_vet") {
            val vetLabel = selectedVetName?.takeIf { it.isNotBlank() }
                ?: stringResource(R.string.confirm_vet_default_name)
            VetResponsiveContainer(
                modifier = Modifier.padding(top = 18.dp, bottom = 2.dp),
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = if (isOnlineConsultation && !isVetEnRouteConfirmed) VetMintSoft else VetOliveTint,
                    border = BorderStroke(
                        1.dp,
                        if (isOnlineConsultation && !isVetEnRouteConfirmed) VetMintBorder
                        else VetOliveAccent.copy(alpha = 0.4f),
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = if (isOnlineConsultation && !isVetEnRouteConfirmed) {
                                    Icons.Outlined.ChatBubbleOutline
                                } else {
                                    Icons.Outlined.CheckCircle
                                },
                                contentDescription = null,
                                tint = if (isOnlineConsultation && !isVetEnRouteConfirmed) VetTealDeep else VetOliveAccent,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = if (isOnlineConsultation && !isVetEnRouteConfirmed) {
                                    stringResource(R.string.payments_online_chat_banner, vetLabel)
                                } else {
                                    stringResource(R.string.payments_confirmed_vet_badge, vetLabel)
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = VetNavy,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        if (isOnlineConsultation) {
                            OutlinedButton(
                                onClick = onOpenConsultationChat,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("payments_open_chat_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, VetTeal),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ChatBubbleOutline,
                                    contentDescription = null,
                                    tint = VetTealDeep,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.payments_open_chat_cta),
                                    color = VetTealDeep,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "payments_steps") {
            VetResponsiveContainer(
                modifier = Modifier.padding(top = 12.dp, bottom = 6.dp),
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = VetMintSoft,
                    border = BorderStroke(1.dp, VetMintBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.VerifiedUser,
                                contentDescription = null,
                                tint = VetTealDeep,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = stringResource(R.string.payments_steps_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = VetNavy,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Text(
                            text = stringResource(R.string.payments_step_1),
                            style = MaterialTheme.typography.bodySmall,
                            color = VetNavy,
                        )
                        Text(
                            text = stringResource(R.string.payments_step_2),
                            style = MaterialTheme.typography.bodySmall,
                            color = VetNavy,
                        )
                        Text(
                            text = stringResource(R.string.payments_step_3),
                            style = MaterialTheme.typography.bodySmall,
                            color = VetNavy,
                        )
                    }
                }
            }
        }

        if (selectedVetRecord != null && selectedVetRecord.hasPayoutInfo) {
            item(key = "payments_direct_vet_payout") {
                val vetPrice = selectedVetRecord.priceForTier(selectedServiceTier)
                VetResponsiveContainer(
                    modifier = Modifier.padding(top = 14.dp, bottom = 4.dp),
                ) {
                    DirectVetPayoutCard(
                        vet = selectedVetRecord,
                        serviceTier = selectedServiceTier,
                        quotedPriceSdg = vetPrice,
                        isCopied = copiedAccountId == "direct_vet_${selectedVetRecord.id}",
                        onCopy = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            clipboard?.setPrimaryClip(
                                ClipData.newPlainText(
                                    selectedVetRecord.payoutBankOrWallet,
                                    selectedVetRecord.payoutAccountNumber,
                                ),
                            )
                            copiedAccountId = "direct_vet_${selectedVetRecord.id}"
                            Toast.makeText(
                                context,
                                if (isEnglish) "Copied ${selectedVetRecord.displayName}'s account number"
                                else "تم نسخ رقم حساب ${selectedVetRecord.displayName}",
                                Toast.LENGTH_SHORT,
                            ).show()
                        },
                    )
                }
            }
        }

        item(key = "payments_active_header") {
            VetResponsiveContainer(
                modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
            ) {
                Text(
                    text = stringResource(R.string.payments_active_section),
                    style = MaterialTheme.typography.titleMedium,
                    color = VetNavy,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
        }

        items(
            items = vetPaymentAccounts,
            key = { it.id },
        ) { account ->
            VetResponsiveContainer(
                modifier = Modifier.padding(vertical = 6.dp),
            ) {
                PaymentAccountCard(
                    account = account,
                    isCopied = copiedAccountId == account.id,
                    onCopy = { copyAccountNumber(account) },
                )
            }
        }

        item(key = "payments_coming_soon_header") {
            VetResponsiveContainer(
                modifier = Modifier.padding(top = 20.dp, bottom = 8.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = VetTealDeep,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = stringResource(R.string.payments_coming_soon_section),
                            style = MaterialTheme.typography.titleMedium,
                            color = VetNavy,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                    Text(
                        text = stringResource(R.string.payments_coming_soon_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = VetTextSecondary,
                    )
                }
            }
        }

        items(
            items = comingSoonPaymentMethods,
            key = { it.id },
        ) { method ->
            VetResponsiveContainer(
                modifier = Modifier.padding(vertical = 5.dp),
            ) {
                ComingSoonPaymentCard(method = method)
            }
        }

        item(key = "payments_receipt_upload") {
            VetResponsiveContainer(
                modifier = Modifier.padding(top = 18.dp, bottom = 6.dp),
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("payments_receipt_card"),
                    shape = RoundedCornerShape(20.dp),
                    color = VetSurface,
                    border = BorderStroke(1.dp, VetTeal.copy(alpha = 0.45f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ReceiptLong,
                                contentDescription = null,
                                tint = VetTealDeep,
                                modifier = Modifier.size(22.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.receipt_section_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = VetNavy,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Text(
                                    text = stringResource(
                                        R.string.receipt_section_subtitle,
                                        VetLinkTextLocalizer.sdg(expectedAmountSdg, isEnglish),
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = VetTextSecondary,
                                )
                            }
                        }

                        val pickedBmp = receiptBitmap
                        if (pickedBmp != null) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Image(
                                    bitmap = pickedBmp.asImageBitmap(),
                                    contentDescription = stringResource(R.string.cd_attached_image_preview),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(190.dp)
                                        .clip(RoundedCornerShape(14.dp)),
                                    contentScale = ContentScale.Crop,
                                )
                                Surface(
                                    onClick = {
                                        receiptBitmap = null
                                        aiCheckState = AiCheckUiState.Idle
                                    },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(8.dp)
                                        .testTag("receipt_remove_button"),
                                    shape = RoundedCornerShape(50),
                                    color = VetNavy.copy(alpha = 0.8f),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = stringResource(R.string.cd_remove_document),
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = stringResource(R.string.receipt_remove),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                        )
                                    }
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                receiptPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("receipt_pick_image_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, VetMintBorder),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PhotoLibrary,
                                contentDescription = null,
                                tint = VetTealDeep,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(
                                    if (pickedBmp == null) R.string.receipt_attach_button
                                    else R.string.receipt_change_button,
                                ),
                                color = VetNavy,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        OutlinedTextField(
                            value = transferReference,
                            onValueChange = { transferReference = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("receipt_ref_input"),
                            label = { Text(stringResource(R.string.receipt_ref_label)) },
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
                            value = receiptNote,
                            onValueChange = { receiptNote = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("receipt_note_input"),
                            label = { Text(stringResource(R.string.receipt_note_label)) },
                            maxLines = 3,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = VetTeal,
                                unfocusedBorderColor = VetCardBorder,
                                focusedContainerColor = VetCanvas,
                                unfocusedContainerColor = VetCanvas,
                            ),
                        )

                        if (pickedBmp != null) {
                            OutlinedButton(
                                onClick = {
                                    aiCheckState = AiCheckUiState.Loading
                                    scope.launch {
                                        aiCheckState = runCatching {
                                            aiVerifier.verifyPaymentReceipt(
                                                bitmap = pickedBmp,
                                                expectedAmountSdg = expectedAmountSdg,
                                                expectedAccountNumber = expectedAccountNumber,
                                                expectedProvider = expectedProvider,
                                                expectedHolder = expectedHolder,
                                                userEnteredReference = transferReference,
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
                                },
                                enabled = aiCheckState !is AiCheckUiState.Loading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("receipt_ai_verify_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, VetTeal),
                            ) {
                                if (aiCheckState is AiCheckUiState.Loading) {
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
                                    text = stringResource(R.string.receipt_ai_verify_cta),
                                    color = VetTealDeep,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }

                        when (val state = aiCheckState) {
                            is AiCheckUiState.Success -> {
                                val res = state.result
                                AiVerdictSummaryBox(
                                    verdict = res.verdict,
                                    confidence = res.confidence,
                                    summary = if (isEnglish) res.summaryEnglish.ifBlank { res.summaryArabic }
                                    else res.summaryArabic.ifBlank { res.summaryEnglish },
                                    extraLine = buildList {
                                        res.detectedAmountSdg?.let {
                                            add(stringResource(R.string.ai_detected_amount, VetLinkTextLocalizer.sdg(it, isEnglish)))
                                        }
                                        if (res.detectedReference.isNotBlank()) {
                                            add(stringResource(R.string.ai_detected_ref, res.detectedReference))
                                        }
                                    }.joinToString(" · "),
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

                        if (currentUser == null) {
                            Button(
                                onClick = onGoogleSignIn,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("receipt_sign_in_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = VetNavy),
                            ) {
                                Text(
                                    text = stringResource(R.string.receipt_sign_in_to_send),
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        } else {
                            Button(
                                onClick = {
                                    val bmp = receiptBitmap ?: return@Button
                                    isSubmittingReceipt = true
                                    scope.launch {
                                        val encoded = VetLinkImageHelper.encodeThumbnailBase64(bmp)
                                        val aiResult = (aiCheckState as? AiCheckUiState.Success)?.result
                                        val repo = VetLinkReviewRepository(context)
                                        val result = repo.submitPaymentReceipt(
                                            serviceTier = selectedServiceTier,
                                            vetName = selectedVetName.orEmpty(),
                                            expectedAmountSdg = expectedAmountSdg,
                                            providerName = expectedProvider,
                                            accountNumber = expectedAccountNumber,
                                            transferReference = transferReference,
                                            note = receiptNote,
                                            receiptPreviewBase64 = encoded,
                                            aiResult = aiResult,
                                        )
                                        isSubmittingReceipt = false
                                        if (result.isSuccess) {
                                            submittedReceiptId = result.getOrNull()
                                            Toast.makeText(
                                                context,
                                                context.getString(R.string.receipt_submitted_toast),
                                                Toast.LENGTH_LONG,
                                            ).show()
                                        } else {
                                            Toast.makeText(
                                                context,
                                                result.exceptionOrNull()?.localizedMessage ?: context.getString(R.string.inbox_load_error),
                                                Toast.LENGTH_LONG,
                                            ).show()
                                        }
                                    }
                                },
                                enabled = pickedBmp != null && !isSubmittingReceipt,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("receipt_submit_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = VetTeal),
                            ) {
                                if (isSubmittingReceipt) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = Color.White,
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.Send,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.receipt_submit_cta),
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }

                        if (submittedReceiptId != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = VetOliveTint,
                                border = BorderStroke(1.dp, VetOliveAccent.copy(alpha = 0.45f)),
                            ) {
                                Text(
                                    text = stringResource(R.string.receipt_submitted_banner),
                                    modifier = Modifier.padding(12.dp),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = VetNavy,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = onOpenReceiptsInbox,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("payments_open_inbox_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, VetCardBorder),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Inbox,
                                contentDescription = null,
                                tint = VetNavy,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.receipt_view_inbox_cta),
                                color = VetNavy,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }

        item(key = "payments_note") {
            VetResponsiveContainer(
                modifier = Modifier.padding(top = 12.dp, bottom = 20.dp),
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = VetSurface,
                    border = BorderStroke(1.dp, VetCardBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = VetTextSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = stringResource(R.string.payments_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = VetTextSecondary,
                        )
                    }
                }
            }
        }

        item(key = "payments_footer") {
            VetLinkFooter(onBrandClick = onBack)
        }
    }
}

@Composable
internal fun PaymentAccountCard(
    account: PaymentAccount,
    isCopied: Boolean,
    onCopy: () -> Unit,
) {
    val isEnglish = LocalAppLanguage.current.isEnglish
    val providerLabel = VetLinkTextLocalizer.provider(account.providerName, isEnglish)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("payment_card_${account.id}"),
        shape = RoundedCornerShape(20.dp),
        color = VetSurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isCopied) VetTeal else VetCardBorder,
        ),
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Top highlight: account number prominently displayed (LTR) with copy control
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onCopy)
                    .testTag("payment_number_box_${account.id}"),
                shape = RoundedCornerShape(14.dp),
                color = if (isCopied) VetOliveTint else VetCanvas,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isCopied) VetOliveAccent.copy(alpha = 0.45f) else VetDivider,
                ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = account.accountNumber,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = 20.sp,
                                letterSpacing = 0.8.sp,
                                fontFeatureSettings = "tnum",
                            ),
                            color = VetNavy,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    OutlinedButton(
                        onClick = onCopy,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("payment_copy_${account.id}"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isCopied) VetOliveAccent else VetTeal.copy(alpha = 0.4f),
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isCopied) VetOliveTint else VetSurface,
                            contentColor = if (isCopied) VetOliveAccent else VetTealDeep,
                        ),
                    ) {
                        AnimatedContent(
                            targetState = isCopied,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "copy_state",
                        ) { copied ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = if (copied) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                                    contentDescription = stringResource(R.string.cd_copy_account),
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = stringResource(
                                        if (copied) R.string.payments_copied else R.string.payments_copy,
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            // Directly under the account number: account holder name
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.payments_holder_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = VetTextMuted,
                )
                Text(
                    text = account.accountHolder,
                    style = MaterialTheme.typography.titleMedium,
                    color = VetNavy,
                    fontWeight = FontWeight.Bold,
                )
            }

            HorizontalDivider(color = VetDivider, thickness = 1.dp)

            // Under the account holder: bank or wallet name + type pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    PaymentBrandIcon(
                        methodId = account.id,
                        contentDescriptionText = providerLabel,
                        size = 48.dp,
                        modifier = Modifier.testTag("payment_icon_${account.id}"),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = stringResource(R.string.payments_provider_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = VetTextMuted,
                        )
                        Text(
                            text = providerLabel,
                            style = MaterialTheme.typography.titleSmall,
                            color = VetNavy,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = account.tintBg,
                ) {
                    Text(
                        text = VetLinkTextLocalizer.paymentTypeLabel(account, isEnglish),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = account.tintIcon,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
internal fun ComingSoonPaymentCard(
    method: ComingSoonPaymentMethod,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("payment_coming_soon_${method.id}"),
        shape = RoundedCornerShape(18.dp),
        color = VetSurface.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, VetCardBorder),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val isEnglish = LocalAppLanguage.current.isEnglish
                val providerLabel = VetLinkTextLocalizer.provider(method.providerName, isEnglish)
                PaymentBrandIcon(
                    methodId = method.id,
                    contentDescriptionText = providerLabel,
                    size = 46.dp,
                    dimmed = true,
                    modifier = Modifier.testTag("payment_icon_${method.id}"),
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = providerLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = VetNavy.copy(alpha = 0.85f),
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = VetLinkTextLocalizer.comingSoonSubtitle(method, isEnglish),
                        style = MaterialTheme.typography.bodySmall,
                        color = VetTextMuted,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = VetMintSoft,
                border = BorderStroke(1.dp, VetMintBorder),
            ) {
                Text(
                    text = stringResource(R.string.payments_coming_soon_badge),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = VetTealDeep,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
internal fun DirectVetPayoutCard(
    vet: VetProfileRecord,
    serviceTier: VetServiceTier,
    quotedPriceSdg: Int,
    isCopied: Boolean,
    onCopy: () -> Unit,
) {
    val isEnglish = LocalAppLanguage.current.isEnglish
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("direct_vet_payout_card"),
        shape = RoundedCornerShape(20.dp),
        color = VetMintSoft,
        border = BorderStroke(
            width = 1.5.dp,
            color = if (isCopied) VetOliveAccent else VetTeal,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.AccountBalanceWallet,
                    contentDescription = null,
                    tint = VetTealDeep,
                    modifier = Modifier.size(22.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.direct_vet_payout_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = VetNavy,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = stringResource(
                            R.string.direct_vet_payout_subtitle,
                            VetLinkTextLocalizer.sdg(quotedPriceSdg, isEnglish),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = VetTextSecondary,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = VetSurface.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, VetMintBorder),
            ) {
                Text(
                    text = stringResource(
                        R.string.selected_tier_summary,
                        serviceTier.displayTitle(isEnglish),
                        VetLinkTextLocalizer.sdg(quotedPriceSdg, isEnglish),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = VetNavy,
                    fontWeight = FontWeight.Bold,
                )
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onCopy),
                shape = RoundedCornerShape(14.dp),
                color = VetSurface,
                border = BorderStroke(1.dp, if (isCopied) VetOliveAccent else VetMintBorder),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = vet.payoutAccountNumber,
                            style = MaterialTheme.typography.titleMedium.copy(
                                letterSpacing = 0.8.sp,
                                fontFeatureSettings = "tnum",
                            ),
                            color = VetNavy,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = onCopy,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("direct_vet_payout_copy_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (isCopied) VetOliveAccent else VetTeal),
                    ) {
                        Icon(
                            imageVector = if (isCopied) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                            contentDescription = stringResource(R.string.cd_copy_account),
                            tint = if (isCopied) VetOliveAccent else VetTealDeep,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(if (isCopied) R.string.payments_copied else R.string.payments_copy),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isCopied) VetOliveAccent else VetTealDeep,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.payments_provider_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = VetTextMuted,
                    )
                    Text(
                        text = VetLinkTextLocalizer.provider(vet.payoutBankOrWallet, isEnglish),
                        style = MaterialTheme.typography.titleSmall,
                        color = VetNavy,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = stringResource(R.string.payments_holder_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = VetTextMuted,
                    )
                    Text(
                        text = vet.payoutAccountHolder.ifBlank { vet.displayName },
                        style = MaterialTheme.typography.titleSmall,
                        color = VetNavy,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

