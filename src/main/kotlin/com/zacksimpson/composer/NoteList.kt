package com.zacksimpson.composer

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.thelightphone.sdk.LightVibrator
import com.thelightphone.sdk.ui.LightIcon
import com.thelightphone.sdk.ui.LightIcons
import com.thelightphone.sdk.ui.LightScrollView
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.gridUnitsAsDp

// selected is null outside of edit mode
@Composable
fun ColumnScope.NoteList(
    data: ComposerData,
    notes: List<Note>,
    selected: Set<String>?,
    scrollState: ScrollState,
    vibrator: LightVibrator,
    onClick: (String) -> Unit,
    onHold: (String) -> Unit,
) {
    LightScrollView(
        scrollState = scrollState,
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .padding(start = 1.6f.gridUnitsAsDp()),
    ) {
        data.sorted(notes).forEach { note ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .lightHoldable(vibrator, onClick = { onClick(note.id) }, onHold = { onHold(note.id) })
                    .padding(vertical = 0.8f.gridUnitsAsDp()),
            ) {
                if (selected != null) {
                    val checked = note.id in selected
                    LightIcon(
                        icon = if (checked) LightIcons.SELECT_ON else LightIcons.SELECT_OFF,
                        size = 1.5f,
                        contentDescription = if (checked) "Selected" else "Not selected",
                        modifier = Modifier.padding(
                            top = 0.35f.gridUnitsAsDp(),
                            end = 0.85f.gridUnitsAsDp(),
                        ),
                    )
                }
                Column {
                    LightText(
                        text = displayTitle(note.title, note.body),
                        variant = LightTextVariant.Copy,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        modifier = Modifier.padding(top = 0.22f.gridUnitsAsDp()),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LightIcon(
                            icon = LightIcons.PENCIL,
                            size = 0.925f,
                            contentDescription = null,
                            modifier = Modifier.padding(end = 0.35f.gridUnitsAsDp()),
                        )
                        LightText(
                            text = formatDate(data.sortDate(note)),
                            variant = LightTextVariant.Detail,
                        )
                    }
                }
            }
        }
    }
}

fun Set<String>.toggle(id: String) = if (id in this) this - id else this + id

fun deleteNotesTitle(data: ComposerData, ids: Set<String>): String {
    val only = ids.singleOrNull()?.let { data.note(it) }
    return if (only != null) displayTitle(only.title, only.body) else "${ids.size} Notes"
}

fun deleteNotesMessage(count: Int) =
    if (count == 1) "Are you sure you'd like to delete this note?"
    else "Are you sure you'd like to delete these $count notes?"
