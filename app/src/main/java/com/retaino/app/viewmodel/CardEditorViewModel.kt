package com.retaino.app.viewmodel

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.retaino.app.data.Attachment
import com.retaino.app.data.AttachmentKind
import com.retaino.app.data.DeckWithStats
import com.retaino.app.data.MediaStorage
import com.retaino.app.data.RichCodec
import com.retaino.app.data.Repository
import com.retaino.app.ui.editor.Side
import com.retaino.app.ui.editor.SideState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Holds the whole Add/Edit Card editor (survives rotation). Front and Back are two independent
 * [SideState]s; the shared toolbar always works on [activeSide].
 */
class CardEditorViewModel(
    private val repo: Repository,
    private val media: MediaStorage,
    initialDeckId: Long,
    private val cardId: Long
) : ViewModel() {

    val front = SideState()
    val back = SideState()
    var active by mutableStateOf(Side.FRONT)
    var deckId by mutableLongStateOf(initialDeckId)
    var loaded by mutableStateOf(cardId < 0)
        private set
    val isEditing: Boolean get() = cardId >= 0

    val decks: StateFlow<List<DeckWithStats>> =
        repo.observeDecks().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Files copied during this editing session that are not saved in a card yet. */
    private val unsavedFiles = mutableSetOf<String>()

    init {
        if (cardId >= 0) {
            viewModelScope.launch {
                val card = repo.getCard(cardId)
                if (card != null) {
                    deckId = card.deckId
                    front.load(RichCodec.decode(card.front))
                    back.load(RichCodec.decode(card.back))
                }
                loaded = true
            }
        }
    }

    fun side(s: Side): SideState = if (s == Side.FRONT) front else back
    fun activeSide(): SideState = side(active)

    fun addImages(target: Side, uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val files = uris.mapNotNull { media.import(it, AttachmentKind.FILE)?.file }
            unsavedFiles.addAll(files)
            side(target).insertImages(files)
        }
    }

    fun addAttachment(target: Side, uri: Uri, kind: AttachmentKind) {
        viewModelScope.launch {
            val att = media.import(uri, kind) ?: return@launch
            unsavedFiles.add(att.file)
            side(target).attachments.add(att)
        }
    }

    fun addRecording(target: Side, file: File) {
        val label = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        unsavedFiles.add(file.name)
        side(target).attachments.add(
            Attachment(AttachmentKind.AUDIO, file.name, "Recording $label", "audio/mp4")
        )
    }

    fun removeImage(target: Side, id: Long) {
        val file = side(target).removeImage(id) ?: return
        if (unsavedFiles.remove(file)) media.delete(file)
    }

    fun removeAttachment(target: Side, att: Attachment) {
        side(target).attachments.remove(att)
        if (unsavedFiles.remove(att.file)) media.delete(att.file)
    }

    fun save(onSaved: () -> Unit, onInvalid: (String) -> Unit) {
        val f = front.toContent()
        val b = back.toContent()
        when {
            f.isEmpty -> onInvalid("The front of the card is empty.")
            b.isEmpty -> onInvalid("The back of the card is empty.")
            else -> viewModelScope.launch {
                repo.saveCard(cardId, deckId, RichCodec.encode(f), RichCodec.encode(b))
                unsavedFiles.clear()
                if (!isEditing) {
                    front.reset()
                    back.reset()
                    active = Side.FRONT
                }
                onSaved()
            }
        }
    }

    override fun onCleared() {
        unsavedFiles.forEach { media.delete(it) }
        super.onCleared()
    }
}
