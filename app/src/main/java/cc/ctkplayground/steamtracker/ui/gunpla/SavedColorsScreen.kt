package cc.ctkplayground.steamtracker.ui.gunpla

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import cc.ctkplayground.steamtracker.R
import cc.ctkplayground.steamtracker.data.GunplaSavedColor
import cc.ctkplayground.steamtracker.ui.components.CtkPanel
import cc.ctkplayground.steamtracker.ui.components.CtkPanelPadding
import cc.ctkplayground.steamtracker.ui.components.ErrorText
import cc.ctkplayground.steamtracker.ui.components.LoadingBox
import cc.ctkplayground.steamtracker.ui.theme.CtkTheme
import cc.ctkplayground.steamtracker.ui.theme.CtkTypography

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedColorsScreen(
    state: SavedColorsUiState,
    onBack: () -> Unit,
    onAdd: (String, String) -> Unit,
    onEdit: (Int?) -> Unit,
    onUpdate: (Int, String, String) -> Unit,
    onDelete: (Int) -> Unit,
    bottomBar: @Composable () -> Unit = {},
) {
    val colors = CtkTheme.colors
    var draftName by remember { mutableStateOf("") }
    var draftHex by remember { mutableStateOf("#B8B8B8") }

    Scaffold(
        containerColor = colors.bg,
        bottomBar = bottomBar,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(R.string.saved_colors_title),
                        style = CtkTypography.titleLarge,
                        color = colors.ink,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.bg,
                    titleContentColor = colors.ink,
                    navigationIconContentColor = colors.ink,
                ),
            )
        },
    ) { padding ->
        if (state.loading && state.colors.isEmpty()) {
            LoadingBox(Modifier.padding(padding))
            return@Scaffold
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stringResource(R.string.saved_colors_hint), style = CtkTypography.bodyMedium, color = colors.mist)

            CtkPanel(padding = CtkPanelPadding.Md) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        stringResource(R.string.saved_colors_add),
                        style = CtkTypography.titleMedium,
                        color = colors.ink,
                    )
                    OutlinedTextField(
                        value = draftName,
                        onValueChange = { draftName = it },
                        label = { Text(stringResource(R.string.saved_colors_name)) },
                        placeholder = { Text(stringResource(R.string.gunpla_color_custom_hint)) },
                        singleLine = true,
                        enabled = !state.busy,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    HsvColorEditor(
                        hex = draftHex,
                        enabled = !state.busy,
                        onHexChange = { draftHex = it },
                    )
                    Button(
                        onClick = {
                            onAdd(draftName.trim(), draftHex)
                            draftName = ""
                        },
                        enabled = !state.busy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.saved_colors_add))
                    }
                }
            }

            state.error?.let { ErrorText(it) }

            if (!state.loading && state.colors.isEmpty()) {
                Text(stringResource(R.string.saved_colors_empty), color = colors.mist, style = CtkTypography.bodyMedium)
            }

            state.colors.forEach { color ->
                SavedColorRow(
                    color = color,
                    editing = state.editingId == color.id,
                    busy = state.busy,
                    onEdit = onEdit,
                    onUpdate = onUpdate,
                    onDelete = onDelete,
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun SavedColorRow(
    color: GunplaSavedColor,
    editing: Boolean,
    busy: Boolean,
    onEdit: (Int?) -> Unit,
    onUpdate: (Int, String, String) -> Unit,
    onDelete: (Int) -> Unit,
) {
    val colors = CtkTheme.colors
    var nameDraft by remember(color.id, color.name, editing) { mutableStateOf(color.name) }
    var hexDraft by remember(color.id, color.hex, editing) { mutableStateOf(color.hex) }

    CtkPanel(padding = CtkPanelPadding.Md) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(Color(customSwatchArgb(color.hex)))
                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                )
                Text(color.name, Modifier.weight(1f), color = colors.ink, style = CtkTypography.titleMedium)
                if (!editing) {
                    TextButton(onClick = { onEdit(color.id) }, enabled = !busy) {
                        Text(stringResource(R.string.saved_colors_edit))
                    }
                }
            }

            if (editing) {
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it },
                    label = { Text(stringResource(R.string.saved_colors_name)) },
                    singleLine = true,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                )
                HsvColorEditor(
                    hex = hexDraft,
                    enabled = !busy,
                    onHexChange = { hexDraft = it },
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onUpdate(color.id, nameDraft.trim(), hexDraft) },
                        enabled = !busy,
                    ) {
                        Text(stringResource(R.string.action_save))
                    }
                    TextButton(onClick = { onEdit(null) }, enabled = !busy) {
                        Text(stringResource(R.string.action_cancel))
                    }
                    OutlinedButton(onClick = { onDelete(color.id) }, enabled = !busy) {
                        Text(stringResource(R.string.action_delete))
                    }
                }
            }
        }
    }
}
