package eu.kanade.tachiyomi.ui.library

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.ui.library.LibraryViewModel.ScopeFilter
import tachiyomi.domain.library.repository.ReadingStatus
import tachiyomi.domain.library.repository.Subcategory
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource

private val ReadingStatus.label
    get() = when (this) {
        ReadingStatus.READING -> MR.strings.org_reading
        ReadingStatus.WAITING -> MR.strings.org_waiting
        ReadingStatus.PLANNED -> MR.strings.org_planned
        ReadingStatus.COMPLETED -> MR.strings.org_completed
        ReadingStatus.DROPPED -> MR.strings.org_dropped
    }

@Composable
internal fun OrganizationBar(state: LibraryViewModel.State, viewModel: LibraryViewModel) {
    val category = state.activeCategory ?: return
    val data = state.organization
    val filter = data.filter
    val editing = state.selectionMode
    val groups = data.groups.filter { it.categoryId == category.id }
    val canGroup = !category.isSystemCategory && state.selection.all {
        category.id in state.libraryData.favoritesById[it]?.libraryManga?.categories.orEmpty()
    }
    var creating by remember(category.id) { mutableStateOf(false) }
    var deleting by remember(category.id) { mutableStateOf<Subcategory?>(null) }
    key(editing) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (editing) {
                Text(stringResource(MR.strings.org_assign), style = MaterialTheme.typography.labelLarge)
            } else {
                FilterChip(
                    selected = state.global,
                    onClick = { viewModel.setScope(ScopeFilter(!state.global, filter.status)) },
                    label = { Text(stringResource(MR.strings.org_global)) },
                )
                FilterChip(
                    selected = filter.status == null && filter.group == null,
                    onClick = { viewModel.setScope(ScopeFilter(state.global)) },
                    label = { Text(stringResource(MR.strings.org_all)) },
                )
            }
            ReadingStatus.entries.forEach { status ->
                FilterChip(
                    selected = if (editing) {
                        state.selection.all { data.statuses[it] == status }
                    } else {
                        filter.status ==
                            status
                    },
                    onClick = {
                        if (editing) {
                            viewModel.assignStatus(status)
                        } else {
                            viewModel.setScope(ScopeFilter(state.global, status.takeUnless { filter.status == it }))
                        }
                    },
                    label = { Text(stringResource(status.label)) },
                )
            }
            if (editing) {
                TextButton(onClick = { viewModel.assignStatus(null) }) {
                    Text(stringResource(MR.strings.org_unset))
                }
            }
            if (canGroup) {
                groups.forEach { group ->
                    val assigned = editing && state.selection.all { it in data.members[group.id].orEmpty() }
                    FilterChip(
                        selected = if (editing) assigned else filter.group == group,
                        onClick = {
                            if (editing) {
                                viewModel.assignGroup(group, !assigned)
                            } else {
                                viewModel.setScope(ScopeFilter(group = group.takeUnless { filter.group == it }))
                            }
                        },
                        label = {
                            val prefix = if (!editing) {
                                ""
                            } else if (assigned) {
                                "− "
                            } else {
                                "+ "
                            }
                            Text(prefix + group.name)
                        },
                    )
                }
                if (!editing) {
                    TextButton(onClick = { creating = true }) { Text("+ " + stringResource(MR.strings.org_new)) }
                    filter.group?.let { group ->
                        TextButton(onClick = { deleting = group }) { Text(stringResource(MR.strings.org_delete)) }
                    }
                }
            }
        }
    }
    if (creating) {
        var name by remember { mutableStateOf("") }
        val reserved = ReadingStatus.entries.map { stringResource(it.label) } +
            listOf(stringResource(MR.strings.org_global), stringResource(MR.strings.org_all))
        val valid = name.isNotBlank() && (reserved + groups.map { it.name }).none { it.equals(name.trim(), true) }
        AlertDialog(
            onDismissRequest = { creating = false },
            title = { Text(stringResource(MR.strings.org_new)) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    isError = name.isNotBlank() && !valid,
                    label = { Text(stringResource(MR.strings.org_name)) },
                )
            },
            confirmButton = {
                TextButton(enabled = valid, onClick = {
                    viewModel.createGroup(category.id, name.trim())
                    creating = false
                }) { Text(stringResource(MR.strings.org_create)) }
            },
            dismissButton = {
                TextButton(onClick = { creating = false }) { Text(stringResource(MR.strings.org_cancel)) }
            },
        )
    }
    deleting?.let { group ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(group.name) },
            text = { Text(stringResource(MR.strings.org_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteGroup(group)
                    deleting = null
                }) { Text(stringResource(MR.strings.org_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) { Text(stringResource(MR.strings.org_cancel)) }
            },
        )
    }
}
