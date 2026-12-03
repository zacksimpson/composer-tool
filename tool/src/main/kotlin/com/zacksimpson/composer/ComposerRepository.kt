package com.zacksimpson.composer

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.thelightphone.sdk.ui.LightThemeController
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

private val dataKey = stringPreferencesKey("composer_data")

class ComposerRepository private constructor(private val store: DataStore<Preferences>) {
    // outlives any one screen, so a save started while a screen closes still finishes
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val json = Json { ignoreUnknownKeys = true }

    private val state = MutableStateFlow<ComposerData?>(null)
    val data = state.asStateFlow()

    init {
        scope.launch {
            val saved = store.data.first()[dataKey]
            val loaded = saved?.let { json.decodeFromString<ComposerData>(it) }
                ?: ComposerData(notes = listOf(welcomeNote()))
            applyTheme(loaded.invertColors)
            state.value = loaded
            if (saved == null) save()
        }
    }

    private fun change(transform: (ComposerData) -> ComposerData) {
        state.update { it?.let(transform) }
        save()
    }

    private fun save() {
        scope.launch {
            store.edit { prefs ->
                // read inside the edit so the newest state always wins
                state.value?.let { prefs[dataKey] = json.encodeToString(it) }
            }
        }
    }

    private fun changeNotes(ids: Set<String>, transform: (Note) -> Note) = change { data ->
        data.copy(notes = data.notes.map { if (it.id in ids) transform(it) else it })
    }

    fun addNote(folderId: String? = null): String {
        val now = System.currentTimeMillis()
        val id = newId()
        change { data ->
            val note = Note(
                id = id,
                body = data.newNoteFormat.prefix,
                folderId = folderId,
                createdAt = now,
                updatedAt = now,
            )
            data.copy(notes = listOf(note) + data.notes)
        }
        return id
    }

    fun updateBody(id: String, body: String, markEdited: Boolean) = changeNotes(setOf(id)) {
        it.copy(body = body, updatedAt = if (markEdited) System.currentTimeMillis() else it.updatedAt)
    }

    fun renameNote(id: String, title: String) = changeNotes(setOf(id)) {
        it.copy(title = title, updatedAt = System.currentTimeMillis())
    }

    fun moveNotes(ids: Set<String>, folderId: String?) = changeNotes(ids) { it.copy(folderId = folderId) }

    fun deleteNotes(ids: Set<String>) = change { data ->
        data.copy(notes = data.notes.filterNot { it.id in ids })
    }

    fun addFolder(name: String) = change { data ->
        val order = (data.folders.maxOfOrNull { it.order } ?: -1) + 1
        data.copy(folders = data.folders + Folder(newId(), name, order))
    }

    fun renameFolder(id: String, name: String) = change { data ->
        data.copy(folders = data.folders.map { if (it.id == id) it.copy(name = name) else it })
    }

    fun deleteFolder(id: String) = change { data ->
        data.copy(
            folders = data.folders.filterNot { it.id == id },
            notes = data.notes.map { if (it.folderId == id) it.copy(folderId = null) else it },
        )
    }

    fun moveFolder(id: String, offset: Int) = change { data ->
        val sorted = data.sortedFolders.toMutableList()
        val from = sorted.indexOfFirst { it.id == id }
        val to = from + offset
        if (from < 0 || to !in sorted.indices) return@change data
        sorted.add(to, sorted.removeAt(from))
        data.copy(folders = sorted.mapIndexed { index, folder -> folder.copy(order = index) })
    }

    fun setNewNoteFormat(format: NewNoteFormat) = change { it.copy(newNoteFormat = format) }

    fun toggleSortOrder() = change {
        it.copy(sortOrder = if (it.sortOrder == SortOrder.EDITED) SortOrder.CREATED else SortOrder.EDITED)
    }

    fun toggleInvertColors() {
        change { it.copy(invertColors = !it.invertColors) }
        state.value?.let { applyTheme(it.invertColors) }
    }

    private fun applyTheme(inverted: Boolean) {
        if (inverted) LightThemeController.setLightTheme() else LightThemeController.setDarkTheme()
    }

    private fun newId() = UUID.randomUUID().toString()

    private fun welcomeNote(): Note {
        val now = System.currentTimeMillis()
        return Note(id = newId(), body = welcomeBody, createdAt = now, updatedAt = now)
    }

    companion object {
        @Volatile
        private var instance: ComposerRepository? = null

        fun getInstance(store: DataStore<Preferences>): ComposerRepository =
            instance ?: synchronized(this) {
                instance ?: ComposerRepository(store).also { instance = it }
            }
    }
}
