package com.zacksimpson.composer

import android.webkit.WebView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.thelightphone.sdk.R as SdkR
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.textentry.LightTextEditResult
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightIcons
import com.thelightphone.sdk.ui.LightThemeTokens
import com.thelightphone.sdk.ui.LightTopBar
import com.thelightphone.sdk.ui.LightTopBarCenter
import com.thelightphone.sdk.ui.gridUnitsAsDp
import java.util.Locale
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val SAVE_DELAY_MS = 600L
private const val FOCUS_DELAY_MS = 150L

// the page is laid out for this screen density
private const val PAGE_DENSITY = 2.55f

private val headingOnly = Regex("^#{1,3}$")

class EditorScreen(
    sealedActivity: SealedLightActivity,
    private val noteId: String,
    private var autoFocus: Boolean = false,
) : ComposerScreen<Unit>(sealedActivity) {

    private val scope = MainScope()
    private var saveJob: Job? = null

    private var draft by mutableStateOf<String?>(null)

    private val template by lazy { lightContext.readAsset("editor.html").decodeToString() }

    private var webView: WebView? = null
    private var loaded by mutableStateOf(false)
    private var scroll by mutableStateOf<EditorMessage?>(null)

    @Composable
    override fun ColumnScope.Body(data: ComposerData) {
        val note = data.note(noteId) ?: return
        val colors = LightThemeTokens.colors
        val density = LocalDensity.current
        val keyboard = LocalSoftwareKeyboardController.current
        val keyboardOpen = WindowInsets.ime.getBottom(density) > 0

        LightTopBar(
            leftButton = backButton {
                webView?.blurEditor()
                goBack()
            },
            center = LightTopBarCenter.Text(
                text = displayTitle(note.title, draft ?: note.body),
                onClick = { rename(note) },
            ),
            rightButton = if (keyboardOpen) {
                LightBarButton.LightIcon(
                    icon = LightIcons.ARROW_DOWN,
                    onClick = { webView?.blurEditor() },
                    contentDescription = "Hide keyboard",
                )
            } else {
                LightBarButton.LightIcon(
                    icon = LightIcons.LIST,
                    onClick = ::openActions,
                    contentDescription = "Note actions",
                )
            },
        )

        val html = remember(data.invertColors, density) {
            template
                .replace("COMPOSER_BG", if (data.invertColors) "white" else "black")
                .replace("COMPOSER_TEXT", if (data.invertColors) "black" else "white")
                .replace("COMPOSER_ZOOM", String.format(Locale.US, "%.4f", PAGE_DENSITY / density.density))
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .imePadding(),
        ) {
            MarkdownWebView(
                html = html,
                background = colors.background,
                modifier = Modifier.fillMaxSize(),
                onCreated = { webView = it },
                onReleased = {
                    webView = null
                    scroll = null
                    loaded = false
                },
                onMessage = { view, message ->
                    when (message.type) {
                        "ready" -> {
                            val body = draft ?: repository.data.value?.note(noteId)?.body.orEmpty()
                            view.setMarkdown(body) { loaded = true }
                            if (autoFocus) {
                                autoFocus = false
                                view.postDelayed({
                                    view.focusEditor { keyboard?.show() }
                                }, FOCUS_DELAY_MS)
                            }
                        }
                        "change" -> onChange(message.markdown)
                        "scroll" -> scroll = message
                    }
                },
            )
            if (!keyboardOpen) {
                scroll?.let {
                    ScrollIndicator(
                        scroll = it,
                        onScrollTo = { y -> webView?.scrollPageTo(y) },
                        modifier = Modifier.align(Alignment.CenterEnd),
                    )
                }
            }
            if (!loaded) LoadingCover()
        }
    }

    // the SDK's splash artwork at splash size, so opening a note looks like opening the app
    @Composable
    private fun LoadingCover() {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(LightThemeTokens.colors.background)
                // swallows taps, so nothing is typed before the note is in
                .pointerInput(Unit) {},
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(SdkR.drawable.loading_text_icon),
                contentDescription = "Loading",
                colorFilter = ColorFilter.tint(LightThemeTokens.colors.content),
                modifier = Modifier.requiredSize(288.dp),
            )
        }
    }

    // LightScrollView cannot wrap a view that scrolls itself, so this draws its bar
    @Composable
    private fun ScrollIndicator(scroll: EditorMessage, onScrollTo: (Float) -> Unit, modifier: Modifier) {
        val overflow = scroll.scrollHeight - scroll.clientHeight
        if (overflow <= 0f) return
        val color = LightThemeTokens.colors.content
        val latest by rememberUpdatedState(scroll)

        BoxWithConstraints(
            modifier = modifier
                .width(2f.gridUnitsAsDp())
                .fillMaxHeight()
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        val page = latest
                        val range = page.scrollHeight - page.clientHeight
                        val thumb = size.height * thumbFraction(page)
                        val travel = size.height - thumb
                        val top = travel * (page.scrollTop / range).coerceIn(0f, 1f)
                        val grab =
                            if (down.position.y in top..top + thumb) down.position.y - top else thumb / 2
                        fun follow(y: Float) = onScrollTo(((y - grab) / travel).coerceIn(0f, 1f) * range)

                        down.consume()
                        follow(down.position.y)
                        drag(down.id) { change ->
                            change.consume()
                            follow(change.position.y)
                        }
                    }
                },
            contentAlignment = Alignment.TopCenter,
        ) {
            val thumbHeight = maxHeight * thumbFraction(scroll)
            val position = (scroll.scrollTop / overflow).coerceIn(0f, 1f)

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(color),
            )
            Box(
                modifier = Modifier
                    .offset(y = (maxHeight - thumbHeight) * position)
                    .width(5.dp)
                    .height(thumbHeight)
                    .background(color),
            )
        }
    }

    private fun thumbFraction(scroll: EditorMessage) =
        (scroll.clientHeight / scroll.scrollHeight).coerceIn(0.1f, 0.85f)

    private fun onChange(markdown: String) {
        draft = markdown
        saveJob?.cancel()
        saveJob = scope.launch {
            delay(SAVE_DELAY_MS)
            save()
        }
    }

    private fun save() {
        saveJob?.cancel()
        draft?.let { repository.updateBody(noteId, it, markEdited = true) }
        draft = null
    }

    private fun rename(note: Note) {
        editText(title = "Edit Note Title", text = note.title.orEmpty(), singleLine = true) { result ->
            if (result is LightTextEditResult.Submitted && result.text.isNotBlank()) {
                repository.renameNote(noteId, result.text.trim())
            }
        }
    }

    private fun openActions() {
        navigateTo<Boolean>(screenFactory = { NoteActionsScreen(it, noteId) }) { deleted ->
            if (deleted) goBack()
        }
    }

    override fun willHide() = save()

    override fun onAppPause() = save()

    override fun onScreenDestroy() {
        save()
        scope.cancel()
        val note = repository.data.value?.note(noteId) ?: return
        val body = note.body.trim()
        if (note.title == null && (body.isEmpty() || headingOnly.matches(body))) {
            repository.deleteNotes(setOf(noteId))
        }
    }
}
