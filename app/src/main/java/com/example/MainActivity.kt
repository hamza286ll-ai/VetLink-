package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import com.example.ui.components.VetLinkBottomNavBar
import com.example.ui.components.VetLinkNavigationSheet
import com.example.ui.components.VetLinkTopChrome
import androidx.credentials.CredentialManager
import com.example.ui.data.ServiceRequestRecord
import com.example.ui.data.VetAvailabilityLogic
import com.example.ui.data.VetAvailabilityRepository
import com.example.ui.data.VetProfileRecord
import com.example.ui.data.VetServiceTier
import com.example.ui.data.attemptAutoSignIn
import com.example.ui.data.configureAppCheck
import com.example.ui.data.onGoogleSignInClicked
import com.example.ui.data.signOutGoogle
import com.example.ui.model.AccountRoleType
import com.example.ui.model.AnimalScopeFilter
import com.example.ui.model.VetLinkScreen
import com.example.ui.screens.VetAvailabilityScreen
import com.example.ui.screens.VetLinkAccessScreen
import com.example.ui.screens.VetLinkAnimalProfileScreen
import com.example.ui.screens.VetLinkDirectoryScreen
import com.example.ui.screens.VetLinkHomeScreen
import com.example.ui.screens.VetLinkPaymentsScreen
import com.example.ui.screens.VetLinkProviderVerificationScreen
import com.example.ui.screens.VetLinkReceiptsInboxScreen
import com.example.ui.screens.VetLinkRequestScreen
import com.example.ui.screens.VetLinkRouteTrackingScreen
import com.example.ui.theme.VetCanvas
import com.example.ui.theme.VetCanvasDeep
import com.example.ui.theme.VetLinkTheme
import com.example.ui.theme.VetNavy
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.savedstate.compose.LocalSavedStateRegistryOwner
import com.example.ui.screens.VetLinkPrivacyPolicyScreen
import com.example.ui.util.AppLanguage
import com.example.ui.util.ArrivalStage
import com.example.ui.util.LocalAppLanguage
import com.example.ui.util.LocalOpenPrivacyPolicy
import com.example.ui.util.LocationUiState
import com.example.ui.util.NotificationUiStatus
import com.example.ui.util.VetLinkLanguagePrefs
import com.example.ui.util.VetLinkLocationHelper
import com.example.ui.util.VetLinkNotificationHelper
import com.example.ui.util.buildLocalizedContext
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(VetNavy.toArgb()),
            navigationBarStyle = SystemBarStyle.light(VetCanvasDeep.toArgb(), VetCanvasDeep.toArgb()),
        )
        setContent {
            val baseContext = LocalContext.current
            var appLanguage by remember { mutableStateOf(VetLinkLanguagePrefs.load(baseContext)) }
            val (localizedContext, localizedConfig) = remember(baseContext, appLanguage) {
                Locale.setDefault(Locale.forLanguageTag(appLanguage.code))
                buildLocalizedContext(baseContext, appLanguage)
            }
            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalConfiguration provides localizedConfig,
                LocalResources provides localizedContext.resources,
                LocalLayoutDirection provides appLanguage.layoutDirection,
                LocalAppLanguage provides appLanguage,
                LocalActivityResultRegistryOwner provides this@MainActivity,
                LocalOnBackPressedDispatcherOwner provides this@MainActivity,
                LocalViewModelStoreOwner provides this@MainActivity,
                LocalSavedStateRegistryOwner provides this@MainActivity,
                LocalLifecycleOwner provides this@MainActivity,
            ) {
                VetLinkTheme(layoutDirection = appLanguage.layoutDirection) {
                    VetLinkApp(
                        currentLanguage = appLanguage,
                        onToggleLanguage = {
                            val next = appLanguage.toggled()
                            VetLinkLanguagePrefs.save(baseContext, next)
                            appLanguage = next
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun VetLinkApp(
    currentLanguage: AppLanguage = LocalAppLanguage.current,
    onToggleLanguage: () -> Unit = {},
) {
    val context = LocalContext.current

    var currentScreen by remember { mutableStateOf(VetLinkScreen.HOME) }
    var selectedCategoryId by remember { mutableStateOf<String?>(null) }
    var selectedRegion by remember { mutableStateOf("الخرطوم") }
    var animalScope by remember { mutableStateOf(AnimalScopeFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var accessRole by remember { mutableStateOf(AccountRoleType.OWNER) }
    var menuSheetOpen by remember { mutableStateOf(false) }

    var locationState by remember { mutableStateOf<LocationUiState>(LocationUiState.Idle) }
    var nearbyAlertsEnabled by remember { mutableStateOf(false) }
    var notificationStatus by remember { mutableStateOf<NotificationUiStatus>(NotificationUiStatus.Off) }
    var cancelLocationFetch by remember { mutableStateOf<(() -> Unit)?>(null) }

    val coroutineScope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var currentUser by remember { mutableStateOf(runCatching { Firebase.auth.currentUser }.getOrNull()) }
    var isAuthLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var verifiedVets by remember { mutableStateOf<List<VetProfileRecord>>(emptyList()) }
    var scheduleFeedback by remember { mutableStateOf<String?>(null) }
    var isScheduling by remember { mutableStateOf(false) }
    var selectedVetName by remember { mutableStateOf<String?>(null) }
    var selectedVetRecord by remember { mutableStateOf<VetProfileRecord?>(null) }
    var selectedServiceTier by remember { mutableStateOf(VetServiceTier.ROUTINE) }
    var emergencyDistanceKm by remember { mutableStateOf<Double?>(null) }
    var emergencyFeedback by remember { mutableStateOf<String?>(null) }
    var isVetEnRouteConfirmed by remember { mutableStateOf(false) }
    var ownRequests by remember { mutableStateOf<List<ServiceRequestRecord>>(emptyList()) }
    var activeRequestId by remember { mutableStateOf<String?>(null) }
    var isCreatingRequest by remember { mutableStateOf(false) }
    var requestFeedback by remember { mutableStateOf<String?>(null) }

    val activeServiceRequest = remember(ownRequests, activeRequestId, selectedVetRecord) {
        val byId = activeRequestId?.let { id -> ownRequests.firstOrNull { it.id == id } }
        byId ?: selectedVetRecord?.let { vet ->
            val targetId = vet.id.ifBlank { vet.ownerUid }
            ownRequests.firstOrNull {
                it.assignedVetId == targetId && it.status !in listOf("cancelled", "completed")
            }
        }
    }

    LaunchedEffect(activeServiceRequest?.vetConfirmedEnRoute) {
        if (activeServiceRequest?.vetConfirmedEnRoute == true) {
            isVetEnRouteConfirmed = true
        }
    }

    val googleSignInFlow: () -> Unit = {
        authError = null
        isAuthLoading = true
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isAuthLoading = false
                authError = null
                currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
            },
            onAuthError = { message ->
                isAuthLoading = false
                authError = message
            },
            scope = coroutineScope,
            onAuthCancelled = {
                isAuthLoading = false
            },
        )
    }

    val googleSignOutFlow: () -> Unit = {
        authError = null
        signOutGoogle(
            credentialManager = credentialManager,
            scope = coroutineScope,
            onSignOutComplete = {
                currentUser = null
                verifiedVets = emptyList()
            },
        )
    }

    LaunchedEffect(Unit) {
        VetLinkNotificationHelper.ensureNotificationChannel(context)
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
            },
            onUnauthenticated = {},
            scope = coroutineScope,
        )
    }

    DisposableEffect(Unit) {
        val auth = runCatching { Firebase.auth }.getOrNull()
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth?.addAuthStateListener(listener)
        onDispose {
            auth?.removeAuthStateListener(listener)
            cancelLocationFetch?.invoke()
            cancelLocationFetch = null
        }
    }

    LaunchedEffect(currentUser?.uid) {
        val uid = currentUser?.uid
        if (uid == null) {
            verifiedVets = emptyList()
            ownRequests = emptyList()
        } else {
            val repo = runCatching { VetAvailabilityRepository(context) }.getOrNull()
            launch {
                repo?.observeVerifiedVets()
                    ?.catch { verifiedVets = emptyList() }
                    ?.collect { vets -> verifiedVets = vets }
            }
            launch {
                repo?.observeOwnRequests()
                    ?.catch { ownRequests = emptyList() }
                    ?.collect { reqs -> ownRequests = reqs }
            }
        }
    }

    val scheduleForLaterFlow: (String, String, String) -> Unit = { categoryId, region, description ->
        if (currentUser == null) {
            scheduleFeedback = context.getString(R.string.avail_schedule_preview)
        } else {
            isScheduling = true
            scheduleFeedback = null
            val detected = (locationState as? LocationUiState.Detected)?.result
            val center = VetLinkLocationHelper.supportedRegionCenters.firstOrNull { it.name == region }
                ?: VetLinkLocationHelper.supportedRegionCenters.first()
            val lat = detected?.latitude ?: center.latitude
            val lon = detected?.longitude ?: center.longitude
            val repoRegion = if (VetLinkLocationHelper.isAllRegions(region)) "الخرطوم" else region
            coroutineScope.launch {
                val repo = VetAvailabilityRepository(context)
                val result = repo.createServiceRequest(
                    region = repoRegion,
                    categoryId = categoryId,
                    description = description,
                    ownerLatitude = lat,
                    ownerLongitude = lon,
                    scheduledForTomorrow9Am = true,
                    serviceTier = selectedServiceTier,
                    quotedPriceSdg = selectedVetRecord?.priceForTier(selectedServiceTier)
                        ?: selectedServiceTier.defaultPriceSdg,
                )
                isScheduling = false
                scheduleFeedback = if (result.isSuccess) {
                    context.getString(R.string.avail_schedule_saved)
                } else {
                    context.getString(R.string.avail_sync_error)
                }
            }
        }
    }

    val emergencyDispatchFlow: () -> Unit = {
        emergencyFeedback = null
        val detected = (locationState as? LocationUiState.Detected)?.result
        val center = VetLinkLocationHelper.supportedRegionCenters.firstOrNull { it.name == selectedRegion }
            ?: VetLinkLocationHelper.supportedRegionCenters.first()
        val lat = detected?.latitude ?: center.latitude
        val lon = detected?.longitude ?: center.longitude
        if (currentUser == null) {
            emergencyFeedback = context.getString(R.string.emergency_sign_in_required)
        } else {
            val nearest = VetAvailabilityLogic.matchNearestEmergencyVet(lat, lon, verifiedVets)
            if (nearest == null) {
                emergencyFeedback = context.getString(R.string.emergency_no_vet_online)
            } else {
                val vet = nearest.vet
                val vetPrice = vet.priceForTier(VetServiceTier.EMERGENCY)
                selectedServiceTier = VetServiceTier.EMERGENCY
                selectedVetRecord = vet
                selectedVetName = vet.displayName
                emergencyDistanceKm = nearest.distanceKm
                isVetEnRouteConfirmed = false
                currentScreen = VetLinkScreen.ROUTE_TRACKING
                val repoRegion = if (VetLinkLocationHelper.isAllRegions(vet.region)) "الخرطوم" else vet.region
                coroutineScope.launch {
                    val result = runCatching {
                        VetAvailabilityRepository(context).createServiceRequest(
                            region = repoRegion,
                            categoryId = selectedCategoryId ?: "doctors",
                            description = "حالة طارئة عاجلة — استدعاء أقرب بيطري متصل (${vet.displayName})",
                            ownerLatitude = lat,
                            ownerLongitude = lon,
                            scheduledForTomorrow9Am = false,
                            assignedVetId = vet.id.ifBlank { vet.ownerUid },
                            serviceTier = VetServiceTier.EMERGENCY,
                            quotedPriceSdg = vetPrice,
                        )
                    }.getOrNull()
                    val createdId = result?.getOrNull()
                    if (createdId != null) {
                        activeRequestId = createdId
                        requestFeedback = context.getString(R.string.tracking_request_sent_msg)
                    }
                }
            }
        }
    }

    val sendRequestToSelectedVetFlow: () -> Unit = {
        val vet = selectedVetRecord
        if (currentUser == null) {
            requestFeedback = context.getString(R.string.tracking_sign_in_to_request)
        } else if (vet != null) {
            isCreatingRequest = true
            requestFeedback = null
            val detected = (locationState as? LocationUiState.Detected)?.result
            val center = VetLinkLocationHelper.supportedRegionCenters.firstOrNull { it.name == selectedRegion }
                ?: VetLinkLocationHelper.supportedRegionCenters.first()
            val lat = detected?.latitude ?: center.latitude
            val lon = detected?.longitude ?: center.longitude
            val repoRegion = if (VetLinkLocationHelper.isAllRegions(vet.region)) "الخرطوم" else vet.region
            coroutineScope.launch {
                val res = VetAvailabilityRepository(context).createServiceRequest(
                    region = repoRegion,
                    categoryId = selectedCategoryId ?: "doctors",
                    description = "طلب ${selectedServiceTier.arabicTitle} — ${vet.displayName}",
                    ownerLatitude = lat,
                    ownerLongitude = lon,
                    scheduledForTomorrow9Am = false,
                    assignedVetId = vet.id.ifBlank { vet.ownerUid },
                    serviceTier = selectedServiceTier,
                    quotedPriceSdg = vet.priceForTier(selectedServiceTier),
                )
                isCreatingRequest = false
                val createdId = res.getOrNull()
                if (createdId != null) {
                    activeRequestId = createdId
                    requestFeedback = context.getString(R.string.tracking_request_sent_msg)
                } else {
                    requestFeedback = context.getString(R.string.avail_sync_error)
                }
            }
        }
    }

    val startLocationLookup: () -> Unit = {
        cancelLocationFetch?.invoke()
        locationState = LocationUiState.Locating
        cancelLocationFetch = VetLinkLocationHelper.fetchCurrentLocation(
            context = context,
            onResult = { result ->
                cancelLocationFetch = null
                locationState = LocationUiState.Detected(result)
                selectedRegion = result.nearestRegion
                if (nearbyAlertsEnabled && VetLinkNotificationHelper.areNotificationsEnabled(context)) {
                    val regionLabel = if (result.isWithinCoverageArea) {
                        result.nearestRegion
                    } else {
                        "${result.closestCityName} (${VetLinkLocationHelper.formatDistanceKm(result.distanceToRegionKm)})"
                    }
                    VetLinkNotificationHelper.sendLocalAlertNotification(
                        context = context,
                        title = context.getString(R.string.notifications_region_title),
                        body = context.getString(R.string.notifications_region_body, regionLabel),
                        notificationId = VetLinkNotificationHelper.NOTIFICATION_ID_REGION_DETECTED,
                    )
                }
            },
            onError = { errorState ->
                cancelLocationFetch = null
                locationState = errorState
            },
        )
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            startLocationLookup()
        } else {
            locationState = LocationUiState.PermissionDenied
        }
    }

    val requestLocationFlow: () -> Unit = {
        if (VetLinkLocationHelper.hasLocationPermission(context)) {
            startLocationLookup()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION,
                ),
            )
        }
    }

    val enableAlertsAndNotify: () -> Unit = {
        if (!VetLinkNotificationHelper.areNotificationsEnabled(context)) {
            nearbyAlertsEnabled = false
            notificationStatus = NotificationUiStatus.SystemDisabled
        } else {
            nearbyAlertsEnabled = true
            notificationStatus = NotificationUiStatus.Enabled
            VetLinkNotificationHelper.sendLocalAlertNotification(
                context = context,
                title = context.getString(R.string.notifications_enabled_title),
                body = context.getString(R.string.notifications_enabled_body, selectedRegion),
                notificationId = VetLinkNotificationHelper.NOTIFICATION_ID_ALERTS_ENABLED,
            )
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            enableAlertsAndNotify()
        } else {
            nearbyAlertsEnabled = false
            notificationStatus = NotificationUiStatus.PermissionDenied
        }
    }

    val toggleAlertsFlow: (Boolean) -> Unit = { enabled ->
        if (!enabled) {
            nearbyAlertsEnabled = false
            notificationStatus = NotificationUiStatus.Off
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !VetLinkNotificationHelper.hasNotificationPermission(context)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            enableAlertsAndNotify()
        }
    }

    val sendTestNotificationFlow: () -> Unit = {
        val sent = VetLinkNotificationHelper.sendLocalAlertNotification(
            context = context,
            title = context.getString(R.string.notifications_test_title),
            body = context.getString(R.string.notifications_test_body, selectedRegion),
            notificationId = VetLinkNotificationHelper.NOTIFICATION_ID_TEST,
        )
        notificationStatus = if (sent) {
            NotificationUiStatus.TestSent
        } else if (!VetLinkNotificationHelper.hasNotificationPermission(context)) {
            nearbyAlertsEnabled = false
            NotificationUiStatus.PermissionDenied
        } else {
            nearbyAlertsEnabled = false
            NotificationUiStatus.SystemDisabled
        }
    }

    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    CompositionLocalProvider(
        LocalOpenPrivacyPolicy provides { currentScreen = VetLinkScreen.PRIVACY_POLICY },
    ) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = VetCanvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            VetLinkBottomNavBar(
                currentScreen = currentScreen,
                onNavigate = { target -> currentScreen = target },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            VetLinkTopChrome(
                showBack = currentScreen != VetLinkScreen.HOME,
                onBackClick = { currentScreen = VetLinkScreen.HOME },
                onBrandClick = { currentScreen = VetLinkScreen.HOME },
                onMenuClick = { menuSheetOpen = true },
                currentLanguage = currentLanguage,
                onToggleLanguage = onToggleLanguage,
                currentUser = currentUser,
                onAccountClick = { currentScreen = VetLinkScreen.ACCESS },
            )

            AnimatedContent(
                targetState = currentScreen,
                modifier = Modifier.weight(1f),
                transitionSpec = {
                    val forward = screenTransitionOrder(targetState) >= screenTransitionOrder(initialState)
                    val directionSign = when {
                        forward && !isRtl -> 1
                        forward && isRtl -> -1
                        !forward && !isRtl -> -1
                        else -> 1
                    }
                    val enterAnim = slideInHorizontally(
                        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
                        initialOffsetX = { fullWidth -> (fullWidth * 0.18f * directionSign).toInt() },
                    ) + fadeIn(
                        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                    ) + scaleIn(
                        initialScale = 0.985f,
                        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
                    )
                    val exitAnim = slideOutHorizontally(
                        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
                        targetOffsetX = { fullWidth -> (-fullWidth * 0.12f * directionSign).toInt() },
                    ) + fadeOut(
                        animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
                    )
                    (enterAnim togetherWith exitAnim).using(SizeTransform(clip = false))
                },
                label = "vetlink_screen_transition",
            ) { screen ->
                when (screen) {
                VetLinkScreen.HOME -> VetLinkHomeScreen(
                    selectedCategoryId = selectedCategoryId,
                    selectedRegion = selectedRegion,
                    animalScope = animalScope,
                    locationState = locationState,
                    nearbyAlertsEnabled = nearbyAlertsEnabled,
                    notificationStatus = notificationStatus,
                    onSelectCategory = { selectedCategoryId = it },
                    onSelectRegion = { selectedRegion = it },
                    onSelectScope = { animalScope = it },
                    onRequestLocation = requestLocationFlow,
                    onToggleAlerts = toggleAlertsFlow,
                    onSendTestNotification = sendTestNotificationFlow,
                    onOpenRouteTracking = { currentScreen = VetLinkScreen.ROUTE_TRACKING },
                    onSearchNow = { currentScreen = VetLinkScreen.DIRECTORY },
                    onOpenDirectory = { catId ->
                        selectedCategoryId = catId
                        currentScreen = VetLinkScreen.DIRECTORY
                    },
                    onOpenRequest = { currentScreen = VetLinkScreen.REQUEST },
                    onBrandClick = { currentScreen = VetLinkScreen.HOME },
                    modifier = Modifier.fillMaxSize(),
                    currentUser = currentUser,
                    isAuthLoading = isAuthLoading,
                    authError = authError,
                    onGoogleSignIn = googleSignInFlow,
                    onGoogleSignOut = googleSignOutFlow,
                    onOpenMyAnimals = { currentScreen = VetLinkScreen.MY_ANIMALS },
                )

                VetLinkScreen.DIRECTORY -> VetLinkDirectoryScreen(
                    selectedCategoryId = selectedCategoryId,
                    selectedRegion = selectedRegion,
                    searchQuery = searchQuery,
                    locationState = locationState,
                    nearbyAlertsEnabled = nearbyAlertsEnabled,
                    notificationStatus = notificationStatus,
                    verifiedVets = verifiedVets,
                    scheduleFeedback = scheduleFeedback,
                    isScheduling = isScheduling,
                    onSelectCategory = { selectedCategoryId = it },
                    onSelectRegion = { selectedRegion = it },
                    onSearchQueryChange = { searchQuery = it },
                    onRequestLocation = requestLocationFlow,
                    onToggleAlerts = toggleAlertsFlow,
                    onSendTestNotification = sendTestNotificationFlow,
                    onOpenRouteTracking = { currentScreen = VetLinkScreen.ROUTE_TRACKING },
                    onOpenRequest = { currentScreen = VetLinkScreen.REQUEST },
                    onOpenAccessProvider = {
                        accessRole = AccountRoleType.PROVIDER
                        currentScreen = VetLinkScreen.PROVIDER_VERIFICATION
                    },
                    onOpenVetAvailability = { currentScreen = VetLinkScreen.VET_AVAILABILITY },
                    onSelectVet = { vet ->
                        selectedVetRecord = vet
                        selectedVetName = vet.displayName
                        emergencyDistanceKm = null
                        activeRequestId = null
                        requestFeedback = null
                        isVetEnRouteConfirmed = false
                        currentScreen = VetLinkScreen.ROUTE_TRACKING
                    },
                    onScheduleLater = {
                        scheduleForLaterFlow(
                            selectedCategoryId ?: "doctors",
                            selectedRegion,
                            "طلب موعد بيطري مجدول لغدٍ الساعة 9:00 صباحًا",
                        )
                    },
                    onBack = { currentScreen = VetLinkScreen.HOME },
                    modifier = Modifier.fillMaxSize(),
                    selectedServiceTier = selectedServiceTier,
                    emergencyFeedback = emergencyFeedback,
                    onSelectServiceTier = { tier ->
                        selectedServiceTier = tier
                        emergencyFeedback = null
                    },
                    onEmergencyDispatch = emergencyDispatchFlow,
                )

                VetLinkScreen.REQUEST -> VetLinkRequestScreen(
                    initialCategoryId = selectedCategoryId,
                    initialRegion = selectedRegion,
                    scheduleFeedback = scheduleFeedback,
                    isScheduling = isScheduling,
                    onScheduleLater = scheduleForLaterFlow,
                    onBack = { currentScreen = VetLinkScreen.HOME },
                    modifier = Modifier.fillMaxSize(),
                    selectedServiceTier = selectedServiceTier,
                    emergencyFeedback = emergencyFeedback,
                    onSelectServiceTier = { tier ->
                        selectedServiceTier = tier
                        emergencyFeedback = null
                    },
                    onEmergencyDispatch = emergencyDispatchFlow,
                )

                VetLinkScreen.VET_AVAILABILITY -> VetAvailabilityScreen(
                    selectedRegion = selectedRegion,
                    locationState = locationState,
                    onBack = { currentScreen = VetLinkScreen.HOME },
                    modifier = Modifier.fillMaxSize(),
                )

                VetLinkScreen.ACCESS -> VetLinkAccessScreen(
                    initialRole = accessRole,
                    onOpenProviderVerification = { currentScreen = VetLinkScreen.PROVIDER_VERIFICATION },
                    onBack = { currentScreen = VetLinkScreen.HOME },
                    modifier = Modifier.fillMaxSize(),
                    onOpenMyAnimals = { currentScreen = VetLinkScreen.MY_ANIMALS },
                    onOpenReceiptsInbox = { currentScreen = VetLinkScreen.RECEIPTS_INBOX },
                    currentUser = currentUser,
                    isAuthLoading = isAuthLoading,
                    authError = authError,
                    onGoogleSignIn = googleSignInFlow,
                    onGoogleSignOut = googleSignOutFlow,
                )

                VetLinkScreen.MY_ANIMALS -> VetLinkAnimalProfileScreen(
                    suggestedVetName = selectedVetName,
                    onBack = { currentScreen = VetLinkScreen.HOME },
                    modifier = Modifier.fillMaxSize(),
                )

                VetLinkScreen.PROVIDER_VERIFICATION -> VetLinkProviderVerificationScreen(
                    initialRegion = selectedRegion,
                    onSubmittedForReview = { typeLabel, attachedCount ->
                        if (nearbyAlertsEnabled && VetLinkNotificationHelper.areNotificationsEnabled(context)) {
                            VetLinkNotificationHelper.sendLocalAlertNotification(
                                context = context,
                                title = context.getString(R.string.verify_notif_title),
                                body = context.getString(R.string.verify_notif_body, typeLabel, attachedCount),
                                notificationId = VetLinkNotificationHelper.NOTIFICATION_ID_TEST + 1,
                            )
                        }
                    },
                    onBack = { currentScreen = VetLinkScreen.HOME },
                    modifier = Modifier.fillMaxSize(),
                    currentUser = currentUser,
                    onOpenReceiptsInbox = { currentScreen = VetLinkScreen.RECEIPTS_INBOX },
                )

                VetLinkScreen.ROUTE_TRACKING -> VetLinkRouteTrackingScreen(
                    selectedRegion = selectedRegion,
                    locationState = locationState,
                    selectedVetName = selectedVetName,
                    isVetEnRouteConfirmed = isVetEnRouteConfirmed,
                    onConfirmVetEnRoute = { isVetEnRouteConfirmed = true },
                    onResetVetConfirmation = { isVetEnRouteConfirmed = false },
                    onOpenPayments = { currentScreen = VetLinkScreen.PAYMENTS },
                    onStageAlert = { stage, regionLabel, remainingDistText ->
                        if (nearbyAlertsEnabled && VetLinkNotificationHelper.areNotificationsEnabled(context)) {
                            val (title, body, id) = when (stage) {
                                ArrivalStage.APPROACHING -> Triple(
                                    context.getString(R.string.tracking_notif_approaching_title),
                                    context.getString(R.string.tracking_notif_approaching_body, regionLabel, remainingDistText),
                                    VetLinkNotificationHelper.NOTIFICATION_ID_TEST + 2,
                                )
                                ArrivalStage.ARRIVED -> Triple(
                                    context.getString(R.string.tracking_notif_arrived_title),
                                    context.getString(R.string.tracking_notif_arrived_body, regionLabel),
                                    VetLinkNotificationHelper.NOTIFICATION_ID_TEST + 3,
                                )
                                ArrivalStage.EN_ROUTE -> return@VetLinkRouteTrackingScreen
                            }
                            VetLinkNotificationHelper.sendLocalAlertNotification(
                                context = context,
                                title = title,
                                body = body,
                                notificationId = id,
                            )
                        }
                    },
                    onBack = { currentScreen = VetLinkScreen.HOME },
                    modifier = Modifier.fillMaxSize(),
                    selectedServiceTier = selectedServiceTier,
                    selectedVetRecord = selectedVetRecord,
                    emergencyDistanceKm = emergencyDistanceKm,
                    activeServiceRequest = activeServiceRequest,
                    isCreatingRequest = isCreatingRequest,
                    requestFeedback = requestFeedback,
                    onSendRequestToVet = sendRequestToSelectedVetFlow,
                )

                VetLinkScreen.PAYMENTS -> VetLinkPaymentsScreen(
                    isVetEnRouteConfirmed = isVetEnRouteConfirmed,
                    selectedVetName = selectedVetName,
                    onOpenDirectory = { currentScreen = VetLinkScreen.DIRECTORY },
                    onOpenRouteTracking = { currentScreen = VetLinkScreen.ROUTE_TRACKING },
                    onBack = { currentScreen = VetLinkScreen.HOME },
                    modifier = Modifier.fillMaxSize(),
                    selectedServiceTier = selectedServiceTier,
                    selectedVetRecord = selectedVetRecord,
                    activeServiceRequest = activeServiceRequest,
                    currentUser = currentUser,
                    onGoogleSignIn = googleSignInFlow,
                    onOpenReceiptsInbox = { currentScreen = VetLinkScreen.RECEIPTS_INBOX },
                )

                VetLinkScreen.RECEIPTS_INBOX -> VetLinkReceiptsInboxScreen(
                    currentUser = currentUser,
                    onGoogleSignIn = googleSignInFlow,
                    onBack = { currentScreen = VetLinkScreen.HOME },
                    modifier = Modifier.fillMaxSize(),
                )

                VetLinkScreen.PRIVACY_POLICY -> VetLinkPrivacyPolicyScreen(
                    onBack = { currentScreen = VetLinkScreen.HOME },
                    modifier = Modifier.fillMaxSize(),
                )
                }
            }
        }
    }
    }

    if (menuSheetOpen) {
        VetLinkNavigationSheet(
            currentScreen = currentScreen,
            isVetEnRouteConfirmed = isVetEnRouteConfirmed,
            onNavigate = { target -> currentScreen = target },
            onDismiss = { menuSheetOpen = false },
            currentUser = currentUser,
            isAuthLoading = isAuthLoading,
            authError = authError,
            onGoogleSignIn = googleSignInFlow,
            onGoogleSignOut = googleSignOutFlow,
        )
    }
}

private fun screenTransitionOrder(screen: VetLinkScreen): Int = when (screen) {
    VetLinkScreen.HOME -> 0
    VetLinkScreen.DIRECTORY -> 1
    VetLinkScreen.VET_AVAILABILITY -> 2
    VetLinkScreen.ROUTE_TRACKING -> 3
    VetLinkScreen.REQUEST -> 4
    VetLinkScreen.PAYMENTS -> 5
    VetLinkScreen.ACCESS -> 6
    VetLinkScreen.MY_ANIMALS -> 7
    VetLinkScreen.PROVIDER_VERIFICATION -> 8
    VetLinkScreen.RECEIPTS_INBOX -> 9
    VetLinkScreen.PRIVACY_POLICY -> 10
}

