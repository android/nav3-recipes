package com.example.nav3recipes.modularmultiplestacks.feature.featureA.impl

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.dropUnlessResumed

/** Root screen of tab A: a list of feature A details. */
@Composable
internal fun CustomTabAScreen(
    visitedIds: List<Int>,
    onDetailClick: (Int) -> Unit,
    onOpenDialog: () -> Unit,
) {
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        item {
            TextButton(
                onClick = dropUnlessResumed(block = onOpenDialog),
                enabled = visitedIds.isNotEmpty(),
                modifier = Modifier.padding(horizontal = 4.dp),
            ) {
                Text("Open dialog")
            }
        }
        items(10) { index ->
            val id = index + 1
            ListItem(
                modifier = Modifier.clickable(onClick = dropUnlessResumed {
                    onDetailClick(id)
                }),
                headlineContent = { Text("Feature A detail $id") },
                supportingContent = { Text(if (id in visitedIds) "Visited" else "Not visited") },
            )
        }
    }
}

@Composable
internal fun CustomFeatureADetailScreen(
    id: Int,
    visitedCount: Int,
    count: Int,
    onIncrement: () -> Unit,
    onOpenFeatureBDetail: () -> Unit,
    onOpenBottomSheet: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        Text("Feature A detail $id", style = MaterialTheme.typography.headlineMedium)
        Text("Details visited in tab A: $visitedCount")
        Button(onClick = onIncrement) {
            Text("Counter: $count")
        }
        OutlinedButton(onClick = dropUnlessResumed(block = onOpenFeatureBDetail)) {
            Text("Open feature B detail")
        }
        OutlinedButton(onClick = dropUnlessResumed(block = onOpenBottomSheet)) {
            Text("Open bottom sheet")
        }
    }
}

/** Content of the dialog entry. The dialog window itself comes from `DialogSceneStrategy`. */
@Composable
internal fun CustomFeatureADialogContent(
    visitedCount: Int,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        tonalElevation = 6.dp,
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Clear visited details?", style = MaterialTheme.typography.headlineSmall)
            Text("Details visited in tab A: $visitedCount")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                TextButton(onClick = onCancel) { Text("Cancel") }
                TextButton(onClick = onConfirm) { Text("Confirm") }
            }
        }
    }
}

/** Content of the bottom sheet entry. The sheet itself comes from `CustomBottomSheetSceneStrategy`. */
@Composable
internal fun CustomFeatureABottomSheetContent(
    id: Int,
    isVisited: Boolean,
    onToggleVisited: () -> Unit,
    onOpenFeatureBDetail: () -> Unit,
) {
    val colors = ListItemDefaults.colors(containerColor = Color.Transparent)

    Column(modifier = Modifier.padding(bottom = 16.dp)) {
        Text(
            text = "Bottom sheet for feature A detail $id",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        ListItem(
            modifier = Modifier.clickable(onClick = onToggleVisited),
            headlineContent = { Text(if (isVisited) "Mark as not visited" else "Mark as visited") },
            colors = colors,
        )
        ListItem(
            modifier = Modifier.clickable(onClick = onOpenFeatureBDetail),
            headlineContent = { Text("Open feature B detail") },
            colors = colors,
        )
    }
}
