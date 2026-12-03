package com.zacksimpson.composer

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.serialization.Serializable

@Serializable
data class Note(
    val id: String,
    // null means the title comes from the first line of the body
    val title: String? = null,
    val body: String,
    val folderId: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
)

@Serializable
data class Folder(val id: String, val name: String, val order: Int)

enum class NewNoteFormat(val label: String, val prefix: String) {
    H1("Heading 1", "# "),
    H2("Heading 2", "## "),
    H3("Heading 3", "### "),
    BODY("Body", ""),
}

enum class SortOrder(val label: String) {
    EDITED("Date Edited"),
    CREATED("Date Created"),
}

@Serializable
data class ComposerData(
    val notes: List<Note> = emptyList(),
    val folders: List<Folder> = emptyList(),
    val newNoteFormat: NewNoteFormat = NewNoteFormat.BODY,
    val sortOrder: SortOrder = SortOrder.EDITED,
    val invertColors: Boolean = false,
) {
    val sortedFolders get() = folders.sortedBy { it.order }

    fun sortDate(note: Note) = if (sortOrder == SortOrder.CREATED) note.createdAt else note.updatedAt

    fun sorted(list: List<Note>) = list.sortedByDescending { sortDate(it) }

    fun note(id: String) = notes.find { it.id == id }
}

private val htmlTag = Regex("<[^>]+>")
private val leadingHeading = Regex("^#{1,6}\\s*")
private val inlineMarker = Regex("\\*{1,3}|_{1,3}")

fun displayTitle(title: String?, body: String): String {
    if (!title.isNullOrEmpty()) return title
    return body.lineSequence()
        .map { it.replace(htmlTag, "").replace(leadingHeading, "").replace(inlineMarker, "").trim() }
        .firstOrNull { it.isNotEmpty() }
        ?: "Untitled"
}

private val dateFormat = DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.US)

fun formatDate(millis: Long): String =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(dateFormat)
