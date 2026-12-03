package com.zacksimpson.composer

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.ui.LightIcon
import com.thelightphone.sdk.ui.LightIcons
import com.thelightphone.sdk.ui.LightScrollView
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.LightTopBar
import com.thelightphone.sdk.ui.LightTopBarCenter
import com.thelightphone.sdk.ui.gridUnitsAsDp
import com.thelightphone.sdk.ui.lightClickable

class SettingsScreen(sealedActivity: SealedLightActivity) : ComposerScreen<Unit>(sealedActivity) {

    @Composable
    override fun ColumnScope.Body(data: ComposerData) {
        LightTopBar(
            leftButton = backButton { goBack() },
            center = LightTopBarCenter.Text("Settings"),
            modifier = Modifier.padding(bottom = 1f.gridUnitsAsDp()),
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 1f.gridUnitsAsDp()),
        ) {
            SelectSettingRow(
                label = "New Note Format",
                value = data.newNoteFormat.label,
                onClick = { navigateTo(screenFactory = { NewNoteFormatScreen(it) }) },
            )
            SelectSettingRow(
                label = "Sort Notes By",
                value = data.sortOrder.label,
                onClick = { repository.toggleSortOrder() },
            )
            ToggleSettingRow(
                label = "Inverted Colors",
                checked = data.invertColors,
                onClick = { repository.toggleInvertColors() },
            )
        }
    }
}

class NewNoteFormatScreen(sealedActivity: SealedLightActivity) :
    ComposerScreen<Unit>(sealedActivity) {

    @Composable
    override fun ColumnScope.Body(data: ComposerData) {
        LightTopBar(
            leftButton = backButton { goBack() },
            center = LightTopBarCenter.Text("New Note Format"),
            modifier = Modifier.padding(bottom = 1f.gridUnitsAsDp()),
        )

        LightScrollView(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            NewNoteFormat.entries.forEach { format ->
                ActionRow(format.label) {
                    repository.setNewNoteFormat(format)
                    goBack()
                }
            }
        }
    }
}

@Composable
private fun SelectSettingRow(label: String, value: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .lightClickable(onClick = onClick)
            .padding(vertical = 0.75f.gridUnitsAsDp()),
    ) {
        LightText(text = label, variant = LightTextVariant.Detail)
        LightText(text = value, variant = LightTextVariant.Heading)
    }
}

@Composable
private fun ToggleSettingRow(label: String, checked: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .lightClickable(onClick = onClick)
            .padding(vertical = 0.75f.gridUnitsAsDp()),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LightIcon(
            icon = if (checked) LightIcons.TOGGLE_STATE_ON else LightIcons.TOGGLE_STATE_OFF,
            size = 1.8f,
            contentDescription = if (checked) "On" else "Off",
            modifier = Modifier.padding(end = 1f.gridUnitsAsDp()),
        )
        LightText(text = label, variant = LightTextVariant.Heading)
    }
}
