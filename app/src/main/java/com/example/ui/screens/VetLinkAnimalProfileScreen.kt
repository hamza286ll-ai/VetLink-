package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Save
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.ui.components.VetLinkFooter
import com.example.ui.components.VetResponsiveContainer
import com.example.ui.data.AnimalCheckupRecord
import com.example.ui.data.FirestoreUiState
import com.example.ui.data.OwnerAnimalRecord
import com.example.ui.data.OwnerAnimalRepository
import com.example.ui.data.OwnerAnimalViewModel
import com.example.ui.data.VetAvailabilityLogic
import com.example.ui.data.VetServiceTier
import com.example.ui.data.attemptAutoSignIn
import com.example.ui.data.onGoogleSignInClicked
import com.example.ui.data.signOutGoogle
import com.example.ui.data.vetAnimalSpeciesOptions
import com.example.ui.theme.VetCanvas
import com.example.ui.theme.VetCardBorder
import com.example.ui.theme.VetDivider
import com.example.ui.theme.VetError
import com.example.ui.theme.VetErrorBg
import com.example.ui.theme.VetMintBorder
import com.example.ui.theme.VetMintSoft
import com.example.ui.theme.VetNavy
import com.example.ui.theme.VetOliveTint
import com.example.ui.theme.VetPeachAccent
import com.example.ui.theme.VetPeachTint
import com.example.ui.theme.VetSurface
import com.example.ui.theme.VetTeal
import com.example.ui.theme.VetTealDeep
import com.example.ui.theme.VetTextMuted
import com.example.ui.theme.VetTextSecondary
import com.example.ui.util.LocalAppLanguage
import com.example.ui.util.VetLinkTextLocalizer
import com.example.ui.util.displayTitle
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

@Composable
fun VetLinkAnimalProfileScreen(
    suggestedVetName: String? = null,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(runCatching { Firebase.auth.currentUser }.getOrNull()) }
    var authError by remember { mutableStateOf<String?>(null) }
    var authLoading by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val auth = runCatching { Firebase.auth }.getOrNull()
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth?.addAuthStateListener(listener)
        onDispose { auth?.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = runCatching { Firebase.auth.currentUser }.getOrNull() },
                onUnauthenticated = {},
                scope = scope,
            )
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(VetCanvas)
            .testTag("animal_profile_screen"),
    ) {
        item {
            VetResponsiveContainer(modifier = Modifier.padding(vertical = 22.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        text = stringResource(R.string.animals_breadcrumb),
                        style = MaterialTheme.typography.labelMedium,
                        color = VetTextMuted,
                    )
                    Text(
                        text = stringResource(R.string.animals_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = VetNavy,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = stringResource(R.string.animals_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = VetTextSecondary,
                    )

                    val signedInUser = currentUser
                    if (signedInUser == null) {
                        OwnerAuthGateCard(
                            isLoading = authLoading,
                            errorMessage = authError,
                            onSignInClick = {
                                authError = null
                                authLoading = true
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = {
                                        authLoading = false
                                        currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
                                    },
                                    onAuthError = { msg ->
                                        authLoading = false
                                        authError = msg
                                    },
                                    scope = scope,
                                    onAuthCancelled = { authLoading = false },
                                )
                            },
                        )
                    } else {
                        val uid = signedInUser.uid
                        key(uid) {
                            val vm: OwnerAnimalViewModel = viewModel(
                                key = "owner_animals_$uid",
                                factory = viewModelFactory {
                                    initializer {
                                        OwnerAnimalViewModel(OwnerAnimalRepository(context))
                                    }
                                },
                            )
                            OwnerAnimalsBody(
                                ownerDisplayName = signedInUser.displayName ?: "صاحب حيوان",
                                suggestedVetName = suggestedVetName,
                                viewModel = vm,
                                onSignOut = {
                                    signOutGoogle(
                                        credentialManager = credentialManager,
                                        scope = scope,
                                        onSignOutComplete = { currentUser = null },
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }
        item { VetLinkFooter(onBrandClick = onBack) }
    }
}

@Composable
private fun OwnerAuthGateCard(
    isLoading: Boolean,
    errorMessage: String?,
    onSignInClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = VetSurface,
        border = BorderStroke(1.dp, VetCardBorder),
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(VetMintSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Pets,
                    contentDescription = null,
                    tint = VetTealDeep,
                    modifier = Modifier.size(28.dp),
                )
            }
            Text(
                text = stringResource(R.string.animals_sign_in_title),
                style = MaterialTheme.typography.titleLarge,
                color = VetNavy,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.animals_sign_in_body),
                style = MaterialTheme.typography.bodyMedium,
                color = VetTextSecondary,
                textAlign = TextAlign.Center,
            )
            if (errorMessage != null) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = VetError,
                    textAlign = TextAlign.Center,
                )
            }
            Button(
                onClick = onSignInClick,
                enabled = !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("animals_google_sign_in_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = VetTeal,
                    contentColor = Color.White,
                ),
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Text(stringResource(R.string.avail_sign_in_button), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun OwnerAnimalsBody(
    ownerDisplayName: String,
    suggestedVetName: String?,
    viewModel: OwnerAnimalViewModel,
    onSignOut: () -> Unit,
) {
    val animalsState by viewModel.animalsState.collectAsStateWithLifecycle()
    val selectedAnimalId by viewModel.selectedAnimalId.collectAsStateWithLifecycle()
    val checkupsState by viewModel.checkupsState.collectAsStateWithLifecycle()
    val isMutating by viewModel.isMutating.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()

    var showAddAnimalForm by remember { mutableStateOf(false) }

    // Owner badge strip
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = VetSurface,
        border = BorderStroke(1.dp, VetCardBorder),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Outlined.PersonOutline, contentDescription = null, tint = VetTealDeep, modifier = Modifier.size(20.dp))
                Text(
                    text = ownerDisplayName,
                    style = MaterialTheme.typography.titleSmall,
                    color = VetNavy,
                    fontWeight = FontWeight.Bold,
                )
            }
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier.heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, VetCardBorder),
            ) {
                Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, tint = VetNavy, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.avail_sign_out_button), color = VetNavy, style = MaterialTheme.typography.labelMedium)
            }
        }
    }

    if (actionMessage != null) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = VetMintSoft,
            border = BorderStroke(1.dp, VetMintBorder),
        ) {
            Text(
                text = actionMessage.orEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                style = MaterialTheme.typography.bodySmall,
                color = VetNavy,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }

    when (val state = animalsState) {
        FirestoreUiState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 32.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = VetTeal)
            }
        }

        is FirestoreUiState.Error -> {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = VetErrorBg,
                border = BorderStroke(1.dp, VetError.copy(alpha = 0.4f)),
            ) {
                Text(
                    text = stringResource(R.string.animals_sync_error),
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = VetError,
                )
            }
        }

        is FirestoreUiState.Success -> {
            val animals = state.data
            val selectedAnimal = animals.firstOrNull { it.id == selectedAnimalId }

            if (selectedAnimal != null) {
                AnimalDetailAndCheckupsSection(
                    animal = selectedAnimal,
                    checkupsState = checkupsState,
                    suggestedVetName = suggestedVetName,
                    isMutating = isMutating,
                    onBackToList = { viewModel.selectAnimal(null) },
                    onDeleteAnimal = { viewModel.deleteAnimal(selectedAnimal.id) {} },
                    onAddCheckup = { tier, vetName, findings, treatment, cost, onDone ->
                        viewModel.addCheckup(
                            animalId = selectedAnimal.id,
                            serviceTier = tier,
                            vetName = vetName,
                            findings = findings,
                            treatment = treatment,
                            costSdg = cost,
                            onComplete = onDone,
                        )
                    },
                )
            } else {
                Button(
                    onClick = { showAddAnimalForm = !showAddAnimalForm },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("add_animal_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = VetTeal, contentColor = Color.White),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.animals_add_button), fontWeight = FontWeight.Bold)
                }

                AnimatedVisibility(
                    visible = showAddAnimalForm,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    AddAnimalFormCard(
                        isSaving = isMutating,
                        onCancel = { showAddAnimalForm = false },
                        onSave = { name, species, breed, age, weight, notes ->
                            viewModel.addAnimal(name, species, breed, age, weight, notes) { ok ->
                                if (ok) showAddAnimalForm = false
                            }
                        },
                    )
                }

                if (animals.isEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = VetSurface,
                        border = BorderStroke(1.dp, VetCardBorder),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Outlined.Pets, contentDescription = null, tint = VetTeal, modifier = Modifier.size(40.dp))
                            Text(
                                text = stringResource(R.string.animals_empty_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = VetNavy,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = stringResource(R.string.animals_empty_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = VetTextSecondary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        animals.forEach { animal ->
                            AnimalSummaryCard(
                                animal = animal,
                                onClick = { viewModel.selectAnimal(animal.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddAnimalFormCard(
    isSaving: Boolean,
    onCancel: () -> Unit,
    onSave: (String, String, String, String, Double, String) -> Unit,
) {
    val isEnglish = LocalAppLanguage.current.isEnglish
    var name by remember { mutableStateOf("") }
    var species by remember { mutableStateOf(vetAnimalSpeciesOptions.first()) }
    var breed by remember { mutableStateOf("") }
    var ageText by remember { mutableStateOf("") }
    var weightText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    val canSave = !isSaving && name.trim().length >= 2

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("add_animal_form_card"),
        shape = RoundedCornerShape(22.dp),
        color = VetSurface,
        border = BorderStroke(1.dp, VetMintBorder),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(60) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("animal_name_input"),
                label = { Text(stringResource(R.string.animals_name_label)) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = VetTeal,
                    unfocusedBorderColor = VetCardBorder,
                    focusedContainerColor = VetCanvas,
                    unfocusedContainerColor = VetCanvas,
                ),
            )

            Text(
                text = stringResource(R.string.animals_species_label),
                style = MaterialTheme.typography.labelMedium,
                color = VetTextSecondary,
                fontWeight = FontWeight.SemiBold,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(vetAnimalSpeciesOptions) { option ->
                    val selected = species == option
                    Surface(
                        onClick = { species = option },
                        modifier = Modifier.heightIn(min = 48.dp),
                        shape = RoundedCornerShape(50),
                        color = if (selected) VetMintSoft else VetCanvas,
                        border = BorderStroke(1.dp, if (selected) VetTeal else VetCardBorder),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = VetLinkTextLocalizer.species(option, isEnglish),
                                style = MaterialTheme.typography.labelMedium,
                                color = VetNavy,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = breed,
                    onValueChange = { breed = it.take(60) },
                    modifier = Modifier.weight(1f),
                    label = { Text(stringResource(R.string.animals_breed_label)) },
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
                    value = ageText,
                    onValueChange = { ageText = it.take(30) },
                    modifier = Modifier.weight(1f),
                    label = { Text(stringResource(R.string.animals_age_label)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = VetTeal,
                        unfocusedBorderColor = VetCardBorder,
                        focusedContainerColor = VetCanvas,
                        unfocusedContainerColor = VetCanvas,
                    ),
                )
            }

            OutlinedTextField(
                value = weightText,
                onValueChange = { weightText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(8) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.animals_weight_label)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = VetTeal,
                    unfocusedBorderColor = VetCardBorder,
                    focusedContainerColor = VetCanvas,
                    unfocusedContainerColor = VetCanvas,
                ),
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(500) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.animals_notes_label)) },
                minLines = 2,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = VetTeal,
                    unfocusedBorderColor = VetCardBorder,
                    focusedContainerColor = VetCanvas,
                    unfocusedContainerColor = VetCanvas,
                ),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = {
                        onSave(
                            name,
                            species,
                            breed,
                            ageText,
                            weightText.toDoubleOrNull() ?: 0.0,
                            notes,
                        )
                    },
                    enabled = canSave,
                    modifier = Modifier
                        .weight(1.3f)
                        .heightIn(min = 48.dp)
                        .testTag("save_animal_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = VetTeal, contentColor = Color.White),
                ) {
                    Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.animals_save_button), fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier
                        .weight(0.7f)
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, VetCardBorder),
                ) {
                    Text(stringResource(R.string.animals_cancel), color = VetNavy)
                }
            }
        }
    }
}

@Composable
private fun AnimalSummaryCard(
    animal: OwnerAnimalRecord,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("animal_card_${animal.id}"),
        shape = RoundedCornerShape(20.dp),
        color = VetSurface,
        border = BorderStroke(1.dp, VetCardBorder),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(VetMintSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Pets, contentDescription = null, tint = VetTealDeep, modifier = Modifier.size(24.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = animal.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = VetNavy,
                    fontWeight = FontWeight.ExtraBold,
                )
                val isEnglish = LocalAppLanguage.current.isEnglish
                val details = listOfNotNull(
                    animal.species.takeIf { it.isNotBlank() }?.let { VetLinkTextLocalizer.species(it, isEnglish) },
                    animal.breed.takeIf { it.isNotBlank() },
                    animal.ageText.takeIf { it.isNotBlank() },
                    animal.weightKg.takeIf { it > 0.0 }?.let { if (isEnglish) "$it kg" else "$it كجم" },
                ).joinToString(" · ")
                Text(
                    text = details,
                    style = MaterialTheme.typography.bodySmall,
                    color = VetTextSecondary,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                contentDescription = null,
                tint = VetTeal,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun AnimalDetailAndCheckupsSection(
    animal: OwnerAnimalRecord,
    checkupsState: FirestoreUiState<List<AnimalCheckupRecord>>,
    suggestedVetName: String?,
    isMutating: Boolean,
    onBackToList: () -> Unit,
    onDeleteAnimal: () -> Unit,
    onAddCheckup: (VetServiceTier, String, String, String, Int, (Boolean) -> Unit) -> Unit,
) {
    val isEnglish = LocalAppLanguage.current.isEnglish
    var showCheckupForm by remember { mutableStateOf(false) }

    OutlinedButton(
        onClick = onBackToList,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("animals_back_to_list_button"),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, VetCardBorder),
    ) {
        Text(stringResource(R.string.animals_back_to_list), color = VetNavy, fontWeight = FontWeight.Bold)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = VetSurface,
        border = BorderStroke(1.dp, VetMintBorder),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = animal.name,
                        style = MaterialTheme.typography.headlineSmall,
                        color = VetNavy,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = VetLinkTextLocalizer.species(animal.species, isEnglish) +
                            (if (animal.breed.isNotBlank()) " · ${animal.breed}" else ""),
                        style = MaterialTheme.typography.bodySmall,
                        color = VetTextSecondary,
                    )
                }
                IconButton(
                    onClick = onDeleteAnimal,
                    enabled = !isMutating,
                    modifier = Modifier.testTag("delete_animal_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.animals_delete_button),
                        tint = VetError,
                    )
                }
            }
            if (animal.ageText.isNotBlank() || animal.weightKg > 0.0) {
                Text(
                    text = listOfNotNull(
                        animal.ageText.takeIf { it.isNotBlank() }?.let { if (isEnglish) "Age: $it" else "العمر: $it" },
                        animal.weightKg.takeIf { it > 0.0 }?.let { if (isEnglish) "Weight: $it kg" else "الوزن: $it كجم" },
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.labelMedium,
                    color = VetTealDeep,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            if (animal.notes.isNotBlank()) {
                Text(
                    text = animal.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = VetTextSecondary,
                )
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.checkups_title),
            style = MaterialTheme.typography.titleMedium,
            color = VetNavy,
            fontWeight = FontWeight.ExtraBold,
        )
        if (checkupsState is FirestoreUiState.Success) {
            Surface(shape = RoundedCornerShape(50), color = VetMintSoft) {
                Text(
                    text = stringResource(R.string.checkups_count_badge, checkupsState.data.size),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = VetTealDeep,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }

    Button(
        onClick = { showCheckupForm = !showCheckupForm },
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("add_checkup_button"),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = VetTeal, contentColor = Color.White),
    ) {
        Icon(Icons.Outlined.MedicalServices, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(stringResource(R.string.checkups_add_button), fontWeight = FontWeight.Bold)
    }

    AnimatedVisibility(
        visible = showCheckupForm,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
    ) {
        AddCheckupFormCard(
            suggestedVetName = suggestedVetName,
            isSaving = isMutating,
            onCancel = { showCheckupForm = false },
            onSave = { tier, vetName, findings, treatment, cost ->
                onAddCheckup(tier, vetName, findings, treatment, cost) { ok ->
                    if (ok) showCheckupForm = false
                }
            },
        )
    }

    when (checkupsState) {
        FirestoreUiState.Loading -> {
            Box(modifier = Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = VetTeal)
            }
        }
        is FirestoreUiState.Error -> {
            Text(stringResource(R.string.animals_sync_error), color = VetError, style = MaterialTheme.typography.bodySmall)
        }
        is FirestoreUiState.Success -> {
            if (checkupsState.data.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = VetSurface,
                    border = BorderStroke(1.dp, VetCardBorder),
                ) {
                    Text(
                        text = stringResource(R.string.checkups_empty),
                        modifier = Modifier.padding(18.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = VetTextSecondary,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    checkupsState.data.forEach { checkup ->
                        CheckupHistoryCard(checkup = checkup)
                    }
                }
            }
        }
    }
}

@Composable
private fun AddCheckupFormCard(
    suggestedVetName: String?,
    isSaving: Boolean,
    onCancel: () -> Unit,
    onSave: (VetServiceTier, String, String, String, Int) -> Unit,
) {
    val isEnglish = LocalAppLanguage.current.isEnglish
    var selectedTier by remember { mutableStateOf(VetServiceTier.CONSULTATION) }
    var vetName by remember { mutableStateOf(suggestedVetName.orEmpty()) }
    var findings by remember { mutableStateOf("") }
    var treatment by remember { mutableStateOf("") }
    var costText by remember { mutableStateOf(VetServiceTier.CONSULTATION.defaultPriceSdg.toString()) }
    val canSave = !isSaving && findings.trim().length >= 5

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("add_checkup_form_card"),
        shape = RoundedCornerShape(20.dp),
        color = VetSurface,
        border = BorderStroke(1.dp, VetMintBorder),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(VetServiceTier.entries) { tier ->
                    val selected = selectedTier == tier
                    Surface(
                        onClick = {
                            selectedTier = tier
                            costText = tier.defaultPriceSdg.toString()
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                        shape = RoundedCornerShape(50),
                        color = if (selected) VetMintSoft else VetCanvas,
                        border = BorderStroke(1.dp, if (selected) VetTeal else VetCardBorder),
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = tier.displayTitle(isEnglish),
                                style = MaterialTheme.typography.labelMedium,
                                color = VetNavy,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = vetName,
                onValueChange = { vetName = it.take(80) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.checkups_vet_label)) },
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
                value = findings,
                onValueChange = { findings = it.take(500) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("checkup_findings_input"),
                label = { Text(stringResource(R.string.checkups_findings_label)) },
                minLines = 2,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = VetTeal,
                    unfocusedBorderColor = VetCardBorder,
                    focusedContainerColor = VetCanvas,
                    unfocusedContainerColor = VetCanvas,
                ),
            )
            OutlinedTextField(
                value = treatment,
                onValueChange = { treatment = it.take(300) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.checkups_treatment_label)) },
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
                value = costText,
                onValueChange = { costText = it.filter(Char::isDigit).take(6) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.checkups_cost_label)) },
                suffix = { Text(if (isEnglish) "SDG" else "ج.س", color = VetTextSecondary) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = VetTeal,
                    unfocusedBorderColor = VetCardBorder,
                    focusedContainerColor = VetCanvas,
                    unfocusedContainerColor = VetCanvas,
                ),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        onSave(
                            selectedTier,
                            vetName,
                            findings,
                            treatment,
                            costText.toIntOrNull() ?: selectedTier.defaultPriceSdg,
                        )
                    },
                    enabled = canSave,
                    modifier = Modifier
                        .weight(1.3f)
                        .heightIn(min = 48.dp)
                        .testTag("save_checkup_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = VetTeal, contentColor = Color.White),
                ) {
                    Text(stringResource(R.string.checkups_save_button), fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier
                        .weight(0.7f)
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, VetCardBorder),
                ) {
                    Text(stringResource(R.string.animals_cancel), color = VetNavy)
                }
            }
        }
    }
}

@Composable
private fun CheckupHistoryCard(checkup: AnimalCheckupRecord) {
    val isEnglish = LocalAppLanguage.current.isEnglish
    val tierBg = when (checkup.tier) {
        VetServiceTier.CONSULTATION -> VetMintSoft
        VetServiceTier.ROUTINE -> VetPeachTint
        VetServiceTier.EMERGENCY -> VetErrorBg
    }
    val tierFg = when (checkup.tier) {
        VetServiceTier.CONSULTATION -> VetTealDeep
        VetServiceTier.ROUTINE -> VetPeachAccent
        VetServiceTier.EMERGENCY -> VetError
    }
    val examBadgeLabel = if (isEnglish && (checkup.examTypeLabel.isBlank() || checkup.examTypeLabel == checkup.tier.arabicTitle)) {
        checkup.tier.displayTitle(true)
    } else {
        checkup.examTypeLabel.ifBlank { checkup.tier.displayTitle(isEnglish) }
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = VetSurface,
        border = BorderStroke(1.dp, VetCardBorder),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(shape = RoundedCornerShape(50), color = tierBg) {
                    Text(
                        text = examBadgeLabel,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = tierFg,
                        fontWeight = FontWeight.Bold,
                    )
                }
                if (checkup.checkupDateLabel.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Outlined.CalendarToday, contentDescription = null, tint = VetTextMuted, modifier = Modifier.size(13.dp))
                        Text(checkup.checkupDateLabel, style = MaterialTheme.typography.labelSmall, color = VetTextMuted)
                    }
                }
            }
            Text(checkup.findings, style = MaterialTheme.typography.bodyMedium, color = VetNavy, fontWeight = FontWeight.Medium)
            if (checkup.treatment.isNotBlank()) {
                val treatmentPrefix = if (isEnglish) "Treatment / Recommendation: " else "التوصية / العلاج: "
                Text(
                    text = "$treatmentPrefix${checkup.treatment}",
                    style = MaterialTheme.typography.bodySmall,
                    color = VetTextSecondary,
                )
            }
            HorizontalDivider(color = VetDivider)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = checkup.vetName.ifBlank { if (isEnglish) "Veterinarian" else "طبيب بيطري" },
                    style = MaterialTheme.typography.labelSmall,
                    color = VetTextSecondary,
                )
                Surface(shape = RoundedCornerShape(50), color = VetOliveTint) {
                    Text(
                        text = VetLinkTextLocalizer.sdg(checkup.costSdg.toInt(), isEnglish),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = VetNavy,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}
