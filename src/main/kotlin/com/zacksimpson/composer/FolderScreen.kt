package com.zacksimpson.composer

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightBottomBar
import com.thelightphone.sdk.ui.LightIcons
import com.thelightphone.sdk.ui.LightTopBar
import com.thelightphone.sdk.ui.LightTopBarCenter
import com.thelightphone.sdk.ui.gridUnitsAsDp

// result is true to carry on back to the notes list
class FolderScreen(
    private val sealedActivity: SealedLightActivity,
    private val folderId: String,
) : ComposerScreen<Boolean>(sealedActivity) {

    private var selected by mutableStateOf<Set<String>?>(null)
    private val scrollState = ScrollState(0)

    @Composable
    override fun ColumnScope.Body(data: ComposerData) {
        val folder = data.folders.find { it.id == folderId } ?: return
        val notes = data.notes.filter { it.folderId == folderId }

        LightTopBar(
            leftButton = backButton { goBack() },
            center = LightTopBarCenter.Text(folder.name),
            modifier = Modifier.padding(bottom = 1f.gridUnitsAsDp()),
        )

        if (notes.isEmpty()) {
            EmptyMessage("no notes in this folder")
        } else {
            NoteList(
                data = data,
                notes = notes,
                selected = selected,
                scrollState = scrollState,
                vibrator = sealedActivity.vibrator,
                onClick = { id ->
                    val current = selected
                    if (current != null) {
                        selected = current.toggle(id)
                    } else {
                        navigateTo(screenFactory = { EditorScreen(it, id) })
                    }
                },
                onHold = { id -> if (selected == null) selected = setOf(id) },
            )
        }

        val current = selected
        if (current == null) {
            LightBottomBar(
                items = listOf(
                    LightBarButton.LightIcon(
                        icon = LightIcons.SETTINGS,
                        onClick = { navigateTo(screenFactory = { SettingsScreen(it) }) },
                        contentDescription = "Settings",
                    ),
                    LightBarButton.Text(text = "NOTES", onClick = { goBack(true) }),
                    LightBarButton.LightIcon(
                        icon = LightIcons.COMPOSE_MESSAGE,
                        onClick = {
                            val id = repository.addNote(folderId)
                            navigateTo(screenFactory = { EditorScreen(it, id, autoFocus = true) })
                        },
                        contentDescription = "New note",
                    ),
                ),
            )
        } else {
            LightBottomBar(
                items = listOf(
                    if (current.isEmpty()) null else LightBarButton.Text(text = "DELETE", onClick = {
                        navigateTo<Boolean>(screenFactory = {
                            ConfirmScreen(
                                it,
                                deleteNotesTitle(data, current),
                                deleteNotesMessage(current.size),
                            )
                        }) {
                            repository.deleteNotes(current)
                            selected = null
                        }
                    }),
                    LightBarButton.LightIcon(icon = LightIcons.CLOSE, onClick = { selected = null }),
                    if (current.isEmpty()) null else LightBarButton.Text(text = "REMOVE", onClick = {
                        repository.moveNotes(current, null)
                        selected = null
                    }),
                ),
            )
        }
    }
}
