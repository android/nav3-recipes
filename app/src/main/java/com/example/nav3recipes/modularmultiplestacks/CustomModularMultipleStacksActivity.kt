package com.example.nav3recipes.modularmultiplestacks

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.scene.DialogSceneStrategy
import androidx.navigation3.ui.NavDisplay
import com.example.nav3recipes.modularmultiplestacks.core.navigation.CustomBottomSheetSceneStrategy
import com.example.nav3recipes.modularmultiplestacks.core.navigation.CustomEntryProviderInstaller
import com.example.nav3recipes.modularmultiplestacks.core.navigation.CustomNavigator
import com.example.nav3recipes.modularmultiplestacks.core.navigation.CustomTopLevelDestination
import com.example.nav3recipes.modularmultiplestacks.core.navigation.rememberCustomNavigationState
import com.example.nav3recipes.modularmultiplestacks.core.navigation.toEntries
import com.example.nav3recipes.modularmultiplestacks.feature.featureA.api.CustomTabA
import com.example.nav3recipes.ui.setEdgeToEdgeConfig
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class CustomModularMultipleStacksActivity : ComponentActivity() {

    @Inject
    lateinit var entryProviderInstallers: Set<@JvmSuppressWildcards CustomEntryProviderInstaller>

    @Inject
    lateinit var topLevelDestinations: Set<@JvmSuppressWildcards CustomTopLevelDestination>

    override fun onCreate(savedInstanceState: Bundle?) {
        setEdgeToEdgeConfig()
        super.onCreate(savedInstanceState)

        val navigationBarItems = topLevelDestinations.sortedBy { it.order }
        val topLevelKeys = navigationBarItems.map { it.key }.toSet()

        setContent {
            // The back stacks live in composition, saved with rememberNavBackStack, so they
            // survive configuration changes and process death.
            val navigationState = rememberCustomNavigationState(
                startKey = CustomTabA,
                topLevelKeys = topLevelKeys,
            )
            val navigator = remember(navigationState) { CustomNavigator(navigationState) }

            // One entryProvider for every feature, shared by every tab's back stack.
            val entryProvider = remember(navigator) {
                entryProvider<NavKey> {
                    entryProviderInstallers.forEach { install -> install(navigator) }
                }
            }

            // Overlay strategies for the whole app. Features opt an entry in through its metadata.
            val sceneStrategies = remember {
                listOf(DialogSceneStrategy<NavKey>(), CustomBottomSheetSceneStrategy<NavKey>())
            }

            Scaffold(
                bottomBar = {
                    NavigationBar {
                        navigationBarItems.forEach { destination ->
                            NavigationBarItem(
                                selected = destination.key == navigationState.currentTopLevelKey,
                                onClick = { navigator.navigate(destination.key) },
                                icon = { Icon(destination.icon, contentDescription = null) },
                                label = { Text(destination.label) },
                            )
                        }
                    }
                },
            ) { innerPadding ->
                NavDisplay(
                    entries = navigationState.toEntries(entryProvider),
                    sceneStrategies = sceneStrategies,
                    onBack = { navigator.goBack() },
                    modifier = Modifier.padding(innerPadding),
                )
            }
        }
    }
}
