package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Update
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.VetLinkFooter
import com.example.ui.components.VetResponsiveContainer
import com.example.ui.theme.VetCanvas
import com.example.ui.theme.VetCardBorder
import com.example.ui.theme.VetDarkBadge
import com.example.ui.theme.VetDivider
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

private data class PrivacySectionData(
    val number: String,
    val titleRes: Int,
    val bodyRes: Int,
    val icon: ImageVector,
)

@Composable
fun VetLinkPrivacyPolicyScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val isEnglish = LocalAppLanguage.current.isEnglish

    val sections = listOf(
        PrivacySectionData("01", R.string.privacy_s1_title, R.string.privacy_s1_body, Icons.Outlined.PrivacyTip),
        PrivacySectionData("02", R.string.privacy_s2_title, R.string.privacy_s2_body, Icons.Outlined.Description),
        PrivacySectionData("03", R.string.privacy_s3_title, R.string.privacy_s3_body, Icons.Outlined.Map),
        PrivacySectionData("04", R.string.privacy_s4_title, R.string.privacy_s4_body, Icons.Outlined.Pets),
        PrivacySectionData("05", R.string.privacy_s5_title, R.string.privacy_s5_body, Icons.Outlined.VerifiedUser),
        PrivacySectionData("06", R.string.privacy_s6_title, R.string.privacy_s6_body, Icons.Outlined.AccountBalanceWallet),
        PrivacySectionData("07", R.string.privacy_s7_title, R.string.privacy_s7_body, Icons.Outlined.NotificationsActive),
        PrivacySectionData("08", R.string.privacy_s8_title, R.string.privacy_s8_body, Icons.Outlined.Lock),
        PrivacySectionData("09", R.string.privacy_s9_title, R.string.privacy_s9_body, Icons.Outlined.Security),
        PrivacySectionData("10", R.string.privacy_s10_title, R.string.privacy_s10_body, Icons.Outlined.DeleteOutline),
        PrivacySectionData("11", R.string.privacy_s11_title, R.string.privacy_s11_body, Icons.Outlined.Update),
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(VetCanvas)
            .testTag("privacy_policy_screen"),
    ) {
        item(key = "privacy_hero") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(VetNavy, VetNavySoft),
                        ),
                    )
                    .padding(vertical = 26.dp),
            ) {
                VetResponsiveContainer {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.privacy_breadcrumb),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.72f),
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(VetDarkBadge),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PrivacyTip,
                                    contentDescription = null,
                                    tint = VetTealBright,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.privacy_title),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = VetTeal.copy(alpha = 0.28f),
                                ) {
                                    Text(
                                        text = stringResource(R.string.privacy_last_updated),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                        Text(
                            text = stringResource(R.string.privacy_intro),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.86f),
                            lineHeight = 23.sp,
                        )
                    }
                }
            }
        }

        item(key = "privacy_highlights") {
            VetResponsiveContainer(modifier = Modifier.padding(top = 18.dp, bottom = 6.dp)) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = VetMintSoft,
                    border = BorderStroke(1.dp, VetMintBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.privacy_summary_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = VetNavy,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        HighlightBullet(stringResource(R.string.privacy_summary_1))
                        HighlightBullet(stringResource(R.string.privacy_summary_2))
                        HighlightBullet(stringResource(R.string.privacy_summary_3))
                        HighlightBullet(stringResource(R.string.privacy_summary_4))
                    }
                }
            }
        }

        items(
            count = sections.size,
            key = { index -> "privacy_section_${sections[index].number}" },
        ) { index ->
            val section = sections[index]
            VetResponsiveContainer(modifier = Modifier.padding(vertical = 6.dp)) {
                PrivacyArticleCard(
                    number = section.number,
                    title = stringResource(section.titleRes),
                    body = stringResource(section.bodyRes),
                    icon = section.icon,
                )
            }
        }

        item(key = "privacy_contact") {
            VetResponsiveContainer(modifier = Modifier.padding(top = 12.dp, bottom = 22.dp)) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = VetSurface,
                    border = BorderStroke(1.dp, VetCardBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.privacy_contact_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = VetNavy,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            text = stringResource(R.string.privacy_contact_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = VetTextSecondary,
                            lineHeight = 22.sp,
                        )
                        HorizontalDivider(color = VetDivider)
                        Button(
                            onClick = onBack,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("privacy_back_home_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VetTeal,
                                contentColor = Color.White,
                            ),
                        ) {
                            Text(
                                text = if (isEnglish) "Back to Home" else "العودة إلى الرئيسية",
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }

        item(key = "privacy_footer") {
            VetLinkFooter(onBrandClick = onBack)
        }
    }
}

@Composable
private fun HighlightBullet(text: String) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = Icons.Outlined.CheckCircle,
            contentDescription = null,
            tint = VetTealDeep,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(16.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = VetNavy,
            lineHeight = 20.sp,
        )
    }
}

@Composable
private fun PrivacyArticleCard(
    number: String,
    title: String,
    body: String,
    icon: ImageVector,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = VetSurface,
        border = BorderStroke(1.dp, VetCardBorder),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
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
                        imageVector = icon,
                        contentDescription = null,
                        tint = VetTealDeep,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(VetCanvas)
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = number,
                                style = MaterialTheme.typography.labelSmall,
                                color = VetTextMuted,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = VetNavy,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }
            }
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = VetTextSecondary,
                lineHeight = 23.sp,
            )
            Spacer(modifier = Modifier.height(1.dp))
        }
    }
}
