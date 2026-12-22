package com.example.ui.data

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface FirestoreUiState<out T> {
    data object Loading : FirestoreUiState<Nothing>
    data class Success<T>(val data: T) : FirestoreUiState<T>
    data class Error(val message: String) : FirestoreUiState<Nothing>
}

class VetAvailabilityViewModel(
    private val repository: VetAvailabilityRepository,
    private val defaultRegion: String,
    private val defaultDisplayName: String,
    private val defaultLat: Double,
    private val defaultLon: Double,
) : ViewModel() {

    private val _selectedTimerMode = MutableStateFlow(AutoOffTimerMode.MANUAL)
    val selectedTimerMode: StateFlow<AutoOffTimerMode> = _selectedTimerMode.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    val vetProfileState: StateFlow<FirestoreUiState<VetProfileRecord?>> =
        repository.observeOwnVetProfile()
            .map<VetProfileRecord?, FirestoreUiState<VetProfileRecord?>> { FirestoreUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                emit(FirestoreUiState.Error(rootError.message ?: "تعذرت قراءة حالة التوفر."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = FirestoreUiState.Loading,
            )

    val verifiedVetsState: StateFlow<FirestoreUiState<List<VetProfileRecord>>> =
        repository.observeVerifiedVets()
            .map<List<VetProfileRecord>, FirestoreUiState<List<VetProfileRecord>>> { FirestoreUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                emit(FirestoreUiState.Error(rootError.message ?: "تعذرت قراءة قائمة الأطباء."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = FirestoreUiState.Loading,
            )

    val incomingRequestsState: StateFlow<FirestoreUiState<List<ServiceRequestRecord>>> =
        repository.observeAssignedRequests()
            .map<List<ServiceRequestRecord>, FirestoreUiState<List<ServiceRequestRecord>>> { FirestoreUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                emit(FirestoreUiState.Error(rootError.message ?: "تعذرت قراءة الطلبات الواردة."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = FirestoreUiState.Loading,
            )

    init {
        viewModelScope.launch {
            repository.ensureOwnVetProfile(
                displayName = defaultDisplayName,
                region = defaultRegion,
                specialty = "طب بيطري عام",
                latitude = defaultLat,
                longitude = defaultLon,
            )
        }
        // Periodic heartbeat every 5 minutes while vet stays online and app is active.
        viewModelScope.launch {
            while (true) {
                delay(5 * 60 * 1000L)
                val current = (vetProfileState.value as? FirestoreUiState.Success)?.data
                if (current != null && current.isAvailable && current.presenceStatus == VetPresenceStatus.AVAILABLE) {
                    val autoOff = current.autoOffAt?.toDate()?.time
                    if (autoOff != null && System.currentTimeMillis() >= autoOff) {
                        repository.setAvailability(
                            available = false,
                            timerMode = AutoOffTimerMode.MANUAL,
                            elapsedSecondsToAdd = 300L,
                            currentOnlineSeconds = current.onlineSecondsToday,
                        )
                    } else {
                        repository.sendHeartbeat(onlineSecondsToday = current.onlineSecondsToday + 300L)
                    }
                }
            }
        }
    }

    fun selectTimerMode(mode: AutoOffTimerMode) {
        _selectedTimerMode.value = mode
        val current = (vetProfileState.value as? FirestoreUiState.Success)?.data ?: return
        if (current.isAvailable && current.presenceStatus == VetPresenceStatus.AVAILABLE) {
            toggleAvailability(true, current)
        }
    }

    fun toggleAvailability(targetAvailable: Boolean, current: VetProfileRecord?) {
        viewModelScope.launch {
            _isMutating.value = true
            _actionMessage.value = null
            repository.ensureOwnVetProfile(
                displayName = defaultDisplayName,
                region = defaultRegion,
                specialty = "طب بيطري عام",
                latitude = defaultLat,
                longitude = defaultLon,
            )
            val result = repository.setAvailability(
                available = targetAvailable,
                timerMode = if (targetAvailable) _selectedTimerMode.value else AutoOffTimerMode.MANUAL,
                currentOnlineSeconds = current?.onlineSecondsToday ?: 0L,
            )
            _isMutating.value = false
            _actionMessage.value = if (result.isSuccess) {
                if (targetAvailable) "تم تفعيل التوفر — يمكنك الآن استقبال الطلبات." else "أنت غير متصل الآن."
            } else {
                "تعذر تحديث حالة التوفر الآن. تحقق من الاتصال وأعد المحاولة."
            }
        }
    }

    fun toggleConsultationBusy(current: VetProfileRecord) {
        viewModelScope.launch {
            _isMutating.value = true
            _actionMessage.value = null
            val enteringBusy = current.presenceStatus != VetPresenceStatus.BUSY
            val result = repository.setConsultationBusyState(
                inConsultation = enteringBusy,
                currentStatus = current.presenceStatus,
                savedPreviousStatus = VetPresenceStatus.fromWire(current.previousStatus),
            )
            _isMutating.value = false
            _actionMessage.value = if (result.isSuccess) {
                if (enteringBusy) {
                    "تم تحويل حالتك إلى مشغول في حالة."
                } else {
                    "اكتملت الحالة وتمت استعادة حالتك السابقة."
                }
            } else {
                "تعذر تحديث حالة التوفر الآن."
            }
        }
    }

    fun scheduleForTomorrow9Am(
        region: String,
        categoryId: String,
        description: String,
        ownerLat: Double,
        ownerLon: Double,
        onComplete: (Boolean) -> Unit,
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.createServiceRequest(
                region = region,
                categoryId = categoryId,
                description = description.ifBlank { "حجز فحص بيطري لغدٍ الساعة 9:00 صباحًا" },
                ownerLatitude = ownerLat,
                ownerLongitude = ownerLon,
                scheduledForTomorrow9Am = true,
            )
            _isMutating.value = false
            onComplete(result.isSuccess)
        }
    }

    fun savePayoutAndPricing(
        payoutAccountNumber: String,
        payoutBankOrWallet: String,
        payoutAccountHolder: String,
        offersRoutine: Boolean,
        offersEmergency: Boolean,
        routinePriceSdg: Int,
        emergencyPriceSdg: Int,
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            _actionMessage.value = null
            repository.ensureOwnVetProfile(
                displayName = defaultDisplayName,
                region = defaultRegion,
                specialty = "طب بيطري عام",
                latitude = defaultLat,
                longitude = defaultLon,
            )
            val result = repository.updatePayoutAndPricing(
                payoutAccountNumber = payoutAccountNumber,
                payoutBankOrWallet = payoutBankOrWallet,
                payoutAccountHolder = payoutAccountHolder,
                offersRoutine = offersRoutine,
                offersEmergency = offersEmergency,
                routinePriceSdg = routinePriceSdg,
                emergencyPriceSdg = emergencyPriceSdg,
            )
            _isMutating.value = false
            _actionMessage.value = if (result.isSuccess) {
                "تم حفظ بيانات الحساب البنكي وأسعار الخدمات بنجاح."
            } else {
                "تعذر حفظ البيانات حاليًا. تحقق من الاتصال وأعد المحاولة."
            }
        }
    }

    fun confirmArrivalAndSendPrice(
        requestId: String,
        serviceTier: VetServiceTier,
        finalPriceSdg: Int,
        vetPriceNote: String,
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            _actionMessage.value = null
            val result = repository.confirmEnRouteAndSendPrice(
                requestId = requestId,
                serviceTier = serviceTier,
                finalPriceSdg = finalPriceSdg,
                vetPriceNote = vetPriceNote,
            )
            _isMutating.value = false
            _actionMessage.value = if (result.isSuccess) {
                "تم تأكيد قدومك وإرسال السعر (${VetAvailabilityLogic.formatSdg(finalPriceSdg)}) للعميل."
            } else {
                "تعذر إرسال السعر وتأكيد القدوم حاليًا. تحقق من الاتصال وأعد المحاولة."
            }
        }
    }

    fun completeAssignedRequest(requestId: String) {
        viewModelScope.launch {
            _isMutating.value = true
            _actionMessage.value = null
            val result = repository.markRequestCompleted(requestId)
            _isMutating.value = false
            _actionMessage.value = if (result.isSuccess) {
                "تم إنهاء الطلب وتحديث حالته إلى مكتمل."
            } else {
                "تعذر تحديث حالة الطلب حاليًا."
            }
        }
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }
}
