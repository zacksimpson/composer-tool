package com.zacksimpson.composer

import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.textentry.LightTextEditResult
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightBottomBar
import com.thelightphone.sdk.ui.LightIcon
import com.thelightphone.sdk.ui.LightIcons
import com.thelightphone.sdk.ui.LightScrollView
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.LightThemeTokens
import com.thelightphone.sdk.ui.LightTopBar
import com.thelightphone.sdk.ui.LightTopBarCenter
import com.thelightphone.sdk.ui.gridUnitsAsDp
import com.thelightphone.sdk.ui.lightClickable
import com.zacksimpson.composer.sdkpoc.R

class FoldersScreen(private val sealedActivity: SealedLightActivity) :
    ComposerScreen<Unit>(sealedActivity) {

    private var reordering by mutableStateOf(false)
    private val scrollState = ScrollState(0)

    @Composable
    override fun ColumnScope.Body(data: ComposerData) {
        LightTopBar(
            center = LightTopBarCenter.Text("Folders"),
            // ACCEPT and ADD fill their box edge to edge, so the default size looks too big
            rightButton = if (reordering) {
                LightBarButton.LightIcon(
                    icon = LightIcons.ACCEPT,
                    onClick = { reordering = false },
                    contentDescription = "Done",
                    sizeUnits = 1.5f,
                )
            } else {
                LightBarButton.LightIcon(
                    icon = LightIcons.ADD,
                    onClick = ::addFolder,
                    contentDescription = "New folder",
                    sizeUnits = 1.5f,
                )
            },
        )

        val folders = data.sortedFolders
        if (folders.isEmpty()) {
            EmptyMessage("no folders")
        } else {
            LightScrollView(
                scrollState = scrollState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(start = 1.6f.gridUnitsAsDp()),
            ) {
                folders.forEachIndexed { index, folder ->
                    FolderRow(
                        folder = folder,
                        count = data.notes.count { it.folderId == folder.id },
                        first = index == 0,
                        last = index == folders.lastIndex,
                    )
                }
            }
        }

        LightBottomBar(
            items = listOf(
                LightBarButton.LightIcon(
                    icon = LightIcons.SETTINGS,
                    onClick = { navigateTo(screenFactory = { SettingsScreen(it) }) },
                    contentDescription = "Settings",
                ),
                LightBarButton.Text(text = "NOTES", onClick = { goBack() }),
                LightBarButton.LightIcon(
                    icon = LightIcons.COMPOSE_MESSAGE,
                    onClick = {
                        val id = repository.addNote()
                        navigateTo(screenFactory = { EditorScreen(it, id, autoFocus = true) })
                    },
                    contentDescription = "New note",
                ),
            ),
        )
    }

    @Composable
    private fun FolderRow(folder: Folder, count: Int, first: Boolean, last: Boolean) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .lightHoldable(
                        vibrator = sealedActivity.vibrator,
                        onClick = { if (!reordering) openFolder(folder.id) },
                        onHold = { if (!reordering) openActions(folder.id) },
                    )
                    .padding(vertical = 0.84f.gridUnitsAsDp()),
            ) {
                LightText(
                    text = folder.name,
                    variant = LightTextVariant.Heading,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    modifier = Modifier.padding(top = 0.15f.gridUnitsAsDp()),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_folder),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(LightThemeTokens.colors.content),
                        modifier = Modifier
                            .padding(end = 0.35f.gridUnitsAsDp())
                            .size(1.05f.gridUnitsAsDp()),
                    )
                    LightText(text = noteCount(count), variant = LightTextVariant.Detail)
                }
            }
            if (reordering) {
                MoveButton(folder.id, offset = -1, hidden = first)
                Spacer(Modifier.width(1f.gridUnitsAsDp()))
                MoveButton(folder.id, offset = 1, hidden = last)
                // keeps the arrows as far from the scroll bar as from each other
                Spacer(Modifier.width(0.5f.gridUnitsAsDp()))
            }
        }
    }

    // a spacer keeps the arrows lined up at either end of the list
    @Composable
    private fun MoveButton(id: String, offset: Int, hidden: Boolean) {
        val icon = when {
            hidden -> LightIcons.SPACER
            offset < 0 -> LightIcons.UP
            else -> LightIcons.DOWN
        }
        // the UP art sits above center and the DOWN art below it, so each is nudged back
        val nudge = if (offset < 0) 0.31f else -0.31f
        LightIcon(
            icon = icon,
            size = 2f,
            contentDescription = if (offset < 0) "Move up" else "Move down",
            modifier = Modifier
                .offset(y = nudge.gridUnitsAsDp())
                .lightClickable(enabled = !hidden) { repository.moveFolder(id, offset) },
        )
    }

    private fun noteCount(count: Int) = when (count) {
        0 -> "No Notes"
        1 -> "1 Note"
        else -> "$count Notes"
    }

    private fun addFolder() {
        editText(title = "New Folder", text = "", singleLine = true) { result ->
            if (result is LightTextEditResult.Submitted && result.text.isNotBlank()) {
                repository.addFolder(result.text.trim())
            }
        }
    }

    private fun openFolder(id: String) {
        // true means the notes list was asked for, which sits under this screen
        navigateTo<Boolean>(screenFactory = { FolderScreen(it, id) }) { showNotes ->
            if (showNotes) goBack()
        }
    }

    private fun openActions(id: String) {
        navigateTo<Boolean>(screenFactory = { FolderActionsScreen(it, id) }) { reorder ->
            reordering = reorder
        }
    }
}
