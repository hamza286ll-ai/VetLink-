package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.VetCanvas
import com.example.ui.theme.VetCardBorder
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
import com.google.firebase.auth.FirebaseUser

/**
 * Crisp multi-color Google "G" emblem drawn in Compose Canvas for official-style sign-in buttons.
 */
@Composable
fun GoogleGLogoIcon(
    size: Dp = 20.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val stroke = this.size.minDimension * 0.21f
        val inset = stroke / 2f
        val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
        val topLeft = Offset(inset, inset)

        // Red top-left arc
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = 205f,
            sweepAngle = 115f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt),
        )
        // Yellow left arc
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 145f,
            sweepAngle = 62f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt),
        )
        // Green bottom arc
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 40f,
            sweepAngle = 107f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt),
        )
        // Blue right arc
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -5f,
            sweepAngle = 47f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt),
        )
        // Blue crossbar
        val cy = this.size.height / 2f
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(this.size.width * 0.50f, cy),
            end = Offset(this.size.width - inset, cy),
            strokeWidth = stroke,
            cap = StrokeCap.Butt,
        )
    }
}

/**
 * Reusable interactive Google Sign-In button meeting 48dp+ accessibility target requirements.
 */
@Composable
fun VetLinkGoogleSignInButton(
    isLoading: Boolean,
    onClick: () -> Unit,
    testTag: String = "google_sign_in_button",
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = { if (!isLoading) onClick() },
        enabled = !isLoading,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        color = VetSurface,
        border = BorderStroke(1.2.dp, VetNavy.copy(alpha = 0.22f)),
        shadowElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = VetTeal,
                    strokeWidth = 2.2.dp,
                )
            } else {
                GoogleGLogoIcon(size = 20.dp)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.google_sign_in_cta),
                style = MaterialTheme.typography.titleSmall,
                color = VetNavy,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Compact or full Google Auth card used on Home, Menu Sheet, and Account screens.
 */
@Composable
fun VetLinkGoogleAccountBanner(
    currentUser: FirebaseUser?,
    isLoading: Boolean,
    errorMessage: String?,
    onSignInClick: () -> Unit,
    onSignOutClick: () -> Unit,
    onManageAccount: (() -> Unit)? = null,
    onOpenMyAnimals: (() -> Unit)? = null,
    signInButtonTag: String = "home_google_sign_in_button",
    signOutButtonTag: String = "google_sign_out_button",
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = if (currentUser != null) VetOliveTint else VetSurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (currentUser != null) VetOliveAccent.copy(alpha = 0.45f) else VetMintBorder,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (currentUser == null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(VetMintSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        GoogleGLogoIcon(size = 22.dp)
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.google_sign_in_banner_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = VetNavy,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = stringResource(R.string.google_sign_in_banner_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = VetTextSecondary,
                        )
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = VetErrorBg,
                        border = BorderStroke(1.dp, VetError.copy(alpha = 0.35f)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ErrorOutline,
                                contentDescription = null,
                                tint = VetError,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = VetError,
                            )
                        }
                    }
                }

                VetLinkGoogleSignInButton(
                    isLoading = isLoading,
                    onClick = onSignInClick,
                    testTag = signInButtonTag,
                )
            } else {
                val displayName = currentUser.displayName?.takeIf { it.isNotBlank() }
                    ?: stringResource(R.string.google_auth_default_user)
                val initial = displayName.trim().firstOrNull()?.uppercase() ?: "V"

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(VetTeal),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = initial,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = VetOliveAccent,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = stringResource(R.string.google_signed_in_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = VetOliveAccent,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = VetNavy,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        currentUser.email?.takeIf { it.isNotBlank() }?.let { email ->
                            Text(
                                text = email,
                                style = MaterialTheme.typography.labelSmall,
                                color = VetTextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (onOpenMyAnimals != null) {
                        Surface(
                            onClick = onOpenMyAnimals,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = VetNavy,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Pets,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.menu_my_animals),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    } else if (onManageAccount != null) {
                        Surface(
                            onClick = onManageAccount,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = VetCanvas,
                            border = BorderStroke(1.dp, VetCardBorder),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                Text(
                                    text = stringResource(R.string.google_manage_account),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = VetNavy,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = onSignOutClick,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag(signOutButtonTag),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, VetCardBorder),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Logout,
                            contentDescription = null,
                            tint = VetTealDeep,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.google_sign_out_cta),
                            style = MaterialTheme.typography.labelMedium,
                            color = VetNavy,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}
