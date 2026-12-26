package com.example.nav3recipes.modularmultiplestacks.feature.featureC.impl

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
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
import androidx.navigation3.runtime.NavKey
import com.example.nav3recipes.modularmultiplestacks.core.navigation.CustomEntryProviderInstaller
import com.example.nav3recipes.modularmultiplestacks.core.navigation.CustomTopLevelDestination
import com.example.nav3recipes.modularmultiplestacks.feature.featureC.api.CustomTabC
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent
import dagger.multibindings.IntoSet
import kotlinx.serialization.Serializable

/** Only this feature navigates here, so the key lives in `impl` rather than `api`. */
@Serializable
internal data class CustomFeatureCDetail(val id: Int) : NavKey

private const val DETAIL_COUNT = 3

@Module
@InstallIn(ActivityRetainedComponent::class)
object CustomFeatureCModule {

    @IntoSet
    @Provides
    fun provideTopLevelDestination(): CustomTopLevelDestination = CustomTopLevelDestination(
        key = CustomTabC,
        label = "Tab C",
        icon = Icons.Default.Settings,
        order = 2,
    )

    @IntoSet
    @Provides
    fun provideEntryProviderInstaller(): CustomEntryProviderInstaller = { navigator ->
        entry<CustomTabC> {
            CustomTabCScreen(
                onDetailClick = { id -> navigator.navigate(CustomFeatureCDetail(id)) },
            )
        }
        entry<CustomFeatureCDetail> { key ->
            CustomFeatureCDetailScreen(id = key.id)
        }
    }
}

/** Root screen of tab C: a list of feature C details. */
@Composable
private fun CustomTabCScreen(onDetailClick: (Int) -> Unit) {
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        items(DETAIL_COUNT) { index ->
            val id = index + 1
            ListItem(
                modifier = Modifier.clickable(onClick = dropUnlessResumed {
                    onDetailClick(id)
                }),
                headlineContent = { Text("Feature C detail $id") },
            )
        }
    }
}

@Composable
private fun CustomFeatureCDetailScreen(id: Int) {
    // Saved per entry, so switching tabs and coming back keeps both this screen and its state.
    var enabled by rememberSaveable { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        Text("Feature C detail $id", style = MaterialTheme.typography.headlineMedium)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Enabled")
            Switch(checked = enabled, onCheckedChange = { enabled = it })
        }
    }
}
