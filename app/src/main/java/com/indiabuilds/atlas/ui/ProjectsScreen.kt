package com.indiabuilds.atlas.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.indiabuilds.atlas.data.AtlasViewModel
import com.indiabuilds.atlas.data.KIND_LABELS
import com.indiabuilds.atlas.data.Project
import com.indiabuilds.atlas.data.Status

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ProjectsScreen(vm: AtlasViewModel, onOpen: (Project) -> Unit) {
    val list = vm.filtered
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        stickyHeader {
            Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background.copy(alpha = 0.97f)).padding(bottom = 8.dp)) {
                OutlinedTextField(
                    value = vm.query,
                    onValueChange = { vm.query = it },
                    singleLine = true,
                    placeholder = { Text("Search projects, states, sectors") },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    trailingIcon = {
                        if (vm.query.isNotEmpty()) IconButton(onClick = { vm.query = "" }) {
                            Icon(Icons.Default.Close, "Clear")
                        }
                    },
                    shape = RoundedCornerShape(50),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedBorderColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                )
            }
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(Status.values().toList()) { s ->
                    FilterPill(s.label, s in vm.statuses, s.color) { vm.toggleStatus(s) }
                }
            }
        }
        if (vm.atlas.kinds.isNotEmpty()) item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(vm.atlas.kinds) { k ->
                    FilterPill(KIND_LABELS[k] ?: k, k in vm.kinds) { vm.toggleKind(k) }
                }
            }
        }
        item {
            Text(
                "${fmt(list.size)} of ${fmt(vm.atlas.items.size)} projects" +
                    (vm.area?.let { "  ·  within ${vm.radiusKm} km of ${it.name}" } ?: ""),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
        if (list.isEmpty()) item { EmptyNote("No projects match. Try clearing a filter.") }
        itemsIndexed(list, key = { _, p -> p.id }) { i, p -> ProjectCard(vm, p, onOpen, index = i) }
    }
}
