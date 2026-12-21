package com.example.ui.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Agriculture
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Science
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.VetBlueAccent
import com.example.ui.theme.VetBlueTint
import com.example.ui.theme.VetLavenderAccent
import com.example.ui.theme.VetLavenderTint
import com.example.ui.theme.VetMintSoft
import com.example.ui.theme.VetOliveAccent
import com.example.ui.theme.VetOliveTint
import com.example.ui.theme.VetPeachAccent
import com.example.ui.theme.VetPeachTint
import com.example.ui.theme.VetTeal

enum class VetLinkScreen {
    HOME,
    DIRECTORY,
    REQUEST,
    ACCESS,
    PROVIDER_VERIFICATION,
    ROUTE_TRACKING,
    VET_AVAILABILITY,
    PAYMENTS,
    MY_ANIMALS,
    PRIVACY_POLICY,
    CONSULTATION_CHAT,
    RECEIPTS_INBOX,
}

enum class AnimalScopeFilter {
    ALL,
    PETS,
    LIVESTOCK,
}

enum class AccountRoleType(val label: String) {
    OWNER("صاحب حيوان"),
    PROVIDER("مقدم خدمة بيطرية"),
}

data class VetServiceCategory(
    val id: String,
    val number: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tintBg: Color,
    val tintIcon: Color,
)

val vetServiceCategories: List<VetServiceCategory> = listOf(
    VetServiceCategory(
        id = "doctors",
        number = "01",
        title = "أطباء بيطريون",
        subtitle = "استشارات ورعاية متخصصة",
        icon = Icons.Outlined.MedicalServices,
        tintBg = VetMintSoft,
        tintIcon = VetTeal,
    ),
    VetServiceCategory(
        id = "clinics",
        number = "02",
        title = "عيادات ومستشفيات",
        subtitle = "رعاية وفحوصات في العيادة",
        icon = Icons.Outlined.Business,
        tintBg = VetBlueTint,
        tintIcon = VetBlueAccent,
    ),
    VetServiceCategory(
        id = "pharmacies",
        number = "03",
        title = "صيدليات بيطرية",
        subtitle = "أدوية ومستلزمات للحيوان",
        icon = Icons.Outlined.Medication,
        tintBg = VetPeachTint,
        tintIcon = VetPeachAccent,
    ),
    VetServiceCategory(
        id = "labs",
        number = "04",
        title = "مختبرات بيطرية",
        subtitle = "تحاليل وفحوصات مخبرية",
        icon = Icons.Outlined.Science,
        tintBg = VetLavenderTint,
        tintIcon = VetLavenderAccent,
    ),
    VetServiceCategory(
        id = "home-visits",
        number = "05",
        title = "زيارات منزلية",
        subtitle = "رعاية في المكان الذي يناسبك",
        icon = Icons.Outlined.Home,
        tintBg = VetOliveTint,
        tintIcon = VetOliveAccent,
    ),
    VetServiceCategory(
        id = "livestock",
        number = "06",
        title = "خدمات الثروة الحيوانية",
        subtitle = "خدمات ميدانية للمزارع والقطعان",
        icon = Icons.Outlined.Agriculture,
        tintBg = VetMintSoft,
        tintIcon = VetTeal,
    ),
)

val khartoumStateLocalities: List<String> = listOf(
    "الخرطوم",
    "أم درمان",
    "بحري",
    "شرق النيل",
    "كرري",
    "أمبدة",
    "جبل أولياء",
)

val vetRegions: List<String> = khartoumStateLocalities + "كل محليات ولاية الخرطوم"

data class PaymentAccount(
    val id: String,
    val accountNumber: String,
    val accountHolder: String,
    val providerName: String,
    val typeLabel: String,
    val isWallet: Boolean,
    val tintBg: Color,
    val tintIcon: Color,
)

data class ComingSoonPaymentMethod(
    val id: String,
    val providerName: String,
    val subtitle: String,
)

private const val DEFAULT_ACCOUNT_HOLDER = "حمزه صديق محمداحمد الطيب"

val vetPaymentAccounts: List<PaymentAccount> = listOf(
    PaymentAccount(
        id = "cashi_lite",
        accountNumber = "07030004638998",
        accountHolder = DEFAULT_ACCOUNT_HOLDER,
        providerName = "كاشي لايت",
        typeLabel = "محفظة إلكترونية",
        isWallet = true,
        tintBg = VetMintSoft,
        tintIcon = VetTeal,
    ),
    PaymentAccount(
        id = "sib",
        accountNumber = "14031532700001",
        accountHolder = DEFAULT_ACCOUNT_HOLDER,
        providerName = "البنك الاسلامي السوداني",
        typeLabel = "حساب بنكي",
        isWallet = false,
        tintBg = VetBlueTint,
        tintIcon = VetBlueAccent,
    ),
    PaymentAccount(
        id = "bnm",
        accountNumber = "15000061854018",
        accountHolder = DEFAULT_ACCOUNT_HOLDER,
        providerName = "بنك النيل الأزرق المشرق",
        typeLabel = "حساب بنكي",
        isWallet = false,
        tintBg = VetOliveTint,
        tintIcon = VetOliveAccent,
    ),
    PaymentAccount(
        id = "bravo",
        accountNumber = "15019072401128",
        accountHolder = DEFAULT_ACCOUNT_HOLDER,
        providerName = "برافو",
        typeLabel = "محفظة إلكترونية",
        isWallet = true,
        tintBg = VetPeachTint,
        tintIcon = VetPeachAccent,
    ),
    PaymentAccount(
        id = "oocash",
        accountNumber = "24165219900001",
        accountHolder = DEFAULT_ACCOUNT_HOLDER,
        providerName = "اووكاش",
        typeLabel = "محفظة إلكترونية",
        isWallet = true,
        tintBg = VetLavenderTint,
        tintIcon = VetLavenderAccent,
    ),
)

val comingSoonPaymentMethods: List<ComingSoonPaymentMethod> = listOf(
    ComingSoonPaymentMethod(
        id = "bankak",
        providerName = "بنكك",
        subtitle = "بنك الخرطوم — سيُضاف قريبًا",
    ),
    ComingSoonPaymentMethod(
        id = "fawry",
        providerName = "فوري",
        subtitle = "الدفع الإلكتروني — سيُضاف قريبًا",
    ),
)
