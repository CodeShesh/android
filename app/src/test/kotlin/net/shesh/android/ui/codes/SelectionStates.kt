package net.shesh.android.ui.codes

import net.shesh.android.R
import net.shesh.android.core.Phone

val SELECTION_ACTIONS_FOR_ONE_CODE: List<Int> = listOf(
    R.string.menu_copy_code,
    R.string.menu_edit,
    R.string.codes_bulk_folders,
    R.string.codes_bulk_phones,
    R.string.codes_bulk_delete,
)

fun CodesUiState.selectingOnly(label: String, phones: List<Phone> = emptyList()): CodesUiState {
    val row = rows.single { it.code.label == label }
    return copy(selecting = true, selected = setOf(row.code.id), selectedCode = row, phones = phones)
}
