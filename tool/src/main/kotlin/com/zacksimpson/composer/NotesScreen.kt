package com.zacksimpson.composer

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.thelightphone.sdk.InitialScreen
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightBottomBar
import com.thelightphone.sdk.ui.LightIcons
import com.thelightphone.sdk.ui.gridUnitsAsDp

@InitialScreen
class NotesScreen(private val sealedActivity: SealedLightActivity) :
    ComposerScreen<Unit>(sealedActivity) {

    private var selected by mutableStateOf<Set<String>?>(null)
    private val scrollState = ScrollState(0)

    @Composable
    override fun ColumnScope.Body(data: ComposerData) {
        Spacer(Modifier.height(1f.gridUnitsAsDp()))

        NoteList(
            data = data,
            notes = data.notes,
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

        val current = selected
        if (current == null) {
            LightBottomBar(
                items = listOf(
                    settingsButton(),
                    LightBarButton.Text(text = "FOLDERS", onClick = {
                        navigateTo(screenFactory = { FoldersScreen(it) })
                    }),
                    newNoteButton(),
                ),
            )
        } else {
            LightBottomBar(
                items = listOf(
                    if (current.isEmpty()) null else LightBarButton.Text(text = "MOVE", onClick = {
                        navigateTo<Boolean>(screenFactory = { FolderPickScreen(it, current) }) {
                            selected = null
                        }
                    }),
                    LightBarButton.LightIcon(icon = LightIcons.CLOSE, onClick = { selected = null }),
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
                ),
            )
        }
    }

    private fun settingsButton() = LightBarButton.LightIcon(
        icon = LightIcons.SETTINGS,
        onClick = { navigateTo(screenFactory = { SettingsScreen(it) }) },
        contentDescription = "Settings",
    )

    private fun newNoteButton() = LightBarButton.LightIcon(
        icon = LightIcons.COMPOSE_MESSAGE,
        onClick = {
            val id = repository.addNote()
            navigateTo(screenFactory = { EditorScreen(it, id, autoFocus = true) })
        },
        contentDescription = "New note",
    )
}
