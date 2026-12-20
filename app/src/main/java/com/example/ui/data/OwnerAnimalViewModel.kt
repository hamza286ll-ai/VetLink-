package com.example.ui.data

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class OwnerAnimalViewModel(
    private val repository: OwnerAnimalRepository,
) : ViewModel() {

    private val _selectedAnimalId = MutableStateFlow<String?>(null)
    val selectedAnimalId: StateFlow<String?> = _selectedAnimalId.asStateFlow()

    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    val animalsState: StateFlow<FirestoreUiState<List<OwnerAnimalRecord>>> =
        repository.observeOwnAnimals()
            .map<List<OwnerAnimalRecord>, FirestoreUiState<List<OwnerAnimalRecord>>> {
                FirestoreUiState.Success(it)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                emit(FirestoreUiState.Error(rootError.message ?: "تعذرت قراءة ملف الحيوانات."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = FirestoreUiState.Loading,
            )

    val checkupsState: StateFlow<FirestoreUiState<List<AnimalCheckupRecord>>> =
        _selectedAnimalId
            .flatMapLatest { id ->
                if (id.isNullOrBlank()) {
                    flowOf(FirestoreUiState.Success(emptyList()))
                } else {
                    repository.observeCheckupsForAnimal(id)
                        .map<List<AnimalCheckupRecord>, FirestoreUiState<List<AnimalCheckupRecord>>> {
                            FirestoreUiState.Success(it)
                        }
                        .catch { error ->
                            val firestoreError = generateSequence(error) { it.cause }
                                .filterIsInstance<FirebaseFirestoreException>()
                                .firstOrNull()
                            if (firestoreError == null && error is CancellationException) throw error
                            val rootError = firestoreError ?: error
                            emit(FirestoreUiState.Error(rootError.message ?: "تعذرت قراءة سجل الفحوصات."))
                        }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = FirestoreUiState.Success(emptyList()),
            )

    fun selectAnimal(animalId: String?) {
        _selectedAnimalId.value = animalId
        _actionMessage.value = null
    }

    fun addAnimal(
        name: String,
        species: String,
        breed: String,
        ageText: String,
        weightKg: Double,
        notes: String,
        onComplete: (Boolean) -> Unit,
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            _actionMessage.value = null
            val result = repository.addAnimal(
                name = name,
                species = species,
                breed = breed,
                ageText = ageText,
                weightKg = weightKg,
                notes = notes,
            )
            _isMutating.value = false
            if (result.isSuccess) {
                _actionMessage.value = "تم حفظ ملف الحيوان في حسابك الشخصي بنجاح."
                onComplete(true)
            } else {
                _actionMessage.value = "تعذر حفظ ملف الحيوان. تحقق من البيانات والاتصال وأعد المحاولة."
                onComplete(false)
            }
        }
    }

    fun deleteAnimal(animalId: String, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            _isMutating.value = true
            _actionMessage.value = null
            val result = repository.deleteAnimal(animalId)
            _isMutating.value = false
            if (result.isSuccess) {
                if (_selectedAnimalId.value == animalId) {
                    _selectedAnimalId.value = null
                }
                _actionMessage.value = "تم حذف ملف الحيوان."
                onComplete(true)
            } else {
                _actionMessage.value = "تعذر حذف ملف الحيوان الآن."
                onComplete(false)
            }
        }
    }

    fun addCheckup(
        animalId: String,
        serviceTier: VetServiceTier,
        vetName: String,
        findings: String,
        treatment: String,
        costSdg: Int,
        onComplete: (Boolean) -> Unit,
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            _actionMessage.value = null
            val result = repository.addCheckup(
                animalId = animalId,
                serviceTier = serviceTier,
                vetName = vetName,
                findings = findings,
                treatment = treatment,
                costSdg = costSdg,
            )
            _isMutating.value = false
            if (result.isSuccess) {
                _actionMessage.value = "تم حفظ الفحص داخل ملف الحيوان بنجاح."
                onComplete(true)
            } else {
                _actionMessage.value = "تعذر حفظ الفحص. تأكد من إدخال نتيجة الفحص (5 أحرف على الأقل)."
                onComplete(false)
            }
        }
    }

    fun clearMessage() {
        _actionMessage.value = null
    }
}
