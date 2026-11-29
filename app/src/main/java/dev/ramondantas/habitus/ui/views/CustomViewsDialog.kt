package dev.ramondantas.habitus.ui.views

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.ramondantas.habitus.domain.model.BuiltInView
import dev.ramondantas.habitus.domain.model.CustomView
import dev.ramondantas.habitus.domain.model.ViewCompletionMode
import dev.ramondantas.habitus.ui.theme.LocalHabitusStrings
import dev.ramondantas.habitus.ui.theme.builtInViewLabel
import dev.ramondantas.habitus.ui.theme.viewCompletionModeLabel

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
    val strings = LocalHabitusStrings.current
    var showCreateForm by remember { mutableStateOf(false) }
    var newViewName by remember { mutableStateOf("") }
    var newTagsInput by remember { mutableStateOf("") }
    var selectedExistingTags by remember { mutableStateOf<Set<String>>(emptySet()) }
    var newViewCompletionMode by remember { mutableStateOf(ViewCompletionMode.ORDERED) }
    var pendingDeleteViewId by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.viewsAndDisplay) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SectionLabel(strings.builtInViews)
                BuiltInView.entries.forEach { view ->
                    ViewOptionRow(
                        title = strings.builtInViewLabel(view),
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
                    SectionLabel(strings.customViews)
                    customViews.forEach { view ->
                        val subtitleParts = buildList {
                            if (view.filterTags.isNotEmpty()) {
                                add("${strings.tagsPrefix}: ${view.filterTags.joinToString(", ")}")
                            }
                            if (view.isDefault) {
                                add(strings.defaultLabel)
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
                                    Text(strings.defaultLabel)
                                }
                            }
                            if (onDeleteCustomView != null) {
                                TextButton(onClick = { pendingDeleteViewId = view.id }) {
                                    Text(strings.delete, color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()
                SectionLabel(strings.completedItems)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ViewCompletionMode.entries.forEach { mode ->
                        FilterChip(
                            selected = activeCompletionMode == mode,
                            onClick = { onChangeCompletionMode(mode) },
                            label = { Text(strings.viewCompletionModeLabel(mode)) }
                        )
                    }
                }

                HorizontalDivider()
                if (!showCreateForm) {
                    TextButton(onClick = { showCreateForm = true }) {
                        Text(strings.addCustomViewButton)
                    }
                } else {
                    SectionLabel(strings.newCustomView)
                    OutlinedTextField(
                        value = newViewName,
                        onValueChange = { newViewName = it },
                        label = { Text(strings.viewNameLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (availableTags.isNotEmpty()) {
                        Text(
                            text = strings.filterByTags,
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
                        label = { Text(strings.tagsCommaSeparated) },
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
                                label = { Text(strings.viewCompletionModeLabel(mode)) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showCreateForm = false }) {
                            Text(strings.cancel)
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
                            Text(strings.create)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.close)
            }
        }
    )

    pendingDeleteViewId?.let { viewId ->
        AlertDialog(
            onDismissRequest = { pendingDeleteViewId = null },
            title = { Text(strings.confirmDeleteViewTitle) },
            text = { Text(strings.confirmDeleteViewMessage) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeleteViewId = null
                        onDeleteCustomView?.invoke(viewId)
                    }
                ) {
                    Text(strings.delete, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteViewId = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }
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
            .clip(RoundedCornerShape(8.dp))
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
