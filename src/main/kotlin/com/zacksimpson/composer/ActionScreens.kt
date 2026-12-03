package com.zacksimpson.composer

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.textentry.LightTextEditResult
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightBottomBar
import com.thelightphone.sdk.ui.LightScrollView
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.LightTopBar
import com.thelightphone.sdk.ui.LightTopBarCenter
import com.thelightphone.sdk.ui.gridUnitsAsDp
import com.thelightphone.sdk.ui.lightClickable

@Composable
private fun ColumnScope.ActionList(onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    LightTopBar(
        leftButton = backButton(onBack),
        modifier = Modifier.padding(bottom = 1f.gridUnitsAsDp()),
    )
    LightScrollView(
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth(),
        content = content,
    )
}

// result is true when the note was deleted
class NoteActionsScreen(
    sealedActivity: SealedLightActivity,
    private val noteId: String,
) : ComposerScreen<Boolean>(sealedActivity) {

    @Composable
    override fun ColumnScope.Body(data: ComposerData) {
        val note = data.note(noteId) ?: return

        ActionList(onBack = { goBack() }) {
            ActionRow("Rename") {
                editText(title = "Edit Note Title", text = note.title.orEmpty(), singleLine = true) { result ->
                    if (result is LightTextEditResult.Submitted && result.text.isNotBlank()) {
                        repository.renameNote(noteId, result.text.trim())
                        goBack(false)
                    }
                }
            }
            if (note.folderId == null) {
                ActionRow("Move to Folder") {
                    navigateTo<Boolean>(screenFactory = { FolderPickScreen(it, setOf(noteId)) }) {
                        goBack(false)
                    }
                }
            } else {
                ActionRow("Remove from Folder") {
                    repository.moveNotes(setOf(noteId), null)
                    goBack(false)
                }
            }
            ActionRow("Delete") {
                navigateTo<Boolean>(screenFactory = {
                    ConfirmScreen(it, displayTitle(note.title, note.body), deleteNotesMessage(1))
                }) {
                    repository.deleteNotes(setOf(noteId))
                    goBack(true)
                }
            }
        }
    }
}

// result is true when reordering was picked
class FolderActionsScreen(
    sealedActivity: SealedLightActivity,
    private val folderId: String,
) : ComposerScreen<Boolean>(sealedActivity) {

    @Composable
    override fun ColumnScope.Body(data: ComposerData) {
        val folder = data.folders.find { it.id == folderId } ?: return

        ActionList(onBack = { goBack() }) {
            ActionRow("Rename") {
                editText(title = "Rename", text = folder.name, singleLine = true) { result ->
                    if (result is LightTextEditResult.Submitted && result.text.isNotBlank()) {
                        repository.renameFolder(folderId, result.text.trim())
                        goBack(false)
                    }
                }
            }
            ActionRow("Reorder Folders") { goBack(true) }
            ActionRow("Delete") {
                navigateTo<Boolean>(screenFactory = {
                    ConfirmScreen(it, folder.name, "Are you sure you'd like to delete this folder?")
                }) {
                    repository.deleteFolder(folderId)
                    goBack(false)
                }
            }
        }
    }
}

// only returns a result when a folder was picked
class FolderPickScreen(
    sealedActivity: SealedLightActivity,
    private val noteIds: Set<String>,
) : ComposerScreen<Boolean>(sealedActivity) {

    @Composable
    override fun ColumnScope.Body(data: ComposerData) {
        LightTopBar(
            leftButton = backButton { goBack() },
            center = LightTopBarCenter.Text("Move to Folder"),
            modifier = Modifier.padding(bottom = 0.25f.gridUnitsAsDp()),
        )

        if (data.folders.isEmpty()) {
            EmptyMessage("no folders yet")
            return
        }

        LightScrollView(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(start = 1f.gridUnitsAsDp()),
        ) {
            data.sortedFolders.forEach { folder ->
                LightText(
                    text = folder.name,
                    variant = LightTextVariant.Copy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .lightClickable {
                            repository.moveNotes(noteIds, folder.id)
                            goBack(true)
                        }
                        .padding(bottom = 1f.gridUnitsAsDp()),
                )
            }
        }
    }
}

// only returns a result when confirmed
class ConfirmScreen(
    sealedActivity: SealedLightActivity,
    private val title: String,
    private val message: String,
) : ComposerScreen<Boolean>(sealedActivity) {

    @Composable
    override fun ColumnScope.Body(data: ComposerData) {
        LightTopBar(
            leftButton = backButton { goBack() },
            center = LightTopBarCenter.Text(title),
            modifier = Modifier.padding(bottom = 1f.gridUnitsAsDp()),
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 1f.gridUnitsAsDp()),
            contentAlignment = Alignment.Center,
        ) {
            LightText(
                text = message,
                variant = LightTextVariant.Copy,
                align = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        LightBottomBar(
            items = listOf(LightBarButton.Text(text = "CONFIRM", onClick = { goBack(true) })),
        )
    }
}
