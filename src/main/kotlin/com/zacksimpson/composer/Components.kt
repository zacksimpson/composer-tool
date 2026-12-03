package com.zacksimpson.composer

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import com.thelightphone.sdk.LightVibrator
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.SimpleLightScreen
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightIcons
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.LightTheme
import com.thelightphone.sdk.ui.LightThemeController
import com.thelightphone.sdk.ui.LightThemeTokens
import com.thelightphone.sdk.ui.LocalHapticsEnabled
import com.thelightphone.sdk.ui.gridUnitsAsDp
import com.thelightphone.sdk.ui.lightClickable

abstract class ComposerScreen<R>(sealedActivity: SealedLightActivity) :
    SimpleLightScreen<R>(sealedActivity) {

    protected val repository = ComposerRepository.getInstance(lightContext.dataStore)

    @Composable
    override fun Content() {
        val themeColors by LightThemeController.colors.collectAsState()
        val data by repository.data.collectAsState()

        LightTheme(colors = themeColors) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(LightThemeTokens.colors.background),
            ) {
                data?.let { Body(it) }
            }
        }
    }

    @Composable
    protected abstract fun ColumnScope.Body(data: ComposerData)
}

fun backButton(onClick: () -> Unit) = LightBarButton.LightIcon(
    icon = LightIcons.BACK,
    onClick = onClick,
    contentDescription = "Back",
)

@Composable
fun ActionRow(label: String, onClick: () -> Unit) {
    LightText(
        text = label,
        variant = LightTextVariant.Heading,
        modifier = Modifier
            .fillMaxWidth()
            .lightClickable(onClick = onClick)
            .padding(
                start = 1.5f.gridUnitsAsDp(),
                top = 1f.gridUnitsAsDp(),
                bottom = 1f.gridUnitsAsDp(),
            ),
    )
}

@Composable
fun ColumnScope.EmptyMessage(text: String) {
    Box(
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        LightText(
            text = text,
            variant = LightTextVariant.Copy,
            align = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 1f.gridUnitsAsDp()),
        )
    }
}

// lightClickable has no long press, so this mirrors it and adds one
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Modifier.lightHoldable(
    vibrator: LightVibrator,
    onClick: () -> Unit,
    onHold: () -> Unit,
): Modifier {
    val haptics = LocalHapticsEnabled.current
    return pointerInput(haptics) {
        if (!haptics) return@pointerInput
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            vibrator.click()
        }
    }.combinedClickable(
        interactionSource = null,
        indication = null,
        onLongClick = {
            if (haptics) vibrator.click()
            onHold()
        },
        onClick = onClick,
    )
}
