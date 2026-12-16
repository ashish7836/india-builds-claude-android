package com.indiabuilds.atlas.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.indiabuilds.atlas.data.AtlasViewModel
import com.indiabuilds.atlas.data.Status

@Composable
fun MoreScreen(vm: AtlasViewModel) {
    val atlas = vm.atlas
    val dark = vm.darkOverride ?: true
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Dark theme", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Switch between dark and light", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = dark, onCheckedChange = { vm.darkOverride = it })
                }
            }
        }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp)) {
                    Text("What is inside", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${fmt(atlas.items.size)} entries from both atlases, merged with duplicate names removed: " +
                            "${atlas.items.count { it.path != null }} route corridors, ${atlas.programmes.size} national " +
                            "programmes, ${atlas.partners.size} global deals and ${vm.places.size} searchable places.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp)) {
                    Text("Reading the map", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Marker fill shows the sector and the outer ring shows the status. Numbered circles are " +
                            "clusters: tap to zoom in. Solid route lines are operating, long dashes are under " +
                            "construction and dots are proposed. Pinch or double-tap to zoom, drag to pan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Status.values().forEach { StatusPill(it) }
                    }
                }
            }
        }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp)) {
                    Text("About", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Data is bundled offline and reflects the source atlases as of ${atlas.asOf}. " +
                            "Statuses, figures and dates can change; verify with official sources before relying on them.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        }
    }
}
