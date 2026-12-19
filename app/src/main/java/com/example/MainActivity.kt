package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.example.ui.components.VetLinkNavigationSheet
import com.example.ui.components.VetLinkTopChrome
import com.example.ui.model.AccountRoleType
import com.example.ui.model.AnimalScopeFilter
import com.example.ui.model.VetLinkScreen
import com.example.ui.screens.VetLinkAccessScreen
import com.example.ui.screens.VetLinkDirectoryScreen
import com.example.ui.screens.VetLinkHomeScreen
import com.example.ui.screens.VetLinkRequestScreen
import com.example.ui.theme.VetLinkTheme
import com.example.ui.theme.VetNavy

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(VetNavy.toArgb()),
            navigationBarStyle = SystemBarStyle.light(Color.White.toArgb(), Color.White.toArgb()),
        )
        setContent {
            VetLinkTheme {
                VetLinkApp()
            }
        }
    }
}

@Composable
fun VetLinkApp() {
    var currentScreen by remember { mutableStateOf(VetLinkScreen.HOME) }
    var selectedCategoryId by remember { mutableStateOf<String?>(null) }
    var selectedRegion by remember { mutableStateOf("الخرطوم") }
    var animalScope by remember { mutableStateOf(AnimalScopeFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var accessRole by remember { mutableStateOf(AccountRoleType.OWNER) }
    var menuSheetOpen by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        VetLinkTopChrome(
            showBack = currentScreen != VetLinkScreen.HOME,
            onBackClick = { currentScreen = VetLinkScreen.HOME },
            onBrandClick = { currentScreen = VetLinkScreen.HOME },
            onMenuClick = { menuSheetOpen = true },
        )

        when (currentScreen) {
            VetLinkScreen.HOME -> VetLinkHomeScreen(
                selectedCategoryId = selectedCategoryId,
                selectedRegion = selectedRegion,
                animalScope = animalScope,
                onSelectCategory = { selectedCategoryId = it },
                onSelectRegion = { selectedRegion = it },
                onSelectScope = { animalScope = it },
                onSearchNow = { currentScreen = VetLinkScreen.DIRECTORY },
                onOpenDirectory = { catId ->
                    selectedCategoryId = catId
                    currentScreen = VetLinkScreen.DIRECTORY
                },
                onOpenRequest = { currentScreen = VetLinkScreen.REQUEST },
                onBrandClick = { currentScreen = VetLinkScreen.HOME },
                modifier = Modifier.weight(1f),
            )

            VetLinkScreen.DIRECTORY -> VetLinkDirectoryScreen(
                selectedCategoryId = selectedCategoryId,
                selectedRegion = selectedRegion,
                searchQuery = searchQuery,
                onSelectCategory = { selectedCategoryId = it },
                onSelectRegion = { selectedRegion = it },
                onSearchQueryChange = { searchQuery = it },
                onOpenRequest = { currentScreen = VetLinkScreen.REQUEST },
                onOpenAccessProvider = {
                    accessRole = AccountRoleType.PROVIDER
                    currentScreen = VetLinkScreen.ACCESS
                },
                onBack = { currentScreen = VetLinkScreen.HOME },
                modifier = Modifier.weight(1f),
            )

            VetLinkScreen.REQUEST -> VetLinkRequestScreen(
                initialCategoryId = selectedCategoryId,
                initialRegion = selectedRegion,
                onBack = { currentScreen = VetLinkScreen.HOME },
                modifier = Modifier.weight(1f),
            )

            VetLinkScreen.ACCESS -> VetLinkAccessScreen(
                initialRole = accessRole,
                onBack = { currentScreen = VetLinkScreen.HOME },
                modifier = Modifier.weight(1f),
            )
        }
    }

    if (menuSheetOpen) {
        VetLinkNavigationSheet(
            currentScreen = currentScreen,
            onNavigate = { target -> currentScreen = target },
            onDismiss = { menuSheetOpen = false },
        )
    }
}
