package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.VetResponsiveContainer
import com.example.ui.data.ConsultationMessageRecord
import com.example.ui.data.VetLinkImageHelper
import com.example.ui.data.VetLinkReviewRepository
import com.example.ui.data.VetProfileRecord
import com.example.ui.data.VetServiceTier
import com.example.ui.data.buildConsultationId
import com.example.ui.theme.VetCanvas
import com.example.ui.theme.VetCardBorder
import com.example.ui.theme.VetDarkBadge
import com.example.ui.theme.VetMintBorder
import com.example.ui.theme.VetMintSoft
import com.example.ui.theme.VetNavy
import com.example.ui.theme.VetNavySoft
import com.example.ui.theme.VetSurface
import com.example.ui.theme.VetTeal
import com.example.ui.theme.VetTealBright
import com.example.ui.theme.VetTealDeep
import com.example.ui.theme.VetTextMuted
import com.example.ui.theme.VetTextSecondary
import com.example.ui.util.LocalAppLanguage
import com.example.ui.util.VetLinkTextLocalizer
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun VetLinkConsultationChatScreen(
    currentUser: FirebaseUser?,
    selectedVetName: String?,
    selectedVetRecord: VetProfileRecord?,
    onGoogleSignIn: () -> Unit,
    onOpenPayments: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val isEnglish = LocalAppLanguage.current.isEnglish
    val scope = rememberCoroutineScope()

    val vetLabel = selectedVetName?.takeIf { it.isNotBlank() }
        ?: selectedVetRecord?.displayName?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.confirm_vet_default_name)
    val assignedVetId = selectedVetRecord?.id?.ifBlank { selectedVetRecord.ownerUid }.orEmpty().ifBlank { "general" }
    val feeSdg = selectedVetRecord?.priceForTier(VetServiceTier.CONSULTATION)
        ?: VetServiceTier.CONSULTATION.defaultPriceSdg

    val consultationId = remember(currentUser?.uid, assignedVetId) {
        buildConsultationId(currentUser?.uid ?: "guest", assignedVetId)
    }

    var messages by remember { mutableStateOf<List<ConsultationMessageRecord>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf<String?>(null) }

    var draftText by remember { mutableStateOf("") }
    var pendingBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isSending by remember { mutableStateOf(false) }

    LaunchedEffect(currentUser?.uid, consultationId) {
        if (currentUser == null) {
            messages = emptyList()
            loadError = null
            isLoading = false
            return@LaunchedEffect
        }
        isLoading = true
        loadError = null
        val repo = runCatching { VetLinkReviewRepository(context) }.getOrNull()
        if (repo == null) {
            isLoading = false
            loadError = context.getString(R.string.chat_load_error)
            return@LaunchedEffect
        }
        repo.observeConsultationMessages(consultationId)
            .catch { err ->
                isLoading = false
                loadError = err.localizedMessage ?: context.getString(R.string.chat_load_error)
            }
            .collect { list ->
                isLoading = false
                loadError = null
                messages = list
            }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val bmp = VetLinkImageHelper.decodeScaledBitmap(context, uri, 960)
                if (bmp != null) {
                    pendingBitmap = bmp
                } else {
                    Toast.makeText(
                        context,
                        context.getString(R.string.receipt_image_read_error),
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            }
        }
    }

    val sendMessage: () -> Unit = {
        val textToSend = draftText.trim()
        val bmpToSend = pendingBitmap
        if (currentUser != null && !isSending && (textToSend.isNotEmpty() || bmpToSend != null)) {
            isSending = true
            scope.launch {
                val encoded = bmpToSend?.let { VetLinkImageHelper.encodeThumbnailBase64(it, maxDimPx = 640, maxBytes = 120_000) }.orEmpty()
                val repo = VetLinkReviewRepository(context)
                val result = repo.sendConsultationMessage(
                    consultationId = consultationId,
                    assignedVetId = assignedVetId,
                    text = textToSend,
                    imagePreviewBase64 = encoded,
                )
                isSending = false
                if (result.isSuccess) {
                    draftText = ""
                    pendingBitmap = null
                } else {
                    Toast.makeText(
                        context,
                        result.exceptionOrNull()?.localizedMessage ?: context.getString(R.string.chat_send_error),
                        Toast.LENGTH_LONG,
                    ).show()
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(VetCanvas)
            .testTag("consultation_chat_screen"),
    ) {
        // Header banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(VetNavy, VetNavySoft)))
                .padding(vertical = 18.dp),
        ) {
            VetResponsiveContainer {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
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
                                imageVector = Icons.Outlined.MedicalServices,
                                contentDescription = null,
                                tint = VetTealBright,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.chat_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                text = vetLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.85f),
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = VetTeal.copy(alpha = 0.25f),
                        border = BorderStroke(1.dp, VetTealBright.copy(alpha = 0.45f)),
                    ) {
                        Text(
                            text = stringResource(
                                R.string.chat_remote_badge,
                                VetLinkTextLocalizer.sdg(feeSdg, isEnglish),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }

                    Button(
                        onClick = onOpenPayments,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("chat_open_payments_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VetTealBright,
                            contentColor = VetNavy,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccountBalanceWallet,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.chat_pay_and_attach_cta),
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }
            }
        }

        // Messages area
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            when {
                currentUser == null -> {
                    VetResponsiveContainer(modifier = Modifier.padding(top = 24.dp)) {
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
                                    imageVector = Icons.Outlined.ChatBubbleOutline,
                                    contentDescription = null,
                                    tint = VetTeal,
                                    modifier = Modifier.size(40.dp),
                                )
                                Text(
                                    text = stringResource(R.string.chat_sign_in_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = VetNavy,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = stringResource(R.string.chat_sign_in_body),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = VetTextSecondary,
                                    textAlign = TextAlign.Center,
                                )
                                Button(
                                    onClick = onGoogleSignIn,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("chat_google_sign_in_button"),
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

                isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = VetTeal)
                    }
                }

                loadError != null -> {
                    VetResponsiveContainer(modifier = Modifier.padding(top = 24.dp)) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = VetSurface,
                            border = BorderStroke(1.dp, VetCardBorder),
                        ) {
                            Text(
                                text = loadError.orEmpty(),
                                modifier = Modifier.padding(16.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                color = VetTextSecondary,
                            )
                        }
                    }
                }

                messages.isEmpty() -> {
                    VetResponsiveContainer(modifier = Modifier.padding(top = 28.dp)) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = VetMintSoft,
                            border = BorderStroke(1.dp, VetMintBorder),
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ChatBubbleOutline,
                                    contentDescription = null,
                                    tint = VetTealDeep,
                                    modifier = Modifier.size(34.dp),
                                )
                                Text(
                                    text = stringResource(R.string.chat_empty_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = VetNavy,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = stringResource(R.string.chat_empty_body),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = VetTextSecondary,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(messages, key = { it.id }) { msg ->
                            ConsultationMessageBubble(
                                message = msg,
                                isMine = msg.senderUid == currentUser.uid,
                            )
                        }
                    }
                }
            }
        }

        // Composer bar (only active when signed in)
        if (currentUser != null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = VetSurface,
                border = BorderStroke(1.dp, VetCardBorder),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val previewBmp = pendingBitmap
                    if (previewBmp != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Image(
                                bitmap = previewBmp.asImageBitmap(),
                                contentDescription = stringResource(R.string.cd_attached_image_preview),
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                                contentScale = ContentScale.Crop,
                            )
                            Text(
                                text = stringResource(R.string.chat_photo_ready),
                                style = MaterialTheme.typography.labelMedium,
                                color = VetNavy,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = { pendingBitmap = null },
                                modifier = Modifier.testTag("chat_remove_photo_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = stringResource(R.string.cd_remove_document),
                                    tint = VetTextSecondary,
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        IconButton(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                            modifier = Modifier.testTag("chat_attach_photo_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PhotoLibrary,
                                contentDescription = stringResource(R.string.chat_attach_photo_cd),
                                tint = VetTealDeep,
                            )
                        }

                        OutlinedTextField(
                            value = draftText,
                            onValueChange = { draftText = it },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chat_message_input"),
                            placeholder = { Text(stringResource(R.string.chat_input_hint)) },
                            maxLines = 4,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = VetTeal,
                                unfocusedBorderColor = VetCardBorder,
                                focusedContainerColor = VetCanvas,
                                unfocusedContainerColor = VetCanvas,
                            ),
                        )

                        Button(
                            onClick = sendMessage,
                            enabled = !isSending && (draftText.isNotBlank() || pendingBitmap != null),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("chat_send_button"),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VetTeal,
                                contentColor = Color.White,
                            ),
                        ) {
                            if (isSending) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.Send,
                                    contentDescription = stringResource(R.string.chat_send_cd),
                                    modifier = Modifier.size(20.dp),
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
private fun ConsultationMessageBubble(
    message: ConsultationMessageRecord,
    isMine: Boolean,
) {
    val decodedBitmap = remember(message.imagePreviewBase64) {
        VetLinkImageHelper.decodeBase64Bitmap(message.imagePreviewBase64)
    }
    val timeText = remember(message.createdAt) {
        message.createdAt?.toDate()?.let { date ->
            SimpleDateFormat("HH:mm", Locale.getDefault()).format(date)
        }.orEmpty()
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 290.dp),
            shape = RoundedCornerShape(18.dp),
            color = if (isMine) VetTeal else VetSurface,
            border = if (isMine) null else BorderStroke(1.dp, VetCardBorder),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (!isMine && message.senderName.isNotBlank()) {
                    Text(
                        text = message.senderName,
                        style = MaterialTheme.typography.labelSmall,
                        color = VetTealDeep,
                        fontWeight = FontWeight.Bold,
                    )
                }
                if (decodedBitmap != null) {
                    Image(
                        bitmap = decodedBitmap.asImageBitmap(),
                        contentDescription = stringResource(R.string.cd_attached_image_preview),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop,
                    )
                }
                if (message.text.isNotBlank()) {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isMine) Color.White else VetNavy,
                    )
                }
                if (timeText.isNotBlank()) {
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isMine) Color.White.copy(alpha = 0.78f) else VetTextMuted,
                    )
                }
            }
        }
    }
}
