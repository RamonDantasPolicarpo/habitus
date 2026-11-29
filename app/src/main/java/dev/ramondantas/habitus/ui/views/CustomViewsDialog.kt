package dev.ramondantas.habitus.ui.views

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.ramondantas.habitus.domain.model.BuiltInView
import dev.ramondantas.habitus.domain.model.CustomView
import dev.ramondantas.habitus.domain.model.ViewCompletionMode

@Composable
fun ViewSwitcherDialog(
    activeViewId: String,
    activeCompletionMode: ViewCompletionMode,
    customViews: List<CustomView>,
    availableTags: Set<String> = emptySet(),
    onSelectBuiltInView: (BuiltInView) -> Unit,
    onSelectCustomView: (CustomView) -> Unit,
    onChangeCompletionMode: (ViewCompletionMode) -> Unit,
    onCreateCustomView: (name: String, filterTags: Set<String>, completionMode: ViewCompletionMode) -> Unit,
    onDeleteCustomView: ((String) -> Unit)? = null,
    onSetDefaultCustomView: ((String) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var showCreateForm by remember { mutableStateOf(false) }
    var newViewName by remember { mutableStateOf("") }
    var newTagsInput by remember { mutableStateOf("") }
    var selectedExistingTags by remember { mutableStateOf<Set<String>>(emptySet()) }
    var newViewCompletionMode by remember { mutableStateOf(ViewCompletionMode.ORDERED) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Views & Display") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SectionLabel("Built-in views")
                BuiltInView.entries.forEach { view ->
                    ViewOptionRow(
                        title = view.label,
                        subtitle = null,
                        selected = activeViewId == view.id,
                        onClick = {
                            onSelectBuiltInView(view)
                            onDismiss()
                        }
                    )
                }

                if (customViews.isNotEmpty()) {
                    HorizontalDivider()
                    SectionLabel("Custom views")
                    customViews.forEach { view ->
                        val subtitleParts = buildList {
                            if (view.filterTags.isNotEmpty()) {
                                add("Tags: ${view.filterTags.joinToString(", ")}")
                            }
                            if (view.isDefault) {
                                add("Default")
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ViewOptionRow(
                                modifier = Modifier.weight(1f),
                                title = view.name,
                                subtitle = subtitleParts.joinToString(" • ").ifEmpty { null },
                                selected = activeViewId == view.id,
                                onClick = {
                                    onSelectCustomView(view)
                                    onDismiss()
                                }
                            )
                            if (onSetDefaultCustomView != null && !view.isDefault) {
                                TextButton(onClick = { onSetDefaultCustomView(view.id) }) {
                                    Text("Default")
                                }
                            }
                            if (onDeleteCustomView != null) {
                                TextButton(onClick = { onDeleteCustomView(view.id) }) {
                                    Text("Delete", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()
                SectionLabel("Completed items")
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ViewCompletionMode.entries.forEach { mode ->
                        FilterChip(
                            selected = activeCompletionMode == mode,
                            onClick = { onChangeCompletionMode(mode) },
                            label = { Text(mode.label) }
                        )
                    }
                }

                HorizontalDivider()
                if (!showCreateForm) {
                    TextButton(onClick = { showCreateForm = true }) {
                        Text("+ New custom view")
                    }
                } else {
                    SectionLabel("New custom view")
                    OutlinedTextField(
                        value = newViewName,
                        onValueChange = { newViewName = it },
                        label = { Text("View name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (availableTags.isNotEmpty()) {
                        Text(
                            text = "Filter by tags",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            availableTags.sorted().forEach { tag ->
                                val isSelected = tag in selectedExistingTags
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        selectedExistingTags = if (isSelected) {
                                            selectedExistingTags - tag
                                        } else {
                                            selectedExistingTags + tag
                                        }
                                    },
                                    label = { Text(tag) }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = newTagsInput,
                        onValueChange = { newTagsInput = it },
                        label = { Text("Tags (comma-separated)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ViewCompletionMode.entries.forEach { mode ->
                            FilterChip(
                                selected = newViewCompletionMode == mode,
                                onClick = { newViewCompletionMode = mode },
                                label = { Text(mode.label) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showCreateForm = false }) {
                            Text("Cancel")
                        }
                        TextButton(
                            enabled = newViewName.isNotBlank(),
                            onClick = {
                                val typedTags = newTagsInput
                                    .split(",")
                                    .map { it.trim() }
                                    .filter { it.isNotEmpty() }
                                    .toSet()
                                onCreateCustomView(
                                    newViewName.trim(),
                                    selectedExistingTags + typedTags,
                                    newViewCompletionMode
                                )
                                newViewName = ""
                                newTagsInput = ""
                                selectedExistingTags = emptySet()
                                newViewCompletionMode = ViewCompletionMode.ORDERED
                                showCreateForm = false
                            }
                        ) {
                            Text("Create")
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun ViewOptionRow(
    title: String,
    subtitle: String?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick
        )
        Column(modifier = Modifier.padding(start = 4.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
