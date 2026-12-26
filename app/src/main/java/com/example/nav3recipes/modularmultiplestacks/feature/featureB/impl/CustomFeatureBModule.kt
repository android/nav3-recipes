package com.example.nav3recipes.modularmultiplestacks.feature.featureB.impl

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.dropUnlessResumed
import com.example.nav3recipes.modularmultiplestacks.core.navigation.CustomEntryProviderInstaller
import com.example.nav3recipes.modularmultiplestacks.core.navigation.CustomTopLevelDestination
import com.example.nav3recipes.modularmultiplestacks.feature.featureB.api.CustomFeatureBDetail
import com.example.nav3recipes.modularmultiplestacks.feature.featureB.api.CustomTabB
import com.example.nav3recipes.modularmultiplestacks.feature.featureC.api.CustomTabC
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(ActivityRetainedComponent::class)
object CustomFeatureBModule {

    @IntoSet
    @Provides
    fun provideTopLevelDestination(): CustomTopLevelDestination = CustomTopLevelDestination(
        key = CustomTabB,
        label = "Tab B",
        icon = Icons.Default.Person,
        order = 1,
    )

    @IntoSet
    @Provides
    fun provideEntryProviderInstaller(): CustomEntryProviderInstaller = { navigator ->
        entry<CustomTabB> {
            CustomTabBScreen(
                // CustomTabC is a top level route from feature.featureC.api, so this switches to
                // tab C instead of pushing onto tab B.
                onOpenTabC = { navigator.navigate(CustomTabC) },
            )
        }
        entry<CustomFeatureBDetail> { key ->
            CustomFeatureBDetailScreen(id = key.id)
        }
    }
}

/** Root screen of tab B. */
@Composable
private fun CustomTabBScreen(onOpenTabC: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        Text("Tab B", style = MaterialTheme.typography.headlineMedium)
        Button(onClick = dropUnlessResumed(block = onOpenTabC)) {
            Text("Open tab C")
        }
    }
}

@Composable
private fun CustomFeatureBDetailScreen(id: Int) {
    // Saved per entry by the SaveableStateHolder decorator, so it survives tab switches.
    var selected by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        Text("Feature B detail $id", style = MaterialTheme.typography.headlineMedium)
        Text("Shown by feature.featureB.impl on the current tab's back stack")
        Button(onClick = { selected = !selected }) {
            Text(if (selected) "Selected" else "Select")
        }
    }
}
